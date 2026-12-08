package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.SoundPool
import android.net.Uri
import com.example.R
import com.example.domain.model.AlertSoundOption
import com.example.domain.model.AudioSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val DEFAULT_AMBIENT_KEY = "__default_ambient__"

class KarbanAudioManager(context: Context) {
    private val appContext = context.applicationContext

    private var settings: AudioSettings = AudioSettings()
    private var isProUnlocked: Boolean = false
    private var isInForeground: Boolean = true
    private var userPausedThisSession: Boolean = false
    private var activeSourceKey: String? = null

    private var ambientPlayer: MediaPlayer? = null
    private var previewPlayer: MediaPlayer? = null

    private val _isAmbientPlaying = MutableStateFlow(false)
    val isAmbientPlaying: StateFlow<Boolean> = _isAmbientPlaying.asStateFlow()

    private val _audioErrorMessage = MutableStateFlow<String?>(null)
    val audioErrorMessage: StateFlow<String?> = _audioErrorMessage.asStateFlow()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val clickSoundId: Int = soundPool.load(appContext, R.raw.sfx_click, 1)
    private val successSoundId: Int = soundPool.load(appContext, R.raw.sfx_success, 1)
    private val warningSoundId: Int = soundPool.load(appContext, R.raw.sfx_warning, 1)

    private fun perceptualVolume(linear: Float): Float {
        val clamped = linear.coerceIn(0f, 1f)
        return clamped * clamped
    }

    private fun effectiveSourceKey(s: AudioSettings, proUnlocked: Boolean): String {
        val custom = if (proUnlocked) s.customAudioUri?.trim().orEmpty() else ""
        return custom.ifEmpty { DEFAULT_AMBIENT_KEY }
    }

    fun updateSettings(newSettings: AudioSettings, proUnlocked: Boolean = isProUnlocked) {
        val prevSource = effectiveSourceKey(settings, isProUnlocked)
        val newSource = effectiveSourceKey(newSettings, proUnlocked)
        val prevEnabled = settings.ambientEnabled
        settings = newSettings
        isProUnlocked = proUnlocked

        if (prevSource != newSource || (!prevEnabled && newSettings.ambientEnabled)) {
            userPausedThisSession = false
            _audioErrorMessage.value = null
            pauseAndReleaseAmbient()
        }
        syncAmbientPlayback()
    }

    fun onForegroundChanged(inForeground: Boolean) {
        isInForeground = inForeground
        if (!inForeground) {
            pauseAndReleaseAmbient()
            stopPreview()
        } else {
            if (isProUnlocked && settings.autoStartMusic && settings.ambientEnabled) {
                userPausedThisSession = false
            }
            syncAmbientPlayback()
        }
    }

    fun playAmbient() {
        userPausedThisSession = false
        _audioErrorMessage.value = null
        syncAmbientPlayback(forceEvenIfPaused = true)
    }

