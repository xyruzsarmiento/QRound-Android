package com.example.qround.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppVersionInfo(
    val versionCode: Int,
    val versionName: String,
    val updateUrl: String = "https://qround-website.vercel.app",
    val apkUrl: String? = null,
    val releaseNotes: String? = null,
    val isMandatory: Boolean = false,
    val fileSize: Long = 0L
)

object VersionRepository {
    private const val TAG = "VersionRepository"
    private const val VERSION_URL = "https://qround-website.vercel.app/version.json"

    suspend fun fetchLatestVersion(): AppVersionInfo? = withContext(Dispatchers.IO) {
        var currentUrl = VERSION_URL
        var redirectCount = 0
        val maxRedirects = 5

        while (redirectCount < maxRedirects) {
            try {
                val url = URL(currentUrl)
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    requestMethod = "GET"
                    useCaches = false
                    instanceFollowRedirects = false
                    setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
                    setRequestProperty("Pragma", "no-cache")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "QRound-AndroidApp")
                }

                val responseCode = connection.responseCode
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val responseString = connection.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(responseString)
                    val versionCode = json.optInt("versionCode", 0)
                    val versionName = json.optString("versionName", "")
                    val updateUrl = json.optString("updateUrl", "https://qround-website.vercel.app")
                    val apkUrl = if (json.has("apkUrl") && !json.isNull("apkUrl")) json.getString("apkUrl") else null
                    val releaseNotes = if (json.has("releaseNotes") && !json.isNull("releaseNotes")) json.getString("releaseNotes") else null
                    val isMandatory = json.optBoolean("isMandatory", false)
                    val fileSize = json.optLong("fileSize", 0L)

                    if (versionCode <= 0 || versionName.isBlank()) {
                        Log.e(TAG, "Invalid version metadata: versionCode/versionName missing")
                        connection.disconnect()
                        return@withContext null
                    }
                    if (apkUrl.isNullOrBlank() || !apkUrl.startsWith("https://")) {
                        Log.e(TAG, "Invalid version metadata: apkUrl missing or not HTTPS")
                        connection.disconnect()
                        return@withContext null
                    }
                    connection.disconnect()

                    return@withContext AppVersionInfo(
                        versionCode = versionCode,
                        versionName = versionName,
                        updateUrl = updateUrl,
                        apkUrl = apkUrl,
                        releaseNotes = releaseNotes,
                        isMandatory = isMandatory,
                        fileSize = fileSize
                    )
                } else if (responseCode in 300..399) {
                    val newLocation = connection.getHeaderField("Location")
                    if (!newLocation.isNullOrEmpty()) {
                        currentUrl = newLocation
                        redirectCount++
                        connection.disconnect()
                        continue
                    } else {
                        Log.e(TAG, "Redirect $responseCode received from $currentUrl but Location is empty")
                        connection.disconnect()
                        return@withContext null
                    }
                } else {
                    Log.e(TAG, "HTTP $responseCode from $currentUrl")
                    connection.disconnect()
                    return@withContext null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch latest version info from $currentUrl", e)
                return@withContext null
            }
        }
        null
    }
}
