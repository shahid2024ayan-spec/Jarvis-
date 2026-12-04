# Open Jarvis

An Android-native personal assistant project built with Kotlin and Jetpack Compose. Target: Android 11+ (API 30), suitable for development and use from an Android phone.

## Implemented in the current source

- Compose dashboard, AI chat screen, provider configuration and voice-chat entry; Urdu-Pakistan speech recognition and text-to-speech, with explicit Stop listening / Stop speaking controls.
- OpenAI-compatible Chat Completions client; endpoint, model ID and API key are configurable.
- Active API credentials, named provider profiles, recent conversation, and user-managed memory notes encrypted with an Android Keystore AES-GCM key; settings include profile deletion and removal of the active credential.
- Offline command router: date/time, battery, device/API information, general and Wi-Fi/Bluetooth/display/sound/location/notification/installed-app settings, camera, Calendar, Calendar event form, browser, Maps search, and supported app launch shortcuts (YouTube, WhatsApp, Gmail, Chrome). A matching offline Study Mode command provides Roman Urdu/English study prompts.
- Personal task list with local persistence, completion/deletion actions, date/time reminder picker, scheduled Android alarm notifications, and reminder cancellation on task completion/deletion.
- User-controlled clear-chat action removes the encrypted local conversation history and resets the visible chat session.
- Chat memory commands: `remember: ...` / `yaad rakhna: ...` save user-approved notes encrypted; `forget: ...` / `bhool jao: ...` remove an exact matching note. Memory is user-controlled and can be cleared from the Memory screen.
- Notification listener requiring the user to grant Android Notification Access. Current implementation records notification count, package name and timestamp only; it intentionally does not persist notification text.
- On-device printed-text OCR for user-selected images using ML Kit Latin recognition. This does not currently promise Urdu handwriting recognition.
- Local PDF reader using Android PdfRenderer and the system document picker, with page navigation. The current page can also be OCR-scanned with ML Kit and copied to the clipboard; PDF rendering and OCR are performed locally.
- User-started draggable floating Jarvis bubble using Android overlay permission and a foreground service notification. Tap the bubble to reopen the app; use Stop in its persistent notification to remove it. The bubble does not secretly listen to the microphone.
- Local daily briefing command (`daily briefing` / `aaj ka briefing`) combines date, time, battery state and locally stored task/reminder counts without uploading device data.
- Web search voice/text shortcuts (`search web ...`, `web search ...`, `google ...`) open the requested query in the browser; this is browser handoff, not an in-app web research engine.
- Optional Termux RUN_COMMAND bridge. The user explicitly enters and starts each command; Termux permissions and `allow-external-apps=true` are required. Jarvis does not silently run scripts or read Termux files.
- Local llama.cpp endpoint preset (`http://127.0.0.1:8080/v1`) for users who install llama.cpp and a compatible GGUF model in Termux. The app does not bundle the model; offline chat works only while the local server is running and a compatible model has been installed.
- Optional Android biometric/device-credential lock at app launch and when returning to the foreground after the app has been backgrounded. Android owns the biometric prompt; Jarvis does not store biometric templates. Physical-device lifecycle behavior still needs testing.
- User-created custom skills map a phrase/name to an existing supported local Jarvis command. Each skill is run manually from its screen after a confirmation dialog; arbitrary shell execution is not allowed by this module.
- GitHub Actions Android CI runs unit tests and assembles a debug APK artifact.


- One-shot wake-phrase normalization: commands prefixed with phrases such as `Hey Jarvis`, `Okay Jarvis`, or `Jarvis` are normalized before offline routing. This helps when the user manually starts speech recognition; it is not an always-listening wake-word engine.

## Feature status — not all requested Jarvis capabilities are finished

The following are **not yet implemented as production-ready modules**: always-on offline “Hey Jarvis” wake-word detection and persistent background microphone listening; true multi-provider profile management/model switching; live screen capture (the image picker OCR tool is implemented separately); notification summarization/intelligence beyond metadata; permission-aware deep app control; smart automation routines; bundled offline conversational model (the local llama.cpp connection is optional and depends on a user-installed model); full study assistant and advanced document features (local PDF reading and per-page printed-text OCR are implemented); an in-app web research agent and scheduled/connected calendar briefing; advanced Termux/Python/Node orchestration beyond the explicit command bridge; GitHub coding agent/APK builder; multi-agent/MCP/skills; automatic re-lock on background/foreground transitions is implemented in the activity lifecycle, but still needs physical-device testing; biometric lock at app launch is implemented.

These require separate implementation, permission UX, device testing, and feature-specific verification. A dashboard button or roadmap item is not evidence that a feature works.

- Pending task reminders are restored after a normal device reboot from unfinished tasks stored locally. Past-due and completed tasks are not rescheduled. Android may still delay inexact alarms to protect battery life.

## Build

GitHub Actions workflow: `.github/workflows/android.yml`

CI command: `gradle --no-daemon testDebugUnitTest assembleDebug`

Download the debug APK from the successful Android CI run's `open-jarvis-debug` artifact. API keys must never be committed to the repository.
