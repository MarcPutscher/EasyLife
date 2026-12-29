package com.example.easylife.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.easylife.BuildConfig
import com.example.easylife.data.util.AppReleaseInfo
import com.example.easylife.data.util.AppUpdateManager
import com.example.easylife.data.util.UpdateCheckResult
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

/**
 * Automatischer, lautloser Update-Check einmalig beim App-Start.
 * Zeigt den großen, einsteigerfreundlichen Update-Dialog NUR an, wenn tatsächlich eine
 * neuere Version auf GitHub Releases verfügbar ist.
 */
@Composable
fun AppStartupUpdateChecker() {
    var hasCheckedThisSession by rememberSaveable { mutableStateOf(false) }
    var availableRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }

    LaunchedEffect(Unit) {
        if (hasCheckedThisSession) return@LaunchedEffect
        hasCheckedThisSession = true
        val result = AppUpdateManager.checkForUpdate(BuildConfig.VERSION_NAME)
        if (result is UpdateCheckResult.UpdateAvailable) {
            availableRelease = result.release
        }
    }

    val release = availableRelease
    if (release != null) {
        AppUpdateAvailableDialog(
            release = release,
            onDismiss = { availableRelease = null }
        )
    }
}

/**
 * Großer, einsteigerfreundlicher 1-Klick-Update-Dialog:
 * Erklärt klar, dass alle Daten erhalten bleiben, zeigt den Live-Downloadfortschritt
 * und führt bei Bedarf freundlich durch die einmalige Android-Installationsfreigabe.
 */
@Composable
fun AppUpdateAvailableDialog(
    release: AppReleaseInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var needsInstallPermission by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun triggerInstall(apkFile: File) {
        if (!AppUpdateManager.canRequestPackageInstalls(context)) {
            needsInstallPermission = true
        } else {
            needsInstallPermission = false
            val launched = AppUpdateManager.launchApkInstaller(context, apkFile)
            if (launched) {
                onDismiss()
            } else {
                errorMessage = "Der Android-Installer konnte nicht gestartet werden. Bitte versuchen Sie es erneut."
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "Neue EasyLife-Version verfügbar!",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Eine neue Version von EasyLife (${release.tagName}) ist verfügbar! Jetzt herunterladen und installieren?",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Aktuell installiert: v${BuildConfig.VERSION_NAME} → Neu: ${release.tagName}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Alle Ihre Buchungen, Zwecke, Budgets und Einstellungen bleiben beim Update vollständig erhalten.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                if (release.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Was ist neu?",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = release.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (downloadProgress >= 0f) {
                            LinearProgressIndicator(
                                progress = { downloadProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Text(
                                text = "Update wird heruntergeladen... ${(downloadProgress * 100f).roundToInt()} %",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "Update wird heruntergeladen...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (needsInstallPermission) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Einmalige Freigabe erforderlich",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "1. Tippen Sie auf 'Einstellung öffnen' und schalten Sie 'Aus dieser Quelle zulassen' für EasyLife ein.\n2. Tippen Sie danach einmal auf Zurück und auf 'Installation starten'.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedButton(
                                onClick = { AppUpdateManager.openInstallPermissionSettings(context) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Einstellung öffnen")
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            val readyApk = downloadedApk
            if (readyApk != null && readyApk.exists()) {
                Button(
                    onClick = { triggerInstall(readyApk) }
                ) {
                    Text("Installation starten")
                }
            } else {
                Button(
                    enabled = !isDownloading,
                    onClick = {
                        isDownloading = true
                        errorMessage = null
                        downloadProgress = 0f
                        coroutineScope.launch {
                            val downloadRes = AppUpdateManager.downloadApk(
                                context = context,
                                release = release,
                                onProgress = { pct -> downloadProgress = pct }
                            )
                            isDownloading = false
                            downloadRes.onSuccess { apkFile ->
                                downloadedApk = apkFile
                                triggerInstall(apkFile)
                            }.onFailure {
                                errorMessage = "Das Update konnte nicht heruntergeladen werden. Bitte prüfen Sie Ihre Internetverbindung."
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Jetzt installieren")
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isDownloading,
                onClick = onDismiss
            ) {
                Text("Später")
            }
        }
    )
}
