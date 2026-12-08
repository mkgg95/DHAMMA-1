const ALLOWED_HOSTS = new Set<string>([
  'dhammadownload.com',
  'www.dhammadownload.com',
]);

const PRIVATE_OR_LOCAL_PATTERNS: RegExp[] = [
  /^localhost$/i,
  /^127\./,
  /^10\./,
  /^192\.168\./,
  /^169\.254\./,
  /^172\.(1[6-9]|2\d|3[0-1])\./,
  /^0\.0\.0\.0$/,
  /^::1$/,
  /^\[::1\]$/,
  /^fc00:/i,
  /^fd00:/i,
  /^fe80:/i,
  /\.local$/i,
  /\.internal$/i,
];

export interface ValidatedUrlResult {
  valid: boolean;
  url?: string;
  hostname?: string;
  reason?: string;
}

export function validateExternalUrl(rawUrl: string, baseUrl?: string): ValidatedUrlResult {
  if (!rawUrl || typeof rawUrl !== 'string') {
    return { valid: false, reason: 'Empty URL' };
  }
  const trimmed = rawUrl.trim();
  if (trimmed.length > 2048) {
    return { valid: false, reason: 'URL exceeds maximum length' };
  }
  if (/^(javascript|data|vbscript|file|blob):/i.test(trimmed)) {
    return { valid: false, reason: 'Disallowed URL scheme' };
  }

  let parsed: URL;
  try {
    parsed = baseUrl ? new URL(trimmed, baseUrl) : new URL(trimmed);
  } catch {
    return { valid: false, reason: 'Malformed URL syntax' };
  }

  if (parsed.protocol !== 'https:' && parsed.protocol !== 'http:') {
    return { valid: false, reason: 'Only HTTP and HTTPS schemes are permitted' };
  }

  const host = parsed.hostname.toLowerCase();
  if (PRIVATE_OR_LOCAL_PATTERNS.some((pattern) => pattern.test(host))) {
    return { valid: false, reason: 'Private or loopback hosts are blocked' };
  }

  if (!ALLOWED_HOSTS.has(host)) {
    return { valid: false, reason: `Host "${host}" is not in the permitted source allowlist` };
  }

  // Upgrade dhammadownload.com links to HTTPS for secure mixed-content-free streaming
  if (parsed.protocol === 'http:') {
    parsed.protocol = 'https:';
  }

  return {
    valid: true,
    url: parsed.href,
    hostname: host,
  };
}

export function isHostAllowed(hostname: string): boolean {
  const lower = hostname.toLowerCase();
  if (PRIVATE_OR_LOCAL_PATTERNS.some((p) => p.test(lower))) {
    return false;
  }
  return ALLOWED_HOSTS.has(lower);
}

export function sanitizePlainText(input: string): string {
  return input
    .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, '')
    .replace(/\u00A0/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
    .normalize('NFC');
}

export function sanitizeQuery(raw: unknown): string {
  if (typeof raw !== 'string') return '';
  return sanitizePlainText(raw).slice(0, 120);
}

// Per-client IP sliding-window rate limiter
interface RateBucket {
  timestamps: number[];
}

export class SlidingWindowRateLimiter {
  private readonly buckets = new Map<string, RateBucket>();
  private readonly maxRequests: number;
  private readonly windowMs: number;

  constructor(maxRequests: number, windowMs: number) {
    this.maxRequests = maxRequests;
    this.windowMs = windowMs;
  }

  check(key: string): { allowed: boolean; remaining: number; retryAfterSec: number } {
    const now = Date.now();
    const cutoff = now - this.windowMs;
    const bucket = this.buckets.get(key) ?? { timestamps: [] };
    bucket.timestamps = bucket.timestamps.filter((t) => t > cutoff);

    if (bucket.timestamps.length >= this.maxRequests) {
      const oldest = bucket.timestamps[0] ?? now;
      const retryAfterSec = Math.max(1, Math.ceil((oldest + this.windowMs - now) / 1000));
      this.buckets.set(key, bucket);
      return { allowed: false, remaining: 0, retryAfterSec };
    }

    bucket.timestamps.push(now);
    this.buckets.set(key, bucket);

    // Occasional cleanup to prevent unbounded memory growth
    if (this.buckets.size > 500) {
      for (const [k, b] of this.buckets.entries()) {
        if (b.timestamps.every((t) => t <= cutoff)) {
          this.buckets.delete(k);
        }
      }
    }

    return {
      allowed: true,
      remaining: Math.max(0, this.maxRequests - bucket.timestamps.length),
      retryAfterSec: 0,
    };
  }
}

