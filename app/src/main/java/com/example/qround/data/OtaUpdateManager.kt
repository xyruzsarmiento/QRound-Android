package com.example.qround.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.content.pm.PackageInfo
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed interface OtaDownloadState {
    data object Idle : OtaDownloadState
    data class Downloading(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : OtaDownloadState
    data class Downloaded(val apkFile: File) : OtaDownloadState
    data class Error(val message: String) : OtaDownloadState
}

object OtaUpdateManager {
    private const val TAG = "OtaUpdateManager"

    private val _downloadState = MutableStateFlow<OtaDownloadState>(OtaDownloadState.Idle)
    val downloadState: StateFlow<OtaDownloadState> = _downloadState.asStateFlow()

    fun resetState() {
        _downloadState.value = OtaDownloadState.Idle
    }

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        versionCode: Int
    ) = withContext(Dispatchers.IO) {
        if (_downloadState.value is OtaDownloadState.Downloading) {
            Log.d(TAG, "Download already in progress")
            return@withContext
        }

        try {
            val apksDir = File(context.cacheDir, "apks").apply {
                if (!exists()) mkdirs()
            }
            val destinationFile = File(apksDir, "QRound_v${versionCode}.apk")
            val tempFile = File(apksDir, "QRound_v${versionCode}.apk.tmp")
            destinationFile.delete()
            tempFile.delete()

            _downloadState.value = OtaDownloadState.Downloading(0f, 0L, -1L)

            var connection: HttpURLConnection? = null
            var urlString = downloadUrl
            var redirectCount = 0
            val maxRedirects = 5

            while (redirectCount < maxRedirects) {
                val url = URL(urlString)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 15000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "QRound-OTA-Updater")
                }

                val status = connection.responseCode
                if (status == HttpURLConnection.HTTP_MOVED_TEMP ||
                    status == HttpURLConnection.HTTP_MOVED_PERM ||
                    status == HttpURLConnection.HTTP_SEE_OTHER ||
                    status == 307 || status == 308
                ) {
                    val newUrl = connection.getHeaderField("Location")
                    connection.disconnect()
                    if (newUrl != null) {
                        urlString = newUrl
                        redirectCount++
                        continue
                    }
                }
                break
            }

            val finalConn = connection ?: throw IllegalStateException("Failed to open HTTP connection")

            if (finalConn.responseCode != HttpURLConnection.HTTP_OK) {
                val errorMsg = "HTTP error code: ${finalConn.responseCode}"
                finalConn.disconnect()
                _downloadState.value = OtaDownloadState.Error(errorMsg)
                return@withContext
            }

            val totalBytes = finalConn.contentLengthLong
            val contentType = finalConn.contentType.orEmpty().lowercase()
            if (contentType.contains("text/html") || contentType.contains("application/json")) {
                finalConn.disconnect()
                _downloadState.value = OtaDownloadState.Error("Release URL returned a web page instead of an APK")
                return@withContext
            }

            var downloadedBytes = 0L
            val buffer = ByteArray(8192)

            finalConn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    var bytesRead: Int
                    var lastEmittedProgress = -1f

                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead

                        val progress = if (totalBytes > 0) {
                            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }

                        // Emit updates when progress changes by at least 1% or when completed
                        if (progress - lastEmittedProgress >= 0.01f || downloadedBytes == totalBytes) {
                            lastEmittedProgress = progress
                            _downloadState.value = OtaDownloadState.Downloading(
                                progress = progress,
                                downloadedBytes = downloadedBytes,
                                totalBytes = totalBytes
                            )
                        }
                    }
                }
            }
            finalConn.disconnect()

            if (tempFile.exists() && tempFile.length() > 0) {
                val packageInfo = getPackageInfo(context.packageManager, tempFile)
                if (packageInfo == null || packageInfo.packageName != context.packageName) {
                    tempFile.delete()
                    _downloadState.value = OtaDownloadState.Error("Downloaded file is not a QRound APK")
                    return@withContext
                }
                val downloadedVersion = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    packageInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION") packageInfo.versionCode.toLong()
                }
                if (downloadedVersion != versionCode.toLong()) {
                    tempFile.delete()
                    _downloadState.value = OtaDownloadState.Error("APK version does not match the advertised update")
                    return@withContext
                }
                if (tempFile.renameTo(destinationFile)) {
                    _downloadState.value = OtaDownloadState.Downloaded(destinationFile)
                } else {
                    _downloadState.value = OtaDownloadState.Downloaded(tempFile)
                }
            } else {
                _downloadState.value = OtaDownloadState.Error("Downloaded APK file is empty")
            }
        } catch (e: Exception) {
            Log.e(TAG, "APK download failed", e)
            _downloadState.value = OtaDownloadState.Error(e.localizedMessage ?: "Download failed")
        }
    }

    @Suppress("DEPRECATION")
    private fun getPackageInfo(packageManager: PackageManager, apk: File): PackageInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageArchiveInfo(apk.absolutePath, PackageManager.PackageInfoFlags.of(0))
        } else {
            packageManager.getPackageArchiveInfo(apk.absolutePath, 0)
        }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallUnknownAppsSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun installApk(context: Context, apkFile: File) {
        try {
            val apkUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch APK installation intent", e)
            _downloadState.value = OtaDownloadState.Error("Installation failed: ${e.localizedMessage}")
        }
    }
}
