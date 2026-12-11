# DHAMMA AUDIO — Automatic Dhamma Live Discovery, Backend & Admin Dashboard Architecture

## 1. Security & Separation Principle
- **Android APK (`com.aistudio.dhammaaudio.kmpzqx`)**:
  - Contains **zero** YouTube Data API keys, Meta/Facebook App Secrets, or Admin JWTs.
  - Fetches **only** `VERIFIED` events via public HTTPS JSON endpoint:
    `GET https://dhamma-audio-pro.ai.studio/api/events?status=verified`
  - Unverified (`PENDING`), `REJECTED`, or `HIDDEN` items are filtered both server-side and defensively inside `DhammaEventProcessor.filterPublishedForUsers` & `DhammaEventDao.observeVerifiedEvents()`.
- **External Backend (`https://dhamma-audio-pro.ai.studio`)**:
  - Live verification run via `curl` confirmed `/api/library/overview` returns HTTP `200`, while `/api/events` currently returns HTTP `404` (events backend routes must be added inside the external Website/Server repository).

---

## 2. Database Schema (PostgreSQL / SQLite / Drizzle / Prisma Reference)

```sql
CREATE TABLE event_sources (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  platform TEXT NOT NULL CHECK (platform IN ('YOUTUBE', 'FACEBOOK', 'WEBSITE')),
  channel_or_page_id TEXT NOT NULL,
  feed_or_page_url TEXT NOT NULL,
  keywords_filter TEXT DEFAULT '',
  active INTEGER NOT NULL DEFAULT 1,
  last_polled_at INTEGER DEFAULT 0,
  created_at INTEGER NOT NULL
);

CREATE TABLE dhamma_events (
  id TEXT PRIMARY KEY,
  dedup_key TEXT NOT NULL UNIQUE,
  title TEXT NOT NULL,
  sayadaw_name TEXT NOT NULL,
  event_date_text TEXT DEFAULT '',
  start_time_epoch_ms INTEGER DEFAULT 0,
  end_time_epoch_ms INTEGER DEFAULT 0,
  timezone_id TEXT NOT NULL DEFAULT 'Asia/Yangon',
  location TEXT DEFAULT '',
  organizer TEXT DEFAULT '',
  description TEXT DEFAULT '',
  poster_url TEXT DEFAULT '',
  source_platform TEXT NOT NULL CHECK (source_platform IN ('YOUTUBE', 'FACEBOOK', 'WEBSITE')),
  source_page_name TEXT DEFAULT '',
  source_url TEXT DEFAULT '',
  live_url TEXT DEFAULT '',
  verification_status TEXT NOT NULL DEFAULT 'PENDING'
    CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED', 'HIDDEN')),
  lifecycle_status TEXT NOT NULL DEFAULT 'UPCOMING'
    CHECK (lifecycle_status IN ('LIVE_NOW', 'TODAY', 'UPCOMING', 'COMPLETED', 'POSTPONED', 'CANCELLED')),
  pinned INTEGER NOT NULL DEFAULT 0,
  discovered_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL
);

CREATE TABLE event_verifications (
  id TEXT PRIMARY KEY,
  event_id TEXT NOT NULL REFERENCES dhamma_events(id) ON DELETE CASCADE,
  admin_actor TEXT NOT NULL,
  previous_status TEXT NOT NULL,
  new_status TEXT NOT NULL,
  note TEXT DEFAULT '',
  verified_at INTEGER NOT NULL
);

CREATE TABLE discovery_logs (
  id TEXT PRIMARY KEY,
  source_id TEXT NOT NULL REFERENCES event_sources(id) ON DELETE CASCADE,
  ran_at INTEGER NOT NULL,
  fetched_count INTEGER NOT NULL DEFAULT 0,
  inserted_count INTEGER NOT NULL DEFAULT 0,
  deduped_count INTEGER NOT NULL DEFAULT 0,
  status TEXT NOT NULL,
  error_message TEXT DEFAULT ''
);
```

---

## 3. REST API Contracts

