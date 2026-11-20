package com.uniscribe.app.ai

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Parses and validates the model JSON defined in docs/ai-contract.md. */
object ResponseParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    /**
     * @throws AiException INVALID_RESPONSE when the text is not valid JSON,
     * EMPTY_TRANSCRIPT when the model reports no intelligible speech.
     */
    fun parse(raw: String?): TranscriptResult {
        val text = raw?.let(::stripCodeFence)?.trim().orEmpty()
        if (text.isEmpty()) throw AiException(AiErrorKind.INVALID_RESPONSE, "Empty model response")
        val parsed = try {
            json.decodeFromString(TranscriptResult.serializer(), text)
        } catch (e: SerializationException) {
            throw AiException(AiErrorKind.INVALID_RESPONSE, "Malformed model response", e)
        } catch (e: IllegalArgumentException) {
            throw AiException(AiErrorKind.INVALID_RESPONSE, "Malformed model response", e)
        }
        val cleaned = parsed.copy(
            title = parsed.title.trim(),
            transcript = parsed.transcript.trim(),
            summary = parsed.summary.trim(),
            keyPoints = parsed.keyPoints.map { it.trim() }.filter { it.isNotEmpty() },
        )
        if (cleaned.transcript.isEmpty()) throw AiException(AiErrorKind.EMPTY_TRANSCRIPT, cleaned.summary)
        return cleaned
    }

    private fun stripCodeFence(value: String): String {
        val trimmed = value.trim()
        if (!trimmed.startsWith("```")) return trimmed
        return trimmed.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
    }
}
