package com.example.easylife

import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.easylife.data.repository.StylingThemeState
import com.example.easylife.data.util.AutomationSettingsState
import com.example.easylife.data.util.BackupAndBudgetAutomationHelper
import com.example.easylife.data.util.CustomIconStorage
import com.example.easylife.data.util.DeviceAuthHelper
import com.example.easylife.data.util.ExtraInfoState
import com.example.easylife.data.util.IncomingReceiptPayload
import com.example.easylife.data.util.PrivacySettingsState
import com.example.easylife.data.util.QuickBookingTemplateState
import com.example.easylife.data.util.ReceiptArchiveStorage
import com.example.easylife.data.util.ReceiptScannerHelper
import com.example.easylife.data.util.SharedReceiptBridge
import com.example.easylife.data.util.TransactionIconRuleState
import com.example.easylife.data.util.WidgetLaunchAction
import com.example.easylife.data.util.WidgetLaunchBridge
import com.example.easylife.ui.screen.AppLockOverlay
import com.example.easylife.ui.screen.LocalDiscreteMode
import com.example.easylife.ui.screen.MasterFinancialBookScreen
import com.example.easylife.ui.screen.PrivacyShieldOverlay
import com.example.easylife.ui.theme.EasyLifeTheme

class MainActivity : ComponentActivity() {
    private val isAppSwitcherShieldVisible = mutableStateOf(false)
    private val isScreenshotWarningVisible = mutableStateOf(false)
    private var screenCaptureCallback: Any? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        StylingThemeState.init(applicationContext)
        ExtraInfoState.init(applicationContext)
        TransactionIconRuleState.init(applicationContext)
        CustomIconStorage.init(applicationContext)
        ReceiptArchiveStorage.init(applicationContext)
        QuickBookingTemplateState.init(applicationContext)
        PrivacySettingsState.init(applicationContext)
        AutomationSettingsState.init(applicationContext)

        // Schutzflag sofort beim Start vor dem ersten Frame setzen
        applyScreenSecurityFlags(PrivacySettingsState.secureScreenEnabled.value)

        if (savedInstanceState == null) {
            handleIncomingReceiptIntent(intent)
        }

