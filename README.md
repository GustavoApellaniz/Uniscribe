# UniScribe

**Turn lectures into structured study notes.**

UniScribe records a lecture, sends the audio to Google Gemini, and returns a title, a full transcript, a structured summary, and key points. It ships as a native Android app and a static web app (PWA). Both talk to Gemini directly through Firebase AI Logic, so there is no server of our own and no API key in either client.

> **Project status:** code complete. Remaining work: Firebase project setup, testing on physical devices, and the Google Play closed test (12 testers for 14 days). See [Limitations](#limitations).

## Features

- **Record or upload:** record a lecture with the microphone (Android keeps recording with the screen off), or on the web, record or pick an audio file.
- **Transcript and study notes:** each recording yields a title, a paragraph-based transcript, a structured Markdown summary, and 3 to 8 key points.
- **History:** past notes are kept on the device (Room on Android, IndexedDB in the browser).
- **Copy and export:** copy results or export them as UTF-8 `.txt` files. Android uses the system document picker (Storage Access Framework).
- **Recording limits:** the app stops automatically at the limit set in Remote Config (`max_recording_minutes`, default 60).
- **Remote configuration:** the Gemini model (`gemini_model`) can be changed without shipping a new app version.

## How It Works

```mermaid
flowchart LR
    A[Android app] -->|audio + prompt| F[Firebase AI Logic]
    W[Web app] -->|audio + prompt| F
    F -->|App Check token| AC[App Check<br/>Play Integrity / reCAPTCHA Enterprise]
    F --> G[Gemini Developer API]
    G -->|JSON: title, transcript,<br/>summary, keyPoints| F
    F --> A
    F --> W
    RC[Remote Config<br/>gemini_model, max_recording_minutes] -.-> A
    RC -.-> W
```

1. The client records audio (AAC/M4A on Android, `MediaRecorder` format on the web).
2. It sends one `generateContent` request with the audio and the prompt. The response is constrained to a JSON schema.
3. Firebase App Check attaches an attestation so that only the genuine app can call the model.
4. The client parses the JSON and shows the result. Android stores it in Room; the web app stores it in IndexedDB.

The exact prompt, JSON schema, audio settings, and TXT format are the binding contract in [`docs/ai-contract.md`](docs/ai-contract.md).

## Tech Stack

| Component | Technology |
|---|---|
| Android app | Kotlin, Jetpack Compose, Material 3, Navigation Compose |
| Android data and audio | Room, `MediaRecorder`, foreground service (`microphone` type) |
| Web app | Static HTML, CSS, and ES modules (no build step), PWA with service worker |
| Web data and audio | IndexedDB, `MediaRecorder` |
| AI | Gemini Developer API via Firebase AI Logic (free tier) |
| Security | Firebase App Check (Play Integrity on Android, reCAPTCHA Enterprise on the web) |
| Configuration | Firebase Remote Config |
| Hosting | Firebase Hosting |
| Android build | Gradle 9.9.2, AGP 9.5.1, Kotlin 2.4.21, KSP |
| Testing | Android unit tests and Lint, pytest (legacy backend and contract checks) |
| CI | GitHub Actions |

## Project Structure

```text
Uniscribe/
├── app/                        # Android app (Kotlin, Compose)
│   └── src/main/java/com/uniscribe/app/
│       ├── ai/                 # Gemini repository, prompt, response parser, TXT export
│       ├── audio/              # Recorder, recording controller, foreground service
│       ├── config/             # Remote Config keys and defaults
│       ├── data/               # Room history and preferences
│       └── ui/                 # ViewModels and Compose screens
├── frontend/                   # Static web app (PWA) for Firebase Hosting
├── uniscribe/                  # Legacy Python backend (experimentation only)
├── tests/                      # pytest suite (legacy backend and contract checks)
├── docs/                       # Contract, Android, frontend, backend, and release docs
├── playstore/                  # Store listing texts, graphics, release notes
├── .github/workflows/          # CI: Android, frontend, Python, Play release
├── firebase.json               # Hosting config and security headers
├── main.py                     # Legacy backend entry point
└── pyproject.toml              # Python project settings
```

## Getting Started

The apps need a Firebase project. Setup is done once; the detailed steps are in the docs.

### Firebase setup (summary)

1. **Create a Firebase project** and enable **AI Logic** with the **Gemini Developer API** backend. Do not put a Gemini key in the code.
2. **Remote Config:** create `gemini_model` (default `gemini-2.5-flash`) and `max_recording_minutes` (default `60`), then publish.
3. **App Check:** register the Android app with Play Integrity and the web app with reCAPTCHA Enterprise. Use the debug provider for local development. Enforce App Check for AI Logic once the builds work.
4. **Android:** add an Android app with package `com.uniscribe.app` and replace the placeholder `app/google-services.json` with your own file. The committed file only lets the project compile; AI calls fail with it.
5. **Web:** add a web app and copy its config into `frontend/firebase-config.js`. Update `.firebaserc` with your project ID.

Full instructions: [`docs/android.md`](docs/android.md) (Android, App Check, signing) and [`docs/frontend.md`](docs/frontend.md) (web).

### Run the web app locally

```bash
python -m http.server 3000 --directory frontend
```

Then open `http://localhost:3000`. Until `firebase-config.js` contains your configuration, the page reports that it is not configured.

### Open the Android app

Open the repository in Android Studio, let it create `local.properties`, and run the `app` configuration on a device or emulator.

## Building

Requirements: JDK 17 or newer (the Android Studio JBR works), the Android SDK, and Firebase setup as above.

```powershell
# Android debug checks and APK
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug

# Android release bundle (requires keystore.properties in the repo root)
.\gradlew.bat bundleRelease
```

On Linux or macOS, use `./gradlew` instead. Without `keystore.properties`, `bundleRelease` produces an unsigned AAB. The signing setup is described in [`docs/android.md`](docs/android.md).

Web deployment:

```bash
firebase login
firebase deploy --only hosting
```

The workflow `.github/workflows/frontend-ci.yml` can also deploy on push to `main` when the `FIREBASE_SERVICE_ACCOUNT` secret and the `FIREBASE_PROJECT_ID` variable are set.

## Testing

```bash
# Android unit tests and lint
.\gradlew.bat testDebugUnitTest lintDebug

# Python tests (legacy backend and contract checks)
python -m pytest -q
```

The Android unit tests and the Python tests do not call Gemini. Real end-to-end checks need a configured Firebase project and a physical device, which is still pending.

## Privacy

- **Audio goes to Google.** Each recording is sent to Gemini through Firebase for transcription and summarization. UniScribe has no server of its own and does not store audio.
- **Free tier.** The project uses the free Gemini Developer API tier. Under those terms, Google may use submitted content (audio and text) to improve its products, including through human review. The app shows this disclosure before the first recording.
- **Local history.** Results are stored only on the device (Android) or in the browser (web).
- **Do not record sensitive information** or other people's personal data without permission.

Read the [privacy policy](docs/privacy/privacy-policy.md) and [terms of service](docs/legal/terms-of-service.md) drafts. Both need legal review before publication.

## Release

Publishing to Google Play is covered step by step in [`docs/play-release.md`](docs/play-release.md): developer account, upload keystore, Play App Signing, App Check registration with the Play App Signing SHA-256, store listing, Data safety, and the closed test. For personal accounts created after 13 November 2023, the closed test needs at least 12 testers opted in for 14 consecutive days before production access can be requested.

The manual workflow `.github/workflows/play-release.yml` builds a signed AAB from repository secrets and uploads it as an artifact. It never publishes to Play.

## Limitations

- **Internet required.** Transcription and summaries need a network connection to Gemini.
- **Recording length.** Audio is sent inline in a single request (about 20 MB limit). Android records at about 32 kbps, so 60 minutes is roughly 14 MB; the default `max_recording_minutes` is set to stay under the limit. The web app caps uploads at about 14 MB.
- **Free-tier quotas.** Gemini free-tier rate and daily limits apply. The app shows a specific message when the quota is reached.
- **Not yet tested on devices.** The Android app and the web app have not been tested on physical devices or through the Play closed test.
- **Firebase setup is manual.** The repository contains placeholders; a real Firebase project, App Check registration, and Remote Config values are required before the apps work.
- **Legacy backend.** The Python backend in `uniscribe/` is kept for experimentation. Its ASR is a deterministic stub, and neither app uses it.

## Author

**Gustavo Fraga Apellaniz**

GitHub: [@GustavoApellaniz](https://github.com/GustavoApellaniz)

---

*UniScribe is a student-focused project exploring audio processing, AI-assisted summarization, and native Android development.*
