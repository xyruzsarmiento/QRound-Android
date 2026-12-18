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
    val updateUrl: String = "https://www.qround.vercel.app"
)

object VersionRepository {
    private const val TAG = "VersionRepository"
    private const val VERSION_URL = "https://www.qround.vercel.app/version.json"

    suspend fun fetchLatestVersion(): AppVersionInfo? = withContext(Dispatchers.IO) {
        try {
            val url = URL(VERSION_URL)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
            }
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val responseString = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(responseString)
                val versionCode = json.optInt("versionCode", 1)
                val versionName = json.optString("versionName", "1.0")
                val updateUrl = json.optString("updateUrl", "https://www.qround.vercel.app")
                AppVersionInfo(versionCode, versionName, updateUrl)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch latest version", e)
            null
        }
    }
}
