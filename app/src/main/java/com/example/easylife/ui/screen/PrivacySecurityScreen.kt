package com.example.easylife.ui.screen

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.easylife.data.util.AppLockTimeout
import com.example.easylife.data.util.DeviceAuthHelper
import com.example.easylife.data.util.PrivacySettingsState
import com.example.easylife.ui.components.EasyLifeTopBar
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacySecurityScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        PrivacySettingsState.ensureInitialized(context)
    }

    val config by PrivacySettingsState.config.collectAsState()
    val deviceSecure = remember { DeviceAuthHelper.isDeviceSecure(context) }
    var showShieldPreview by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            EasyLifeTopBar(
                title = "Privatsphäre & Sicherheit",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Biometrie- & PIN-App-Sperre
            item(key = "app_lock") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Biometrie- & PIN-App-Sperre",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Entsperrt EasyLife2 mit Fingerabdruck, Gesicht oder Geräte-PIN",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = config.appLockEnabled,
                                onCheckedChange = { wantEnable ->
                                    if (!wantEnable) {
                                        PrivacySettingsState.updateConfig(
                                            context,
                                            config.copy(appLockEnabled = false)
                                        )
                                    } else if (!deviceSecure) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Bitte richte zuerst eine Geräte-PIN oder Biometrie in den Android-Einstellungen ein."
                                            )
                                        }
                                    } else if (activity != null) {
                                        // Vor dem Aktivieren einmal live prüfen, damit sich niemand aussperren kann
                                        DeviceAuthHelper.authenticate(
                                            activity = activity,
                                            title = "App-Sperre aktivieren",
                                            subtitle = "Bestätige einmal deine Identität, um die Sperre einzuschalten",
                                            onSuccess = {
                                                PrivacySettingsState.updateConfig(
                                                    context,
                                                    config.copy(appLockEnabled = true)
                                                )
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("App-Sperre erfolgreich aktiviert.")
                                                }
                                            },
                                            onError = { err ->
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Nicht aktiviert: $err")
                                                }
                                            }
                                        )
                                    }
                                }
                            )
                        }

                        if (!deviceSecure) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Auf diesem Gerät ist derzeit keine Display-Sperre (PIN/Muster/Fingerabdruck) eingerichtet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (config.appLockEnabled) {
                            Text(
                                text = "Sperr-Verzögerung beim App-Wechsel",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppLockTimeout.entries.forEach { timeout ->
                                    FilterChip(
                                        selected = config.lockTimeout == timeout,
                                        onClick = {
                                            PrivacySettingsState.updateConfig(
                                                context,
                                                config.copy(lockTimeout = timeout)
                                            )
                                        },
                                        label = { Text(timeout.label) }
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    if (activity != null) {
                                        DeviceAuthHelper.authenticate(
                                            activity = activity,
                                            title = "App-Sperre testen",
                                            subtitle = "Bestätige deine Identität zum Testen",
                                            onSuccess = {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Authentifizierung erfolgreich!")
                                                }
                                            },
                                            onError = { err ->
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(err)
                                                }
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sperre jetzt testen")
                            }
                        }
                    }
                }
            }

            // 2. Diskret-Modus
            item(key = "discrete_mode") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (config.discreteModeEnabled) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Diskret-Modus (Beträge ausblenden)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Maskiert Euro-Summen auf Startseite, Bilanz & Vergleich — auch per Auge-Icon oben umschaltbar.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = config.discreteModeEnabled,
                                onCheckedChange = { checked ->
                                    PrivacySettingsState.updateConfig(
                                        context,
                                        config.copy(discreteModeEnabled = checked)
                                    )
                                }
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Vorschau Kontostand",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = PrivacySettingsState.formatEuro(1245.80, config.discreteModeEnabled),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // 3. Screenshot- & App-Switcher-Schutz
            item(key = "secure_screen") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Screenshot- & App-Switcher-Schutz",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Zeigt in der App-Übersicht das EasyLife2-Schutzschild statt deiner Finanzdaten und warnt bei Screenshots.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = config.secureScreenEnabled,
                                onCheckedChange = { checked ->
                                    PrivacySettingsState.updateConfig(
                                        context,
                                        config.copy(secureScreenEnabled = checked)
                                    )
                                }
                            )
                        }

                        if (config.secureScreenEnabled) {
                            Text(
                                text = "Schutz-Modus",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = !config.strictFlagSecure,
                                    onClick = {
                                        PrivacySettingsState.updateConfig(
                                            context,
                                            config.copy(strictFlagSecure = false)
                                        )
                                    },
                                    label = { Text("EasyLife2-Schutzschild") }
                                )
                                FilterChip(
                                    selected = config.strictFlagSecure,
                                    onClick = {
                                        PrivacySettingsState.updateConfig(
                                            context,
                                            config.copy(strictFlagSecure = true)
                                        )
                                    },
                                    label = { Text("Strenge System-Sperre") }
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (!config.strictFlagSecure) {
                                        "Im App-Switcher erscheint das EasyLife2-Display mit Schutzschild & Sicherheitshinweis statt einer leeren schwarzen/weißen Fläche. Bei Screenshot-Versuchen (Android 14+) erscheint direkt das Schutzschild mit Hinweis."
                                    } else {
                                        "Blockiert Screenshots & Bildschirmaufnahmen zusätzlich hart auf Android-Systemebene (FLAG_SECURE). Hinweis: Android zeigt dadurch im App-Switcher technisch bedingt eine leere Fläche."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }

                            OutlinedButton(
                                onClick = { showShieldPreview = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Schutzschild-Display testen")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showShieldPreview) {
        PrivacyShieldOverlay(
            showDismissButton = true,
            onDismiss = { showShieldPreview = false }
        )
    }
}

/**
 * Gebrandetes EasyLife2-Schutzschild-Display für den App-Switcher (Multitasking)
 * und als klare Sicherheitsmeldung bei Screenshot-Versuchen statt einer leeren weißen/schwarzen Fläche.
 */
@Composable
fun PrivacyShieldOverlay(
    headline: String = "Geschützte Ansicht",
    message: String = "Aus Sicherheitsgründen können keine Screenshots erstellt werden und in der App-Übersicht werden keine Finanzdaten angezeigt.",
    showDismissButton: Boolean = false,
    onDismiss: () -> Unit = {}
) {
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(bgBrush)
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                shadowElevation = 6.dp,
                modifier = Modifier.size(104.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "EasyLife2 Schutzschild",
                        modifier = Modifier.size(54.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = "EasyLife2",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            ) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(18.dp)
                )
            }

            if (showDismissButton) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(onClick = onDismiss) {
                    Text("Verstanden")
                }
            }
        }
    }
}

