# Setup

## Android
Open the android/ folder in Android Studio with JDK 17. Default API URL is https://hi11-api.onrender.com. For another deployment, change API_BASE_URL in android/app/build.gradle.kts. GitHub Actions builds a debug APK on pushes to main.

## Render
Deploy this repository using render.yaml. Set a strong JWT_SECRET. The JSON file store is ephemeral on Render free tier, so accounts and sync data can be lost after restart/redeploy. Replace server/store.js with PostgreSQL before relying on real accounts.

## Firebase
Firebase is intentionally deferred as requested. Do not commit google-services.json or service-account secrets.
