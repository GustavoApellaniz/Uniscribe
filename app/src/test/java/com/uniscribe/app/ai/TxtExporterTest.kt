package com.uniscribe.app.ai

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class TxtExporterTest {
    @Test
    fun formatFollowsContract() {
        val text = TxtExporter.format(
            title = "Aula de Biologia",
            createdAt = Instant.parse("2026-11-20T14:03:00Z"),
            summary = "Resumo da aula.",
            keyPoints = listOf("Ponto A", "Ponto B"),
            transcript = "Texto completo.",
        )
        val expected = "Aula de Biologia\n" +
            "2026-11-20T14:03:00Z\n" +
            "\n" +
            "== RESUMO ==\n" +
            "Resumo da aula.\n" +
            "\n" +
            "== PONTOS-CHAVE ==\n" +
            "- Ponto A\n" +
            "- Ponto B\n" +
            "\n" +
            "== TRANSCRIÇÃO ==\n" +
            "Texto completo.\n"
        assertEquals(expected, text)
    }

    @Test
    fun fileNameRemovesIllegalCharacters() {
        assertEquals("A B C.txt", TxtExporter.fileName("A/B:C"))
        assertEquals("UniScribe.txt", TxtExporter.fileName("   "))
    }
}
