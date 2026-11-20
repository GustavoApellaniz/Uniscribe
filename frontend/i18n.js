// Textos da interface (pt-BR padrão, en opcional).
const STRINGS = {
  "pt-BR": {
    tagline: "Grave ou envie uma aula e receba transcrição e resumo.",
    langToggle: "EN",
    langToggleLabel: "Switch to English",
    notConfigured:
      "UniScribe ainda não está configurado. Preencha frontend/firebase-config.js com os dados do seu projeto Firebase (veja docs/frontend.md).",
    unsupported: "Este navegador não suporta gravação de áudio. Você ainda pode enviar um arquivo de áudio.",
    record: "Gravar",
    recordHint: "Toque para gravar. Ao parar, a IA transcreve e resume.",
    stop: "Parar",
    recording: "Gravando",
    maxDuration: "Duração máxima: {n} min",
    orUpload: "ou envie um arquivo de áudio",
    chooseFile: "Escolher arquivo",
    fileHint: "Até {n} MB. MP3, M4A, WAV, WebM, OGG, FLAC.",
    processing: "Processando...",
    processingHint: "Enviando o áudio ao Gemini e gerando transcrição e resumo. Isso pode levar alguns minutos.",
    summary: "Resumo",
    keyPoints: "Pontos-chave",
    transcript: "Transcrição",
    copy: "Copiar",
    copied: "Copiado!",
    exportTxt: "Baixar .txt",
    newRecording: "Nova gravação",
    history: "Histórico neste dispositivo",
    historyEmpty: "Nada por aqui ainda. Suas transcrições ficam salvas apenas neste navegador.",
    open: "Abrir",
    delete: "Excluir",
    clearAll: "Limpar histórico",
    confirmDelete: "Excluir este item do histórico?",
    confirmClear: "Apagar todo o histórico deste navegador?",
    disclosureTitle: "Antes de começar",
    disclosureBody:
      "O áudio que você gravar será enviado ao Google Gemini para transcrição e resumo. Como o UniScribe é gratuito, o Google pode usar esse conteúdo para melhorar seus produtos, inclusive com revisão humana. Não grave informações sensíveis ou dados pessoais de terceiros sem autorização.",
    disclosureAccept: "Entendi e concordo",
    privacy: "Privacidade",
    terms: "Termos de uso",
    footerFree: "Gratuito. Sem conta.",
    errMicDenied:
      "Permissão do microfone negada. Libere o microfone nas configurações do navegador ou envie um arquivo de áudio.",
    errNoMic: "Nenhum microfone encontrado.",
    errRecorder: "Não foi possível gravar neste navegador. Tente enviar um arquivo de áudio.",
    errNetwork: "Sem conexão com a internet ou serviço indisponível. Verifique a rede e tente novamente.",
    errAppCheck:
      "Falha na verificação de segurança (App Check). Recarregue a página; se persistir, o serviço pode estar indisponível.",
    errQuota: "Limite de uso do serviço de IA atingido por agora. Tente novamente mais tarde.",
    errTooLarge: "O áudio é grande demais ({n} MB máx.). Grave um trecho menor.",
    errBadFile: "Envie um arquivo de áudio válido.",
    errEmpty: "A IA não retornou um resultado utilizável. Tente novamente.",
    errGeneric: "Algo deu errado ao processar o áudio. Tente novamente.",
    autoStopped: "Gravação encerrada automaticamente ao atingir o limite.",
    noSpeech: "(sem fala inteligível)",
    exportDate: "Data",
    exSummary: "RESUMO",
    exKeyPoints: "PONTOS-CHAVE",
    exTranscript: "TRANSCRIÇÃO",
    untitled: "Sem título",
    offline: "Você está offline.",
  },
  en: {
    tagline: "Record or upload a lecture and get a transcript and summary.",
    langToggle: "PT",
    langToggleLabel: "Mudar para português",
    notConfigured:
      "UniScribe is not configured yet. Fill in frontend/firebase-config.js with your Firebase project values (see docs/frontend.md).",
    unsupported: "This browser cannot record audio. You can still upload an audio file.",
    record: "Record",
    recordHint: "Tap to record. When you stop, AI transcribes and summarizes.",
    stop: "Stop",
    recording: "Recording",
    maxDuration: "Max duration: {n} min",
    orUpload: "or upload an audio file",
    chooseFile: "Choose file",
    fileHint: "Up to {n} MB. MP3, M4A, WAV, WebM, OGG, FLAC.",
    processing: "Processing...",
    processingHint: "Sending the audio to Gemini and generating transcript and summary. This can take a few minutes.",
    summary: "Summary",
    keyPoints: "Key points",
    transcript: "Transcript",
    copy: "Copy",
    copied: "Copied!",
    exportTxt: "Download .txt",
    newRecording: "New recording",
    history: "History on this device",
    historyEmpty: "Nothing here yet. Your transcripts are saved only in this browser.",
    open: "Open",
    delete: "Delete",
    clearAll: "Clear history",
    confirmDelete: "Delete this history item?",
    confirmClear: "Erase all history in this browser?",
    disclosureTitle: "Before you start",
    disclosureBody:
      "The audio you record is sent to Google Gemini for transcription and summarization. Because UniScribe is free, Google may use this content to improve its products, including through human review. Do not record sensitive information or other people's personal data without permission.",
    disclosureAccept: "I understand and agree",
    privacy: "Privacy",
    terms: "Terms of use",
    footerFree: "Free. No account.",
    errMicDenied: "Microphone permission denied. Allow the microphone in browser settings or upload an audio file.",
    errNoMic: "No microphone found.",
    errRecorder: "Recording is not possible in this browser. Try uploading an audio file.",
    errNetwork: "No internet connection or service unavailable. Check your network and try again.",
    errAppCheck: "Security check (App Check) failed. Reload the page; if it persists the service may be unavailable.",
    errQuota: "The AI service usage limit was reached for now. Please try again later.",
    errTooLarge: "The audio is too large ({n} MB max). Record a shorter piece.",
    errBadFile: "Please choose a valid audio file.",
    errEmpty: "The AI returned no usable result. Please try again.",
    errGeneric: "Something went wrong while processing the audio. Please try again.",
    autoStopped: "Recording stopped automatically at the limit.",
    noSpeech: "(no intelligible speech)",
    exportDate: "Date",
    exSummary: "SUMMARY",
    exKeyPoints: "KEY POINTS",
    exTranscript: "TRANSCRIPT",
    untitled: "Untitled",
    offline: "You are offline.",
  },
};

let lang = "pt-BR";
try {
  const saved = localStorage.getItem("uniscribe.lang");
  if (saved && STRINGS[saved]) lang = saved;
  else if ((navigator.language || "").toLowerCase().startsWith("en")) lang = "en";
} catch {
  /* storage indisponível */
}

export const getLang = () => lang;

export function setLang(next) {
  lang = STRINGS[next] ? next : "pt-BR";
  try {
    localStorage.setItem("uniscribe.lang", lang);
  } catch {
    /* ignore */
  }
  document.documentElement.lang = lang;
}

export function t(key, vars = {}) {
  const s = STRINGS[lang][key] ?? STRINGS["pt-BR"][key] ?? key;
  return s.replace(/\{(\w+)\}/g, (_, k) => String(vars[k] ?? ""));
}

export function applyStaticTranslations(vars = {}) {
  document.documentElement.lang = lang;
  document.querySelectorAll("[data-i18n]").forEach((el) => {
    el.textContent = t(el.dataset.i18n, vars);
  });
  document.querySelectorAll("[data-i18n-label]").forEach((el) => {
    el.setAttribute("aria-label", t(el.dataset.i18nLabel, vars));
  });
}
