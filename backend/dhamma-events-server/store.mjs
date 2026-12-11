import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';

export const YANGON_OFFSET_MS = 6.5 * 60 * 60 * 1000;
export const VERIFICATION_STATUSES = ['PENDING', 'VERIFIED', 'REJECTED', 'HIDDEN'];
export const LIFECYCLE_STATUSES = ['LIVE_NOW', 'TODAY', 'UPCOMING', 'COMPLETED', 'POSTPONED', 'CANCELLED'];
export const SOURCE_PLATFORMS = ['YOUTUBE', 'FACEBOOK', 'WEBSITE'];

const TRACKING_PARAMS = new Set([
  'fbclid', 'gclid', 'mibextid', 'sfnsn', 'ref', 'feature', 'si', 'app',
  '__cft__', '__tn__', 'utm_source', 'utm_medium', 'utm_campaign', 'utm_term', 'utm_content'
]);

export function hashPasswordScrypt(password, saltHex = crypto.randomBytes(16).toString('hex')) {
  if (!password || password.length < 8) {
    throw new Error('Password must be at least 8 characters');
  }
  const derived = crypto.scryptSync(password, saltHex, 64, { N: 16384, r: 8, p: 1 });
  return `scrypt$${saltHex}$${derived.toString('hex')}`;
}

export function verifyPasswordScrypt(password, storedHash) {
  if (!password || !storedHash || typeof storedHash !== 'string') return false;
  const parts = storedHash.split('$');
  if (parts.length !== 3 || parts[0] !== 'scrypt') return false;
  const [, saltHex, hashHex] = parts;
  try {
    const expected = Buffer.from(hashHex, 'hex');
    const actual = crypto.scryptSync(password, saltHex, expected.length, { N: 16384, r: 8, p: 1 });
    return expected.length === actual.length && crypto.timingSafeEqual(expected, actual);
  } catch {
    return false;
  }
}

export function createSessionToken(payload, secret, ttlMs = 12 * 60 * 60 * 1000) {
  const now = Date.now();
  const body = {
    jti: crypto.randomUUID(),
    email: payload.email,
    role: payload.role || 'ADMIN',
    iat: now,
    exp: now + ttlMs
  };
  const encoded = Buffer.from(JSON.stringify(body), 'utf8').toString('base64url');
  const sig = crypto.createHmac('sha256', secret).update(encoded).digest('base64url');
  return { token: `${encoded}.${sig}`, session: body };
}

export function verifySessionToken(token, secret, revokedJtis) {
  if (!token || typeof token !== 'string') return null;
  const dotIdx = token.indexOf('.');
  if (dotIdx <= 0) return null;
  const encoded = token.slice(0, dotIdx);
  const sig = token.slice(dotIdx + 1);
  if (!encoded || !sig) return null;

  const expectedSig = crypto.createHmac('sha256', secret).update(encoded).digest('base64url');
  const actualBuf = Buffer.from(sig, 'utf8');
  const expectedBuf = Buffer.from(expectedSig, 'utf8');
  if (actualBuf.length !== expectedBuf.length || !crypto.timingSafeEqual(actualBuf, expectedBuf)) {
    return null;
  }

  try {
    const parsed = JSON.parse(Buffer.from(encoded, 'base64url').toString('utf8'));
    if (!parsed || typeof parsed.exp !== 'number' || Date.now() > parsed.exp) return null;
    if (parsed.role !== 'ADMIN') return null;
    if (revokedJtis && revokedJtis.has(parsed.jti)) return null;
    return parsed;
  } catch {
    return null;
  }
}

