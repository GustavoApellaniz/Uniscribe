# UniScribe

**Turn lectures into structured study notes.**

UniScribe is an Android application project designed to help students record lectures, convert speech into text, filter obvious transcription noise, generate structured summaries, and export their notes as `.txt` files.

The project combines a native Android client with a Python backend and optional AI-powered summarization.

> **Project status: MVP in development.** The core workflow, backend interfaces, Android client, and automated tests are implemented. Production deployment still requires a real speech recognition provider, service configuration, device testing, and release preparation.

## Features

- **Lecture recording:** Capture lecture audio using the Android microphone.
- **Speech-to-text pipeline:** Process audio through an injectable Automatic Speech Recognition (ASR) provider.
- **Conservative text filtering:** Remove obvious filler words and redundant repetitions while preserving academic content.
- **Structured summaries:** Generate organized study notes using a local fallback or an optional Gemini integration.
- **Text export:** Copy or export summaries as UTF-8 `.txt` files.
- **Modular architecture:** Keep domain logic separate from infrastructure and external services.
- **Automated tests:** Test core workflows without requiring a microphone, real AI credentials, or external network access.

## How It Works

```text
Android Microphone
        |
        v
   Audio Recording
        |
        v
    Python Backend
        |
        v
 Speech Recognition (ASR)
        |
        v
  Conservative Filtering
        |
        v
   Summary Generation
   (Local or Gemini)
        |
        v
   Structured Results
        |
        v
   Copy / Export .txt
```

The backend also provides endpoints for processing existing transcripts and ordered audio chunks.

**Important:** The default ASR implementation is a deterministic stub for development and testing. It does not perform genuine speech recognition. A real ASR provider must be configured for actual lecture transcription.

## Tech Stack

| Component | Technology |
|---|---|
| Mobile application | Native Android |
| Audio recording | Android `MediaRecorder` |
| HTTP communication | `HttpURLConnection` |
| Backend | Python |
| Speech recognition | Injectable ASR adapter; optional local Whisper integration |
| AI summarization | Optional server-side Gemini integration |
| Local summarization | Deterministic extractive fallback |
| Testing | `pytest` and Android test tooling |
| CI | GitHub Actions |

## Project Structure

```text
UniScribe/
├── app/                       # Native Android application
├── uniscribe/
│   ├── domain/                # Models and use cases
│   ├── data/                  # Repository implementations
│   ├── services/              # Audio, ASR, filtering, summaries and export
│   └── backend.py             # HTTP backend
├── tests/                     # Python automated tests
├── frontend/                  # Optional static web client
├── docs/
│   ├── backend.md             # Backend architecture and API contracts
│   ├── android.md             # Android setup and limitations
│   ├── play-release.md        # Google Play release checklist
│   └── privacy/               # Privacy documentation drafts
├── .github/workflows/         # CI workflows
├── main.py                    # Backend entry point
└── requirements-dev.txt       # Python development dependencies
```

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/GustavoApellaniz/Uniscribe.git
cd Uniscribe
```

### 2. Set up the Python backend

Create and activate a virtual environment.

**Linux / macOS**

```bash
python -m venv .venv
source .venv/bin/activate
```

**Windows PowerShell**

```powershell
python -m venv .venv
.venv\Scripts\Activate.ps1
```

Install the development dependencies:

```bash
python -m pip install -r requirements-dev.txt
```

### 3. Run the tests

```bash
PYTHONPATH=. python -m pytest -q
```

On Windows PowerShell, use:

```powershell
$env:PYTHONPATH = "."
python -m pytest -q
```

### 4. Start the backend

```bash
PYTHONPATH=. python main.py
```

The backend listens on `127.0.0.1:8080` by default.

The default configuration is intended for local development. Configure a real ASR provider and any required service credentials before using the application for actual lecture transcription.

For detailed instructions, see [`docs/backend.md`](docs/backend.md).

## Android Development

The mobile client uses native Android Views and `MediaRecorder`.

Requirements:

- Android Studio or a compatible Android development environment.
- JDK 17.
- Android SDK and the required Gradle dependencies.
- A running backend with a compatible audio-processing endpoint.

Build a debug APK with a custom backend URL:

```bash
./gradlew assembleDebug \
  -PUNISCRIBE_TRANSCRIPTION_URL=http://10.0.2.2:8080/v1/process-audio
