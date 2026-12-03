# Echo

**Echo** is a calm, monochrome, privacy-first personal second-brain app for Android built with **Kotlin** and **Jetpack Compose**.

All notes, tasks, events, photos, voice recordings, and reminders stay strictly on your device. When AI features are enabled, only the necessary text is sent to Groq to categorize memories or answer questions—never audio files or photos.

---

## Key Features

### 1. Home — Calm Daily Workspace
- **Time-of-day greeting** (`GOOD MORNING` / `GOOD AFTERNOON` / `GOOD EVENING` / `GOOD NIGHT`) with personalized `"Hey, [Name]"`.
- **Breathing Glass Orb & Quick AI Ask:** Tap the monochrome figure orb or **Ask Echo AI** pill to jump straight into the Chat page. Typing a question in the bottom capture bar also routes directly into Chat.
- **Daily Hydration Tracker:** Interactive `0/8 glasses` pill with an animated circular progress ring—tap to log a glass with haptic feedback, long-press to reset. Automatically resets each day.
- **Pinned Strip:** Pinned memories appear in a quick horizontal strip at the top of Home.
- **Today Card:** Active tasks and upcoming events with one-tap completion, swipe-to-complete, and per-task bell icons to schedule or adjust reminder notifications right from Home.
- **Floating Capture Bar:**
  - **Quick Text Capture:** Saves immediately to Room and opens an **"AI suggests: [Category]"** sheet to confirm or adjust category, memory type (`Text`, `Task`, `Event`), and reminder time.
  - **`+` Detailed Memory & Photo Picker:** Create structured notes/tasks/events with custom reminders or attach photos via the Android system Photo Picker (no storage permission required).
  - **Mic (Voice Note Recorder):** Live amplitude waveform and timer; saves `.m4a` (AAC) recordings locally in app-private storage with zero transcription or cloud upload.
- **Android Share Sheet Support:** Share text or images from any app directly into Echo's capture and AI suggestion flow.

### 2. Chat — Dedicated AI Assistant Page
- **Multi-turn Conversations:** Dedicated **Chat** tab powered by Groq (`openai/gpt-oss-20b`), grounded in your top 20 relevant saved memories plus live today status (date/time, active tasks, and daily water count).
- **Real-time Streaming & Fallbacks:** Streams responses via SSE with a thinking indicator, clean error banners with retry, and an automatic local keyword search fallback when AI is switched off or unconfigured.
- **Starter Prompts & Actions:** Tap starter prompts when starting a thread, copy replies, save any reply directly as a memory, or start a **New chat** anytime.

### 3. Categories & Global Search
- **2-Column Frosted Grid:** Starter categories (**Events & tasks**, **Ideas & thoughts**, **Work & study**, **Personal**) plus custom categories with a line-icon picker.
- **Global Search & Type Filters:** Search across all memories and filter by `All`, `Tasks`, `Events`, `Notes`, or `Voice`.
- **Category Management & Transactional Undo:** Edit or delete categories (high-friction delete confirmation requires typing the exact category name and displays the exact memory count), paired with a one-tap **Undo** snackbar that restores the category, its memories, and active reminders in a single transaction.
- **Single-Category Reassignment:** Open any category to browse its memories and move items between categories.

### 4. Completed Archive
- **Grouped Collapsible Sections:** Completed tasks and events organized cleanly by category.
- **Task vs. Event Rules:** Completed **Tasks** support one-tap **Restore**; completed **Events** remain as permanent history. Completing any item automatically cancels its reminder alarm.

### 5. Memory Detail & Media
- Read or edit title, body, category, importance score, and memory type.
- **Voice Playback:** Built-in scrubber player for `.m4a` voice memories.
- **Photo Preview:** Displays attached images from the Photo Picker or Share Sheet.
- **Pin, Copy & Share:** Pin important memories to Home, copy text to clipboard, or share via the Android Share Sheet.
- **Custom Reminders:** Quick presets (`In 30m`, `In 2h`, `Tomorrow`) or a two-step monochrome Date & Time Picker.