export function isPrivateOrLoopbackHost(hostname) {
  const h = (hostname || '').toLowerCase().trim().replace(/^\[|\]$/g, '');
  if (!h) return true;
  if (h === 'localhost' || h === '127.0.0.1' || h === '::1' || h === '0.0.0.0') return true;
  if (h.endsWith('.local') || h.endsWith('.internal')) return true;
  if (h === '169.254.169.254' || h === 'metadata.google.internal') return true;
  if (/^10\./.test(h) || /^192\.168\./.test(h)) return true;
  if (/^172\.(1[6-9]|2\d|3[0-1])\./.test(h)) return true;
  if (/^fc00:|^fd00:|^fe80:/i.test(h)) return true;
  return false;
}

export function validateExternalFeedUrl(rawUrl, allowLocalForTests = false) {
  if (!rawUrl || typeof rawUrl !== 'string') return { ok: false, reason: 'URL is required' };
  try {
    const u = new URL(rawUrl.trim());
    if (!['https:', 'http:'].includes(u.protocol)) {
      return { ok: false, reason: 'Only HTTPS/HTTP URLs allowed' };
    }
    if (!allowLocalForTests) {
      if (u.protocol !== 'https:') {
        return { ok: false, reason: 'Source feed URL must use HTTPS' };
      }
      if (isPrivateOrLoopbackHost(u.hostname)) {
        return { ok: false, reason: 'Private or loopback hosts are not allowed (SSRF protection)' };
      }
    }
    return { ok: true, url: u.toString() };
  } catch {
    return { ok: false, reason: 'Invalid URL syntax' };
  }
}

export function sanitizeHttpsUrl(rawUrl) {
  const clean = String(rawUrl || '').trim();
  if (!clean) return '';
  try {
    const withScheme = /^https?:\/\//i.test(clean) ? clean : `https://${clean}`;
    const u = new URL(withScheme);
    if (!['https:', 'http:'].includes(u.protocol)) return '';
    u.protocol = 'https:';
    return u.toString();
  } catch {
    return '';
  }
}

export function canonicalizeEventUrl(rawUrl) {
  const trimmed = String(rawUrl || '').trim();
  if (!trimmed) return '';
  try {
    const withScheme = /^https?:\/\//i.test(trimmed) ? trimmed : `https://${trimmed}`;
    const u = new URL(withScheme);
    const host = u.hostname.toLowerCase().replace(/^(www|m)\./, '');
    const pathname = u.pathname.replace(/\/+$/, '');
    if (host === 'youtu.be' && pathname.length > 1) {
      const id = pathname.slice(1).split('/')[0];
      if (id) return `youtube.com/watch?v=${id}`;
    }
    if (host.endsWith('youtube.com')) {
      const v = u.searchParams.get('v');
      if (v) return `youtube.com/watch?v=${v}`;
      if (pathname.startsWith('/live/') || pathname.startsWith('/shorts/') || pathname.startsWith('/embed/')) {
        const id = pathname.slice(1).split('/')[1];
        if (id) return `youtube.com/watch?v=${id}`;
      }
    }
    const kept = [];
    for (const [k, v] of u.searchParams.entries()) {
      const low = k.toLowerCase();
      if (TRACKING_PARAMS.has(low) || low.startsWith('utm_') || low.startsWith('__cft__')) continue;
      kept.push([k, v]);
    }
    kept.sort((a, b) => a[0].localeCompare(b[0]));
    const qs = kept.map(([k, v]) => (v ? `${k}=${v}` : k)).join('&');
    return `${host}${pathname}${qs ? '?' + qs : ''}`;
  } catch {
    return trimmed.toLowerCase();
  }
}

export function generateDedupKey({ liveUrl = '', sourceUrl = '', title = '', sayadawName = '', startTimeEpochMs = 0, eventDateText = '' }) {
  const canonicalPrimary = canonicalizeEventUrl(liveUrl) || canonicalizeEventUrl(sourceUrl);
  let basis;
  if (canonicalPrimary) {
    basis = `url:${canonicalPrimary}`;
  } else {
    const compact = (s) => String(s || '').toLowerCase().replace(/\s+/g, '').trim();
    const dateKey = startTimeEpochMs > 0
      ? new Date(startTimeEpochMs + YANGON_OFFSET_MS).toISOString().slice(0, 10)
      : compact(eventDateText);
    basis = `sem:${compact(sayadawName)}|${compact(title)}|${dateKey}`;
  }
  return crypto.createHash('sha1').update(basis).digest('hex').slice(0, 20);
}

