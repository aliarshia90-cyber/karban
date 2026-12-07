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

class KarbanAudioManager(context: Context) {

    private val appContext = context.applicationContext

    private var currentSettings: AudioSettings = AudioSettings()
    private var isProUnlocked: Boolean = false
    private var isAppInForeground: Boolean = true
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
    private val adhanChimeSoundId: Int = soundPool.load(appContext, R.raw.adhan_chime, 1)

    fun updateSettings(settings: AudioSettings, proUnlocked: Boolean = isProUnlocked) {
        val prevSource = effectiveSourceKey(currentSettings, isProUnlocked)
        val newSource = effectiveSourceKey(settings, proUnlocked)
        val prevEnabled = currentSettings.ambientEnabled
        currentSettings = settings
        isProUnlocked = proUnlocked

        if (prevSource != newSource || (!prevEnabled && settings.ambientEnabled)) {
            userPausedThisSession = false
            _audioErrorMessage.value = null
            pauseAndReleaseAmbient()
        }
        syncAmbientPlayback()
    }

    fun onForegroundChanged(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (!inForeground) {
            pauseAndReleaseAmbient()
            stopPreview()
        } else {
            if (isProUnlocked && currentSettings.autoStartMusic && currentSettings.ambientEnabled) {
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

    private fun effectiveSourceKey(settings: AudioSettings, proUnlocked: Boolean): String {
        val custom = if (proUnlocked) settings.customAudioUri?.takeIf { it.isNotBlank() } else null
        return custom ?: "raw:ambient_calm"
    }

    private fun syncAmbientPlayback(forceEvenIfPaused: Boolean = false) {
        val shouldPlay = isAppInForeground &&
            currentSettings.ambientEnabled &&
            currentSettings.ambientVolume > 0.01f &&
            (!userPausedThisSession || forceEvenIfPaused)

        if (!shouldPlay) {
            if (!currentSettings.ambientEnabled || !isAppInForeground) {
                pauseAndReleaseAmbient()
            } else {
                ambientPlayer?.let { p ->
                    runCatching { if (p.isPlaying) p.pause() }
                }
                _isAmbientPlaying.value = false
            }
            return
        }

        val vol = perceptualVolume(currentSettings.ambientVolume) * 0.55f
        val targetSource = effectiveSourceKey(currentSettings, isProUnlocked)
        val existingPlayer = ambientPlayer
        if (existingPlayer != null && activeSourceKey == targetSource) {
            runCatching {
                existingPlayer.setVolume(vol, vol)
                if (!existingPlayer.isPlaying) existingPlayer.start()
                _isAmbientPlaying.value = existingPlayer.isPlaying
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
        if (sourceKey != "raw:ambient_calm") {
            val uri = runCatching { Uri.parse(sourceKey) }.getOrNull()
            if (uri != null) {
                val customResult = runCatching {
                    MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        setDataSource(appContext, uri)
                        isLooping = true
                        setVolume(vol, vol)
                        setOnErrorListener { mp, _, _ ->
                            runCatching { mp.release() }
                            if (ambientPlayer === mp) {
                                ambientPlayer = null
                                activeSourceKey = null
                            }
                            _isAmbientPlaying.value = false
                            _audioErrorMessage.value = "پخش فایل صوتی انتخاب‌شده با خطا مواجه شد."
                            true
                        }
                        prepare()
                        start()
                    }
                }
                customResult.onSuccess { mp ->
                    ambientPlayer = mp
                    activeSourceKey = sourceKey
                    _isAmbientPlaying.value = true
                    _audioErrorMessage.value = null
                    return
                }.onFailure {
                    _audioErrorMessage.value = "فایل موسیقی انتخاب‌شده در دسترس نیست یا حذف شده است؛ پخش موسیقی پیش‌فرض جایگزین شد."
                }
            }
        }

        runCatching {
            MediaPlayer.create(appContext, R.raw.ambient_calm)?.apply {
                isLooping = true
                setVolume(vol, vol)
                start()
                ambientPlayer = this
                activeSourceKey = "raw:ambient_calm"
                _isAmbientPlaying.value = true
            }
        }
    }

    private fun pauseAndReleaseAmbient() {
        ambientPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
        ambientPlayer = null
        activeSourceKey = null
        _isAmbientPlaying.value = false
    }

    fun playClick() {
        if (!currentSettings.sfxEnabled || !currentSettings.clickSfxEnabled) return
        val vol = perceptualVolume(currentSettings.sfxVolume) * 0.6f
        if (vol > 0.01f) {
            soundPool.play(clickSoundId, vol, vol, 1, 0, 1f)
        }
    }

    fun playSuccess() {
        if (!currentSettings.sfxEnabled || !currentSettings.successSfxEnabled) return
        val vol = perceptualVolume(currentSettings.sfxVolume)
        if (vol > 0.01f) {
            soundPool.play(successSoundId, vol, vol, 1, 0, 1f)
        }
    }

    fun playWarning() {
        if (!currentSettings.sfxEnabled || !currentSettings.warningSfxEnabled) return
        val vol = perceptualVolume(currentSettings.sfxVolume)
        if (vol > 0.01f) {
            soundPool.play(warningSoundId, vol, vol, 1, 0, 1f)
        }
    }

    fun playAlertPreview(option: AlertSoundOption, volume: Float) {
        stopPreview()
        val vol = perceptualVolume(volume)
        if (option == AlertSoundOption.SILENT || vol <= 0.01f) return

        when (option) {
            AlertSoundOption.SOFT_CHIME -> {
                soundPool.play(successSoundId, vol, vol, 1, 0, 1f)
            }
            AlertSoundOption.ADHAN_CHIME -> {
                soundPool.play(adhanChimeSoundId, vol, vol, 1, 0, 1f)
            }
            AlertSoundOption.SYSTEM_DEFAULT -> {
                runCatching {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    if (uri != null) {
                        previewPlayer = MediaPlayer().apply {
                            setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                    .build()
                            )
                            setDataSource(appContext, uri)
                            setVolume(vol, vol)
                            setOnCompletionListener { mp ->
                                runCatching { mp.release() }
                                if (previewPlayer === mp) previewPlayer = null
                            }
                            prepare()
                            start()
                        }
                    }
                }
            }
            AlertSoundOption.SILENT -> Unit
        }
    }

    fun stopPreview() {
        previewPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        previewPlayer = null
    }

    fun release() {
        pauseAndReleaseAmbient()
        stopPreview()
        runCatching { soundPool.release() }
    }

    private fun perceptualVolume(linear: Float): Float {
        val clamped = linear.coerceIn(0f, 1f)
        return clamped * clamped
    }
}