// Polite upstream HTML fetcher with short-lived TTL cache, size limit, timeout & concurrency control
interface CacheEntry {
  body: string;
  finalUrl: string;
  fetchedAt: number;
  status: number;
}

const htmlCache = new Map<string, CacheEntry>();
const inflightRequests = new Map<string, Promise<FetchHtmlResult>>();
const CACHE_TTL_MS = 15 * 60 * 1000; // 15 minutes
const MAX_CACHE_ENTRIES = 160;
const MAX_HTML_BYTES = 6 * 1024 * 1024; // 6 MB cap per HTML page
const FETCH_TIMEOUT_MS = 12_000;
const MIN_HOST_DELAY_MS = 90;

let activeUpstreamCount = 0;
const MAX_CONCURRENT_UPSTREAM = 3;
const waitQueue: Array<() => void> = [];
let lastUpstreamRequestAt = 0;

async function acquireUpstreamSlot(): Promise<void> {
  if (activeUpstreamCount >= MAX_CONCURRENT_UPSTREAM) {
    await new Promise<void>((resolve) => waitQueue.push(resolve));
  }
  activeUpstreamCount += 1;
  const elapsed = Date.now() - lastUpstreamRequestAt;
  if (elapsed < MIN_HOST_DELAY_MS) {
    await new Promise((r) => setTimeout(r, MIN_HOST_DELAY_MS - elapsed));
  }
  lastUpstreamRequestAt = Date.now();
}

function releaseUpstreamSlot(): void {
  activeUpstreamCount = Math.max(0, activeUpstreamCount - 1);
  const next = waitQueue.shift();
  if (next) next();
}

export type FetchErrorKind =
  | 'timeout'
  | 'network_error'
  | 'website_unavailable'
  | 'invalid_html'
  | 'blocked_url';

export interface FetchHtmlResult {
  ok: boolean;
  html: string;
  finalUrl: string;
  status: number | null;
  fromCache: boolean;
  errorKind?: FetchErrorKind;
  errorMessage?: string;
}