        setContent {
            val secureScreenEnabled by PrivacySettingsState.secureScreenEnabled.collectAsState()
            val discreteModeEnabled by PrivacySettingsState.discreteModeEnabled.collectAsState()
            val isAppLocked by PrivacySettingsState.isAppLocked.collectAsState()
            val showAppSwitcherShield by isAppSwitcherShieldVisible
            val showScreenshotWarning by isScreenshotWarningVisible
            var lockError by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(secureScreenEnabled) {
                applyScreenSecurityFlags(secureScreenEnabled)
                if (!secureScreenEnabled) {
                    isAppSwitcherShieldVisible.value = false
                    isScreenshotWarningVisible.value = false
                }
            }

            LaunchedEffect(Unit) {
                BackupAndBudgetAutomationHelper.checkBackupReminderOrAutoBackupOnStartup(applicationContext)
            }

            LaunchedEffect(isAppLocked) {
                if (isAppLocked) {
                    lockError = null
                    DeviceAuthHelper.authenticate(
                        activity = this@MainActivity,
                        onSuccess = {
                            lockError = null
                            PrivacySettingsState.unlock()
                        },
                        onError = { err -> lockError = err }
                    )
                }
            }

            EasyLifeTheme {
                CompositionLocalProvider(LocalDiscreteMode provides discreteModeEnabled) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            MasterFinancialBookScreen()
                            if (showAppSwitcherShield && secureScreenEnabled && !isAppLocked) {
                                PrivacyShieldOverlay()
                            }
                            if (showScreenshotWarning && secureScreenEnabled && !isAppLocked) {
                                PrivacyShieldOverlay(
                                    headline = "Screenshot geschützt",
                                    message = "Aus Sicherheitsgründen können in EasyLife2 keine Screenshots deiner Finanzdaten erstellt werden.",
                                    showDismissButton = true,
                                    onDismiss = { isScreenshotWarningVisible.value = false }
                                )
                            }
                            if (isAppLocked) {
                                AppLockOverlay(
                                    errorMessage = lockError,
                                    onUnlockClick = {
                                        lockError = null
                                        DeviceAuthHelper.authenticate(
                                            activity = this@MainActivity,
                                            onSuccess = {
                                                lockError = null
                                                PrivacySettingsState.unlock()
                                            },
                                            onError = { err -> lockError = err }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun applyScreenSecurityFlags(enabled: Boolean) {
        if (enabled) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { setRecentsScreenshotEnabled(!enabled) }
        }
    }

    override fun onStart() {
        super.onStart()
        PrivacySettingsState.onAppForegrounded()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val callback = android.app.Activity.ScreenCaptureCallback {
                if (PrivacySettingsState.secureScreenEnabled.value) {
                    isScreenshotWarningVisible.value = true
                    Toast.makeText(
                        this,
                        "Aus Sicherheitsgründen können keine Screenshots erstellt werden.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            screenCaptureCallback = callback
            runCatching { registerScreenCaptureCallback(mainExecutor, callback) }
        }
    }

    override fun onResume() {
        super.onResume()
        isAppSwitcherShieldVisible.value = false
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (PrivacySettingsState.secureScreenEnabled.value) {
            isAppSwitcherShieldVisible.value = true
        }
    }

    override fun onPause() {
        if (PrivacySettingsState.secureScreenEnabled.value) {
            isAppSwitcherShieldVisible.value = true
        }
        super.onPause()
    }

    override fun onStop() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val callback = screenCaptureCallback as? android.app.Activity.ScreenCaptureCallback
            if (callback != null) {
                runCatching { unregisterScreenCaptureCallback(callback) }
            }
            screenCaptureCallback = null
        }
        super.onStop()
        PrivacySettingsState.onAppBackgrounded()
    }

    @Deprecated("Fallback für Geräte-PIN auf Android 8-9")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == DeviceAuthHelper.REQUEST_CODE_CONFIRM_DEVICE_CREDENTIAL && resultCode == RESULT_OK) {
            PrivacySettingsState.unlock()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingReceiptIntent(intent)
    }

    private fun handleIncomingReceiptIntent(intent: Intent?) {
        if (intent == null) return

        // Deep-Link-Aktionen vom Startbildschirm-Widget (+ Buchung, Bon scannen, 1-Tipp-Vorlage)
        when (intent.getStringExtra(WidgetLaunchBridge.EXTRA_WIDGET_ACTION)) {
            WidgetLaunchBridge.ACTION_OPEN_ADD_BOOKING -> {
                WidgetLaunchBridge.submit(WidgetLaunchAction.OpenAddBooking)
                intent.removeExtra(WidgetLaunchBridge.EXTRA_WIDGET_ACTION)
                return
            }
            WidgetLaunchBridge.ACTION_OPEN_SCANNER -> {
                WidgetLaunchBridge.submit(WidgetLaunchAction.OpenReceiptScanner)
                intent.removeExtra(WidgetLaunchBridge.EXTRA_WIDGET_ACTION)
                return
            }
            WidgetLaunchBridge.ACTION_APPLY_TEMPLATE -> {
                val templateId = intent.getStringExtra(WidgetLaunchBridge.EXTRA_QUICK_TEMPLATE_ID)
                if (!templateId.isNullOrBlank()) {
                    WidgetLaunchBridge.submit(WidgetLaunchAction.ApplyQuickTemplate(templateId))
                }
                intent.removeExtra(WidgetLaunchBridge.EXTRA_WIDGET_ACTION)
                return
            }
        }

        val action = intent.action ?: return
        val mimeType = intent.type

        when (action) {
            Intent.ACTION_SEND -> {
                val streamUri = extractStreamUri(intent)
                if (streamUri != null) {
                    val cached = ReceiptScannerHelper.copyIncomingUriToCache(
                        context = applicationContext,
                        sourceUri = streamUri,
                        mimeTypeHint = mimeType
                    )
                    if (cached != null) {
                        SharedReceiptBridge.submitIncoming(
                            IncomingReceiptPayload.MediaUri(cached.first, cached.second)
                        )
                    } else {
                        SharedReceiptBridge.submitIncoming(
                            IncomingReceiptPayload.MediaUri(streamUri, mimeType)
                        )
                    }
                } else {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!sharedText.isNullOrBlank()) {
                        SharedReceiptBridge.submitIncoming(
                            IncomingReceiptPayload.PlainText(sharedText)
                        )
                    }
                }
            }

            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = extractMultipleStreamUris(intent)
                if (uris.isNotEmpty()) {
                    val resolved = uris.map { uri ->
                        ReceiptScannerHelper.copyIncomingUriToCache(
                            context = applicationContext,
                            sourceUri = uri,
                            mimeTypeHint = mimeType
                        ) ?: (uri to mimeType)
                    }
                    if (resolved.size == 1) {
                        val first = resolved.first()
                        SharedReceiptBridge.submitIncoming(
                            IncomingReceiptPayload.MediaUri(first.first, first.second)
                        )
                    } else {
                        SharedReceiptBridge.submitIncoming(
                            IncomingReceiptPayload.MultipleMediaUris(resolved)
                        )
                    }
                }
            }

            Intent.ACTION_VIEW -> {
                val dataUri = intent.data ?: return
                val cached = ReceiptScannerHelper.copyIncomingUriToCache(
                    context = applicationContext,
                    sourceUri = dataUri,
                    mimeTypeHint = mimeType
                )
                if (cached != null) {
                    SharedReceiptBridge.submitIncoming(
                        IncomingReceiptPayload.MediaUri(cached.first, cached.second)
                    )
                } else {
                    SharedReceiptBridge.submitIncoming(
                        IncomingReceiptPayload.MediaUri(dataUri, mimeType)
                    )
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractStreamUri(intent: Intent): Uri? {
        val direct = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
        }
        if (direct != null) return direct
        // Fallback: Manche Apps legen die URI in clipData ab
        return intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
    }

    @Suppress("DEPRECATION")
    private fun extractMultipleStreamUris(intent: Intent): List<Uri> {
        val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
        }
        if (!list.isNullOrEmpty()) return list

        val clip = intent.clipData ?: return emptyList()
        val result = mutableListOf<Uri>()
        for (i in 0 until clip.itemCount) {
            clip.getItemAt(i)?.uri?.let { result.add(it) }
        }
        return result
    }
}
