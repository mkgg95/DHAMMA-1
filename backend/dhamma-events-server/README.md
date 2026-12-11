# DHAMMA AUDIO — Server-Side Events, Discovery & Admin Backend

This zero-dependency Node.js (>= 20) service implements every endpoint required by the Android app's **Events** tab and **Admin Dashboard**:

- `GET /api/events?status=verified` — Public endpoint returning strictly `VERIFIED` events (never exposes `PENDING`, `REJECTED`, or `HIDDEN`).
- `POST /api/admin/auth/login`, `GET /api/admin/auth/session`, `POST /api/admin/auth/logout` — `scrypt`-verified admin login issuing HMAC-SHA256 Bearer tokens with revocation support.
- `GET/POST/PUT/PATCH/DELETE /api/admin/events` & `POST /api/admin/events/:id/verify` — Full moderation (`VERIFIED`, `REJECTED`, `HIDDEN`), manual creation, pinning, rescheduling (`POSTPONED`, `CANCELLED`), deletion, and audit trail (`event_verifications`).
- `GET/POST/PUT/PATCH/DELETE /api/admin/event-sources` — YouTube / Facebook / Website discovery source configuration with SSRF protection blocking loopback/private network addresses.
- `POST /api/admin/events/discover` & `GET /api/admin/discovery-logs` — Automated YouTube Atom RSS, YouTube Data API v3 (`YOUTUBE_DATA_API_KEY`), Meta Graph API (`META_GRAPH_ACCESS_TOKEN`), URL canonicalization, SHA-1 deduplication, and discovery logs.

## Running Locally or Deploying

1. Copy `.env.example` to `.env` and generate a password hash:
   ```bash
   npm run hash-password -- "your-strong-admin-password"
   ```
2. Export environment variables and start:
   ```bash
   export ADMIN_EMAIL="your-admin@example.com"
   export ADMIN_PASSWORD_SCRYPT_HASH="scrypt$..."
   export ADMIN_SESSION_SECRET="$(openssl rand -hex 32)"
   npm start
   ```
3. Run the automated test suite:
   ```bash
   npm test
   ```
