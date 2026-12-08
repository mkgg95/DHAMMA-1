import express, { type Request, type Response } from 'express';
import fs from 'node:fs';
import path from 'node:path';
import { Readable } from 'node:stream';
import type { ReadableStream as WebReadableStream } from 'node:stream/web';
import { fileURLToPath } from 'node:url';
import type { AudioInspectResult } from './src/types/dhamma.ts';
import { libraryIndex } from './server/libraryIndex.ts';
import {
  getCacheStats,
  sanitizePlainText,
  sanitizeQuery,
  SlidingWindowRateLimiter,
  validateExternalUrl,
} from './server/security.ts';
import { sourceRegistry } from './server/sources/SourceRegistry.ts';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = Number(process.env.PORT || 3000);
const IS_PROD = process.env.NODE_ENV === 'production';

// Load public Firebase Web API key & admin email for server-side ID token verification
let firebaseApiKey = '';
try {
  const cfgRaw = fs.readFileSync(path.resolve(__dirname, 'firebase-applet-config.json'), 'utf-8');
  const cfg = JSON.parse(cfgRaw) as { apiKey?: string };
  firebaseApiKey = typeof cfg.apiKey === 'string' ? cfg.apiKey : '';
} catch {
  firebaseApiKey = '';
}
const BOOTSTRAP_ADMIN_EMAIL = (process.env.ADMIN_EMAIL || 'bonainglin93@gmail.com').toLowerCase();

async function verifyAdminBearer(req: Request): Promise<{ ok: boolean; email?: string; reason?: string }> {
  const header = req.headers.authorization || '';
  if (!header.startsWith('Bearer ')) {
    return { ok: false, reason: 'Admin authorization token required' };
  }
  const idToken = header.slice(7).trim();
  if (!idToken || idToken.length > 8192 || !firebaseApiKey) {
    return { ok: false, reason: 'Invalid authorization token' };
  }
  try {
    const res = await fetch(
      `https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=${encodeURIComponent(firebaseApiKey)}`,
      {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ idToken }),
        signal: AbortSignal.timeout(7000),
      }
    );
    if (!res.ok) return { ok: false, reason: 'Token verification failed' };
    const data = (await res.json()) as {
      users?: Array<{ email?: string; emailVerified?: boolean; localId?: string }>;
    };
    const user = data.users?.[0];
    if (!user || !user.email || !user.emailVerified) {
      return { ok: false, reason: 'Verified admin email required' };
    }
    if (user.email.toLowerCase() !== BOOTSTRAP_ADMIN_EMAIL) {
      return { ok: false, reason: 'Not authorized as Admin' };
    }
    return { ok: true, email: user.email };
  } catch {
    return { ok: false, reason: 'Unable to verify token' };
  }
}

// Per-client rate limiters: 40 searches/min, 160 general/media API calls/min
const searchRateLimiter = new SlidingWindowRateLimiter(40, 60_000);
const generalRateLimiter = new SlidingWindowRateLimiter(160, 60_000);
const mediaRateLimiter = new SlidingWindowRateLimiter(300, 60_000);

function getClientKey(req: Request): string {
  const forwarded = req.headers['x-forwarded-for'];
  if (typeof forwarded === 'string' && forwarded.length > 0) {
    return forwarded.split(',')[0].trim();
  }
  return req.ip || req.socket.remoteAddress || 'unknown';
}

function parsePositiveInt(raw: unknown, fallback: number, min: number, max: number): number {
  const parsed = Number.parseInt(String(raw ?? ''), 10);
  if (Number.isNaN(parsed)) return fallback;
  return Math.min(Math.max(parsed, min), max);
}

function parseSourceIds(raw: unknown): string[] | undefined {
  if (typeof raw !== 'string' || !raw.trim()) return undefined;
  const ids = raw
    .split(',')
    .map((s) => s.trim())
    .filter((s) => /^[a-z0-9-]+$/i.test(s));
  return ids.length > 0 ? ids : undefined;
}

