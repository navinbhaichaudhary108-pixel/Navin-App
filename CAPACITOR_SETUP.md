# Navin App — Capacitor Android & GitHub Actions Setup Guide

> **Workspace Note:** This current AI Studio repository is a **native Android (Kotlin + Jetpack Compose)** project (`app/`, `build.gradle.kts`, `settings.gradle.kts`, `gradlew`). It does not contain a `package.json`, React/Vite source files, or an `android/` subfolder.
>
> Use **Option A** inside your React + Vite + TypeScript repository to run `.github/workflows/build-apk.yml` as requested.
> Use **Option B** if you want to build an APK directly from **this** native Kotlin + Jetpack Compose repository.

---

## Option A — React + Vite + TypeScript + Capacitor (`android/` folder)

1. Copy `.github/workflows/build-apk.yml` and `capacitor.config.ts` into the root of your React + Vite + TypeScript repository.
2. Install Capacitor dependencies:
   ```bash
   npm install @capacitor/core @capacitor/android
   npm install -D @capacitor/cli
   ```
3. Build your web app (`dist/` folder) and generate the `android/` native project:
   ```bash
   npm run build
   npx cap add android
   npx cap sync android
   ```
4. Verify your Android package ID and display name:
   - `capacitor.config.ts`: `appName: 'Navin App'`, `appId: 'com.aistudio.navinapp.gpscqa'`, `webDir: 'dist'`
   - `android/app/src/main/res/values/strings.xml`: `<string name="app_name">Navin App</string>`
5. Commit and push the generated `android/` directory, `package-lock.json`, `capacitor.config.ts`, and `.github/workflows/build-apk.yml` to the `main` branch.
6. In GitHub → **Actions** → **Build Navin App Debug APK** → click **Run workflow** (or push to `main`).
7. When the run finishes, download the **`Navin-App-Debug-APK`** artifact (`app-debug.apk`).

---

## Option B — Building This Native Android Repo Directly

Because this repository is already a native Gradle Android app (no Node.js / Capacitor step needed), a workflow targeting this repo directly only needs Java 21 + Gradle:

```yaml
name: Build Native Navin App APK
on:
  push:
    branches: [ main ]
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '21'
      - uses: gradle/actions/setup-gradle@v4
      - name: Restore debug keystore
        run: base64 -d debug.keystore.base64 > debug.keystore
      - run: chmod +x gradlew
      - run: ./gradlew assembleDebug
      - uses: actions/upload-artifact@v4
        with:
          name: Navin-App-Debug-APK
          path: app/build/outputs/apk/debug/app-debug.apk
```