/**
 * Vollbild-Sperr-Overlay in `MainActivity`, solange die App-Sperre aktiv und noch nicht entsperrt ist.
 */
@Composable
fun AppLockOverlay(
    errorMessage: String?,
    onUnlockClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = "EasyLife2 ist gesperrt",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Entsperre die App mit deinem Fingerabdruck, Gesicht oder deiner Geräte-PIN.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Button(onClick = onUnlockClick) {
                Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Jetzt entsperren")
            }
        }
    }
}

/**
 * Stellt den globalen Diskret-Modus (`•••,•• €`) ohne Prop-Drilling für alle Compose-Screens bereit.
 */
val LocalDiscreteMode = compositionLocalOf { false }

@Composable
fun discreteEuro(amount: Double): String {
    return if (LocalDiscreteMode.current) {
        PrivacySettingsState.MASKED_EURO
    } else {
        com.example.easylife.data.util.BalanceCalculator.formatEuro(amount)
    }
}

@Composable
fun discreteEuroText(formattedText: String): String {
    return PrivacySettingsState.maskEuroText(formattedText, LocalDiscreteMode.current)
}

@Composable
fun DiscreteModeTopBarAction(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val isDiscrete = LocalDiscreteMode.current
    IconButton(
        onClick = { PrivacySettingsState.toggleDiscreteMode(context) },
        modifier = modifier
    ) {
        Icon(
            imageVector = if (isDiscrete) Icons.Default.VisibilityOff else Icons.Default.Visibility,
            contentDescription = if (isDiscrete) "Beträge wieder anzeigen" else "Diskret-Modus aktivieren",
            modifier = Modifier.size(20.dp),
            tint = if (isDiscrete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
        )
    }
}
