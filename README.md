# Student Reminder (Android / Kotlin / Jetpack Compose)

A bilingual (English & Kiswahili) student planner for daily class timetables, assignments, exams, reminders, and custom Pomodoro focus sessions. Supports Local Mode out of the box and optional Google Sign-In with Firebase Firestore cloud sync in **Settings**.

## Project Structure (Standard Android Studio Layout)

- `app/` — Main Android application module
  - `app/google-services.json` — Firebase configuration for `com.aistudio.studentreminder.kvtmxp`
  - `app/src/main/AndroidManifest.xml` — App permissions, `MainActivity`, `ReminderReceiver`, and `BootReceiver`
  - `app/src/main/java/com/example/` — Kotlin source code (`auth/`, `data/`, `notifications/`, `ui/components/`, `ui/screens/`, `ui/theme/`, `util/`, `viewmodel/`)
  - `app/src/main/res/` — App resources (`drawable/`, `font/`, `mipmap-*/`, `values/`, `xml/`)
  - `app/src/test/java/com/example/` — Local JVM unit & Robolectric tests
  - `app/src/androidTest/java/com/example/` — Instrumented test template
- `gradle/` — Gradle wrapper and Version Catalog (`libs.versions.toml`)
- `debug.keystore.base64` — Base64-encoded debug signing key matching the SHA-1 registered in Firebase
- `.github/workflows/build-apk.yml` — GitHub Actions workflow to test, build, and upload the debug APK

## Opening & Running in Android Studio

1. **Unzip** this project folder and open it in **Android Studio** (**File → Open**).
2. Let Android Studio sync Gradle (it automatically generates `local.properties` with your Android SDK path and downloads Gradle `9.3.1`).
3. **Create `debug.keystore` once** (required so `debugConfig` builds and Google Sign-In matches Firebase's registered SHA-1 `51:1E:5D:15:5B:CD:D2:0F:64:CD:A0:95:D9:DA:22:C6:A4:1C:57:B1`):
   - **macOS / Linux:**
     ```bash
     base64 -d debug.keystore.base64 > debug.keystore
     ```
   - **Windows (PowerShell):**
     ```powershell
     [IO.File]::WriteAllBytes("debug.keystore", [Convert]::FromBase64String((Get-Content debug.keystore.base64 -Raw).Trim()))
     ```
4. Click **Run** to install on an emulator or physical Android device (Android 7.0 / API 24+).

## Command-Line Commands

- Run unit & Robolectric tests:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- Build Debug APK (`app/build/outputs/apk/debug/app-debug.apk`):
  ```bash
  ./gradlew :app:assembleDebug
  ```

## Building via GitHub Actions

If your GitHub sync excludes `app/google-services.json` or `debug.keystore.base64`, add these repository secrets under **Settings → Secrets and variables → Actions**:

- `GOOGLE_SERVICES_JSON` — contents of `app/google-services.json` (or `GOOGLE_SERVICES_JSON_BASE64`)
- `DEBUG_KEYSTORE_BASE64` — contents of `debug.keystore.base64`

Once configured, the **Build Android APK** workflow runs tests, builds the debug APK, and uploads it as the `student-reminder-debug-apk` artifact.