```

The address `10.0.2.2` allows the Android emulator to reach the development machine's localhost.

For a remote backend, configure an HTTPS endpoint. The debug configuration may permit local HTTP for development, but release builds should use secure transport.

See [`docs/android.md`](docs/android.md) for more information.

## Backend API

The backend exposes HTTP endpoints for the main processing workflows:

| Endpoint | Purpose |
|---|---|
| `GET /health` | Check backend availability |
| `POST /v1/process-audio` | Process an uploaded audio file |
| `POST /v1/process-chunks` | Process ordered audio chunks |
| `POST /v1/process-transcript` | Process an existing transcript |

Audio uploads support multipart requests, with JSON/Base64 also available for integrations. The default audio payload limit is 25 MiB.

The exact request and response formats are documented in [`docs/backend.md`](docs/backend.md).

## Testing and Quality

The Python test suite covers:

- Domain models and use cases.
- Conservative transcription filtering.
- Injected transcription providers.
- Summary generation.
- Repository and persistence behavior.
- Text export.
- Gemini integration using a fake transport.
- HTTP API behavior.

The tests are designed to run without a physical microphone, heavyweight speech-recognition models, real API credentials, or external network requests.

The Python CI workflow runs the automated test suite through GitHub Actions.

For Android verification, run:

```bash
./gradlew test
./gradlew lint
./gradlew assembleDebug
```

## Security and Privacy

UniScribe is designed to keep external AI credentials on the backend rather than inside the Android application.

- **Never embed `GEMINI_API_KEY` in the APK or client-side code.**
- Use HTTPS for remote backend communication.
- Configure authentication before exposing the backend beyond localhost.
- Request microphone permission in context and explain why recording is needed.
- Review audio retention, temporary-file cleanup, and transcript storage before deployment.
- Publish an accurate privacy policy and complete Google Play Data safety disclosures before release.

The current MVP uses in-memory storage by default. Production deployment requires a deliberate decision about persistence, encryption, retention, authentication, and deletion of user data.

Read the [Google Play release checklist](docs/play-release.md) and the [privacy documentation](docs/privacy/privacy-policy.md) before preparing a release.

## Current Limitations

The project is still under development. In particular:

- The default ASR stub does not transcribe real audio.
- A production ASR provider must be configured and tested.
- The Android client records the lecture and processes it after recording stops; incremental chunk transmission is not yet implemented in the native client.
- The default in-memory repository does not provide durable storage.
- Production authentication, deployment, and retention policies require additional configuration.
- Google Play publication, release signing, and legal review are not completed.

These limitations are documented to distinguish the implemented MVP from planned production functionality.

## Roadmap

- [ ] Configure and validate a real ASR provider.
- [ ] Test the complete recording-to-summary workflow on physical Android devices.
- [ ] Improve error handling, timeouts, and offline behavior.
- [ ] Define secure persistence and data-retention policies.
- [ ] Complete production authentication and deployment configuration.
- [ ] Review privacy disclosures and release requirements.
- [ ] Prepare and validate a signed Android release.

## Documentation

- [Backend architecture and API](docs/backend.md)
- [Android development](docs/android.md)
- [Google Play release checklist](docs/play-release.md)
- [Privacy policy draft](docs/privacy/privacy-policy.md)

## Author

**Gustavo Fraga Apellaniz**

GitHub: [@GustavoApellaniz](https://github.com/GustavoApellaniz)

---

*UniScribe is a student-focused project exploring audio processing, speech recognition, AI-assisted summarization, and native Android development.*
