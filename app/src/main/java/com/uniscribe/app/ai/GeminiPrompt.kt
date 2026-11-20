package com.uniscribe.app.ai

/** Prompt and limits taken verbatim from docs/ai-contract.md. */
object GeminiPrompt {
    const val TEXT = "Você é um assistente de estudos. Transcreva fielmente o áudio no idioma " +
        "falado, removendo apenas vícios de linguagem óbvios (\"é...\", \"tipo\", " +
        "repetições), sem inventar conteúdo. Divida a transcrição em parágrafos. " +
        "Depois, escreva um resumo estruturado (tópicos principais, definições, " +
        "exemplos citados) e liste de 3 a 8 pontos-chave. Gere um título curto. " +
        "Se o áudio não tiver fala inteligível, retorne transcript vazio e explique " +
        "isso no summary. Responda somente no JSON do schema."

    const val AUDIO_MIME_TYPE = "audio/mp4"

    /**
     * Inline request limit is ~20 MB after base64 (x4/3), so raw audio must stay
     * below roughly 15 MB. 60 min at 32 kbps is ~14.4 MB.
     */
    const val MAX_AUDIO_BYTES = 14_800_000L
}
