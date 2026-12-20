package com.example.qround.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.qround.data.AppVersionInfo
import com.example.qround.data.OtaDownloadState
import java.io.File

@Composable
fun UpdateDialog(
    versionInfo: AppVersionInfo,
    downloadState: OtaDownloadState,
    onStartDownload: () -> Unit,
    onInstallApk: (File) -> Unit,
    onDismiss: () -> Unit
) {

    val ready = downloadState is OtaDownloadState.Downloaded
    val busy = downloadState is OtaDownloadState.Downloading
    val failed = downloadState is OtaDownloadState.Error
    val canClose = !versionInfo.isMandatory && !busy
    AlertDialog(
        onDismissRequest = { if (canClose) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("QRound ${versionInfo.versionName}", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
                Text(when {
                    ready -> "Ready to install"
                    failed -> "Update interrupted"
                    busy -> "Downloading update"
                    else -> "Update available"
                }, style = MaterialTheme.typography.headlineMedium)
            }
        },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (downloadState) {
                    is OtaDownloadState.Downloading -> {
                        if (downloadState.totalBytes > 0) {
                            LinearProgressIndicator(progress = { downloadState.progress }, modifier = Modifier.fillMaxWidth())
                            Text("${formatFileSize(downloadState.downloadedBytes)} of ${formatFileSize(downloadState.totalBytes)}")
                        } else {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            Text("${formatFileSize(downloadState.downloadedBytes)} downloaded")
                        }
                    }
                    is OtaDownloadState.Error -> Text(downloadState.message, color = MaterialTheme.colorScheme.error)
                    is OtaDownloadState.Downloaded -> Text("Confirm the update in the Android installer to finish.")
                    OtaDownloadState.Idle -> {
                        versionInfo.releaseNotes?.takeIf { it.isNotBlank() }?.let { notes ->
                            Text("What changed", style = MaterialTheme.typography.titleMedium)
                            notes.lines().filter { it.isNotBlank() }.forEach {
                                Row {
                                    Text("\u2022  ", color = MaterialTheme.colorScheme.primary)
                                    Text(it.trim().removePrefix("- "))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!busy) Button(onClick = {
                if (downloadState is OtaDownloadState.Downloaded) onInstallApk(downloadState.apkFile)
                else onStartDownload()
            }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
                Text(when {
                    ready -> "Install now"
                    failed -> "Try again"
                    else -> "Download update"
                })
            }
        },
        dismissButton = {
            if (canClose) TextButton(onDismiss, Modifier.fillMaxWidth()) { Text("Later") }
        }
    )
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format("%.1f MB", mb)
        kb >= 1.0 -> String.format("%.0f KB", kb)
        else -> "$bytes B"
    }
}
