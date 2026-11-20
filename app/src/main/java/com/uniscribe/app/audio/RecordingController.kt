package com.uniscribe.app.audio

import android.content.Context
import android.os.SystemClock
import androidx.core.content.ContextCompat
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface RecordingState {
    data object Idle : RecordingState
    data class Recording(val elapsedMs: Long, val maxMs: Long) : RecordingState
    data class Finished(val file: File, val durationMs: Long) : RecordingState
    data object Failed : RecordingState
}

/** Application-wide recording engine; survives Activity changes (see [RecordingService]). */
interface RecordingController {
    val state: StateFlow<RecordingState>
    fun start(maxDurationMs: Long)
    fun stop()
    fun cancel()

    /** Resets Finished/Failed back to Idle once the consumer took the result. */
    fun acknowledge()
}

class AndroidRecordingController(
    context: Context,
    private val scope: CoroutineScope,
) : RecordingController {

    private val appContext = context.applicationContext
    private val recorder = CacheAudioRecorder(appContext)
    private val _state = MutableStateFlow<RecordingState>(RecordingState.Idle)
    override val state: StateFlow<RecordingState> = _state.asStateFlow()
    private var timerJob: Job? = null
    private var startedAt = 0L

    init {
        recorder.deleteStaleRecordings()
    }

    @Synchronized
    override fun start(maxDurationMs: Long) {
        if (_state.value is RecordingState.Recording) return
        try {
            recorder.start()
        } catch (e: Exception) {
            _state.value = RecordingState.Failed
            return
        }
        startedAt = SystemClock.elapsedRealtime()
        _state.value = RecordingState.Recording(0, maxDurationMs)
        try {
            ContextCompat.startForegroundService(appContext, RecordingService.intent(appContext))
        } catch (_: Exception) {
            // Recording continues while the app is visible even without the service.
        }
        timerJob = scope.launch {
            while (isActive) {
                delay(TICK_MS)
                val elapsed = SystemClock.elapsedRealtime() - startedAt
                if (elapsed >= maxDurationMs) {
                    stop()
                    break
                }
                _state.value = RecordingState.Recording(elapsed, maxDurationMs)
            }
        }
    }

    @Synchronized
    override fun stop() {
        if (_state.value !is RecordingState.Recording) return
        timerJob?.cancel()
        val duration = SystemClock.elapsedRealtime() - startedAt
        _state.value = try {
            RecordingState.Finished(recorder.stop(), duration)
        } catch (e: Exception) {
            RecordingState.Failed
        }
    }

    @Synchronized
    override fun cancel() {
        timerJob?.cancel()
        recorder.cancel()
        _state.value = RecordingState.Idle
    }

    @Synchronized
    override fun acknowledge() {
        if (_state.value !is RecordingState.Recording) _state.value = RecordingState.Idle
    }

    private companion object {
        const val TICK_MS = 250L
    }
}