export async function fetchAllowlistedHtml(
  rawUrl: string,
  options?: { forceRefresh?: boolean; timeoutMs?: number }
): Promise<FetchHtmlResult> {
  const validated = validateExternalUrl(rawUrl);
  if (!validated.valid || !validated.url) {
    return {
      ok: false,
      html: '',
      finalUrl: rawUrl,
      status: null,
      fromCache: false,
      errorKind: 'blocked_url',
      errorMessage: validated.reason ?? 'Invalid URL',
    };
  }

  const targetUrl = validated.url;
  const now = Date.now();

  if (!options?.forceRefresh) {
    const cached = htmlCache.get(targetUrl);
    if (cached && now - cached.fetchedAt < CACHE_TTL_MS) {
      return {
        ok: true,
        html: cached.body,
        finalUrl: cached.finalUrl,
        status: cached.status,
        fromCache: true,
      };
    }
  }

  const existingInflight = inflightRequests.get(targetUrl);
  if (existingInflight && !options?.forceRefresh) {
    return existingInflight;
  }

  const task = (async (): Promise<FetchHtmlResult> => {
    await acquireUpstreamSlot();
    try {
      const response = await fetch(targetUrl, {
        method: 'GET',
        redirect: 'follow',
        headers: {
          'User-Agent': 'DhammaAudioPro/1.0 (Live Directory Search; polite-client)',
          Accept: 'text/html,application/xhtml+xml;q=0.9,*/*;q=0.8',
          'Accept-Language': 'my,en;q=0.9',
        },
        signal: AbortSignal.timeout(options?.timeoutMs ?? FETCH_TIMEOUT_MS),
      });

      // Re-validate final URL after any redirects to prevent open-redirect SSRF
      const finalCheck = validateExternalUrl(response.url || targetUrl);
      if (!finalCheck.valid || !finalCheck.url) {
        return {
          ok: false,
          html: '',
          finalUrl: targetUrl,
          status: response.status,
          fromCache: false,
          errorKind: 'blocked_url',
          errorMessage: 'Redirect target is outside the permitted source allowlist',
        };
      }

      if (!response.ok) {
        return {
          ok: false,
          html: '',
          finalUrl: finalCheck.url,
          status: response.status,
          fromCache: false,
          errorKind: 'website_unavailable',
          errorMessage: `မူရင်း Website မှ HTTP ${response.status} ပြန်လည်ပေးပို့ပါသည်`,
        };
      }

      const contentType = (response.headers.get('content-type') || '').toLowerCase();
      if (contentType && !contentType.includes('html') && !contentType.includes('text/plain') && !contentType.includes('xml')) {
        return {
          ok: false,
          html: '',
          finalUrl: finalCheck.url,
          status: response.status,
          fromCache: false,
          errorKind: 'invalid_html',
          errorMessage: `HTML စာမျက်နှာ မဟုတ်ပါ (${contentType})`,
        };
      }

      const contentLengthHeader = response.headers.get('content-length');
      if (contentLengthHeader && Number(contentLengthHeader) > MAX_HTML_BYTES) {
        return {
          ok: false,
          html: '',
          finalUrl: finalCheck.url,
          status: response.status,
          fromCache: false,
          errorKind: 'invalid_html',
          errorMessage: 'စာမျက်နှာ အရွယ်အစား သတ်မှတ်ချက်ထက် ကျော်လွန်နေပါသည်',
        };
      }

      const arrayBuffer = await response.arrayBuffer();
      if (arrayBuffer.byteLength > MAX_HTML_BYTES) {
        return {
          ok: false,
          html: '',
          finalUrl: finalCheck.url,
          status: response.status,
          fromCache: false,
          errorKind: 'invalid_html',
          errorMessage: 'စာမျက်နှာ အရွယ်အစား သတ်မှတ်ချက်ထက် ကျော်လွန်နေပါသည်',
        };
      }

      const html = new TextDecoder('utf-8', { fatal: false }).decode(arrayBuffer);
      if (!html || (!html.includes('<a') && !html.includes('<A') && !html.includes('<html') && !html.includes('<HTML'))) {
        return {
          ok: false,
          html: '',
          finalUrl: finalCheck.url,
          status: response.status,
          fromCache: false,
          errorKind: 'invalid_html',
          errorMessage: 'မူရင်း Website မှ HTML ဖွဲ့စည်းပုံ မမှန်ကန်ပါ',
        };
      }

      if (htmlCache.size >= MAX_CACHE_ENTRIES) {
        const oldestKey = htmlCache.keys().next().value;
        if (oldestKey) htmlCache.delete(oldestKey);
      }

      htmlCache.set(targetUrl, {
        body: html,
        finalUrl: finalCheck.url,
        fetchedAt: Date.now(),
        status: response.status,
      });

      return {
        ok: true,
        html,
        finalUrl: finalCheck.url,
        status: response.status,
        fromCache: false,
      };
    } catch (err: unknown) {
      const error = err as { name?: string; message?: string };
      if (error?.name === 'TimeoutError' || error?.name === 'AbortError') {
        return {
          ok: false,
          html: '',
          finalUrl: targetUrl,
          status: null,
          fromCache: false,
          errorKind: 'timeout',
          errorMessage: 'မူရင်း Website ချိတ်ဆက်မှု အချိန်ကျော်လွန်သွားပါသည် (Timeout)',
        };
      }
      return {
        ok: false,
        html: '',
        finalUrl: targetUrl,
        status: null,
        fromCache: false,
        errorKind: 'network_error',
        errorMessage: 'မူရင်း Website သို့ ချိတ်ဆက်၍ မရနိုင်ပါ (Network Error)',
      };
    } finally {
      releaseUpstreamSlot();
      inflightRequests.delete(targetUrl);
    }
  })();

  inflightRequests.set(targetUrl, task);
  return task;
}

export function getCacheStats(): { entries: number; ttlMinutes: number; maxConcurrent: number } {
  return {
    entries: htmlCache.size,
    ttlMinutes: Math.round(CACHE_TTL_MS / 60_000),
    maxConcurrent: MAX_CONCURRENT_UPSTREAM,
  };
}
