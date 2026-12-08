package com.example.update

import com.example.BuildConfig
import com.example.domain.model.APP_VERSION_CODE
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

data class RemoteUpdateInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val changelogFa: String,
    val forceUpdate: Boolean,
)

sealed interface UpdateCheckResult {
    data object Disabled : UpdateCheckResult
    data class UpdateAvailable(val info: RemoteUpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object SkippedCooldown : UpdateCheckResult
    data class Failed(val messageFa: String) : UpdateCheckResult
}

@Serializable
private data class RemoteUpdateDto(
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val changelogFa: String = "",
    val forceUpdate: Boolean = false,
)

object UpdateChecker {
    private const val AUTO_CHECK_INTERVAL_MILLIS = 12L * 60L * 60L * 1000L
    private val json = Json { ignoreUnknownKeys = true }

    // TODO: Set KARBAN_UPDATE_JSON_URL and KARBAN_BAZAAR_APP_URL in app/build.gradle.kts if remote APK update metadata is hosted.
    private val updateJsonUrl: String = BuildConfig.KARBAN_UPDATE_JSON_URL.trim()
    val bazaarStoreUrl: String = BuildConfig.KARBAN_BAZAAR_APP_URL.trim()

    val isRemoteUpdateConfigured: Boolean
        get() = updateJsonUrl.isNotEmpty()

    val isBazaarStoreLinkConfigured: Boolean
        get() = bazaarStoreUrl.isNotEmpty()

    fun parseUpdatePayload(jsonString: String): RemoteUpdateInfo? = runCatching {
        val dto = json.decodeFromString(RemoteUpdateDto.serializer(), jsonString)
        val versionName = dto.latestVersionName.trim()
        if (dto.latestVersionCode <= 0 || versionName.isEmpty()) return null
        RemoteUpdateInfo(
            latestVersionCode = dto.latestVersionCode,
            latestVersionName = versionName,
            changelogFa = dto.changelogFa.trim(),
            forceUpdate = dto.forceUpdate,
        )
    }.getOrNull()

    fun isNewerVersion(
        remoteInfo: RemoteUpdateInfo,
        currentVersionCode: Int,
        dismissedVersionCode: Int,
        ignoreDismissed: Boolean = false,
    ): Boolean {
        if (remoteInfo.latestVersionCode <= currentVersionCode) return false
        if (!ignoreDismissed && !remoteInfo.forceUpdate && remoteInfo.latestVersionCode <= dismissedVersionCode) {
            return false
        }
        return true
    }

    fun shouldSendUpdateNotification(
        remoteInfo: RemoteUpdateInfo,
        currentVersionCode: Int,
        lastNotifiedVersionCode: Int,
    ): Boolean {
        return remoteInfo.latestVersionCode > currentVersionCode &&
            remoteInfo.latestVersionCode > lastNotifiedVersionCode
    }

    suspend fun checkForUpdates(
        currentVersionCode: Int = APP_VERSION_CODE,
        lastCheckMillis: Long = 0L,
        dismissedVersionCode: Int = 0,
        forceManualCheck: Boolean = false,
        nowMillis: Long = System.currentTimeMillis(),
        payloadFetcher: (suspend () -> String?)? = null,
    ): UpdateCheckResult {
        if (payloadFetcher == null && updateJsonUrl.isEmpty()) {
            return UpdateCheckResult.Disabled
        }

        if (!forceManualCheck && lastCheckMillis > 0L && nowMillis - lastCheckMillis < AUTO_CHECK_INTERVAL_MILLIS) {
            return UpdateCheckResult.SkippedCooldown
        }

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val text = if (payloadFetcher != null) {
                    payloadFetcher()
                        ?: return@withContext UpdateCheckResult.Failed("بررسی نسخه جدید ممکن نشد.")
                } else {
                    connection = (URL(updateJsonUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8000
                        readTimeout = 8000
                        useCaches = false
                        requestMethod = "GET"
                    }
                    val code = connection.responseCode
                    if (code !in 200..299) {
                        return@withContext UpdateCheckResult.Failed("پاسخ سرور نامعتبر بود (کد $code).")
                    }
                    connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
                val parsed = parseUpdatePayload(text)
                    ?: return@withContext UpdateCheckResult.Failed("ساختار اطلاعات به‌روزرسانی معتبر نیست.")
                if (isNewerVersion(parsed, currentVersionCode, dismissedVersionCode, forceManualCheck)) {
                    UpdateCheckResult.UpdateAvailable(parsed)
                } else {
                    UpdateCheckResult.UpToDate
                }
            } catch (_: Exception) {
                UpdateCheckResult.Failed("بررسی نسخه جدید ممکن نشد (عدم دسترسی به اینترنت یا سرور).")
            } finally {
                connection?.disconnect()
            }
        }
    }
}
