// UniScribe Web — grava/envia áudio, chama o Gemini via Firebase AI Logic e
// mantém histórico local. Contrato: docs/ai-contract.md. Sem build, ES modules.
import {
  firebaseConfig,
  recaptchaEnterpriseSiteKey,
  enableAppCheckDebugOnLocalhost,
  remoteConfigDefaults,
  isConfigured,
} from "./firebase-config.js";
import { t, getLang, setLang, applyStaticTranslations } from "./i18n.js";
import { saveItem, listItems, deleteItem, clearItems } from "./db.js";

const FIREBASE_VERSION = "13.4.0";
const CDN = `https://www.gstatic.com/firebasejs/${FIREBASE_VERSION}`;

// A requisição inline do Gemini aceita ~20 MB no total; base64 aumenta ~33%.
const MAX_AUDIO_BYTES = 14 * 1024 * 1024;
const MAX_AUDIO_MB = 14;
const REQUEST_TIMEOUT_MS = 5 * 60 * 1000;

// Prompt e schema: idênticos a docs/ai-contract.md (Android e Web).
const PROMPT =
  "Você é um assistente de estudos. Transcreva fielmente o áudio no idioma " +
  'falado, removendo apenas vícios de linguagem óbvios ("é...", "tipo", ' +
  "repetições), sem inventar conteúdo. Divida a transcrição em parágrafos. " +
  "Depois, escreva um resumo estruturado (tópicos principais, definições, " +
  "exemplos citados) e liste de 3 a 8 pontos-chave. Gere um título curto. " +
  "Se o áudio não tiver fala inteligível, retorne transcript vazio e explique " +
  "isso no summary. Responda somente no JSON do schema.";

const $ = (id) => document.getElementById(id);
const els = {
  status: $("status"),
  errorBox: $("errorBox"),
  configBox: $("configBox"),
  recordBtn: $("recordBtn"),
  stopBtn: $("stopBtn"),
  fileInput: $("fileInput"),
  timer: $("recordingTimer"),
  canvas: $("waveformCanvas"),
  maxHint: $("maxDurationHint"),
  fileHint: $("fileHint"),
  resultTitle: $("resultTitle"),
  resultMeta: $("resultMeta"),
  resultSummary: $("resultSummary"),
  resultKeyPoints: $("resultKeyPoints"),
  resultTranscript: $("resultTranscript"),
  historyList: $("historyList"),
  historyEmpty: $("historyEmpty"),
  clearHistoryBtn: $("clearHistoryBtn"),
  toast: $("toast"),
  disclosure: $("disclosure"),
};
const states = ["Idle", "Recording", "Processing", "Result"];

const app = {
  ready: false, // Firebase inicializado
  initPromise: null,
  model: null,
  modelName: remoteConfigDefaults.gemini_model,
  maxMinutes: remoteConfigDefaults.max_recording_minutes,
  recorder: null,
  stream: null,
  chunks: [],
  recordedBytes: 0,
  startedAt: 0,
  timerId: null,
  audioCtx: null,
  rafId: null,
  wakeLock: null,
  current: null, // resultado exibido
};

// ----------------------------------------------------------------- UI helpers
function showState(name) {
  for (const s of states) $("state" + s).classList.toggle("active", s === name);
  const target = { Idle: els.recordBtn, Recording: els.stopBtn, Processing: null, Result: els.resultTitle }[name];
  if (target) target.focus({ preventScroll: false });
}

function announce(msg) {
  els.status.textContent = "";
  setTimeout(() => (els.status.textContent = msg), 50);
}

function showError(key, vars) {
  els.errorBox.textContent = t(key, vars);
  els.errorBox.hidden = false;
  els.errorBox.dataset.key = key;
  els.errorBox.dataset.vars = JSON.stringify(vars || {});
}

function clearError() {
  els.errorBox.hidden = true;
  els.errorBox.textContent = "";
}

let toastTimer = null;
function toast(msg) {
  els.toast.textContent = msg;
  els.toast.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => (els.toast.hidden = true), 2200);
}

