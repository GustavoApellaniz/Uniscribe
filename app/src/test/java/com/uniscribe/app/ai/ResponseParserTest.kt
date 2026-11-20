package com.uniscribe.app.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ResponseParserTest {
    @Test
    fun parsesValidJson() {
        val result = ResponseParser.parse(
            """{"title":" T ","transcript":"Hello\n\nWorld","summary":"S","keyPoints":["a"," ","b"]}""",
        )
        assertEquals("T", result.title)
        assertEquals("Hello\n\nWorld", result.transcript)
        assertEquals(listOf("a", "b"), result.keyPoints)
    }

    @Test
    fun toleratesCodeFenceAndUnknownKeys() {
        val result = ResponseParser.parse("```json\n{\"title\":\"T\",\"transcript\":\"x\",\"summary\":\"s\",\"extra\":1}\n```")
        assertEquals("x", result.transcript)
        assertEquals(emptyList<String>(), result.keyPoints)
    }

    @Test
    fun emptyTranscriptIsReported() {
        val e = assertThrows(AiException::class.java) {
            ResponseParser.parse("""{"title":"","transcript":"  ","summary":"No speech","keyPoints":[]}""")
        }
        assertEquals(AiErrorKind.EMPTY_TRANSCRIPT, e.kind)
    }

    @Test
    fun malformedJsonIsInvalidResponse() {
        listOf(null, "", "not json", "{\"title\":").forEach { raw ->
            val e = assertThrows(AiException::class.java) { ResponseParser.parse(raw) }
            assertEquals(AiErrorKind.INVALID_RESPONSE, e.kind)
        }
    }
}
