package com.uniscribe.app.ai

import kotlinx.serialization.Serializable

/** Structured response required by docs/ai-contract.md. */
@Serializable
data class TranscriptResult(
    val title: String = "",
    val transcript: String = "",
    val summary: String = "",
    val keyPoints: List<String> = emptyList(),
)

/** Categories of failure the UI knows how to explain and (usually) retry. */
enum class AiErrorKind {
    NO_NETWORK,
    TIMEOUT,
    QUOTA,
    APP_CHECK,
    EMPTY_TRANSCRIPT,
    FILE_TOO_LARGE,
    INVALID_RESPONSE,
    UNKNOWN,
}

class AiException(val kind: AiErrorKind, message: String? = null, cause: Throwable? = null) :
    Exception(message ?: kind.name, cause)
