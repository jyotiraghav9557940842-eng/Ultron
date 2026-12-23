# AJ ULTRON — Native Android AI Voice Assistant

> "I am AJ ULTRON. Mujhe AJ Sir ne banaya hai."

- **App Name:** AJ ULTRON
- **Application ID:** `com.aj.ultron`
- **Creator:** AJ Sir
- **Tech Stack:** Kotlin 2.1.0 • Jetpack Compose (Material 3) • Min SDK 26 • Target SDK 35 • JVM 17 • Coroutines • OkHttp WebSocket • Gson • AndroidX Security Crypto (`1.1.0`) • Vosk Android (`0.3.75`) + JNA (`5.18.1`)

## Key Features

1. **Interactive 3D-Style Futuristic AI Core** (`ui/orb/UltronAiCore.kt`)
   - Built with Jetpack Compose `Canvas` (no static images)
   - Deep black (`#05070B`), dark navy (`#0A1220`), electric cyan (`#00E5FF`), ultraviolet (`#8055FF`), ice white (`#EAFBFF`)
   - 3D wireframe meridians, dual counter-rotating HUD arcs, depth-sorted orbital particles, radial spectrum equalizer bars
   - Reacts smoothly to `SYSTEM ONLINE`, `STANDBY`, `CONNECTING`, `LISTENING`, `THINKING`, `SPEAKING`, and `CONNECTION FAILED`

2. **Real-Time Gemini Live Voice Integration** (`live/GeminiLiveClient.kt`)
   - WebSocket endpoint: `wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent`
   - Default model: `gemini-4-live` (free-tier compatible), switchable to `gemini-live-1` (GA) in Settings
   - 16 kHz mono PCM microphone input with hardware `AcousticEchoCanceler`, `NoiseSuppressor`, `AutomaticGainControl`
   - 24 kHz mono PCM streaming `AudioTrack` output with instant barge-in interruption
   - Real-time input/output audio transcriptions, tool calling (`functionDeclarations` / `toolResponse`), silence timeout, safe exponential backoff reconnect
   - Encrypted API key storage via `EncryptedSharedPreferences` + Android Keystore (never hardcoded or logged)

3. **8 Prebuilt Voices with Live Preview & Switching**
   - `Aoede`, `Charon`, `Kore` (default), `Fenrir`, `Puck`, `Leda`, `Orus`, `Zephyr`
   - Real Gemini Live audio preview + instant voice switching mid-conversation with recent context preserved

4. **Offline Wake Word Detection (Vosk)** (`wake/VoskWakeWordEngine.kt`)
   - Trigger phrases: **Hey Ultron**, **OK Ultron**, **Ultron**
   - Strictly fires on finalized results (`onResult` / `onFinalResult`), never partial results
   - Single-owner microphone mutex (`AudioOwnershipManager`) guarantees Vosk and `AudioRecord` never conflict
   - Supports either bundled `app/src/main/assets/model-en-us` OR in-app one-tap download of `vosk-model-small-en-us-0.15` (~40 MB)

5. **Real Android Phone Control + Safety Guard** (`tools/`, `ai/SensitiveAppGuard.kt`)
   - Apps (YouTube, Instagram, Chrome, Settings, WhatsApp, any installed launcher app)
   - Contacts search & Calling (explicit confirmation dialog before `ACTION_CALL`)
   - Messaging (prepare SMS/WhatsApp draft; explicit confirmation dialog before `SmsManager.sendTextMessage`)
   - Media controls (play/pause/resume/next/previous/volume)
   - Device controls (flashlight torch, Wi-Fi, Bluetooth, Display, Sound, Notifications, Battery settings)
   - Productivity (alarms, timers, date/time, calendar events with confirmation, open websites, web search)
   - Guarded `AccessibilityService` with hard blocklist for banking, UPI, payment, wallet, authenticator, and password-manager apps; never reads or types passwords, PINs, OTPs, CVVs, or card numbers

6. **Settings & Phone Control Transparency**
   - Full 9-section Settings UI + dedicated Phone Control / Accessibility screen + local privacy-controlled Conversation History viewer

## Building the Debug APK

### Option 1: Android Studio (Recommended)
1. Open the `AJUltron/` folder in Android Studio (Ladybug / Meerkat or newer with JDK 17).
2. Let Gradle sync download dependencies.
3. Optional: place an extracted `vosk-model-small-en-us-0.15` folder at `app/src/main/assets/model-en-us/` to bundle the offline wake model directly inside the APK (otherwise download it in-app from **Settings → Offline Wake Word**).
4. Run **Build → Build APK(s)** or execute:
   ```bash
   ./gradlew :app:assembleDebug
   ```

### Option 2: GitHub Actions (Zero Local SDK Needed)
This project includes `.github/workflows/build-apk.yml`. Push this folder to a GitHub repository and the workflow will automatically build and upload `AJ-ULTRON-debug-apk` as a downloadable artifact.

## Project Structure
```
app/src/main/java/com/aj/ultron/
├── UltronApp.kt
├── MainActivity.kt
├── ai/          (UltronSystemPrompt, UltronToolDefinitions, SensitiveAppGuard)
├── audio/       (AudioOwnershipManager, PcmAudioRecorder, PcmAudioPlayer, VoicePreviewPlayer)
├── data/        (Models, SecureStorage, PreferencesRepository)
├── live/        (GeminiLiveModels, GeminiLiveClient)
├── permissions/ (PermissionManager)
├── service/     (UltronSessionController, UltronForegroundService)
├── tools/       (AppLauncherTool, CommunicationTool, MediaControlTool, DeviceControlTool,
│                 ProductivityTool, UltronAccessibilityService, PhoneToolExecutor)
├── wake/        (VoskWakeWordEngine)
└── ui/
    ├── components/ (FuturisticComponents)
    ├── home/       (HomeScreen)
    ├── orb/        (UltronAiCore)
    ├── settings/   (SettingsScreen, PhoneControlScreen, HistoryScreen)
    └── theme/      (Color, Type, Theme)
```