const pad = (n) => String(n).padStart(2, "0");
function fmtTime(sec) {
  const h = Math.floor(sec / 3600);
  const m = Math.floor((sec % 3600) / 60);
  const s = Math.floor(sec % 60);
  return h ? `${h}:${pad(m)}:${pad(s)}` : `${pad(m)}:${pad(s)}`;
}

function fmtDate(iso) {
  try {
    return new Date(iso).toLocaleString(getLang(), { dateStyle: "medium", timeStyle: "short" });
  } catch {
    return iso;
  }
}

function refreshTexts() {
  applyStaticTranslations();
  $("langBtn").textContent = t("langToggle");
  $("langBtn").setAttribute("aria-label", t("langToggleLabel"));
  els.maxHint.textContent = t("maxDuration", { n: app.maxMinutes });
  els.fileHint.textContent = t("fileHint", { n: MAX_AUDIO_MB });
  if (!isConfigured()) {
    els.configBox.textContent = t("notConfigured");
  } else if (!recorderSupported()) {
    els.configBox.textContent = t("unsupported");
    els.configBox.hidden = false;
  }
  if (!els.errorBox.hidden && els.errorBox.dataset.key) {
    els.errorBox.textContent = t(els.errorBox.dataset.key, JSON.parse(els.errorBox.dataset.vars || "{}"));
  }
  if (app.current) renderResult(app.current);
  renderHistory();
}

// ------------------------------------------------------------ Safe rendering
// Nunca usamos HTML vindo da IA: tudo vira nós de texto.
function appendInline(parent, text) {
  text.split(/(\*\*[^*]+\*\*)/g).forEach((part) => {
    if (!part) return;
    if (part.startsWith("**") && part.endsWith("**") && part.length > 4) {
      const b = document.createElement("strong");
      b.textContent = part.slice(2, -2);
      parent.appendChild(b);
    } else {
      parent.appendChild(document.createTextNode(part));
    }
  });
}

function renderMarkdown(container, md) {
  container.replaceChildren();
  let list = null;
  for (const raw of String(md || "").split(/\r?\n/)) {
    const line = raw.trim();
    const bullet = /^[-*•]\s+(.*)$/.exec(line) || /^\d+[.)]\s+(.*)$/.exec(line);
    if (bullet) {
      if (!list) {
        list = document.createElement("ul");
        container.appendChild(list);
      }
      const li = document.createElement("li");
      appendInline(li, bullet[1]);
      list.appendChild(li);
      continue;
    }
    list = null;
    if (!line) continue;
    const heading = /^#{1,6}\s+(.*)$/.exec(line);
    const el = document.createElement(heading ? "h4" : "p");
    appendInline(el, heading ? heading[1] : line);
    container.appendChild(el);
  }
}

function renderResult(item) {
  els.resultTitle.textContent = item.title || t("untitled");
  els.resultMeta.textContent = fmtDate(item.createdAt) + (item.durationSec ? ` · ${fmtTime(item.durationSec)}` : "");
  renderMarkdown(els.resultSummary, item.summary);
  els.resultKeyPoints.replaceChildren(
    ...(item.keyPoints || []).map((p) => {
      const li = document.createElement("li");
      li.textContent = p;
      return li;
    }),
  );
  els.resultTranscript.textContent = item.transcript || t("noSpeech");
}

// -------------------------------------------------------------------- Export
export function buildTxt(item) {
  const lines = [
    item.title || t("untitled"),
    item.createdAt,
    "",
    `== ${t("exSummary")} ==`,
    item.summary || "",
    "",
    `== ${t("exKeyPoints")} ==`,
    ...(item.keyPoints || []).map((k) => `- ${k}`),
    "",
    `== ${t("exTranscript")} ==`,
    item.transcript || "",
    "",
  ];
  return lines.join("\n");
}

function safeFileName(title) {
  const base = (title || "uniscribe").normalize("NFKD").replace(/[^\w\- ]+/g, "").trim().replace(/\s+/g, "-");
  return (base.slice(0, 60) || "uniscribe") + ".txt";
}

