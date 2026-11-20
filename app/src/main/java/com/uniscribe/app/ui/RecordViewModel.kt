package com.uniscribe.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uniscribe.app.ai.AiErrorKind
import com.uniscribe.app.ai.AiException
import com.uniscribe.app.ai.TranscriptionRepository
import com.uniscribe.app.audio.RecordingController
import com.uniscribe.app.audio.RecordingState
import com.uniscribe.app.config.AppConfig
import com.uniscribe.app.config.AppSettings
import com.uniscribe.app.data.HistoryRepository
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the record/processing flow is doing right now. */
sealed interface SessionState {
    data object Idle : SessionState
    data class Recording(val elapsedMs: Long, val maxMs: Long) : SessionState
    data object Processing : SessionState

    /** [kind] is null when the microphone/recorder itself failed. */
    data class Failed(val kind: AiErrorKind?, val canRetry: Boolean) : SessionState

    data class Done(val historyId: Long) : SessionState
}

class RecordViewModel(
    private val recorder: RecordingController,
    private val transcription: TranscriptionRepository,
    private val history: HistoryRepository,
    private val config: AppConfig,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _state = MutableStateFlow<SessionState>(SessionState.Idle)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private var pendingAudio: File? = null
    private var pendingDurationMs = 0L
    private var processingJob: Job? = null

    init {
        viewModelScope.launch { _settings.value = config.load() }
        viewModelScope.launch {
            recorder.state.collect { onRecorderState(it) }
        }
    }

    private fun onRecorderState(recording: RecordingState) {
        when (recording) {
            is RecordingState.Recording ->
                _state.value = SessionState.Recording(recording.elapsedMs, recording.maxMs)
            is RecordingState.Finished -> {
                recorder.acknowledge()
                pendingAudio = recording.file
                pendingDurationMs = recording.durationMs
                process()
            }
            RecordingState.Failed -> {
                recorder.acknowledge()
                _state.value = SessionState.Failed(kind = null, canRetry = false)
            }
            RecordingState.Idle -> Unit
        }
    }

    fun startRecording() {
        if (_state.value is SessionState.Recording || _state.value == SessionState.Processing) return
        discardPending()
        recorder.start(_settings.value.maxRecordingMinutes * 60_000L)
    }

    fun stopRecording() = recorder.stop()

    /** Cancels a recording in progress without processing it. */
    fun cancelRecording() {
        recorder.cancel()
        _state.value = SessionState.Idle
    }

    fun cancelProcessing() {
        processingJob?.cancel()
        discardPending()
        _state.value = SessionState.Idle
    }

    fun retry() {
        if (pendingAudio?.isFile == true) process()
    }

    fun discard() {
        discardPending()
        _state.value = SessionState.Idle
    }

    /** Called by the UI after it navigated to a finished result. */
    fun consumeDone() {
        if (_state.value is SessionState.Done) _state.value = SessionState.Idle
    }

    private fun process() {
        val audio = pendingAudio ?: return
        _state.value = SessionState.Processing
        processingJob = viewModelScope.launch {
            try {
                val result = transcription.process(audio)
                val id = history.save(result, pendingDurationMs)
                discardPending()
                _state.value = SessionState.Done(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AiException) {
                val retryable = e.kind != AiErrorKind.EMPTY_TRANSCRIPT && e.kind != AiErrorKind.FILE_TOO_LARGE
                if (!retryable) discardPending()
                _state.value = SessionState.Failed(e.kind, retryable)
            } catch (e: Exception) {
                _state.value = SessionState.Failed(AiErrorKind.UNKNOWN, canRetry = true)
            }
        }
    }

    private fun discardPending() {
        val file = pendingAudio
        pendingAudio = null
        if (file != null) {
            viewModelScope.launch(ioDispatcher) { file.delete() }
        }
    }
}
