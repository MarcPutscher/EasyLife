package com.example.easylife.data.util

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class AppLockTimeout(val seconds: Int, val label: String) {
    IMMEDIATE(0, "Sofort"),
    ONE_MINUTE(60, "Nach 1 Min."),
    FIVE_MINUTES(300, "Nach 5 Min.");

    companion object {
        fun fromSeconds(seconds: Int): AppLockTimeout =
            entries.firstOrNull { it.seconds == seconds } ?: IMMEDIATE
    }
}

data class PrivacyConfig(
    val appLockEnabled: Boolean = false,
    val lockTimeout: AppLockTimeout = AppLockTimeout.IMMEDIATE,
    val discreteModeEnabled: Boolean = false,
    val secureScreenEnabled: Boolean = false,
    val strictFlagSecure: Boolean = false
)

/**
 * Globaler, schema-freier Zustand für Privatsphäre & Sicherheit:
 * - Biometrie- / Geräte-PIN-App-Sperre inkl. Sperr-Verzögerung beim App-Wechsel
 * - Diskret-Modus (maskiert alle Euro-Summen mit „•••,•• €“)
 * - Screenshot- & App-Switcher-Schutz (`FLAG_SECURE`)
 */
object PrivacySettingsState {
    const val KEY_PRIVACY_CONFIG_V1 = "Beta_Privacy_Config_V1"
    const val MASKED_EURO = "•••,•• €"

    private val _config = MutableStateFlow(PrivacyConfig())
    val config: StateFlow<PrivacyConfig> = _config.asStateFlow()

    private val _discreteModeEnabled = MutableStateFlow(false)
    val discreteModeEnabled: StateFlow<Boolean> = _discreteModeEnabled.asStateFlow()

    private val _secureScreenEnabled = MutableStateFlow(false)
    val secureScreenEnabled: StateFlow<Boolean> = _secureScreenEnabled.asStateFlow()

    private val _strictFlagSecureEnabled = MutableStateFlow(false)
    val strictFlagSecureEnabled: StateFlow<Boolean> = _strictFlagSecureEnabled.asStateFlow()

    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    @Volatile
    private var initialized = false

    @Volatile
    private var lastBackgroundedMillis: Long? = null

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        val loaded = deserializeConfig(prefs.getString(KEY_PRIVACY_CONFIG_V1, null))
        _config.value = loaded
        _discreteModeEnabled.value = loaded.discreteModeEnabled
        _secureScreenEnabled.value = loaded.secureScreenEnabled
        _strictFlagSecureEnabled.value = loaded.strictFlagSecure
        if (!initialized && loaded.appLockEnabled) {
            _isAppLocked.value = true
        }
        initialized = true
    }

    fun ensureInitialized(context: Context) {
        if (!initialized) init(context)
    }

    fun updateConfig(context: Context, updated: PrivacyConfig) {
        ensureInitialized(context)
        _config.value = updated
        _discreteModeEnabled.value = updated.discreteModeEnabled
        _secureScreenEnabled.value = updated.secureScreenEnabled
        _strictFlagSecureEnabled.value = updated.strictFlagSecure
        if (!updated.appLockEnabled) {
            _isAppLocked.value = false
        }
        val prefs = context.applicationContext.getSharedPreferences(
            BalanceProfilePreferences.PREFS_NAME,
            Context.MODE_PRIVATE
        )
        prefs.edit().putString(KEY_PRIVACY_CONFIG_V1, serializeConfig(updated)).apply()
    }

    fun toggleDiscreteMode(context: Context) {
        ensureInitialized(context)
        val current = _config.value
        updateConfig(context, current.copy(discreteModeEnabled = !current.discreteModeEnabled))
    }

    fun lockNow() {
        if (_config.value.appLockEnabled) {
            _isAppLocked.value = true
        }
    }

    fun unlock() {
        _isAppLocked.value = false
        lastBackgroundedMillis = null
    }

    fun onAppBackgrounded(nowMillis: Long = System.currentTimeMillis()) {
        if (_config.value.appLockEnabled) {
            lastBackgroundedMillis = nowMillis
        }
    }

    fun onAppForegrounded(nowMillis: Long = System.currentTimeMillis()) {
        if (shouldLockAfterBackground(_config.value, lastBackgroundedMillis, nowMillis)) {
            _isAppLocked.value = true
        }
    }

    // -------------------------------------------------------------------------
    // Reine JVM-testbare Hilfsfunktionen
    // -------------------------------------------------------------------------

    fun shouldLockAfterBackground(
        config: PrivacyConfig,
        backgroundedAtMillis: Long?,
        nowMillis: Long
    ): Boolean {
        if (!config.appLockEnabled) return false
        val bgAt = backgroundedAtMillis ?: return false
        val elapsedMillis = (nowMillis - bgAt).coerceAtLeast(0L)
        return elapsedMillis >= config.lockTimeout.seconds * 1000L
    }

    fun maskEuroText(formattedText: String, discreteMode: Boolean): String {
        return if (discreteMode) MASKED_EURO else formattedText
    }

    fun formatEuro(amount: Double, discreteMode: Boolean): String {
        if (discreteMode) return MASKED_EURO
        return String.format(Locale.GERMANY, "%.2f €", amount)
    }

    fun serializeConfig(config: PrivacyConfig): String {
        return listOf(
            if (config.appLockEnabled) "1" else "0",
            config.lockTimeout.seconds.toString(),
            if (config.discreteModeEnabled) "1" else "0",
            if (config.secureScreenEnabled) "1" else "0",
            if (config.strictFlagSecure) "1" else "0"
        ).joinToString("|")
    }

    fun deserializeConfig(raw: String?): PrivacyConfig {
        if (raw.isNullOrBlank()) return PrivacyConfig()
        val parts = raw.split("|")
        return PrivacyConfig(
            appLockEnabled = parts.getOrNull(0) == "1",
            lockTimeout = AppLockTimeout.fromSeconds(parts.getOrNull(1)?.toIntOrNull() ?: 0),
            discreteModeEnabled = parts.getOrNull(2) == "1",
            secureScreenEnabled = parts.getOrNull(3) == "1",
            strictFlagSecure = parts.getOrNull(4) == "1"
        )
    }
}

