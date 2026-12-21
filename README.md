# KOTA KITA Control Center — UI Prototype

Android-native UI prototype built with Kotlin and Jetpack Compose.

## Screens
- Login
- Home dashboard: system overview, bot monitor, quick access, recent activity, system health
- Bot settings: bot selector + category selector; message, Temp Voice, channel, feature and appearance settings
- Activity log
- Kota FM radio controls
- Profile

## Build
Requires JDK 17 and Android SDK 35.

```bash
gradle :app:assembleDebug
```

GitHub Actions builds a debug APK and uploads it as an artifact.

## Prototype boundary
Bot statuses, logs, account details and settings currently shown are sample UI data. Login is navigation-only, not real authentication. Save, radio and bot-control actions are not connected to Discord or the Wispbyte backend. No Discord tokens or production credentials are included.
