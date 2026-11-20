package com.uniscribe.app.ai

import java.time.Instant

/** TXT export format defined in docs/ai-contract.md (section headers are fixed). */
object TxtExporter {
    fun format(
        title: String,
        createdAt: Instant,
        summary: String,
        keyPoints: List<String>,
        transcript: String,
    ): String = buildString {
        append(title).append('\n')
        append(createdAt.toString()).append("\n\n")
        append("== RESUMO ==\n")
        append(summary).append("\n\n")
        append("== PONTOS-CHAVE ==\n")
        keyPoints.forEach { append("- ").append(it).append('\n') }
        append('\n')
        append("== TRANSCRIÇÃO ==\n")
        append(transcript).append('\n')
    }

    /** Safe file name suggestion for the Storage Access Framework dialog. */
    fun fileName(title: String): String {
        val base = title.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(60)
            .ifEmpty { "UniScribe" }
        return "$base.txt"
    }
}
