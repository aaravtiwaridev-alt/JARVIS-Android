<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />
</div>

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/606f9e8b-7f71-4768-92cc-d9f738f8f292

## Run Locally

**Prerequisites:**  [Android Studio](https://developer.android.com/studio)


1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Allow Android Studio to fix any incompatibilities as it imports the project.
4. Run the app on an emulator or physical device
5. Open the app, go to **Settings → AI Provider**, pick a provider (Gemini, OpenAI, Claude, or a custom OpenAI-compatible endpoint) and paste your API key — no rebuild needed. (The old `.env` / `GEMINI_API_KEY` build-time method still works too if you prefer it, but it's no longer required.)

See `CHANGES.md` for a summary of fixes made in this build.
