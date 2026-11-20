# Android app

Native Android app (Kotlin, Jetpack Compose, Material 3). The user records a
lecture, the app sends the audio to Gemini through **Firebase AI Logic**
(Gemini Developer API) and shows transcript, summary and key points. History is
stored locally (Room); results can be copied, shared or exported as `.txt`.
There is no backend and no API key in the app: see `docs/ai-contract.md`
(binding contract for prompt, JSON schema, TXT format and Remote Config keys).

## Stack and versions

| Component | Version |
|---|---|
| Gradle wrapper | 9.9.2 |
| Android Gradle Plugin | 9.5.1 (built-in Kotlin) |
| Kotlin / Compose compiler plugin | 2.4.21 |
| KSP (Room) | 2.3.14 |
| compileSdk / targetSdk / minSdk | 37 / 36 / 26 |
| Firebase BoM | 35.2.0 |
| Compose BoM | 2026.11.01 |
| JDK | 17+ (CI uses Temurin 21; local builds also work on JDK 25) |

Google Play requires new apps and updates to target API 36 from 2026-08-31.
Versions live in `gradle/libs.versions.toml`.

## Architecture

- `MainActivity`: single activity, Navigation Compose (Record, Processing,
  Result, History).
- `ui/RecordViewModel`: state machine Idle, Recording, Processing, Failed, Done
  (StateFlow + coroutines). Audio is deleted after successful processing and is
  kept on retryable failures until the user retries or discards it.
- `audio/`: `CacheAudioRecorder` (MediaRecorder, mono AAC 16 kHz ~32 kbps,
  cache dir), `RecordingController` (app-wide engine and timer) and
  `RecordingService` (foreground service of type `microphone`, so recording
  continues with the screen off; Android 13+ asks for `POST_NOTIFICATIONS`).
- `ai/`: `FirebaseTranscriptionRepository` (structured output via
  `responseSchema`), `ResponseParser`, `TxtExporter`, error mapping.
- `config/`: Remote Config (`gemini_model`, `max_recording_minutes`), defaults
  from the contract; falls back to defaults when offline.
- `data/`: Room history database and first-run preferences.
- First run: a disclosure dialog (text fixed by the contract: audio goes to
  Google Gemini, free tier, Google may use content to improve products,
  including human review) is shown before `RECORD_AUDIO` is requested. It can be
  re-read from the info icon on the Record screen, which also links to the
  privacy policy.

## Firebase setup (required before a real build)

1. Create a Firebase project and add an Android app with package
   `com.uniscribe.app` (change `applicationId` in `app/build.gradle.kts` first
   if you want a different one; it cannot be changed after publishing).
2. Download `google-services.json` and replace `app/google-services.json`.
   The committed file is a **placeholder** (`project_id`
   `uniscribe-placeholder`) that only lets the project compile; AI calls fail
   with it. Do not commit your real file if the repository is public and you
   treat it as private (it contains no secrets, but the API key should be
   restricted).
3. In Firebase console, open **AI Logic** and enable the **Gemini Developer
   API**. Restrict the generated API key to the Android app and the
   Firebase AI Logic / Firebase Installations / Remote Config APIs.
4. **Remote Config**: create `gemini_model` (string, `gemini-2.5-flash`) and
   `max_recording_minutes` (number, `60`) and publish. The app has the same
   defaults built in.

## App Check

- **Release**: Play Integrity. In Firebase console, App Check, register the
  Android app with the Play Integrity provider, link the Google Cloud project
  in Play Console (Test and release, App integrity), and register the
  **SHA-256** fingerprints of both the upload key and the **Play App Signing**
  key (Play Console, App integrity) under Project settings, Your apps. Enforce
  App Check for **Firebase AI Logic** once the release build works.
- **Debug**: debug builds use the App Check debug provider. Run the app, filter
  Logcat for `DebugAppCheckProvider`, copy the printed debug token and add it
  under App Check, Apps, Manage debug tokens. Without it, debug requests fail
  with a 403 / App Check error once enforcement is on.

## Build and verify

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
.\gradlew.bat bundleRelease
```

`local.properties` with `sdk.dir=...` is required locally (gitignored; Android
Studio creates it). Without a keystore, `bundleRelease` produces an unsigned AAB.

## Release signing and Play upload

1. Create an upload keystore (keep it and its passwords safe, never commit):
   `keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000`
2. Create `keystore.properties` in the repo root (gitignored):

   ```
   storeFile=upload.jks
   storePassword=...
   keyAlias=upload
   keyPassword=...
   ```

   `storeFile` is resolved relative to the repo root.
3. `.\gradlew.bat bundleRelease` writes
   `app/build/outputs/bundle/release/app-release.aab`. R8 and resource
   shrinking are enabled; upload `mapping.txt` (printed in the same build
   output folder `app/build/outputs/mapping/release/`) to Play Console.
4. Enrol in Play App Signing and upload the AAB manually.

### GitHub Actions

- `android-ci.yml`: JDK 21, runs `testDebugUnitTest lintDebug assembleDebug`.
- `play-release.yml` (manual): builds a signed AAB from the secrets
  `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` and the
  optional `GOOGLE_SERVICES_JSON_BASE64`, then uploads it (and `mapping.txt`) as
  an artifact. It never publishes to Play.

## Error handling

The UI distinguishes: no network, timeout, quota/free-tier limit, App Check
failure, no intelligible speech, file too large (inline limit; 60 min at
32 kbps is about 14.4 MB), invalid model answer and recorder failure. Retryable
errors keep the audio and offer "Try again".

## Notes

- `allowBackup` is off and cleartext traffic is disallowed.
- Crashlytics is intentionally not included (extra plugin and console setup).
- The previous Python backend flow (`HttpTranscriptionService`,
  `UNISCRIBE_TRANSCRIPTION_URL`) was removed.
