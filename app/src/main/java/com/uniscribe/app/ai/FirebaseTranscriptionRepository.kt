package com.uniscribe.app.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.uniscribe.app.config.AppConfig
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Calls Gemini through Firebase AI Logic (Gemini Developer API), guarded by App Check. */
class FirebaseTranscriptionRepository(private val config: AppConfig) : TranscriptionRepository {

    override suspend fun process(audio: File): TranscriptResult {
        if (!audio.isFile || audio.length() == 0L) {
            throw AiException(AiErrorKind.EMPTY_TRANSCRIPT, "Audio file is empty")
        }
        if (audio.length() > GeminiPrompt.MAX_AUDIO_BYTES) {
            throw AiException(AiErrorKind.FILE_TOO_LARGE, "Audio is ${audio.length()} bytes")
        }
        val bytes = withContext(Dispatchers.IO) { audio.readBytes() }
        val modelName = config.load().model
        try {
            val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = modelName,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = RESPONSE_SCHEMA
                },
            )
            val response = model.generateContent(
                content {
                    inlineData(bytes, GeminiPrompt.AUDIO_MIME_TYPE)
                    text(GeminiPrompt.TEXT)
                },
            )
            return ResponseParser.parse(response.text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: AiException) {
            throw e
        } catch (e: Throwable) {
            throw mapError(e)
        }
    }

    companion object {
        val RESPONSE_SCHEMA: Schema = Schema.obj(
            mapOf(
                "title" to Schema.string("Short title (max 8 words)"),
                "transcript" to Schema.string("Faithful transcript, split in paragraphs"),
                "summary" to Schema.string("Structured summary in simple Markdown"),
                "keyPoints" to Schema.array(Schema.string("A key point"), "3 to 8 key points"),
            ),
        )

        internal fun mapError(error: Throwable): AiException {
            val chain = generateSequence(error) { it.cause }.take(8).toList()
            val text = chain.mapNotNull { it.message }.joinToString(" ").lowercase()
            val kind = when {
                chain.any { it is QuotaExceededException } -> AiErrorKind.QUOTA
                chain.any { it is RequestTimeoutException || it is SocketTimeoutException } -> AiErrorKind.TIMEOUT
                "app check" in text || "appcheck" in text || "app_check" in text ||
                    "permission_denied" in text || "403" in text -> AiErrorKind.APP_CHECK
                "quota" in text || "429" in text || "resource_exhausted" in text -> AiErrorKind.QUOTA
                "timeout" in text || "timed out" in text -> AiErrorKind.TIMEOUT
                chain.any { it is IOException } || "unable to resolve host" in text ||
                    "failed to connect" in text -> AiErrorKind.NO_NETWORK
                chain.any { it is FirebaseAIException } -> AiErrorKind.UNKNOWN
                else -> AiErrorKind.UNKNOWN
            }
            return AiException(kind, error.message, error)
        }
    }
}
