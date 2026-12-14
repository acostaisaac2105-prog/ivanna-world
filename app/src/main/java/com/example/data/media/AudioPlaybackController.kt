package com.example.data.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import com.example.domain.model.TrackItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AudioPlayerState(
    val queue: List<TrackItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val volume: Float = 0.85f,
    val repeatCurrent: Boolean = false,
    val errorMessage: String? = null
) {
    val currentTrack: TrackItem?
        get() = queue.getOrNull(currentIndex)
}

class AudioPlaybackController(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null
    private var pausedByFocusLoss = false

    private val focusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                pausedByFocusLoss = false
                pauseInternal()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (_state.value.isPlaying) {
                    pausedByFocusLoss = true
                    pauseInternal()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                mediaPlayer?.setVolume(_state.value.volume * 0.25f, _state.value.volume * 0.25f)
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                val vol = _state.value.volume
                mediaPlayer?.setVolume(vol, vol)
                if (pausedByFocusLoss) {
                    pausedByFocusLoss = false
                    resumeInternal()
                }
            }
        }
    }

    fun setQueueAndPlay(tracks: List<TrackItem>, startTrackId: String) {
        val playable = tracks.filter { !it.resolvedAudioUrl.isNullOrBlank() || !it.externalUrl.isNullOrBlank() }
        if (playable.isEmpty()) {
            _state.update { it.copy(errorMessage = "Esta canción aún no tiene archivo de audio disponible.") }
            return
        }
        val idx = playable.indexOfFirst { it.id == startTrackId }.takeIf { it >= 0 } ?: 0
        _state.update { it.copy(queue = playable, currentIndex = idx, errorMessage = null) }
        prepareAndStart(playable[idx])
    }

    fun updateQueueSilently(tracks: List<TrackItem>) {
        val currentId = _state.value.currentTrack?.id
        val newIdx = if (currentId != null) tracks.indexOfFirst { it.id == currentId } else -1
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = if (newIdx >= 0) newIdx else it.currentIndex.coerceAtMost(tracks.lastIndex)
            )
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        if (current.currentTrack == null) {
            if (current.queue.isNotEmpty()) {
                _state.update { it.copy(currentIndex = 0) }
                prepareAndStart(current.queue.first())
            }
            return
        }
        if (current.isPlaying) {
            pausedByFocusLoss = false
            pauseInternal()
        } else {
            if (mediaPlayer == null) {
                prepareAndStart(current.currentTrack!!)
            } else if (requestAudioFocus()) {
                resumeInternal()
            }
        }
    }

    fun nextTrack() {
        val q = _state.value.queue
        if (q.isEmpty()) return
        val next = (_state.value.currentIndex + 1) % q.size
        _state.update { it.copy(currentIndex = next, errorMessage = null) }
        prepareAndStart(q[next])
    }

    fun previousTrack() {
        val q = _state.value.queue
        if (q.isEmpty()) return
        if (_state.value.positionMs > 3500) {
            seekTo(0)
            return
        }
        val prev = if (_state.value.currentIndex <= 0) q.lastIndex else _state.value.currentIndex - 1
        _state.update { it.copy(currentIndex = prev, errorMessage = null) }
        prepareAndStart(q[prev])
    }

    fun seekTo(positionMs: Int) {
        runCatching {
            mediaPlayer?.seekTo(positionMs.coerceAtLeast(0))
            _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0)) }
        }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        mediaPlayer?.setVolume(clamped, clamped)
        _state.update { it.copy(volume = clamped) }
    }

    fun toggleRepeat() {
        val next = !_state.value.repeatCurrent
        mediaPlayer?.isLooping = next
        _state.update { it.copy(repeatCurrent = next) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun stopAndRelease() {
        progressJob?.cancel()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        abandonAudioFocus()
        _state.value = AudioPlayerState(volume = _state.value.volume)
    }

    private fun prepareAndStart(track: TrackItem) {
        val url = track.resolvedAudioUrl ?: track.externalUrl
        if (url.isNullOrBlank()) {
            _state.update { it.copy(isPreparing = false, isPlaying = false, errorMessage = "Fuente de audio no disponible.") }
            return
        }
        if (!requestAudioFocus()) {
            _state.update { it.copy(errorMessage = "No se pudo obtener foco de audio.") }
            return
        }

        progressJob?.cancel()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _state.update { it.copy(isPreparing = true, isPlaying = false, positionMs = 0, errorMessage = null) }

        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            val vol = _state.value.volume
            setVolume(vol, vol)
            isLooping = _state.value.repeatCurrent
            setOnPreparedListener { prepared ->
                _state.update {
                    it.copy(
                        isPreparing = false,
                        isPlaying = true,
                        durationMs = prepared.duration.coerceAtLeast(track.durationSeconds * 1000)
                    )
                }
                prepared.start()
                startProgressLoop()
            }
            setOnCompletionListener {
                if (!_state.value.repeatCurrent) {
                    nextTrack()
                }
            }
            setOnErrorListener { _, _, _ ->
                _state.update {
                    it.copy(
                        isPreparing = false,
                        isPlaying = false,
                        errorMessage = "No se pudo reproducir esta pista."
                    )
                }
                true
            }
        }

        mediaPlayer = mp
        runCatching {
            mp.setDataSource(url)
            mp.prepareAsync()
        }.onFailure {
            _state.update {
                it.copy(
                    isPreparing = false,
                    isPlaying = false,
                    errorMessage = "Error al cargar el audio."
                )
            }
        }
    }

    private fun pauseInternal() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        }
        progressJob?.cancel()
        _state.update { it.copy(isPlaying = false) }
    }

    private fun resumeInternal() {
        runCatching {
            mediaPlayer?.start()
            _state.update { it.copy(isPlaying = true) }
            startProgressLoop()
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && _state.value.isPlaying) {
                val pos = runCatching { mediaPlayer?.currentPosition ?: 0 }.getOrDefault(0)
                val dur = runCatching { mediaPlayer?.duration ?: _state.value.durationMs }.getOrDefault(_state.value.durationMs)
                _state.update { it.copy(positionMs = pos, durationMs = dur.coerceAtLeast(0)) }
                delay(450L)
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusListener)
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusListener)
        }
    }
}
