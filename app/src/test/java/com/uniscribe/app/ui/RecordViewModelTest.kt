package com.uniscribe.app.ui

import com.uniscribe.app.ai.AiErrorKind
import com.uniscribe.app.ai.AiException
import com.uniscribe.app.ai.TranscriptResult
import com.uniscribe.app.ai.TranscriptionRepository
import com.uniscribe.app.audio.RecordingController
import com.uniscribe.app.audio.RecordingState
import com.uniscribe.app.config.AppConfig
import com.uniscribe.app.config.AppSettings
import com.uniscribe.app.data.HistoryItem
import com.uniscribe.app.data.HistoryRepository
import java.io.File
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecordViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val recorder = FakeRecorder()
    private val ai = FakeAi()
    private val history = FakeHistory()
    private lateinit var audio: File

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        audio = File.createTempFile("test", ".m4a").also { it.writeText("audio") }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        audio.delete()
    }

    private fun viewModel() = RecordViewModel(recorder, ai, history, FakeConfig(), dispatcher)

    @Test
    fun recordStopProcessSavesAndDeletesAudio() {
        val vm = viewModel()
        vm.startRecording()
        assertEquals(SessionState.Recording(0, 60 * 60_000L), vm.state.value)
        assertEquals(60 * 60_000L, recorder.lastMax)

        recorder.finish(audio)
        val state = vm.state.value
        assertTrue("expected Done, was $state", state is SessionState.Done)
        assertEquals(1, history.saved.size)
        assertFalse("audio must be deleted after success", audio.exists())

        vm.consumeDone()
        assertEquals(SessionState.Idle, vm.state.value)
    }

    @Test
    fun networkErrorKeepsAudioAndRetrySucceeds() {
        ai.failure = AiException(AiErrorKind.NO_NETWORK)
        val vm = viewModel()
        vm.startRecording()
        recorder.finish(audio)
        assertEquals(SessionState.Failed(AiErrorKind.NO_NETWORK, canRetry = true), vm.state.value)
        assertTrue(audio.exists())

        ai.failure = null
        vm.retry()
        assertTrue(vm.state.value is SessionState.Done)
        assertFalse(audio.exists())
    }

    @Test
    fun emptyTranscriptIsNotRetryableAndDiscardsAudio() {
        ai.failure = AiException(AiErrorKind.EMPTY_TRANSCRIPT)
        val vm = viewModel()
        vm.startRecording()
        recorder.finish(audio)
        assertEquals(SessionState.Failed(AiErrorKind.EMPTY_TRANSCRIPT, canRetry = false), vm.state.value)
        assertFalse(audio.exists())
        assertTrue(history.saved.isEmpty())
    }

    @Test
    fun cancelProcessingReturnsToIdleAndDeletesAudio() {
        ai.gate = CompletableDeferred()
        val vm = viewModel()
        vm.startRecording()
        recorder.finish(audio)
        assertEquals(SessionState.Processing, vm.state.value)

        vm.cancelProcessing()
        assertEquals(SessionState.Idle, vm.state.value)
        assertFalse(audio.exists())
        assertTrue(history.saved.isEmpty())
    }

    @Test
    fun recorderFailureShowsRecordingError() {
        val vm = viewModel()
        vm.startRecording()
        recorder.fail()
        assertEquals(SessionState.Failed(null, canRetry = false), vm.state.value)
        vm.discard()
        assertEquals(SessionState.Idle, vm.state.value)
    }

    @Test
    fun cancelRecordingGoesIdle() {
        val vm = viewModel()
        vm.startRecording()
        vm.cancelRecording()
        assertEquals(SessionState.Idle, vm.state.value)
        assertTrue(recorder.cancelled)
    }

    private class FakeRecorder : RecordingController {
        private val _state = MutableStateFlow<RecordingState>(RecordingState.Idle)
        override val state: StateFlow<RecordingState> = _state
        var lastMax = 0L
        var cancelled = false

        override fun start(maxDurationMs: Long) {
            lastMax = maxDurationMs
            _state.value = RecordingState.Recording(0, maxDurationMs)
        }

        override fun stop() = Unit
        override fun cancel() {
            cancelled = true
            _state.value = RecordingState.Idle
        }

        override fun acknowledge() {
            if (_state.value !is RecordingState.Recording) _state.value = RecordingState.Idle
        }

        fun finish(file: File) {
            _state.value = RecordingState.Finished(file, 5_000)
        }

        fun fail() {
            _state.value = RecordingState.Failed
        }
    }

    private class FakeAi : TranscriptionRepository {
        var failure: AiException? = null
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun process(audio: File): TranscriptResult {
            gate?.await()
            failure?.let { throw it }
            return TranscriptResult("Title", "Transcript", "Summary", listOf("k"))
        }
    }

    private class FakeConfig : AppConfig {
        override suspend fun load() = AppSettings()
    }

    private class FakeHistory : HistoryRepository {
        val saved = mutableListOf<TranscriptResult>()
        override fun observeAll(): Flow<List<HistoryItem>> = flowOf(emptyList())
        override suspend fun get(id: Long): HistoryItem? = null
        override suspend fun save(result: TranscriptResult, durationMs: Long, createdAt: Instant): Long {
            saved += result
            return saved.size.toLong()
        }

        override suspend fun delete(id: Long) = Unit
        override suspend fun deleteAll() = Unit
    }
}