async function createApp() {
  const app = express();
  app.disable('x-powered-by');
  app.use(express.json({ limit: '64kb' }));

  // Basic security headers (preserving iframe embedding for preview)
  app.use((_, res, next) => {
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('Referrer-Policy', 'strict-origin-when-cross-origin');
    next();
  });

  // List registered website source adapters
  app.get('/api/sources', (req: Request, res: Response) => {
    const rate = generalRateLimiter.check(getClientKey(req));
    if (!rate.allowed) {
      res.setHeader('Retry-After', String(rate.retryAfterSec));
      res.status(429).json({ error: 'တောင်းဆိုမှု အကြိမ်ရေ များနေပါသည်။ ခဏစောင့်ပြီး ထပ်မံကြိုးစားပါ။' });
      return;
    }

    res.json({
      sources: sourceRegistry.listDescriptors(),
      cache: getCacheStats(),
    });
  });

  // Live connectivity check for a single source adapter
  app.get('/api/sources/:sourceId/check', async (req: Request, res: Response) => {
    const rate = generalRateLimiter.check(getClientKey(req));
    if (!rate.allowed) {
      res.setHeader('Retry-After', String(rate.retryAfterSec));
      res.status(429).json({ error: 'တောင်းဆိုမှု အကြိမ်ရေ များနေပါသည်။ ခဏစောင့်ပြီး ထပ်မံကြိုးစားပါ။' });
      return;
    }

    const sourceId = String(req.params.sourceId || '').trim();
    const adapter = sourceRegistry.getAdapter(sourceId);
    if (!adapter) {
      res.status(404).json({ error: 'Source Adapter မတွေ့ရှိပါ။' });
      return;
    }
    if (!adapter.descriptor.configured) {
      res.json({
        sourceId,
        reachable: false,
        state: 'unconfigured',
        directoryCount: 0,
        durationMs: 0,
        error: 'Website Source အသစ် မချိတ်ဆက်ရသေးပါ။',
      });
      return;
    }

    const start = Date.now();
    const result = await adapter.getDirectory(true);
    res.json({
      sourceId,
      reachable: !result.error && result.entries.length > 0,
      state: result.state,
      directoryCount: result.entries.length,
      durationMs: Date.now() - start,
      error: result.error,
    });
  });

  // Live Sayadaw directory listing
  app.get('/api/directory', async (req: Request, res: Response) => {
    const rate = generalRateLimiter.check(getClientKey(req));
    if (!rate.allowed) {
      res.setHeader('Retry-After', String(rate.retryAfterSec));
      res.status(429).json({ error: 'တောင်းဆိုမှု အကြိမ်ရေ များနေပါသည်။ ခဏစောင့်ပြီး ထပ်မံကြိုးစားပါ။' });
      return;
    }

    const sourceIds = parseSourceIds(req.query.sources);
    const forceRefresh = req.query.refresh === '1';
    const filterQ = sanitizeQuery(req.query.q).toLowerCase();

    const { entries, errors } = await sourceRegistry.getAllDirectories({
      sourceIds,
      forceRefresh,
    });

    const filtered = filterQ
      ? entries.filter(
          (e) =>
            e.name.toLowerCase().normalize('NFC').includes(filterNorm(filterQ)) ||
            e.englishSlug.toLowerCase().includes(filterQ)
        )
      : entries;

    res.json({
      total: filtered.length,
      entries: filtered,
      errors,
    });
  });

  // Real-time search suggestions sourced from live directory + bilingual keyword aliases
  app.get('/api/suggestions', async (req: Request, res: Response) => {
    const rate = generalRateLimiter.check(getClientKey(req));
    if (!rate.allowed) {
      res.setHeader('Retry-After', String(rate.retryAfterSec));
      res.status(429).json({ error: 'Rate limit exceeded', suggestions: [] });
      return;
    }

    const q = sanitizeQuery(req.query.q);
    try {
      const suggestions = await sourceRegistry.getSuggestions(q);
      res.json({ query: q, suggestions });
    } catch {
      res.status(502).json({ query: q, suggestions: [] });
    }
  });

  // Live website search & direct Sayadaw page browse
  app.get('/api/search', async (req: Request, res: Response) => {
    const rate = searchRateLimiter.check(getClientKey(req));
    res.setHeader('X-RateLimit-Remaining', String(rate.remaining));
    if (!rate.allowed) {
      res.setHeader('Retry-After', String(rate.retryAfterSec));
      res.status(429).json({
        error: `ရှာဖွေမှု အကြိမ်ရေ ကန့်သတ်ချက် ပြည့်နေပါသည်။ ${rate.retryAfterSec} စက္ကန့်အကြာတွင် ထပ်မံကြိုးစားပါ။`,
        retryAfterSec: rate.retryAfterSec,
      });
      return;
    }

    const page = parsePositiveInt(req.query.page, 1, 1, 500);
    const pageSize = parsePositiveInt(req.query.pageSize, 20, 5, 50);
    const query = sanitizeQuery(req.query.q);
    const rawPageUrl = typeof req.query.pageUrl === 'string' ? req.query.pageUrl.trim() : '';
    const sayadawHint =
      typeof req.query.sayadaw === 'string' ? sanitizePlainText(req.query.sayadaw).slice(0, 140) : undefined;
    const sourceIds = parseSourceIds(req.query.sources);

    // Direct Sayadaw page browse mode
    if (rawPageUrl) {
      const validated = validateExternalUrl(rawPageUrl);
      if (!validated.valid || !validated.url) {
        res.status(400).json({ error: 'ခွင့်ပြုထားသော မူရင်း Website URL မဟုတ်ပါ။' });
        return;
      }

      const payload = await sourceRegistry.browsePage({
        pageUrl: validated.url,
        sourceId: sourceIds?.[0],
        sayadawHint,
        page,
        pageSize,
        filterQuery: query,
        rateLimitRemaining: rate.remaining,
      });
      res.json(payload);
      return;
    }

    if (!query) {
      res.status(400).json({
        error: 'တရားအမည်၊ ဆရာတော်အမည် သို့မဟုတ် Keyword ရိုက်ထည့်ပေးပါ။',
      });
      return;
    }

    if (req.query.sources === 'none') {
      res.status(400).json({
        error: 'အနည်းဆုံး Website Source တစ်ခုကို ဖွင့်ထားပေးပါ။',
      });
      return;
    }

    const payload = await sourceRegistry.search({
      query,
      page,
      pageSize,
      sourceIds,
      rateLimitRemaining: rate.remaining,
    });

    res.json(payload);
  });

  // Lightweight HEAD inspection for an allowlisted origin audio URL (never downloads or caches audio bytes)
  app.get('/api/audio/inspect', async (req: Request, res: Response) => {
    const rate = generalRateLimiter.check(getClientKey(req));
    if (!rate.allowed) {
      res.setHeader('Retry-After', String(rate.retryAfterSec));
      res.status(429).json({ error: 'တောင်းဆိုမှု အကြိမ်ရေ များနေပါသည်။' });
      return;
    }

    const rawUrl = typeof req.query.url === 'string' ? req.query.url.trim() : '';
    const validated = validateExternalUrl(rawUrl);
    if (!validated.valid || !validated.url) {
      const invalid: AudioInspectResult = {
        audioUrl: rawUrl,
        reachable: false,
        status: null,
        contentType: null,
        contentLength: null,
        acceptRanges: false,
        error: 'Audio URL သည် ခွင့်ပြုထားသော မူရင်း Website မှ မဟုတ်ပါ။',
      };
      res.status(400).json(invalid);
      return;
    }

    try {
      const headRes = await fetch(validated.url, {
        method: 'HEAD',
        redirect: 'follow',
        headers: {
          'User-Agent': 'DhammaAudioPro/1.0 (Audio Stream Verification)',
        },
        signal: AbortSignal.timeout(8000),
      });

      const finalCheck = validateExternalUrl(headRes.url || validated.url);
      if (!finalCheck.valid) {
        res.status(400).json({
          audioUrl: validated.url,
          reachable: false,
          status: headRes.status,
          contentType: null,
          contentLength: null,
          acceptRanges: false,
          error: 'Redirect URL ကို ခွင့်မပြုပါ။',
        } satisfies AudioInspectResult);
        return;
      }

      const lenHeader = headRes.headers.get('content-length');
      const parsedLen = lenHeader ? Number.parseInt(lenHeader, 10) : NaN;
      const result: AudioInspectResult = {
        audioUrl: finalCheck.url || validated.url,
        reachable: headRes.ok,
        status: headRes.status,
        contentType: headRes.headers.get('content-type'),
        contentLength: Number.isFinite(parsedLen) ? parsedLen : null,
        acceptRanges: (headRes.headers.get('accept-ranges') || '').toLowerCase() === 'bytes',
        error: headRes.ok ? null : `မူရင်း Server မှ HTTP ${headRes.status} ပြန်လည်ပေးပို့ပါသည်`,
      };
      res.json(result);
    } catch (err: unknown) {
      const e = err as { name?: string };
      const isTimeout = e?.name === 'TimeoutError' || e?.name === 'AbortError';
      const result: AudioInspectResult = {
        audioUrl: validated.url,
        reachable: false,
        status: null,
        contentType: null,
        contentLength: null,
        acceptRanges: false,
        error: isTimeout
          ? 'Audio Server ချိတ်ဆက်မှု အချိန်ကျော်လွန်သွားပါသည်'
          : 'Audio Server သို့ ချိတ်ဆက်၍ မရနိုင်ပါ',
      };
      res.status(200).json(result);
    }
  });

  // ---------------------------------------------------------------------------
  // Pre-indexed Sayadaw & Dhamma Audio Library API (50,000+ ready pagination)
  // ---------------------------------------------------------------------------
  app.get('/api/library/overview', async (req: Request, res: Response) => {
    const rate = generalRateLimiter.check(getClientKey(req));
    if (!rate.allowed) {
      res.setHeader('Retry-After', String(rate.retryAfterSec));
      res.status(429).json({ error: 'တောင်းဆိုမှု အကြိမ်ရေ များနေပါသည်။' });
      return;
    }
    try {
      await libraryIndex.ensureBootstrapped();
      res.json(libraryIndex.getOverview());
    } catch {
      res.status(502).json({ error: 'တရားတော်စာရင်း ရယူရာတွင် အခက်အခဲရှိပါသည်။' });
    }
  });

  app.get('/api/library/sayadaws', async (req: Request, res: Response) => {
    const rate = generalRateLimiter.check(getClientKey(req));
    if (!rate.allowed) {
      res.setHeader('Retry-After', String(rate.retryAfterSec));
      res.status(429).json({ error: 'တောင်းဆိုမှု အကြိမ်ရေ များနေပါသည်။' });
      return;
    }
    try {
      await libraryIndex.ensureBootstrapped();
      const page = parsePositiveInt(req.query.page, 1, 1, 500);
      const pageSize = parsePositiveInt(req.query.pageSize, 24, 6, 60);
      const q = sanitizeQuery(req.query.q);
      const sort = typeof req.query.sort === 'string' ? req.query.sort.trim() : 'popular';
      const onlyIndexed = req.query.indexed === '1';
      res.json(libraryIndex.listSayadaws({ page, pageSize, q, sort, onlyIndexed }));
    } catch {
      res.status(502).json({ error: 'ဆရာတော်စာရင်း ရယူရာတွင် အခက်အခဲရှိပါသည်။' });
    }
  });

  app.get('/api/library/sayadaws/:id', async (req: Request, res: Response) => {
    const rate = generalRateLimiter.check(getClientKey(req));
    if (!rate.allowed) {
      res.setHeader('Retry-After', String(rate.retryAfterSec));
      res.status(429).json({ error: 'တောင်းဆိုမှု အကြိမ်ရေ များနေပါသည်။' });
      return;
    }
    const id = String(req.params.id || '').trim();
    if (!/^[a-zA-Z0-9_-]{4,64}$/.test(id)) {
      res.status(400).json({ error: 'ဆရာတော် ID မမှန်ကန်ပါ။' });
      return;
    }
    try {
      await libraryIndex.ensureBootstrapped();
      const page = parsePositiveInt(req.query.page, 1, 1, 2000);
      const pageSize = parsePositiveInt(req.query.pageSize, 30, 5, 100);
      const q = sanitizeQuery(req.query.q);
      const categoryId =
        typeof req.query.category === 'string' ? req.query.category.trim().slice(0, 48) : 'all';
      const detail = await libraryIndex.getSayadawDetail({ id, page, pageSize, q, categoryId });
      if (!detail) {
        res.status(404).json({ error: 'ဆရာတော် Profile မတွေ့ရှိပါ။' });
        return;
      }
      res.json(detail);
    } catch {
      res.status(502).json({ error: 'ဆရာတော်၏ တရားတော်စာရင်း ရယူရာတွင် အခက်အခဲရှိပါသည်။' });
    }
  });

  app.get('/api/library/audios', async (req: Request, res: Response) => {
    const rate = generalRateLimiter.check(getClientKey(req));
    if (!rate.allowed) {
      res.setHeader('Retry-After', String(rate.retryAfterSec));
      res.status(429).json({ error: 'တောင်းဆိုမှု အကြိမ်ရေ များနေပါသည်။' });
      return;
    }
    try {
      await libraryIndex.ensureBootstrapped();
      const page = parsePositiveInt(req.query.page, 1, 1, 5000);
      const pageSize = parsePositiveInt(req.query.pageSize, 30, 5, 100);
      const q = sanitizeQuery(req.query.q);
      const categoryId =
        typeof req.query.category === 'string' ? req.query.category.trim().slice(0, 48) : 'all';
      const sayadawId =
        typeof req.query.sayadawId === 'string' && /^[a-zA-Z0-9_-]{4,64}$/.test(req.query.sayadawId)
          ? req.query.sayadawId
          : undefined;
      const sort = typeof req.query.sort === 'string' ? req.query.sort.trim() : 'latest';
      res.json(libraryIndex.listAudios({ page, pageSize, q, categoryId, sayadawId, sort }));
    } catch {
      res.status(502).json({ error: 'တရားတော်စာရင်း ရယူရာတွင် အခက်အခဲရှိပါသည်။' });
    }
  });

  app.get('/api/library/sources', async (req: Request, res: Response) => {
    const rate = generalRateLimiter.check(getClientKey(req));
    if (!rate.allowed) {
      res.setHeader('Retry-After', String(rate.retryAfterSec));
      res.status(429).json({ error: 'တောင်းဆိုမှု အကြိမ်ရေ များနေပါသည်။' });
      return;
    }
    await libraryIndex.ensureBootstrapped();
    res.json({
      stats: libraryIndex.getSyncStatus(),
      sources: libraryIndex.getSources(),
    });
  });

  // ---------------------------------------------------------------------------
  // Secure Allowlisted Portrait Image Proxy (cached 24h, strict host & MIME check)
  // ---------------------------------------------------------------------------
  app.get('/api/media/image', async (req: Request, res: Response) => {
    const rate = mediaRateLimiter.check(getClientKey(req));
    if (!rate.allowed) {
      res.status(429).end();
      return;
    }
    const rawUrl = typeof req.query.url === 'string' ? req.query.url.trim() : '';
    const validated = validateExternalUrl(rawUrl);
    if (!validated.valid || !validated.url) {
      res.status(400).end();
      return;
    }
    try {
      const upstream = await fetch(validated.url, {
        method: 'GET',
        redirect: 'follow',
        headers: {
          'User-Agent': 'DhammaAudioPro/1.0 (Portrait Cache)',
          Accept: 'image/webp,image/jpeg,image/png,image/gif,*/*;q=0.8',
        },
        signal: AbortSignal.timeout(9000),
      });
      const finalCheck = validateExternalUrl(upstream.url || validated.url);
      if (!finalCheck.valid || !upstream.ok) {
        res.status(404).end();
        return;
      }
      const ct = (upstream.headers.get('content-type') || '').toLowerCase();
      if (!ct.startsWith('image/')) {
        res.status(415).end();
        return;
      }
      const len = Number(upstream.headers.get('content-length') || '0');
      if (len > 4 * 1024 * 1024) {
        res.status(413).end();
        return;
      }
      const buf = Buffer.from(await upstream.arrayBuffer());
      if (buf.byteLength > 4 * 1024 * 1024) {
        res.status(413).end();
        return;
      }
      res.setHeader('Content-Type', ct);
      res.setHeader('Cache-Control', 'public, max-age=86400, immutable');
      res.send(buf);
    } catch {
      res.status(502).end();
    }
  });

  // ---------------------------------------------------------------------------
  // Secure Allowlisted Audio Stream Pass-Through (Range-capable, zero RAM buffer)
  // Enables smooth offline Cache API downloads without cross-origin errors.
  // ---------------------------------------------------------------------------
  app.get('/api/media/stream', async (req: Request, res: Response) => {
    const rate = mediaRateLimiter.check(getClientKey(req));
    if (!rate.allowed) {
      res.status(429).json({ error: 'Rate limit exceeded' });
      return;
    }
    const rawUrl = typeof req.query.url === 'string' ? req.query.url.trim() : '';
    const validated = validateExternalUrl(rawUrl);
    if (!validated.valid || !validated.url || !/\.(mp3|m4a|wav|ogg)(?:$|[?#])/i.test(validated.url)) {
      res.status(400).json({ error: 'ခွင့်ပြုထားသော အသံဖိုင် URL မဟုတ်ပါ။' });
      return;
    }

    const controller = new AbortController();
    req.on('close', () => controller.abort());

    try {
      const headers: Record<string, string> = {
        'User-Agent': 'DhammaAudioPro/1.0 (Audio Stream)',
      };
      if (typeof req.headers.range === 'string' && /^bytes=\d*-\d*$/.test(req.headers.range)) {
        headers.Range = req.headers.range;
      }

      const upstream = await fetch(validated.url, {
        method: 'GET',
        redirect: 'follow',
        headers,
        signal: controller.signal,
      });

      const finalCheck = validateExternalUrl(upstream.url || validated.url);
      if (!finalCheck.valid) {
        res.status(400).end();
        return;
      }
      if (!upstream.ok && upstream.status !== 206) {
        res.status(upstream.status).end();
        return;
      }

      const ct = upstream.headers.get('content-type') || 'audio/mpeg';
      res.status(upstream.status);
      res.setHeader('Content-Type', ct);
      const cl = upstream.headers.get('content-length');
      if (cl) res.setHeader('Content-Length', cl);
      const cr = upstream.headers.get('content-range');
      if (cr) res.setHeader('Content-Range', cr);
      const ar = upstream.headers.get('accept-ranges');
      if (ar) res.setHeader('Accept-Ranges', ar);
      res.setHeader('Cache-Control', 'public, max-age=3600');

      if (!upstream.body) {
        res.end();
        return;
      }
      const nodeStream = Readable.fromWeb(upstream.body as unknown as WebReadableStream);
      nodeStream.on('error', () => {
        if (!res.headersSent) res.status(502).end();
        else res.end();
      });
      nodeStream.pipe(res);
    } catch {
      if (!res.headersSent) {
        res.status(502).json({ error: 'အသံဖိုင် ချိတ်ဆက်မှု မအောင်မြင်ပါ။' });
      }
    }
  });

  // ---------------------------------------------------------------------------
  // Admin-Only Server-Verified Sync & Broken Audio Check Endpoints
  // ---------------------------------------------------------------------------
  app.get('/api/admin/sync/status', async (req: Request, res: Response) => {
    const authCheck = await verifyAdminBearer(req);
    if (!authCheck.ok) {
      res.status(403).json({ error: authCheck.reason || 'Forbidden' });
      return;
    }
    res.json({
      stats: libraryIndex.getSyncStatus(),
      sources: libraryIndex.getSources(),
    });
  });

  app.post('/api/admin/sync', async (req: Request, res: Response) => {
    const authCheck = await verifyAdminBearer(req);
    if (!authCheck.ok) {
      res.status(403).json({ error: authCheck.reason || 'Forbidden' });
      return;
    }
    const maxPages = parsePositiveInt(req.body?.maxPages, 35, 1, 200);
    const onlyUnindexed = req.body?.onlyUnindexed !== false;
    const forceRefresh = req.body?.forceRefresh === true;

    // Kick off non-blocking background batch sync so HTTP response returns cleanly
    const current = libraryIndex.getSyncStatus();
    if (current.syncInProgress) {
      res.json({ started: false, message: 'Sync လုပ်ဆောင်နေဆဲ ဖြစ်ပါသည်။', stats: current });
      return;
    }
    void libraryIndex.syncBatch({ maxPages, onlyUnindexed, forceRefresh });
    res.json({
      started: true,
      message: `ဆရာတော်စာမျက်နှာ ${maxPages} ခုအထိ Incremental Sync စတင်နေပါသည်။`,
      stats: libraryIndex.getSyncStatus(),
    });
  });

  app.post('/api/admin/check-broken', async (req: Request, res: Response) => {
    const authCheck = await verifyAdminBearer(req);
    if (!authCheck.ok) {
      res.status(403).json({ error: authCheck.reason || 'Forbidden' });
      return;
    }
    const sampleSize = parsePositiveInt(req.body?.sampleSize, 20, 1, 40);
    const report = await libraryIndex.checkBrokenAudios(sampleSize);
    res.json(report);
  });

  // Frontend serving: Vite middleware in dev, static dist/ in production
  const distDir = path.resolve(__dirname, 'dist');
  if (!IS_PROD) {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else if (fs.existsSync(distDir)) {
    app.use(express.static(distDir, { index: false }));
    app.get('*', (req, res, next) => {
      if (req.path.startsWith('/api/')) {
        next();
        return;
      }
      res.sendFile(path.join(distDir, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Dhamma Audio Pro listening on http://0.0.0.0:${PORT}`);
    // Warm up the real Sayadaw library index immediately in the background
    libraryIndex.startBackgroundWarmup();
    // Periodic 12-hour incremental check for newly added talks without losing existing data
    setInterval(() => {
      void libraryIndex.syncBatch({ maxPages: 20, onlyUnindexed: true }).catch(() => {});
    }, 12 * 60 * 60 * 1000).unref();
  });
}

function filterNorm(s: string): string {
  return s.normalize('NFC').toLowerCase();
}

createApp().catch((err) => {
  console.error('Failed to start server:', err);
  process.exit(1);
});