### Public App Endpoint
- `GET /api/events?status=verified`
  - Returns JSON:
    ```json
    {
      "total": 1,
      "timezone": "Asia/Yangon",
      "items": [
        {
          "id": "evt_a1b2c3d4",
          "dedupKey": "9e81f2a3c4d5e6f70819",
          "title": "သီတဂူဆရာတော်ကြီး၏ အထူးဓမ္မသဘင်",
          "sayadawName": "သီတဂူဆရာတော်ဘုရားကြီး",
          "eventDateText": "2026-12-15 07:30 PM MMT",
          "startTimeEpochMs": 1797339600000,
          "endTimeEpochMs": 1797346800000,
          "timezoneId": "Asia/Yangon",
          "location": "ရန်ကုန်မြို့",
          "organizer": "Sitagu Mission",
          "description": "တိုက်ရိုက်ထုတ်လွှင့်မည့် တရားပွဲအစီအစဉ်",
          "posterUrl": "https://cdn.example.com/poster.jpg",
          "sourcePlatform": "YOUTUBE",
          "sourcePageName": "Sitagu Channel",
          "sourceUrl": "https://www.youtube.com/watch?v=VIDEO_ID",
          "liveUrl": "https://www.youtube.com/watch?v=VIDEO_ID",
          "verificationStatus": "VERIFIED",
          "lifecycleStatus": "UPCOMING",
          "pinned": true,
          "discoveredAt": 1797200000000,
          "updatedAt": 1797210000000
        }
      ]
    }
    ```

### Admin Auth Endpoints (Server-Side Auth — Zero Hardcoded Passwords in APK)
- `POST /api/admin/auth/login` (`{ "email": "...", "password": "..." }`) -> verifies server-side `scrypt` hash (`ADMIN_PASSWORD_SCRYPT_HASH`), returns `{ "token": "<HMAC Bearer>", "admin": { "email": "...", "role": "ADMIN", "expiresAt": 1797300000000 } }`
- `GET /api/admin/auth/session` (Requires `Authorization: Bearer <token>`) -> validates signature, expiry & revocation; returns `401` if invalid
- `POST /api/admin/auth/logout` (Requires `Authorization: Bearer <token>`) -> revokes active token

### Admin Dashboard Endpoints (Protected Behind `requireAdmin` Bearer Middleware — Fail-Closed `401`/`403`)
- `GET /api/admin/events?verificationStatus=PENDING|VERIFIED|REJECTED|HIDDEN`
- `POST /api/admin/events` (Create manual verified/pending event; checks public `https://` URLs & deduplication)
- `PUT /api/admin/events/:id` & `PATCH /api/admin/events/:id` (Edit title, Sayadaw, time, location, `liveUrl`, `pinned`, `lifecycleStatus`: `POSTPONED`/`CANCELLED`)
- `DELETE /api/admin/events/:id` (Permanently delete event record)
- `POST /api/admin/events/:id/verify` (`{ "status": "VERIFIED" | "REJECTED" | "HIDDEN", "note": "..." }` + records audit entry in `event_verifications`)
- `GET /api/admin/event-sources` / `POST /api/admin/event-sources` / `PUT /api/admin/event-sources/:id` / `DELETE /api/admin/event-sources/:id` (With SSRF validation blocking loopback/private network source URLs)
- `POST /api/admin/events/discover` (Trigger on-demand discovery job across active `event_sources`)
- `GET /api/admin/discovery-logs` (List recent automatic/manual discovery run telemetry)

---

## 4. Official Automated Discovery Sources & Cron Policy

### Server-Side Environment Variables (Never in APK)
- `YOUTUBE_DATA_API_KEY`: Used by server cron for `search.list` (`eventType=live,upcoming`) & `videos.list` (`snippet,liveStreamingDetails`) OR public channel Atom RSS (`https://www.youtube.com/feeds/videos.xml?channel_id=...`).
- `META_GRAPH_ACCESS_TOKEN`: Official Meta Graph API Page Token for admin-managed or public-permission Facebook Pages (`/{page-id}/posts` and `/{page-id}/live_videos`). Never scrape private profiles or bypass authentication.
- `TRUSTED_EVENT_FEEDS_JSON`: Optional JSON list of official monastery/organisation RSS or JSON event feeds.

### Cron Schedule & Lifecycle Rules
1. Poll active `event_sources` every **15–30 minutes**.
2. Canonicalize URLs (strip `fbclid`, `utm_*`, `si`, `mibextid`; normalize `youtu.be/<id>` / `youtube.com/live/<id>` -> `youtube.com/watch?v=<id>`).
3. Compute `dedup_key = SHA1("url:" + canonicalUrl)` or `SHA1("sem:" + compact(sayadaw) + "|" + compact(title) + "|" + yangonDate)` when URL differs across Facebook announcement & YouTube Live.
4. Insert newly discovered candidate rows with `verification_status = 'PENDING'` so no unverified spam or archival (e.g., 2015 MP3) link reaches end users.
5. Recompute `lifecycle_status` against `Asia/Yangon` (`UTC+6:30`) every 5 minutes, preserving admin manual overrides (`POSTPONED`, `CANCELLED`).
6. Android app runs `DhammaEventsApi.fetchVerifiedEventsResult()` cleanly with `DhammaEventProcessor` secondary deduplication & timezone lifecycle evaluation.