export function computeLifecycleStatus(event, nowEpochMs = Date.now()) {
  if (event.lifecycleStatus === 'POSTPONED' || event.lifecycleStatus === 'CANCELLED') {
    return event.lifecycleStatus;
  }
  const startMs = Number(event.startTimeEpochMs || 0);
  if (startMs <= 0) return event.lifecycleStatus || 'UPCOMING';
  const endMs = Number(event.endTimeEpochMs || 0) > startMs
    ? Number(event.endTimeEpochMs)
    : startMs + 2 * 60 * 60 * 1000;

  if (nowEpochMs >= startMs && nowEpochMs <= endMs) return 'LIVE_NOW';
  if (nowEpochMs > endMs) return 'COMPLETED';

  const todayYangon = new Date(nowEpochMs + YANGON_OFFSET_MS).toISOString().slice(0, 10);
  const eventYangon = new Date(startMs + YANGON_OFFSET_MS).toISOString().slice(0, 10);
  if (eventYangon === todayYangon) return 'TODAY';
  return eventYangon > todayYangon ? 'UPCOMING' : 'COMPLETED';
}

export function createJsonStore(filePath) {
  const resolved = filePath ? path.resolve(filePath) : null;
  let state = {
    sources: [],
    events: [],
    verifications: [],
    logs: [],
    revokedTokens: []
  };

  if (resolved && fs.existsSync(resolved)) {
    try {
      const raw = JSON.parse(fs.readFileSync(resolved, 'utf8'));
      state = {
        sources: Array.isArray(raw.sources) ? raw.sources : [],
        events: Array.isArray(raw.events) ? raw.events : [],
        verifications: Array.isArray(raw.verifications) ? raw.verifications : [],
        logs: Array.isArray(raw.logs) ? raw.logs : [],
        revokedTokens: Array.isArray(raw.revokedTokens) ? raw.revokedTokens : []
      };
    } catch {
      // Keep clean default store on corrupt file
    }
  }

  function save() {
    if (!resolved) return;
    fs.mkdirSync(path.dirname(resolved), { recursive: true });
    const tmp = `${resolved}.tmp`;
    fs.writeFileSync(tmp, JSON.stringify(state, null, 2), 'utf8');
    fs.renameSync(tmp, resolved);
  }

  return {
    getState: () => state,
    save,
    revokedSet() {
      const now = Date.now();
      state.revokedTokens = state.revokedTokens.filter((entry) => entry.exp > now);
      return new Set(state.revokedTokens.map((entry) => entry.jti));
    },
    revokeToken(jti, exp) {
      state.revokedTokens.push({ jti, exp });
      save();
    },
    listEvents(verificationStatus = null) {
      const items = verificationStatus
        ? state.events.filter((e) => e.verificationStatus === verificationStatus)
        : state.events;
      return items
        .map((e) => ({ ...e, lifecycleStatus: computeLifecycleStatus(e) }))
        .sort((a, b) => (b.pinned - a.pinned) || ((b.updatedAt || 0) - (a.updatedAt || 0)));
    },
    upsertEvent(input, { defaultStatus = 'PENDING' } = {}) {
      const now = Date.now();
      const title = String(input.title || '').trim();
      const sayadawName = String(input.sayadawName || '').trim();
      if (!title) throw new Error('Event title is required');
      if (!sayadawName) throw new Error('Sayadaw name is required');

      const liveUrl = sanitizeHttpsUrl(input.liveUrl);
      const sourceUrl = sanitizeHttpsUrl(input.sourceUrl);
      const posterUrl = sanitizeHttpsUrl(input.posterUrl);
      const startTimeEpochMs = Number(input.startTimeEpochMs || 0);
      const endTimeEpochMs = Number(input.endTimeEpochMs || 0);
      const eventDateText = String(input.eventDateText || '').trim();
      const dedupKey = String(input.dedupKey || '').trim() || generateDedupKey({
        liveUrl, sourceUrl, title, sayadawName, startTimeEpochMs, eventDateText
      });

      const existing = state.events.find((e) => e.dedupKey === dedupKey);
      if (existing) {
        return { inserted: false, event: existing };
      }

      const verificationStatus = VERIFICATION_STATUSES.includes(input.verificationStatus)
        ? input.verificationStatus
        : defaultStatus;
      const lifecycleStatus = LIFECYCLE_STATUSES.includes(input.lifecycleStatus)
        ? input.lifecycleStatus
        : 'UPCOMING';
      const sourcePlatform = SOURCE_PLATFORMS.includes(input.sourcePlatform)
        ? input.sourcePlatform
        : 'WEBSITE';

      const event = {
        id: `evt_${crypto.randomBytes(6).toString('hex')}`,
        dedupKey,
        title,
        sayadawName,
        eventDateText,
        startTimeEpochMs,
        endTimeEpochMs,
        timezoneId: 'Asia/Yangon',
        location: String(input.location || '').trim(),
        organizer: String(input.organizer || '').trim(),
        description: String(input.description || '').trim(),
        posterUrl,
        sourcePlatform,
        sourcePageName: String(input.sourcePageName || '').trim(),
        sourceUrl,
        liveUrl,
        verificationStatus,
        lifecycleStatus,
        pinned: Boolean(input.pinned),
        discoveredAt: Number(input.discoveredAt || now),
        updatedAt: now
      };
      state.events.unshift(event);
      save();
      return { inserted: true, event };
    },
    updateEvent(id, patch) {
      const idx = state.events.findIndex((e) => e.id === id);
      if (idx < 0) return null;
      const prev = state.events[idx];
      const next = {
        ...prev,
        title: patch.title !== undefined ? String(patch.title).trim() : prev.title,
        sayadawName: patch.sayadawName !== undefined ? String(patch.sayadawName).trim() : prev.sayadawName,
        eventDateText: patch.eventDateText !== undefined ? String(patch.eventDateText).trim() : prev.eventDateText,
        startTimeEpochMs: patch.startTimeEpochMs !== undefined ? Number(patch.startTimeEpochMs || 0) : prev.startTimeEpochMs,
        endTimeEpochMs: patch.endTimeEpochMs !== undefined ? Number(patch.endTimeEpochMs || 0) : prev.endTimeEpochMs,
        location: patch.location !== undefined ? String(patch.location).trim() : prev.location,
        organizer: patch.organizer !== undefined ? String(patch.organizer).trim() : prev.organizer,
        description: patch.description !== undefined ? String(patch.description).trim() : prev.description,
        posterUrl: patch.posterUrl !== undefined ? sanitizeHttpsUrl(patch.posterUrl) : prev.posterUrl,
        sourcePlatform: SOURCE_PLATFORMS.includes(patch.sourcePlatform) ? patch.sourcePlatform : prev.sourcePlatform,
        sourcePageName: patch.sourcePageName !== undefined ? String(patch.sourcePageName).trim() : prev.sourcePageName,
        sourceUrl: patch.sourceUrl !== undefined ? sanitizeHttpsUrl(patch.sourceUrl) : prev.sourceUrl,
        liveUrl: patch.liveUrl !== undefined ? sanitizeHttpsUrl(patch.liveUrl) : prev.liveUrl,
        pinned: patch.pinned !== undefined ? Boolean(patch.pinned) : prev.pinned,
        lifecycleStatus: LIFECYCLE_STATUSES.includes(patch.lifecycleStatus) ? patch.lifecycleStatus : prev.lifecycleStatus,
        verificationStatus: VERIFICATION_STATUSES.includes(patch.verificationStatus) ? patch.verificationStatus : prev.verificationStatus,
        updatedAt: Date.now()
      };
      if (!next.title) throw new Error('Event title cannot be empty');
      if (!next.sayadawName) throw new Error('Sayadaw name cannot be empty');
      state.events[idx] = next;
      save();
      return { ...next, lifecycleStatus: computeLifecycleStatus(next) };
    },
    verifyEvent(id, newStatus, adminActor, note = '') {
      if (!VERIFICATION_STATUSES.includes(newStatus)) {
        throw new Error('Invalid verification status');
      }
      const idx = state.events.findIndex((e) => e.id === id);
      if (idx < 0) return null;
      const prev = state.events[idx];
      const now = Date.now();
      const updated = { ...prev, verificationStatus: newStatus, updatedAt: now };
      state.events[idx] = updated;
      state.verifications.unshift({
        id: `ver_${crypto.randomBytes(5).toString('hex')}`,
        eventId: id,
        adminActor,
        previousStatus: prev.verificationStatus,
        newStatus,
        note: String(note || '').trim(),
        verifiedAt: now
      });
      save();
      return { ...updated, lifecycleStatus: computeLifecycleStatus(updated) };
    },
    deleteEvent(id) {
      const before = state.events.length;
      state.events = state.events.filter((e) => e.id !== id);
      if (state.events.length === before) return false;
      save();
      return true;
    },
    listSources() {
      return state.sources;
    },
    createSource(input, { allowLocalForTests = false } = {}) {
      const name = String(input.name || '').trim();
      const platform = SOURCE_PLATFORMS.includes(input.platform) ? input.platform : null;
      if (!name || !platform) throw new Error('Source name and valid platform (YOUTUBE|FACEBOOK|WEBSITE) required');
      const channelOrPageId = String(input.channelOrPageId || '').trim();
      const feedCheck = validateExternalFeedUrl(input.feedOrPageUrl, allowLocalForTests);
      if (!feedCheck.ok) throw new Error(feedCheck.reason);

      const src = {
        id: `src_${crypto.randomBytes(5).toString('hex')}`,
        name,
        platform,
        channelOrPageId,
        feedOrPageUrl: feedCheck.url,
        keywordsFilter: String(input.keywordsFilter || '').trim(),
        active: input.active !== false,
        lastPolledAt: 0,
        createdAt: Date.now()
      };
      state.sources.unshift(src);
      save();
      return src;
    },
    updateSource(id, patch) {
      const idx = state.sources.findIndex((s) => s.id === id);
      if (idx < 0) return null;
      const prev = state.sources[idx];
      const next = {
        ...prev,
        active: patch.active !== undefined ? Boolean(patch.active) : prev.active,
        name: patch.name !== undefined ? String(patch.name).trim() || prev.name : prev.name,
        keywordsFilter: patch.keywordsFilter !== undefined ? String(patch.keywordsFilter).trim() : prev.keywordsFilter
      };
      state.sources[idx] = next;
      save();
      return next;
    },
    deleteSource(id) {
      const before = state.sources.length;
      state.sources = state.sources.filter((s) => s.id !== id);
      if (state.sources.length === before) return false;
      save();
      return true;
    },
    recordDiscoveryLog(entry) {
      const log = {
        id: `log_${crypto.randomBytes(5).toString('hex')}`,
        sourceId: entry.sourceId,
        sourceName: entry.sourceName || '',
        ranAt: Date.now(),
        fetchedCount: Number(entry.fetchedCount || 0),
        insertedCount: Number(entry.insertedCount || 0),
        dedupedCount: Number(entry.dedupedCount || 0),
        status: entry.status || 'SUCCESS',
        errorMessage: String(entry.errorMessage || '')
      };
      state.logs.unshift(log);
      if (state.logs.length > 200) state.logs.length = 200;
      save();
      return log;
    },
    listDiscoveryLogs() {
      return state.logs;
    }
  };
}
