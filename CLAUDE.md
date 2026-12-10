# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```bash
# Android (JDK 17+; CI uses JDK 21 with platforms;android-37.1 and build-tools 36.0.0)
./gradlew testDebugUnitTest lintDebug assembleDebug
./gradlew testDebugUnitTest --tests "com.uniscribe.app.ai.ResponseParserTest"   # single test class
./gradlew bundleRelease          # unsigned AAB unless keystore.properties exists in the repo root

# Python (legacy backend + contract tests for Android and web)
pip install -r requirements-dev.txt
python -m pytest -q
python -m pytest tests/test_frontend_contract.py -q           # what frontend CI runs
python -m pytest tests/test_services.py::test_name -q         # single test

# Web app (static, no build step)
python -m http.server 3000 --directory frontend
firebase deploy --only hosting
```

Frontend CI also syntax-checks every `frontend/*.js` with `node --check` (after copying to `.mjs`).
Python CI runs `python -m compileall -q uniscribe tests main.py` before pytest.

## Architecture

There is **no server**. Two independent clients call Gemini directly through **Firebase AI Logic**
(Gemini Developer API backend), protected by **Firebase App Check** (Play Integrity on Android,
reCAPTCHA Enterprise on the web). **Remote Config** supplies `gemini_model` and
`max_recording_minutes`. Each recording is one `generateContent` call with inline audio
(~20 MB request limit, which is why recording length is capped) and a JSON response schema
`{title, transcript, summary, keyPoints}`.

`docs/ai-contract.md` is the **binding contract** (prompt text, JSON schema, audio settings, TXT export
format). The prompt and schema are duplicated in `app/.../ai/GeminiPrompt.kt` and `frontend/app.js`;
any change must be made in the doc and both clients. `tests/test_frontend_contract.py` checks parts of
this (schema keys, the literal "Responda somente no JSON do schema.", no `innerHTML`, App Check
provider).

- **Android** (`app/`, package `com.uniscribe.app`, Kotlin + Compose, minSdk 26, targetSdk 36):
  `audio/` (MediaRecorder AAC 16 kHz ~32 kbps, foreground service of type `microphone`,
  `RecordingController`), `ai/` (`TranscriptionRepository` interface with the Firebase
  implementation, `ResponseParser`, `TxtExporter`), `data/` (Room history, preferences), `ui/`
  (ViewModels + screens Record -> Processing -> Result, History). App Check setup differs per build
  type: `src/debug/` uses the debug provider, `src/release/` uses Play Integrity. Dependency
  versions live in `gradle/libs.versions.toml`. Strings exist in `values/` (EN) and
  `values-pt-rBR/`; keep both in sync.
- **Web** (`frontend/`): plain ES modules, Firebase SDK loaded dynamically from the gstatic CDN,
  history in IndexedDB (`db.js`), translations in `i18n.js`, PWA service worker `sw.js`. Adding a
  static file means adding it to `ASSETS` in `sw.js` (and bumping `CACHE`), and to `REQUIRED` in
  the frontend contract test if it is essential. `firebase.json` sets the CSP and
  `Permissions-Policy` headers that tests assert.
- **Legacy Python backend** (`uniscribe/`, `main.py`): clean-architecture experiment
  (`domain/` models and use cases, `services/` ASR, filtering, summarization, Gemini, `data/`
  repositories, `backend.py` HTTP server). Neither app uses it; its ASR is a deterministic stub.

## Constraints enforced by tests

- No Gemini API key anywhere in clients (`AIza...`, `GEMINI_API_KEY` patterns are scanned in
  `app/src` and `frontend/`).
- `app/google-services.json` and `frontend/firebase-config.js` are **placeholders** and must stay
  so (`firebase-config.js` must keep `YOUR_` values and `isConfigured`).
- Both Android string files must keep the Google data-use disclosure ("improve its products" /
  "melhorar seus produtos"); `privacy.html` and `terms.html` must keep the author name and the
  `CONTACT_EMAIL` placeholder.
- targetSdk must stay >= 36.

## Notes

- Most docs (`docs/`, comments in web code) are in Portuguese.
- `.github/workflows/play-release.yml` is manual and only builds a signed AAB artifact; it never
  publishes to Play. Signing secrets go in `keystore.properties` and `*.jks` files (gitignored).
- `Prompt Uniscribe.txt` and `what` are stray notes, not project instructions.
