# Build

## Observed host, 2026-11-03

- Windows 11 PowerShell 5.1; Android Studio build `AI-262.10968.63.2622.16730706`.
- Android Studio JBR OpenJDK 25.0.4.
- SDK platform `android-37.0`, Build Tools `36.0.0` at `C:\Users\dalex\AppData\Local\Android\Sdk`.
- Gradle wrapper 9.6.0; Android Gradle Plugin 9.5.0; Compose compiler plugin 2.2.10.
- `compileSdk` 37, `targetSdk` 36, `minSdk` 29.
- `google()` and `mavenCentral()` are declared for plugin and dependency resolution.

AGP 9.5.0 requires Gradle 9.6.0, Build Tools 36.0.0, and JDK 17 or later. The host has a newer JBR. The project uses AGP built-in Kotlin and applies the Compose compiler plugin separately. See the [official AGP compatibility notes](https://developer.android.com/build/releases/agp-9-5-0-release-notes) and [built-in Kotlin guide](https://developer.android.com/build/migrate-to-built-in-kotlin).

## Build command

From this project directory in PowerShell, with the Android SDK configured:

```powershell
.\gradlew.bat :app:assembleDebug
```

The initial restricted session could not resolve all dependencies. With normal repository access restored, the build succeeded in the requested project directory on 2026-11-03. The final checked command was `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest` with `ANDROID_HOME` set to the SDK path above.

Debug APK from the 2026-11-03 recovery build: `app/build/outputs/apk/debug/app-debug.apk` (37,884,302 bytes; SHA-256 `992EDB91AD10AA910936B5BDD6FF00F6F7C6706FE258D523CA69D1B6F9C14A4E`). This is a debug artifact, not a release build. The build includes Preferences DataStore 1.3.0. `:app:testDebugUnitTest` passed with 5 tests and 0 failures. Platform-tools `adb` on this host is 37.0.1.
