# Hi11 Cloud Browser

Hi11 is an Android cloud-browser companion with a Kotlin WebView client and a small Node.js API for account sessions and encrypted sync metadata.

## Current scope
- Android WebView browser with address/search bar, navigation controls, tabs, downloads hand-off, and bookmark management.
- API service for health checks, account registration/login, refreshable bearer sessions, and per-user sync records.
- GitHub Actions Android build workflow.
- Render deployment manifest for the API.

## Important limitations
- This is a browser client plus sync API, **not** remote Chromium streaming. Render's free web-service tier does not guarantee enough RAM, persistent storage, or process lifetime for a hosted full browser.
- Browser cookies/passwords are not uploaded or synchronized. Website login sessions remain local to each device. Do not store passwords in sync records.
- Firebase configuration is intentionally deferred; no secrets or `google-services.json` are committed.
- API registration uses the included password-hash/session implementation. Set a strong `JWT_SECRET` and persistent database before production. The included JSON store is suitable only for development/small tests and can be lost on ephemeral hosting.

## Build
Open `android/` in Android Studio, or run `./gradlew :app:assembleDebug` after adding the Gradle wrapper. The workflow builds the debug APK on pushes and manual dispatch.

## API
See `server/README.md` and `docs/SETUP.md`.