### 6. Local Notifications
- **Task & Event Reminders:** Scheduled locally via `AlarmManager` on a high-priority notification channel (`echo_reminders`), with automatic rescheduling after device reboot (`BOOT_COMPLETED`).
- **Water Reminders:** Periodic daytime hydration notifications (`8 AM – 10 PM`, configurable `Every 1h / 2h / 3h`) via `WorkManager`, featuring an inline **"Log glass"** notification action button.
- **Least-Privilege Permissions:** `RECORD_AUDIO` is requested only when tapping the mic; `POST_NOTIFICATIONS` (Android 13+) is requested only for reminders; Photo Picker requires zero storage permissions.

### 7. Settings, Encrypted Backup & Master Delete
- **Display Name & AI Toggle:** Switch AI on/off anytime (when off, zero network requests are made) and test your Groq connection with one tap (**Test AI**).
- **Reduced Glass Mode:** Toggle between live `RenderEffect` backdrop blur (Android 12+ via Haze) and translucent monochrome fallback panels.
- **Local Encrypted Backup:** Export and restore all categories, memories, and reminders as an **AES-256-GCM + PBKDF2-HMAC-SHA256** encrypted `.echobak` archive protected by your passphrase.
- **Master Delete All Memories:** Permanently erase all saved memories, active reminders, and local voice files (requiring typed `DELETE` confirmation) while keeping categories intact.

---

## Tech Stack & Architecture

- **UI:** Jetpack Compose, Material 3 (monochrome tokens only), custom 1.5dp thin-stroke `ImageVector` icon set, bundled `Inter Tight` variable font, adaptive phone floating `GlassTabBar` & tablet `GlassNavigationRail`, `BackHandler` hierarchy, and `imePadding()` keyboard adjustments.
- **Architecture:** Single-activity MVVM with `StateFlow` and manual dependency injection (`EchoContainer`).
- **Persistence:** Room SQLite (`CategoryEntity`, `MemoryEntity`, `ReminderEntity`, `MIGRATION_1_2`) + Preferences DataStore (`EchoPreferences`).
- **AI & Networking:** OkHttp + `kotlinx.serialization` against Groq's OpenAI-compatible API (`GET /models`, `POST /chat/completions` with JSON mode & SSE streaming).
- **Background & Alarms:** WorkManager (`WaterReminderWorker`), `AlarmManager` (`ReminderScheduler`), and `BootCompletedReceiver`.

### Package Layout
```text
com.echo.app
├── core        # Monochrome design tokens, Inter Tight theme, 1.5dp line icons, date/time & placement utils
├── data        # Room database/DAOs/migrations, DataStore prefs, GroqAiService, local reminders, encrypted backup
├── ui          # Reusable Liquid Glass components (GlassCard, GlassTabBar, AiCaptureBar, CategoryCard, dialogs)
└── features    # Onboarding, Home, Chat, Categories, Completed, Memory Detail, Voice Recorder, Settings
```

---

## Setup & Building

1. Clone the repository:
   ```bash
   git clone https://github.com/vikrambommanvb/ECHO.git
   cd ECHO
   ```
2. Copy `local.properties.example` to `local.properties` (gitignored) and add your Android SDK path and Groq API key:
   ```properties
   sdk.dir=/Users/yourname/Library/Android/sdk
   GROQ_API_KEY=your_groq_api_key_here
   ```
   *(If `GROQ_API_KEY` is omitted, Echo displays `"AI is not set up yet"` and all local capture, voice, photo, backup, and reminder features remain fully functional.)*
3. Run unit tests and build the debug APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`

### Changing the Groq Model
The active model ID is defined in one constant:
- `GroqAiService.AI_MODEL_NAME` in `app/src/main/java/com/echo/app/data/ai/GroqAiService.kt` (currently `"openai/gpt-oss-20b"`, verified on first use via `GET https://api.groq.com/openai/v1/models`).

---

## Before Publishing

An API key compiled into an Android client (`BuildConfig` or resources) can be extracted from the APK. Before distributing Echo publicly or releasing on Google Play, move Groq API calls behind a small backend/proxy service you control and authenticate requests there rather than shipping a provider key inside the app.
