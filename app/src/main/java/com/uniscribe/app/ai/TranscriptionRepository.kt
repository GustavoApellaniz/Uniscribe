package com.uniscribe.app.ai

import java.io.File

/** Turns a recorded audio file into a transcript + summary. */
interface TranscriptionRepository {
    /** @throws AiException for every expected failure. */
    suspend fun process(audio: File): TranscriptResult
}
