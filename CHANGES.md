# Changes made in this build

## 1. Fixed: "Open App" not finding installed apps (Android 11+)
`AndroidManifest.xml` was missing a `<queries>` declaration. On Android 11+
(API 30+), the OS hides most installed apps from `PackageManager` queries
unless the app explicitly declares which apps it needs to see ("package
visibility"). This meant `ActionExecutor`'s `OPEN_APP` action almost always
failed to find real installed apps. Added:
```xml
<queries>
    <intent>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent>
</queries>
```
This makes every launchable app visible, so "JARVIS, WhatsApp kholo" now
finds and launches the real installed app via a native `Intent`, not a
web search.

## 2. Fixed: debug builds failing outright
`app/build.gradle.kts` pointed the `debug` build type at a custom
`debugConfig` signing config that referenced `debug.keystore` — a file that
was never actually included in the project. Every local debug build would
fail immediately looking for a keystore that doesn't exist. Removed that
signing config; debug builds now use Android's own auto-generated debug
keystore (the normal default), so `Run` in Android Studio just works.

## 3. New: multi-provider AI, configurable in-app (no rebuild needed)
Previously the only way to set an AI key was compiling `GEMINI_API_KEY`
into `BuildConfig` via a `.env` file, and only Gemini was supported.
Now:
- **Settings → AI Provider** lets you pick **Gemini, OpenAI, Claude
  (Anthropic), or any custom OpenAI-compatible endpoint** (OpenRouter,
  Groq, a local Ollama/LM Studio server, etc.)
- API key / model / base URL are entered live in the app and stored via
  `JarvisPreferences` (DataStore) — no rebuild required to switch providers
  or rotate a key.
- New `MultiAIService` (in `data/GeminiService.kt`) implements the actual
  HTTP calls for each provider; `GeminiHelper` is kept as a thin
  compatibility wrapper so the rest of the app (`AIComponents.kt`,
  `JarvisViewModel.kt`, `JarvisApp.kt`) didn't need to change.
- Added a delete/trash button next to the API key field in Settings, and a
  "DELETE STORED API KEY" button on the Privacy Dashboard.

## Files touched
- `app/src/main/AndroidManifest.xml`
- `app/build.gradle.kts`
- `app/src/main/java/com/example/data/GeminiService.kt` (rewritten)
- `app/src/main/java/com/example/data/JarvisPreferences.kt`
- `app/src/main/java/com/example/ui/JarvisViewModel.kt`
- `app/src/main/java/com/example/ui/JarvisApp.kt`

## Still by design, not a bug
`JarvisNotificationListener` and `JarvisForegroundService` are unchanged —
they're the real native building blocks for background operation and
notification reading/replying, and they're already wired up correctly.
There is intentionally no Accessibility Service / auto-clicking capability
in this app — that mechanism is what banking trojans and spyware use to
read other apps' screens and simulate taps, so it isn't something to add
here regardless of the reason.
