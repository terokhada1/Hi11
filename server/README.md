# Hi11 API

Node.js 20+ / Express service:
- GET /health
- POST /api/auth/register {email,password}
- POST /api/auth/login {email,password}
- GET /api/sync (Bearer token)
- PUT /api/sync {data: object} (Bearer token)

Set a strong JWT_SECRET in production. DATA_DIR may point to persistent storage. The included JSON file store is a development starter, not a multi-instance database. Render free services use ephemeral storage and may sleep; user data can be lost after restart or deploy. Use PostgreSQL before real-world production.
