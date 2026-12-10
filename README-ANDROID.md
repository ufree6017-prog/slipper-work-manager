# Android APK build

## Local build

1. Install Android Studio and JDK 17.
2. Install Android SDK Platform 35 and Build Tools 35.0.0.
3. Use Gradle 8.9 and open this `android` folder in Android Studio.
4. Run `gradle --no-daemon assembleDebug` from this directory, or use Android Studio's **Build > Build APK(s)** action.
5. The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub Actions build

The repository includes `.github/workflows/android-apk.yml`. Push to the `main` branch or manually run **Build Android APK** under GitHub Actions. Download the `work-manager-debug-apk` artifact from the completed workflow run.

## Android wrapper behaviour

- Loads the app from bundled `android_asset` files; normal app use is offline.
- No internet permission is declared.
- External navigation and universal file-URL access are blocked.
- JSON import uses Android's document picker.
- Backup/CSV export uses Android's Save As document picker.
- Android automatic app-data backup is disabled; use the app's own JSON export.

This is a debug-build project. A release APK should be signed with a private release key before public distribution. Do not share the signing key or passwords.
