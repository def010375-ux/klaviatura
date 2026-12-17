# Neon Keyboard

Android keyboard project built with Java and Gradle.

## Build APK automatically with GitHub Actions

1. Open the repository's **Actions** tab.
2. Open **Build Android APK** and wait for the workflow to finish.
3. In the completed run, open **Artifacts** and download `NeonKeyboard-debug-apk`.
4. The downloaded artifact contains `app-debug.apk`.

A build starts automatically after each push to the `main` branch. You can also start one manually from **Actions → Build Android APK → Run workflow**.

## Local build

Requires JDK 17 and Gradle 8.7:
```bash
gradle assembleDebug
```

The APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

This workflow creates a debug APK for testing. A release APK signed for publishing requires a separate signing configuration.
