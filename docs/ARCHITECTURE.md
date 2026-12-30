# Architecture

Android runs the website engine locally in Kotlin WebView. The app includes address/search, navigation, downloads, local bookmarks, and account-based bookmark sync. Website cookies and saved passwords are never uploaded.

The Express API handles account registration/login and a per-user JSON sync document. Passwords are bcrypt-hashed; API sessions are signed JWTs.

This is not remote Chromium streaming. Render's free web-service tier is used only for a lightweight API; it cannot guarantee persistent interactive browser execution, sufficient memory, or durable local storage.

Production follow-up: move JSON data to PostgreSQL, add refresh-token rotation/account recovery, add conflict-aware sync, and integrate Firebase only after project credentials are supplied.
