// ---------------------------------------------------------------------------
// CONFIGURAÇÃO FIREBASE (Web) / FIREBASE WEB CONFIG
//
// Os valores abaixo são PLACEHOLDERS. Substitua-os pelos valores do seu app web:
//   Firebase Console > Configurações do projeto > Seus apps > App da Web > "Config".
// A "apiKey" web do Firebase NÃO é um segredo (identifica o projeto); a proteção
// vem do Firebase App Check + restrições de referrer da chave no Google Cloud.
// Não existe chave do Gemini no cliente: o acesso passa pelo Firebase AI Logic.
//
// While any value still starts with "YOUR_", the app shows a friendly
// "not configured" message instead of calling Firebase.
// ---------------------------------------------------------------------------
export const firebaseConfig = {
  apiKey: "YOUR_FIREBASE_WEB_API_KEY",
  authDomain: "YOUR_PROJECT_ID.firebaseapp.com",
  projectId: "YOUR_PROJECT_ID",
  storageBucket: "YOUR_PROJECT_ID.firebasestorage.app",
  messagingSenderId: "YOUR_SENDER_ID",
  appId: "YOUR_WEB_APP_ID",
};

// Chave de site do reCAPTCHA Enterprise usada pelo App Check.
// Console > App Check > Apps > Web > reCAPTCHA Enterprise.
export const recaptchaEnterpriseSiteKey = "YOUR_RECAPTCHA_ENTERPRISE_SITE_KEY";

// Somente desenvolvimento: em localhost ativa o provedor de debug do App Check
// (registre o token impresso no console em App Check > Gerenciar tokens de debug).
export const enableAppCheckDebugOnLocalhost = true;

// Padrões usados se o Remote Config não puder ser buscado (ver docs/ai-contract.md).
export const remoteConfigDefaults = {
  gemini_model: "gemini-2.5-flash",
  max_recording_minutes: 60,
};

export function isConfigured() {
  const values = [...Object.values(firebaseConfig), recaptchaEnterpriseSiteKey];
  return values.every((v) => typeof v === "string" && v && !v.includes("YOUR_"));
}