function downloadTxt(item) {
  const blob = new Blob(["﻿" + buildTxt(item)], { type: "text/plain;charset=utf-8" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = safeFileName(item.title);
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 2000);
}

async function copyText(text) {
  try {
    await navigator.clipboard.writeText(text);
    return true;
  } catch {
    const ta = document.createElement("textarea");
    ta.value = text;
    ta.setAttribute("readonly", "");
    ta.className = "sr-only";
    document.body.appendChild(ta);
    ta.select();
    let ok = false;
    try {
      ok = document.execCommand("copy");
    } catch {
      ok = false;
    }
    ta.remove();
    return ok;
  }
}

// ------------------------------------------------------------------- History
async function renderHistory() {
  const items = await listItems();
  els.historyEmpty.hidden = items.length > 0;
  els.clearHistoryBtn.hidden = items.length === 0;
  els.historyList.replaceChildren(
    ...items.map((it) => {
      const li = document.createElement("li");
      li.className = "history-item";
      const info = document.createElement("div");
      info.className = "history-info";
      const title = document.createElement("strong");
      title.textContent = it.title || t("untitled");
      const meta = document.createElement("span");
      meta.className = "hint";
      meta.textContent = fmtDate(it.createdAt);
      info.append(title, meta);
      const open = document.createElement("button");
      open.type = "button";
      open.className = "action-btn btn-secondary";
      open.textContent = t("open");
      open.addEventListener("click", () => {
        app.current = it;
        renderResult(it);
        showState("Result");
      });
      const del = document.createElement("button");
      del.type = "button";
      del.className = "action-btn btn-secondary";
      del.textContent = t("delete");
      del.addEventListener("click", async () => {
        if (!confirm(t("confirmDelete"))) return;
        await deleteItem(it.id);
        renderHistory();
      });
      li.append(info, open, del);
      return li;
    }),
  );
}

// --------------------------------------------------------- Firebase / Gemini
function isLocalhost() {
  return ["localhost", "127.0.0.1", "[::1]"].includes(location.hostname);
}

function ensureFirebase() {
  if (app.initPromise) return app.initPromise;
  app.initPromise = (async () => {
    const [{ initializeApp }, appCheckMod, aiMod, rcMod] = await Promise.all([
      import(`${CDN}/firebase-app.js`),
      import(`${CDN}/firebase-app-check.js`),
      import(`${CDN}/firebase-ai.js`),
      import(`${CDN}/firebase-remote-config.js`),
    ]);
    if (enableAppCheckDebugOnLocalhost && isLocalhost()) {
      self.FIREBASE_APPCHECK_DEBUG_TOKEN = true; // imprime o token no console
    }
    const fbApp = initializeApp(firebaseConfig);
    appCheckMod.initializeAppCheck(fbApp, {
      provider: new appCheckMod.ReCaptchaEnterpriseProvider(recaptchaEnterpriseSiteKey),
      isTokenAutoRefreshEnabled: true,
    });

    // Remote Config: modelo e limite de gravação (falha => padrões).
    try {
      const rc = rcMod.getRemoteConfig(fbApp);
      rc.settings.minimumFetchIntervalMillis = isLocalhost() ? 0 : 3600 * 1000;
      rc.defaultConfig = { ...remoteConfigDefaults };
      await rcMod.fetchAndActivate(rc);
      const m = rcMod.getString(rc, "gemini_model");
      const mins = Number(rcMod.getValue(rc, "max_recording_minutes").asNumber());
      if (m) app.modelName = m;
      if (Number.isFinite(mins) && mins > 0) app.maxMinutes = mins;
    } catch (e) {
      console.warn("Remote Config indisponível; usando padrões.", e);
    }
    els.maxHint.textContent = t("maxDuration", { n: app.maxMinutes });

    const { getAI, GoogleAIBackend, getGenerativeModel, Schema } = aiMod;
    const ai = getAI(fbApp, { backend: new GoogleAIBackend(), useLimitedUseAppCheckTokens: true });
    const responseSchema = Schema.object({
      properties: {
        title: Schema.string(),
        transcript: Schema.string(),
        summary: Schema.string(),
        keyPoints: Schema.array({ items: Schema.string() }),
      },
    });
    app.model = getGenerativeModel(
      ai,
      {
        model: app.modelName,
        generationConfig: { responseMimeType: "application/json", responseSchema },
      },
      { timeout: REQUEST_TIMEOUT_MS },
    );
    app.ready = true;
  })().catch((e) => {
    app.initPromise = null; // permite nova tentativa
    throw e;
  });
  return app.initPromise;
}

function blobToBase64(blob) {
  return new Promise((resolve, reject) => {
    const r = new FileReader();
    r.onload = () => resolve(String(r.result).split(",")[1] || "");
    r.onerror = () => reject(r.error);
    r.readAsDataURL(blob);
  });
}

function baseMime(type) {
  return (type || "").split(";")[0].trim().toLowerCase();
}

function guessMime(file) {
  const mime = baseMime(file.type);
  if (mime.startsWith("audio/") || mime === "video/webm" || mime === "video/mp4") {
    return mime === "video/webm" ? "audio/webm" : mime === "video/mp4" ? "audio/mp4" : mime;
  }
  const ext = (file.name || "").split(".").pop().toLowerCase();
  return (
    { mp3: "audio/mpeg", m4a: "audio/mp4", wav: "audio/wav", webm: "audio/webm", ogg: "audio/ogg", flac: "audio/flac", aac: "audio/aac" }[
      ext
    ] || ""
  );
}

function parseResult(text) {
  let data;
  try {
    data = JSON.parse(text);
  } catch {
    throw new AppError("errEmpty");
  }
  if (!data || typeof data !== "object") throw new AppError("errEmpty");
  const str = (v) => (typeof v === "string" ? v.trim() : "");
  const result = {
    title: str(data.title),
    transcript: str(data.transcript),
    summary: str(data.summary),
    keyPoints: Array.isArray(data.keyPoints) ? data.keyPoints.map(str).filter(Boolean) : [],
  };
  if (!result.transcript && !result.summary) throw new AppError("errEmpty");
  return result;
}

class AppError extends Error {
  constructor(key, vars) {
    super(key);
    this.key = key;
    this.vars = vars;
  }
}

function mapError(e) {
  if (e instanceof AppError) return { key: e.key, vars: e.vars };
  const msg = `${e?.code || ""} ${e?.message || ""}`;
  const looksNetwork = /fetch-error|Failed to fetch|NetworkError|network/i.test(msg) && !/app.?check/i.test(msg);
  if (!navigator.onLine || looksNetwork) {
    return { key: "errNetwork" };
  }
  if (/app.?check|appcheck|recaptcha|attestation|403|permission|unauthenticated|401/i.test(msg)) return { key: "errAppCheck" };
  if (/quota|429|RESOURCE_EXHAUSTED|rate/i.test(msg)) return { key: "errQuota" };
  if (/413|too large|exceeds/i.test(msg)) return { key: "errTooLarge", vars: { n: MAX_AUDIO_MB } };
  return { key: "errGeneric" };
}

async function processAudio(blob, mimeType, durationSec) {
  clearError();
  if (blob.size > MAX_AUDIO_BYTES) {
    showError("errTooLarge", { n: MAX_AUDIO_MB });
    showState("Idle");
    return;
  }
  if (!mimeType) {
    showError("errBadFile");
    showState("Idle");
    return;
  }
  showState("Processing");
  announce(t("processing"));
  try {
    await ensureFirebase();
    const data = await blobToBase64(blob);
    const resp = await app.model.generateContent([PROMPT, { inlineData: { data, mimeType } }]);
    const parsed = parseResult(resp.response.text());
    const item = {
      id: (crypto.randomUUID && crypto.randomUUID()) || String(Date.now()),
      createdAt: new Date().toISOString(),
      durationSec: Math.round(durationSec || 0),
      model: app.modelName,
      ...parsed,
    };
    await saveItem(item);
    app.current = item;
    renderResult(item);
    renderHistory();
    showState("Result");
    announce(item.title);
  } catch (e) {
    console.error(e);
    const { key, vars } = mapError(e);
    showError(key, vars);
    showState("Idle");
    announce(t(key, vars));
  }
}

// ----------------------------------------------------------------- Recording
function recorderSupported() {
  return !!(navigator.mediaDevices?.getUserMedia && window.MediaRecorder);
}

function pickMime() {
  const candidates = ["audio/webm;codecs=opus", "audio/mp4", "audio/webm", "audio/ogg;codecs=opus"];
  return candidates.find((c) => MediaRecorder.isTypeSupported?.(c)) || "";
}

async function startRecording() {
  clearError();
  if (!isConfigured() || !recorderSupported()) return;
  try {
    app.stream = await navigator.mediaDevices.getUserMedia({
      audio: { channelCount: 1, echoCancellation: true, noiseSuppression: true },
    });
  } catch (e) {
    showError(e?.name === "NotFoundError" || e?.name === "OverconstrainedError" ? "errNoMic" : "errMicDenied");
    return;
  }
  const mime = pickMime();
  try {
    app.recorder = new MediaRecorder(app.stream, {
      ...(mime ? { mimeType: mime } : {}),
      audioBitsPerSecond: 24000, // fala; mantém ~1h abaixo do limite de requisição
    });
  } catch {
    stopStream();
    showError("errRecorder");
    return;
  }
  app.chunks = [];
  app.recordedBytes = 0;
  app.autoStopped = false;
  app.recorder.ondataavailable = (ev) => {
    if (!ev.data || !ev.data.size) return;
    app.chunks.push(ev.data);
    app.recordedBytes += ev.data.size;
    if (app.recordedBytes >= MAX_AUDIO_BYTES * 0.97) stopRecording(true);
  };
  app.recorder.onerror = () => {
    cleanupRecording();
    showError("errRecorder");
    showState("Idle");
  };
  app.recorder.onstop = onRecorderStop;
  app.recorder.start(1000);
  app.startedAt = Date.now();
  els.timer.textContent = "00:00";
  app.timerId = setInterval(tick, 500);
  startWaveform();
  requestWakeLock();
  showState("Recording");
  announce(t("recording"));
}

function tick() {
  const sec = (Date.now() - app.startedAt) / 1000;
  els.timer.textContent = fmtTime(sec);
  if (sec >= app.maxMinutes * 60) stopRecording(true);
}

function stopRecording(auto = false) {
  if (!app.recorder || app.recorder.state === "inactive") return;
  app.autoStopped = auto;
  app.recorder.stop();
}

async function onRecorderStop() {
  const durationSec = (Date.now() - app.startedAt) / 1000;
  const mime = baseMime(app.recorder?.mimeType) || baseMime(app.chunks[0]?.type) || "audio/webm";
  const blob = new Blob(app.chunks, { type: mime });
  const auto = app.autoStopped;
  cleanupRecording();
  if (auto) toast(t("autoStopped"));
  if (!blob.size) {
    showError("errRecorder");
    showState("Idle");
    return;
  }
  await processAudio(blob, mime, durationSec);
}

function stopStream() {
  app.stream?.getTracks().forEach((tr) => tr.stop());
  app.stream = null;
}

function cleanupRecording() {
  clearInterval(app.timerId);
  stopWaveform();
  stopStream();
  releaseWakeLock();
  app.recorder = null;
  app.chunks = [];
}

async function requestWakeLock() {
  try {
    app.wakeLock = await navigator.wakeLock?.request("screen");
  } catch {
    app.wakeLock = null;
  }
}
function releaseWakeLock() {
  try {
    app.wakeLock?.release();
  } catch {
    /* ignore */
  }
  app.wakeLock = null;
}

// ------------------------------------------------------------------ Waveform
function startWaveform() {
  try {
    const Ctx = window.AudioContext || window.webkitAudioContext;
    app.audioCtx = new Ctx();
    const analyser = app.audioCtx.createAnalyser();
    analyser.fftSize = 512;
    app.audioCtx.createMediaStreamSource(app.stream).connect(analyser);
    const buf = new Uint8Array(analyser.fftSize);
    const ctx = els.canvas.getContext("2d");
    const color = getComputedStyle(document.documentElement).getPropertyValue("--primary").trim() || "#2563eb";
    const draw = () => {
      app.rafId = requestAnimationFrame(draw);
      analyser.getByteTimeDomainData(buf);
      const { width: w, height: h } = els.canvas;
      ctx.clearRect(0, 0, w, h);
      ctx.lineWidth = 2;
      ctx.strokeStyle = color;
      ctx.beginPath();
      for (let i = 0; i < buf.length; i++) {
        const x = (i / (buf.length - 1)) * w;
        const y = (buf[i] / 255) * h;
        i ? ctx.lineTo(x, y) : ctx.moveTo(x, y);
      }
      ctx.stroke();
    };
    draw();
  } catch {
    /* visualização é opcional */
  }
}

function stopWaveform() {
  cancelAnimationFrame(app.rafId);
  app.audioCtx?.close().catch(() => {});
  app.audioCtx = null;
}

// ------------------------------------------------------------------- Wiring
function hasAcceptedDisclosure() {
  try {
    return localStorage.getItem("uniscribe.disclosure.v1") === "1";
  } catch {
    return false;
  }
}

function withDisclosure(action) {
  if (hasAcceptedDisclosure()) return action();
  els.disclosure.hidden = false;
  $("disclosureAcceptBtn").focus();
  $("disclosureAcceptBtn").onclick = () => {
    try {
      localStorage.setItem("uniscribe.disclosure.v1", "1");
    } catch {
      /* ignore */
    }
    els.disclosure.hidden = true;
    action();
  };
}

function bind() {
  els.recordBtn.addEventListener("click", () => withDisclosure(startRecording));
  els.stopBtn.addEventListener("click", () => stopRecording(false));
  els.fileInput.addEventListener("change", () => {
    const file = els.fileInput.files?.[0];
    els.fileInput.value = "";
    if (!file) return;
    withDisclosure(() => {
      clearError();
      const mime = guessMime(file);
      if (!mime) return showError("errBadFile");
      if (file.size > MAX_AUDIO_BYTES) return showError("errTooLarge", { n: MAX_AUDIO_MB });
      processAudio(file, mime, 0);
    });
  });
  $("copyBtn").addEventListener("click", async () => {
    if (!app.current) return;
    if (await copyText(buildTxt(app.current))) {
      toast(t("copied"));
      announce(t("copied"));
    }
  });
  $("exportBtn").addEventListener("click", () => app.current && downloadTxt(app.current));
  $("newBtn").addEventListener("click", () => {
    app.current = null;
    clearError();
    showState("Idle");
  });
  els.clearHistoryBtn.addEventListener("click", async () => {
    if (!confirm(t("confirmClear"))) return;
    await clearItems();
    renderHistory();
  });
  $("langBtn").addEventListener("click", () => {
    setLang(getLang() === "en" ? "pt-BR" : "en");
    refreshTexts();
  });
  window.addEventListener("offline", () => showError("offline"));
  window.addEventListener("online", clearError);
  document.addEventListener("keydown", (ev) => {
    if (ev.key === "Escape" && app.recorder) stopRecording(false);
  });
  window.addEventListener("pagehide", () => {
    if (app.recorder) {
      app.recorder.onstop = null;
      try {
        app.recorder.stop();
      } catch {
        /* ignore */
      }
      cleanupRecording();
    }
  });
}

function init() {
  bind();
  refreshTexts();
  const configured = isConfigured();
  els.configBox.hidden = configured && recorderSupported();
  if (!configured) {
    els.recordBtn.disabled = true;
    $("fileInput").disabled = true;
    document.querySelector(".file-label").classList.add("disabled");
  } else {
    if (!recorderSupported()) els.recordBtn.disabled = true;
    // Aquece Firebase/Remote Config em segundo plano (limite e modelo).
    ensureFirebase().catch((e) => console.warn("Firebase init:", e));
  }
  if ("serviceWorker" in navigator && location.protocol === "https:") {
    navigator.serviceWorker.register("sw.js").catch(() => {});
  }
}

init();
