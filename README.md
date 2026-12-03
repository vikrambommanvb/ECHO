# Echo

A calm, monochrome, privacy-first personal second-brain app for Android built with Kotlin + Jetpack Compose.

## Architecture
- `com.echo.app.core` — Design tokens (`EchoTokens.kt`), typography & theme (`EchoTheme.kt`), 1.5dp thin-stroke line icons (`EchoIcons.kt`), date/time & spherical placement utilities.
- `com.echo.app.data` — Room SQLite database (`CategoryEntity`, `MemoryEntity`, `ReminderEntity`), DataStore Preferences (`EchoPreferences`), local `ReminderScheduler` + `WaterReminderScheduler`, `EchoRepository`, `LocalEncryptedBackupService`, and `GroqAiService`.
- `com.echo.app.ui.components` — Reusable monochrome glass components (`GlassCard`, `GlassTabBar`, `GlassNavigationRail`, `PillButton`, `AiCaptureBar`, `CategoryCard`, `ReminderDateTimeDialog`, `VoiceRecorderSheet`).
- `com.echo.app.features` — Onboarding, Home (capture, instant Q&A, Today tasks & reminders, hydration notifications), Categories, Completed, Memory Detail, Voice Recorder, and Settings.

## Setup & Groq API Key
1. Open `local.properties` (already listed in `.gitignore`).
2. Add your Groq key:
   ```properties
   GROQ_API_KEY=your_groq_key_here
   ```
   Alternatively, export `GROQ_API_KEY` in your build environment.
3. Build & run tests:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

If `GROQ_API_KEY` is omitted, Echo shows `"AI is not set up yet"` and all local capture, voice recording, photo attachments, reminders, and 3D hologram features continue to work normally.

### Changing the Groq Model
The active model ID is defined in a single constant:
- `GroqAiService.AI_MODEL_NAME` in `app/src/main/java/com/echo/app/data/ai/GroqAiService.kt` (currently `"openai/gpt-oss-20b"`, verified via `GET https://api.groq.com/openai/v1/models`).

## Before publishing
**Important security notice:** An API key compiled into an Android app (`BuildConfig` or resources) can be extracted from the APK. Before releasing Echo on Google Play or distributing it publicly, move all Groq API calls behind a small backend/proxy service you control and authenticate user sessions there rather than embedding a raw provider key in the client app.
