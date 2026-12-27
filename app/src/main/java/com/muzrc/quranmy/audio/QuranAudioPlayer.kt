package com.muzrc.quranmy.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import com.muzrc.quranmy.data.SurahCatalog
import com.muzrc.quranmy.model.QariOption

/**
 * Enjin pemain audio Al-Quran ringan berasaskan MediaPlayer natif Android (minSdk 26+).
 * Menyokong penstriman EveryAyah CDN, main semula fail offline ikut ayat,
 * mod ulang ayat (1x sambung / 3x / infiniti), dan kawalan kelajuan (0.75x / 1.0x).
 */
class QuranAudioPlayer(
    context: Context,
    private val listener: Listener
) {

    enum class PlayState { IDLE, LOADING, PLAYING, PAUSED, ERROR }

    enum class RepeatMode(val prefValue: String) {
        OFF("off"),
        THREE_TIMES("3x"),
        INFINITE("inf");

        fun next(): RepeatMode = when (this) {
            OFF -> THREE_TIMES
            THREE_TIMES -> INFINITE
            INFINITE -> OFF
        }

        companion object {
            fun fromPref(value: String?): RepeatMode {
                return values().firstOrNull { it.prefValue == value } ?: OFF
            }
        }
    }

    data class Snapshot(
        val state: PlayState,
        val surahNumber: Int,
        val ayahNumber: Int,
        val qariName: String,
        val isOfflineSource: Boolean,
        val repeatMode: RepeatMode,
        val currentRepeatIteration: Int,
        val speed: Float
    )

    interface Listener {
        fun onAudioStateChanged(snapshot: Snapshot)
        fun onAudioError(surahNumber: Int, ayahNumber: Int)
    }

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
            pause()
        }
    }

    private val audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(audioAttributes)
        .setOnAudioFocusChangeListener(focusChangeListener)
        .build()

    private var mediaPlayer: MediaPlayer? = null
    private var playState: PlayState = PlayState.IDLE
    private var currentSurah: Int = 1
    private var currentAyah: Int = 0
    private var maxAyahInSurah: Int = 7
    private var currentQari: QariOption = SurahCatalog.qariList.first()
    private var isOfflineSource: Boolean = false
    private var repeatMode: RepeatMode = RepeatMode.OFF
    private var currentRepeatIteration: Int = 1
    private var playbackSpeed: Float = 1.0f
    private var sessionToken: Int = 0

    fun configureDefaults(qari: QariOption, repeat: RepeatMode, speed: Float) {
        currentQari = qari
        repeatMode = repeat
        playbackSpeed = if (speed < 0.9f) 0.75f else 1.0f
    }

    fun getCurrentSnapshot(): Snapshot {
        return Snapshot(
            state = playState,
            surahNumber = currentSurah,
            ayahNumber = currentAyah,
            qariName = currentQari.displayName,
            isOfflineSource = isOfflineSource,
            repeatMode = repeatMode,
            currentRepeatIteration = currentRepeatIteration,
            speed = playbackSpeed
        )
    }

    fun isActiveFor(surahNumber: Int, ayahNumber: Int): Boolean {
        return currentSurah == surahNumber &&
            currentAyah == ayahNumber &&
            (playState == PlayState.PLAYING || playState == PlayState.LOADING)
    }

    fun playAyah(surahNumber: Int, ayahNumber: Int, qari: QariOption) {
        val surahInfo = SurahCatalog.getSurahByNumber(surahNumber)
        val safeAyah = ayahNumber.coerceIn(1, surahInfo.ayahCount)

        // Jika ayat sama sedang dijeda & Qari sama -> terus sambung main
        if (
            playState == PlayState.PAUSED &&
            currentSurah == surahNumber &&
            currentAyah == safeAyah &&
            currentQari.id == qari.id &&
            mediaPlayer != null
        ) {
            resume()
            return
        }

        currentSurah = surahNumber
        currentAyah = safeAyah
        maxAyahInSurah = surahInfo.ayahCount
        currentQari = qari
        currentRepeatIteration = 1

        startInternalPlayback()
    }

    fun togglePlayPause(surahNumber: Int, ayahNumber: Int, qari: QariOption) {
        if (currentSurah == surahNumber && currentAyah == ayahNumber && currentQari.id == qari.id) {
            when (playState) {
                PlayState.PLAYING -> pause()
                PlayState.PAUSED -> resume()
                PlayState.LOADING -> stop()
                PlayState.IDLE, PlayState.ERROR -> playAyah(surahNumber, ayahNumber, qari)
            }
        } else {
            playAyah(surahNumber, ayahNumber, qari)
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                playState = PlayState.PAUSED
                notifyState()
            }
        } catch (_: Exception) {
            // Abaikan
        }
    }

    fun resume() {
        val mp = mediaPlayer ?: return
        try {
            audioManager.requestAudioFocus(audioFocusRequest)
            applySpeedSafely(mp)
            mp.start()
            playState = PlayState.PLAYING
            notifyState()
        } catch (_: Exception) {
            startInternalPlayback()
        }
    }

    fun playNextAyah() {
        if (currentAyah <= 0) return
        if (currentAyah < maxAyahInSurah) {
            currentAyah += 1
            currentRepeatIteration = 1
            startInternalPlayback()
        } else {
            stop()
        }
    }

    fun playPrevAyah() {
        if (currentAyah <= 0) return
        if (currentAyah > 1) {
            currentAyah -= 1
            currentRepeatIteration = 1
            startInternalPlayback()
        } else {
            currentRepeatIteration = 1
            startInternalPlayback()
        }
    }

    fun setRepeatMode(mode: RepeatMode) {
        repeatMode = mode
        currentRepeatIteration = 1
        notifyState()
    }

    fun setPlaybackSpeed(speed: Float) {
        playbackSpeed = if (speed < 0.9f) 0.75f else 1.0f
        mediaPlayer?.let { mp ->
            if (playState == PlayState.PLAYING) {
                applySpeedSafely(mp)
            }
        }
        notifyState()
    }

    fun stop() {
        sessionToken += 1
        releasePlayerInternal()
        playState = PlayState.IDLE
        currentAyah = 0
        currentRepeatIteration = 1
        notifyState()
    }

    fun release() {
        sessionToken += 1
        releasePlayerInternal()
        playState = PlayState.IDLE
        currentAyah = 0
    }

    private fun startInternalPlayback() {
        sessionToken += 1
        val token = sessionToken
        releasePlayerInternal()

        val localFile = QuranAudioStore.getAyahFile(appContext, currentQari.id, currentSurah, currentAyah)
        val hasLocal = localFile.exists() && localFile.length() >= 1024L
        isOfflineSource = hasLocal

        val dataSource = if (hasLocal) {
            localFile.absolutePath
        } else {
            QuranAudioStore.buildEveryAyahUrl(currentQari, currentSurah, currentAyah)
        }

        playState = PlayState.LOADING
        notifyState()

        val mp = MediaPlayer()
        mediaPlayer = mp
        try {
            mp.setAudioAttributes(audioAttributes)
            mp.setDataSource(dataSource)
            mp.setOnPreparedListener { player ->
                if (token != sessionToken) {
                    try { player.release() } catch (_: Exception) {}
                    return@setOnPreparedListener
                }
                audioManager.requestAudioFocus(audioFocusRequest)
                applySpeedSafely(player)
                player.start()
                playState = PlayState.PLAYING
                notifyState()
            }
            mp.setOnCompletionListener { player ->
                if (token != sessionToken) return@setOnCompletionListener
                handleTrackCompleted(player)
            }
            mp.setOnErrorListener { _, _, _ ->
                if (token != sessionToken) return@setOnErrorListener true
                val errSurah = currentSurah
                val errAyah = currentAyah
                releasePlayerInternal()
                playState = PlayState.ERROR
                notifyState()
                mainHandler.post { listener.onAudioError(errSurah, errAyah) }
                true
            }
            mp.prepareAsync()
        } catch (_: Exception) {
            val errSurah = currentSurah
            val errAyah = currentAyah
            releasePlayerInternal()
            playState = PlayState.ERROR
            notifyState()
            mainHandler.post { listener.onAudioError(errSurah, errAyah) }
        }
    }

    private fun handleTrackCompleted(player: MediaPlayer) {
        when (repeatMode) {
            RepeatMode.INFINITE -> {
                restartSameAyah(player)
            }
            RepeatMode.THREE_TIMES -> {
                if (currentRepeatIteration < 3) {
                    currentRepeatIteration += 1
                    restartSameAyah(player)
                } else if (currentAyah < maxAyahInSurah) {
                    currentAyah += 1
                    currentRepeatIteration = 1
                    startInternalPlayback()
                } else {
                    stop()
                }
            }
            RepeatMode.OFF -> {
                if (currentAyah < maxAyahInSurah) {
                    currentAyah += 1
                    currentRepeatIteration = 1
                    startInternalPlayback()
                } else {
                    stop()
                }
            }
        }
    }

    private fun restartSameAyah(player: MediaPlayer) {
        try {
            player.seekTo(0)
            applySpeedSafely(player)
            player.start()
            playState = PlayState.PLAYING
            notifyState()
        } catch (_: Exception) {
            startInternalPlayback()
        }
    }

    private fun applySpeedSafely(player: MediaPlayer) {
        try {
            val params = player.playbackParams
            params.speed = playbackSpeed
            player.playbackParams = params
        } catch (_: Exception) {
            // Sesetengah cip lama boleh tolak perubahan speed semasa belum sedia; abaikan dengan selamat
        }
    }

    private fun releasePlayerInternal() {
        try {
            audioManager.abandonAudioFocusRequest(audioFocusRequest)
        } catch (_: Exception) {
            // Abaikan
        }
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {}
            try {
                mp.reset()
            } catch (_: Exception) {}
            try {
                mp.release()
            } catch (_: Exception) {}
        }
    }

    private fun notifyState() {
        val snap = getCurrentSnapshot()
        mainHandler.post { listener.onAudioStateChanged(snap) }
    }
}