    fun pauseAmbient() {
        userPausedThisSession = true
        ambientPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.pause()
            }
        }
        _isAmbientPlaying.value = false
    }

    fun stopAmbient() {
        userPausedThisSession = true
        pauseAndReleaseAmbient()
    }

    fun clearAudioError() {
        _audioErrorMessage.value = null
    }

    private fun syncAmbientPlayback(forceEvenIfPaused: Boolean = false) {
        val shouldPlay =
            isInForeground &&
                settings.ambientEnabled &&
                settings.ambientVolume > 0.01f &&
                (!userPausedThisSession || forceEvenIfPaused)

        if (!shouldPlay) {
            if (!settings.ambientEnabled || !isInForeground) {
                pauseAndReleaseAmbient()
            } else {
                ambientPlayer?.let { player ->
                    runCatching { if (player.isPlaying) player.pause() }
                }
                _isAmbientPlaying.value = false
            }
            return
        }

        val vol = perceptualVolume(settings.ambientVolume) * 0.55f
        val targetSource = effectiveSourceKey(settings, isProUnlocked)

        val current = ambientPlayer
        if (current != null && activeSourceKey == targetSource) {
            runCatching {
                current.setVolume(vol, vol)
                if (!current.isPlaying) {
                    current.start()
                }
                _isAmbientPlaying.value = true
            }.onFailure {
                pauseAndReleaseAmbient()
                createAndStartAmbient(targetSource, vol)
            }
        } else {
            pauseAndReleaseAmbient()
            createAndStartAmbient(targetSource, vol)
        }
    }

    private fun createAndStartAmbient(sourceKey: String, vol: Float) {
        if (sourceKey == DEFAULT_AMBIENT_KEY) {
            runCatching {
                val player = MediaPlayer.create(appContext, R.raw.ambient_calm)
                    ?: throw IllegalStateException("Unable to load ambient resource")
                player.isLooping = true
                player.setVolume(vol, vol)
                player.start()
                ambientPlayer = player
                activeSourceKey = sourceKey
                _isAmbientPlaying.value = true
            }.onFailure {
                _isAmbientPlaying.value = false
            }
            return
        }

        runCatching {
            val uri = Uri.parse(sourceKey)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(appContext, uri)
                isLooping = true
                setVolume(vol, vol)
                setOnPreparedListener { mp ->
                    if (ambientPlayer === mp && isInForeground && settings.ambientEnabled) {
                        runCatching {
                            mp.start()
                            _isAmbientPlaying.value = true
                            _audioErrorMessage.value = null
                        }.onFailure {
                            _isAmbientPlaying.value = false
                        }
                    }
                }
                setOnErrorListener { _, _, _ ->
                    _audioErrorMessage.value =
                        "فایل موسیقی انتخاب‌شده در دسترس نیست یا پشتیبانی نمی‌شود؛ پخش موسیقی پیش‌فرض جایگزین شد."
                    pauseAndReleaseAmbient()
                    createAndStartAmbient(DEFAULT_AMBIENT_KEY, vol)
                    true
                }
                prepareAsync()
            }
            ambientPlayer = player
            activeSourceKey = sourceKey
        }.onFailure {
            _audioErrorMessage.value =
                "فایل موسیقی انتخاب‌شده در دسترس نیست یا پشتیبانی نمی‌شود؛ پخش موسیقی پیش‌فرض جایگزین شد."
            pauseAndReleaseAmbient()
            createAndStartAmbient(DEFAULT_AMBIENT_KEY, vol)
        }
    }

    private fun pauseAndReleaseAmbient() {
        ambientPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
        ambientPlayer = null
        activeSourceKey = null
        _isAmbientPlaying.value = false
    }

    fun playClick() {
        if (!settings.sfxEnabled || !settings.clickSfxEnabled) return
        val vol = (perceptualVolume(settings.sfxVolume) * 0.6f).coerceIn(0f, 1f)
        if (vol > 0.01f) {
            soundPool.play(clickSoundId, vol, vol, 1, 0, 1f)
        }
    }

    fun playSuccess() {
        if (!settings.sfxEnabled || !settings.successSfxEnabled) return
        val vol = perceptualVolume(settings.sfxVolume).coerceIn(0f, 1f)
        if (vol > 0.01f) {
            soundPool.play(successSoundId, vol, vol, 1, 0, 1f)
        }
    }

    fun playWarning() {
        if (!settings.sfxEnabled || !settings.warningSfxEnabled) return
        val vol = perceptualVolume(settings.sfxVolume).coerceIn(0f, 1f)
        if (vol > 0.01f) {
            soundPool.play(warningSoundId, vol, vol, 1, 0, 1f)
        }
    }

    fun playAlertPreview(option: AlertSoundOption, volume: Float) {
        stopPreview()
        val vol = perceptualVolume(volume).coerceIn(0f, 1f)
        if (option == AlertSoundOption.SILENT || vol <= 0.01f) return

        runCatching {
            val player = when (option) {
                AlertSoundOption.ADHAN_CHIME -> MediaPlayer.create(appContext, R.raw.adhan_chime)
                AlertSoundOption.SOFT_CHIME -> MediaPlayer.create(appContext, R.raw.sfx_success)
                AlertSoundOption.SYSTEM_DEFAULT -> {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    MediaPlayer.create(appContext, uri)
                        ?: MediaPlayer.create(appContext, R.raw.sfx_success)
                }
                AlertSoundOption.SILENT -> null
            } ?: return

            player.setVolume(vol, vol)
            player.setOnCompletionListener { mp ->
                if (previewPlayer === mp) previewPlayer = null
                runCatching { mp.release() }
            }
            previewPlayer = player
            player.start()
        }
    }

    fun stopPreview() {
        previewPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
        previewPlayer = null
    }

    fun release() {
        pauseAndReleaseAmbient()
        stopPreview()
        runCatching { soundPool.release() }
    }
}
