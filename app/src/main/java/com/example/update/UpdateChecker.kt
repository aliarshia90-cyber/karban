package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class RemoteUpdateInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val changelogFa: String,
    val forceUpdate: Boolean
)

sealed class UpdateCheckResult {
    data object Disabled : UpdateCheckResult()
    data class UpdateAvailable(val info: RemoteUpdateInfo) : UpdateCheckResult()
    data object UpToDate : UpdateCheckResult()
    data object SkippedCooldown : UpdateCheckResult()
    data class Failed(val messageFa: String) : UpdateCheckResult()
}

object UpdateChecker {

    private const val AUTO_CHECK_INTERVAL_MILLIS = 12L * 60L * 60L * 1000L

    val isRemoteUpdateConfigured: Boolean
        get() = BuildConfig.KARBAN_UPDATE_JSON_URL.trim().isNotEmpty()

    val isBazaarStoreLinkConfigured: Boolean
        get() = BuildConfig.KARBAN_BAZAAR_APP_URL.trim().isNotEmpty()

    fun parseUpdatePayload(jsonString: String): RemoteUpdateInfo? {
        return runCatching {
            val obj = JSONObject(jsonString)
            val versionCode = obj.optInt("latestVersionCode", 0)
            val versionName = obj.optString("latestVersionName", "").trim()
            val changelog = obj.optString("changelogFa", "").trim()
            val force = obj.optBoolean("forceUpdate", false)
            if (versionCode <= 0 || versionName.isEmpty()) return@runCatching null
            RemoteUpdateInfo(
                latestVersionCode = versionCode,
                latestVersionName = versionName,
                changelogFa = changelog,
                forceUpdate = force
            )
        }.getOrNull()
    }

    fun isNewerVersion(
        remoteInfo: RemoteUpdateInfo,
        currentVersionCode: Int,
        dismissedVersionCode: Int,
        ignoreDismissed: Boolean = false
    ): Boolean {
        if (remoteInfo.latestVersionCode <= currentVersionCode) return false
        if (!ignoreDismissed && !remoteInfo.forceUpdate && remoteInfo.latestVersionCode <= dismissedVersionCode) {
            return false
        }
        return true
    }

    suspend fun checkForUpdates(
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        lastCheckMillis: Long = 0L,
        dismissedVersionCode: Int = 0,
        forceManualCheck: Boolean = false
    ): UpdateCheckResult {
        val rawUrl = BuildConfig.KARBAN_UPDATE_JSON_URL.trim()
        if (rawUrl.isEmpty()) return UpdateCheckResult.Disabled

        val now = System.currentTimeMillis()
        if (!forceManualCheck && lastCheckMillis > 0L && (now - lastCheckMillis) < AUTO_CHECK_INTERVAL_MILLIS) {
            return UpdateCheckResult.SkippedCooldown
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                val url = URL(rawUrl)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    useCaches = false
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        return@runCatching UpdateCheckResult.Failed("پاسخ سرور نامعتبر بود (کد $code).")
                    }
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val parsed = parseUpdatePayload(body)
                        ?: return@runCatching UpdateCheckResult.Failed("ساختار اطلاعات به‌روزرسانی معتبر نیست.")

                    if (isNewerVersion(
                            remoteInfo = parsed,
                            currentVersionCode = currentVersionCode,
                            dismissedVersionCode = dismissedVersionCode,
                            ignoreDismissed = forceManualCheck
                        )
                    ) {
                        UpdateCheckResult.UpdateAvailable(parsed)
                    } else {
                        UpdateCheckResult.UpToDate
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrElse {
                UpdateCheckResult.Failed("بررسی نسخه جدید ممکن نشد (عدم دسترسی به اینترنت یا سرور).")
            }
        }
    }

    fun openUpdateStorePage(context: Context): Boolean {
        val storeUrl = BuildConfig.KARBAN_BAZAAR_APP_URL.trim()
        if (storeUrl.isEmpty()) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(storeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
