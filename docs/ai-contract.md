# Contrato de IA (Android e Web)

Android e Web chamam o Gemini diretamente via **Firebase AI Logic** (backend
"Gemini Developer API"), protegidos por **Firebase App Check**
(Play Integrity no Android, reCAPTCHA Enterprise na Web). Não existe chave de
API no cliente nem servidor próprio.

## Configuração remota

| Remote Config key | Padrão | Uso |
|---|---|---|
| `gemini_model` | `gemini-2.5-flash` | Modelo usado (trocar sem nova versão do app) |
| `max_recording_minutes` | `60` | Limite de gravação |

## Áudio

- Gravação mono, AAC (`audio/mp4`, .m4a) a 16 kHz e ~32 kbps no Android;
  na Web, o formato nativo do `MediaRecorder` (`audio/webm` ou `audio/mp4`).
- Enviado como dado inline (limite da requisição ~20 MB, por isso o limite de
  gravação).

## Requisição

Uma única chamada `generateContent` com: parte de áudio + texto do prompt.
`responseMimeType = application/json` com o schema:

```json
{
  "title": "string — título curto (máx. 8 palavras)",
  "transcript": "string — transcrição fiel, com parágrafos",
  "summary": "string — resumo estruturado em Markdown simples",
  "keyPoints": ["string"]
}
```

Prompt (idioma de saída = idioma falado no áudio):

> Você é um assistente de estudos. Transcreva fielmente o áudio no idioma
> falado, removendo apenas vícios de linguagem óbvios ("é...", "tipo",
> repetições), sem inventar conteúdo. Divida a transcrição em parágrafos.
> Depois, escreva um resumo estruturado (tópicos principais, definições,
> exemplos citados) e liste de 3 a 8 pontos-chave. Gere um título curto.
> Se o áudio não tiver fala inteligível, retorne transcript vazio e explique
> isso no summary. Responda somente no JSON do schema.

## Exportação TXT

```
<title>
<data ISO>

== RESUMO ==
<summary>

== PONTOS-CHAVE ==
- <keyPoint>

== TRANSCRIÇÃO ==
<transcript>
```

## Privacidade

O áudio é enviado ao Google (Gemini via Firebase) para processamento e não é
armazenado pelo app em servidores próprios. **O projeto usa o plano gratuito da
Gemini Developer API: pelos termos do Google, o conteúdo enviado (áudio e texto)
pode ser usado pelo Google para melhorar seus produtos, inclusive com revisão
humana.** Isso deve aparecer na divulgação de primeiro uso (antes de gravar),
na política de privacidade e na descrição da loja, com a recomendação de não
gravar informações sensíveis/pessoais.

Texto da divulgação (pt-BR): "O áudio que você gravar será enviado ao Google
Gemini para transcrição e resumo. Como o UniScribe é gratuito, o Google pode
usar esse conteúdo para melhorar seus produtos, inclusive com revisão humana.
Não grave informações sensíveis ou dados pessoais de terceiros sem autorização."

(en): "The audio you record is sent to Google Gemini for transcription and
summarization. Because UniScribe is free, Google may use this content to
improve its products, including through human review. Do not record sensitive
information or other people's personal data without permission." Histórico fica somente no
dispositivo (Android) ou no navegador (Web, IndexedDB/localStorage).
