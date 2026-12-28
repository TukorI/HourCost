# Contributing to HourCost

Thank you for your interest in contributing to **HourCost**!

## Core Principles (F-Droid & Privacy)

HourCost is intentionally designed to stay **100% offline, open-source, and F-Droid compatible**:
- **No proprietary dependencies:** Do not add Google Play Services, Firebase, Crashlytics, or analytics SDKs.
- **No network permissions:** Keep `INTERNET` out of `AndroidManifest.xml`.
- **Local-first data:** User data stays in Room (`SQLite`) and DataStore Preferences with explicit Room migrations when schema changes occur.

## Local Development

Requirements: JDK 21 and Android SDK.

```bash
# Run unit and Robolectric tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

## Submitting Changes

1. Fork the repository and create a topic branch (`git checkout -b feat/my-improvement`).
2. Keep changes focused and add unit tests in `app/src/test/java/com/example/` for new business logic.
3. Run `./gradlew :app:testDebugUnitTest` and confirm all tests pass.
4. Open a Pull Request describing the motivation and screenshots (for UI changes).
