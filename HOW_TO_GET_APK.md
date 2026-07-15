# Getting an APK without installing Android Studio

There's no tool where you literally drag a `.zip` and a website hands you
back a working APK for a custom app like this — every "instant APK" site
you'll see online is either a scam, a virus wrapper, or only works for
trivial single-webpage apps. But there IS a real, free, genuinely
"upload code → get APK" option: **GitHub Actions**. You push the code
once, GitHub's own servers build it in the cloud, and you download the
finished APK. No Android Studio, no SDK, nothing installed on your phone
or laptop.

This project now includes `.github/workflows/build-apk.yml`, which does
exactly that automatically.

## Steps

1. **Create a free GitHub account** at github.com (skip if you have one).
2. **Create a new repository** (Settings icon → "New repository"). Any
   name, Public or Private both work.
3. **Upload this project** into it:
   - Easiest way on a phone/browser: on the repo page, click
     "Add file" → "Upload files", then drag in everything from this
     zip (keep the folder structure — including the hidden `.github`
     folder).
   - If you're comfortable with git on a computer instead:
     ```
     git init
     git add .
     git commit -m "Initial commit"
     git remote add origin https://github.com/<your-username>/<repo-name>.git
     git push -u origin main
     ```
4. **Go to the "Actions" tab** on your repository. You'll see "Build
   JARVIS APK" running automatically (it starts the moment you push).
   Takes a few minutes.
5. When it finishes (green checkmark), **click into that run** → scroll
   to "Artifacts" at the bottom → download `jarvis-debug-apk`. That's
   your `app-debug.apk`, ready to install on your phone.

## Honest note on the first run

This project was exported without its Gradle wrapper files, so the
workflow generates one on the fly. It's set to a recent, widely
compatible Gradle version, and should build cleanly. If the very first
run does fail on a version-mismatch error (rare, but possible with a
project this fresh), the Actions log will show exactly which line failed
— screenshot that log and I can adjust the workflow file for you. The
fallback that always works regardless is opening the project in Android
Studio, which resolves the correct Gradle/AGP pairing automatically the
first time you open it.

## Installing the APK on your phone

GitHub's build is unsigned/debug, so:
1. Transfer `app-debug.apk` to your phone (email it to yourself, Google
   Drive, WhatsApp to yourself, USB — any method).
2. Tap the file. Android will ask to allow installs from that source once
   — allow it.
3. Install. Done — no Play Store needed.