/**
 * Nutzt direkt die Android-System-Biometrie (`android.hardware.biometrics.BiometricPrompt`
 * ab API 29 inkl. Geräte-PIN-Fallback) ohne zusätzliche Bibliothek.
 */
object DeviceAuthHelper {
    const val REQUEST_CODE_CONFIRM_DEVICE_CREDENTIAL = 9851

    fun isDeviceSecure(context: Context): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return km?.isDeviceSecure == true
    }

    fun authenticate(
        activity: Activity,
        title: String = "EasyLife2 entsperren",
        subtitle: String = "Bitte mit Fingerabdruck, Gesichtserkennung oder Geräte-PIN bestätigen",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isDeviceSecure(activity)) {
            onSuccess()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val builder = BiometricPrompt.Builder(activity)
                    .setTitle(title)
                    .setSubtitle(subtitle)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    builder.setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                } else {
                    @Suppress("DEPRECATION")
                    builder.setDeviceCredentialAllowed(true)
                }

                val prompt = builder.build()
                prompt.authenticate(
                    CancellationSignal(),
                    activity.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            val isHardwareOrUnavailable =
                                errorCode == BiometricPrompt.BIOMETRIC_ERROR_HW_NOT_PRESENT ||
                                    errorCode == BiometricPrompt.BIOMETRIC_ERROR_HW_UNAVAILABLE ||
                                    errorCode == BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS ||
                                    errorCode == BiometricPrompt.BIOMETRIC_ERROR_NO_DEVICE_CREDENTIAL ||
                                    errorCode == BiometricPrompt.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED
                            if (isHardwareOrUnavailable) {
                                launchKeyguardFallback(activity, title, subtitle, onSuccess, onError)
                            } else {
                                onError(errString?.toString() ?: "Authentifizierung abgebrochen.")
                            }
                        }

                        override fun onAuthenticationFailed() {
                            onError("Nicht erkannt – bitte erneut versuchen.")
                        }
                    }
                )
            } catch (_: SecurityException) {
                // Sicherer Fallback auf Geräte-PIN-Dialog ohne Biometrie-Berechtigung
                launchKeyguardFallback(activity, title, subtitle, onSuccess, onError)
            } catch (_: Exception) {
                launchKeyguardFallback(activity, title, subtitle, onSuccess, onError)
            }
        } else {
            launchKeyguardFallback(activity, title, subtitle, onSuccess, onError)
        }
    }

    private fun launchKeyguardFallback(
        activity: Activity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val km = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            @Suppress("DEPRECATION")
            val intent = km?.createConfirmDeviceCredentialIntent(title, subtitle)
            if (intent != null) {
                @Suppress("DEPRECATION")
                activity.startActivityForResult(intent, REQUEST_CODE_CONFIRM_DEVICE_CREDENTIAL)
            } else {
                // Kein System-Sperrdialog verfügbar -> niemals den Nutzer aussperren
                onSuccess()
            }
        } catch (e: Exception) {
            onError(e.message ?: "Geräte-Authentifizierung nicht verfügbar.")
            onSuccess()
        }
    }
}
