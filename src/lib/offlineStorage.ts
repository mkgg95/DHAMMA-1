import type { DhammaAudio, DownloadRecord } from '../types/app';

const IDB_NAME = 'dhamma-audio-offline-db';
const IDB_VERSION = 2;
const IDB_STORE = 'audioFiles';
const IDB_PARTIAL_STORE = 'partialFiles';

// Legacy Cache API store kept read/delete compatible for previously downloaded talks
const LEGACY_CACHE_NAME = 'dhamma-audio-pro-offline-v1';
const METADATA_KEY = 'dhamma_pro_downloads_v2';
const MIN_VALID_AUDIO_BYTES = 1024; // Reject empty/tiny corrupt responses

interface StoredAudioEntry {
  audioUrl: string;
  audioId: string;
  contentType: string;
  size: number;
  savedAt: number;
  blob: Blob;
}

interface StoredPartialEntry {
  audioUrl: string;
  audioId: string;
  contentType: string;
  totalBytes: number | null;
  updatedAt: number;
  blob: Blob;
}

const activeControllers = new Map<string, AbortController>();
let idbPromise: Promise<IDBDatabase> | null = null;
let persistRequested = false;

function openAudioDb(): Promise<IDBDatabase> {
  if (typeof window === 'undefined' || !('indexedDB' in window)) {
    return Promise.reject(new Error('IndexedDB is unavailable in this browser.'));
  }
  if (idbPromise) return idbPromise;

  idbPromise = new Promise<IDBDatabase>((resolve, reject) => {
    const req = window.indexedDB.open(IDB_NAME, IDB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      if (!db.objectStoreNames.contains(IDB_STORE)) {
        db.createObjectStore(IDB_STORE, { keyPath: 'audioUrl' });
      }
      if (!db.objectStoreNames.contains(IDB_PARTIAL_STORE)) {
        db.createObjectStore(IDB_PARTIAL_STORE, { keyPath: 'audioUrl' });
      }
    };
    req.onsuccess = () => {
      const db = req.result;
      db.onversionchange = () => {
        db.close();
        idbPromise = null;
      };
      resolve(db);
    };
    req.onerror = () => {
      idbPromise = null;
      reject(req.error ?? new Error('Failed to open IndexedDB.'));
    };
    req.onblocked = () => {
      idbPromise = null;
      reject(new Error('IndexedDB open blocked by another tab.'));
    };
  });

  return idbPromise;
}

async function idbPutAudio(entry: StoredAudioEntry): Promise<void> {
  const db = await openAudioDb();
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(IDB_STORE, 'readwrite');
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error ?? new Error('IndexedDB write failed.'));
    tx.onabort = () => reject(tx.error ?? new Error('IndexedDB write aborted.'));
    tx.objectStore(IDB_STORE).put(entry);
  });
}

async function idbGetAudio(audioUrl: string): Promise<StoredAudioEntry | null> {
  try {
    const db = await openAudioDb();
    return await new Promise<StoredAudioEntry | null>((resolve, reject) => {
      const tx = db.transaction(IDB_STORE, 'readonly');
      const req = tx.objectStore(IDB_STORE).get(audioUrl);
      req.onsuccess = () => resolve((req.result as StoredAudioEntry | undefined) ?? null);
      req.onerror = () => reject(req.error ?? new Error('IndexedDB read failed.'));
    });
  } catch {
    return null;
  }
}

async function idbDeleteAudio(audioUrl: string): Promise<void> {
  try {
    const db = await openAudioDb();
    await new Promise<void>((resolve) => {
      const tx = db.transaction(IDB_STORE, 'readwrite');
      tx.oncomplete = () => resolve();
      tx.onerror = () => resolve();
      tx.onabort = () => resolve();
      tx.objectStore(IDB_STORE).delete(audioUrl);
    });
  } catch {
    // ignore
  }
}

async function idbClearAll(): Promise<void> {
  try {
    const db = await openAudioDb();
    await new Promise<void>((resolve) => {
      const stores = db.objectStoreNames.contains(IDB_PARTIAL_STORE)
        ? [IDB_STORE, IDB_PARTIAL_STORE]
        : [IDB_STORE];
      const tx = db.transaction(stores, 'readwrite');
      tx.oncomplete = () => resolve();
      tx.onerror = () => resolve();
      tx.onabort = () => resolve();
      tx.objectStore(IDB_STORE).clear();
      if (db.objectStoreNames.contains(IDB_PARTIAL_STORE)) {
        tx.objectStore(IDB_PARTIAL_STORE).clear();
      }
    });
  } catch {
    // ignore
  }
}

async function idbPutPartial(entry: StoredPartialEntry): Promise<void> {
  try {
    const db = await openAudioDb();
    if (!db.objectStoreNames.contains(IDB_PARTIAL_STORE)) return;
    await new Promise<void>((resolve) => {
      const tx = db.transaction(IDB_PARTIAL_STORE, 'readwrite');
      tx.oncomplete = () => resolve();
      tx.onerror = () => resolve();
      tx.onabort = () => resolve();
      tx.objectStore(IDB_PARTIAL_STORE).put(entry);
    });
  } catch {
    // ignore partial save error (e.g. quota)
  }
}

async function idbGetPartial(audioUrl: string): Promise<StoredPartialEntry | null> {
  try {
    const db = await openAudioDb();
    if (!db.objectStoreNames.contains(IDB_PARTIAL_STORE)) return null;
    return await new Promise<StoredPartialEntry | null>((resolve) => {
      const tx = db.transaction(IDB_PARTIAL_STORE, 'readonly');
      const req = tx.objectStore(IDB_PARTIAL_STORE).get(audioUrl);
      req.onsuccess = () => resolve((req.result as StoredPartialEntry | undefined) ?? null);
      req.onerror = () => resolve(null);
    });
  } catch {
    return null;
  }
}

async function idbDeletePartial(audioUrl: string): Promise<void> {
  try {
    const db = await openAudioDb();
    if (!db.objectStoreNames.contains(IDB_PARTIAL_STORE)) return;
    await new Promise<void>((resolve) => {
      const tx = db.transaction(IDB_PARTIAL_STORE, 'readwrite');
      tx.oncomplete = () => resolve();
      tx.onerror = () => resolve();
      tx.onabort = () => resolve();
      tx.objectStore(IDB_PARTIAL_STORE).delete(audioUrl);
    });
  } catch {
    // ignore
  }
}

/**
 * Request persistent browser storage so OS / browser cache eviction does not wipe
 * user-downloaded Dhamma talks across restarts.
 */
export async function requestPersistentStorage(): Promise<boolean> {
  if (typeof navigator === 'undefined' || !navigator.storage?.persist) return false;
  try {
    if (navigator.storage.persisted && (await navigator.storage.persisted())) {
      persistRequested = true;
      return true;
    }
    if (!persistRequested) {
      persistRequested = true;
      return await navigator.storage.persist();
    }
    return false;
  } catch {
    return false;
  }
}

export async function getStoragePersistenceStatus(): Promise<boolean | null> {
  if (typeof navigator === 'undefined' || !navigator.storage?.persisted) return null;
  try {
    return await navigator.storage.persisted();
  } catch {
    return null;
  }
}

function isQuotaError(err: unknown): boolean {
  if (!err || typeof err !== 'object') return false;
  const e = err as { name?: string; message?: string; code?: number };
  return (
    e.name === 'QuotaExceededError' ||
    e.name === 'NS_ERROR_DOM_QUOTA_REACHED' ||
    e.code === 22 ||
    e.code === 1014 ||
    /quota|storage full|disk full/i.test(e.message || '')
  );
}

function looksLikeValidAudioHeader(head: Uint8Array): boolean {
  if (head.length < 4) return false;
  // Reject obvious HTML/XML/JSON error bodies
  const asciiPrefix = String.fromCharCode(...head.slice(0, Math.min(head.length, 16)))
    .trimStart()
    .toLowerCase();
  if (
    asciiPrefix.startsWith('<!doctype') ||
    asciiPrefix.startsWith('<html') ||
    asciiPrefix.startsWith('<?xml') ||
    asciiPrefix.startsWith('{')
  ) {
    return false;
  }
  // ID3v2 tag (MP3)
  if (head[0] === 0x49 && head[1] === 0x44 && head[2] === 0x33) return true;
  // MPEG audio frame sync (MP3 / ADTS AAC)
  if (head[0] === 0xff && (head[1] & 0xe0) === 0xe0) return true;
  // OggS
  if (head[0] === 0x4f && head[1] === 0x67 && head[2] === 0x67 && head[3] === 0x53) return true;
  // RIFF (WAV)
  if (head[0] === 0x52 && head[1] === 0x49 && head[2] === 0x46 && head[3] === 0x46) return true;
  // fLaC
  if (head[0] === 0x66 && head[1] === 0x4c && head[2] === 0x61 && head[3] === 0x43) return true;
  // MP4 / M4A ('ftyp' at offset 4)
  if (
    head.length >= 8 &&
    head[4] === 0x66 &&
    head[5] === 0x74 &&
    head[6] === 0x79 &&
    head[7] === 0x70
  ) {
    return true;
  }
  return false;
}

function isDisallowedContentType(contentType: string): boolean {
  const ct = contentType.toLowerCase();
  return (
    ct.includes('text/html') ||
    ct.includes('application/xhtml') ||
    ct.includes('application/json') ||
    ct.includes('text/plain') ||
    ct.includes('application/xml') ||
    ct.includes('text/xml')
  );
}

export function loadDownloadRecords(): DownloadRecord[] {
  try {
    const raw = window.localStorage.getItem(METADATA_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw) as unknown;
    if (!Array.isArray(parsed)) return [];
    return (parsed as DownloadRecord[]).map((rec) =>
      // Any download interrupted by an app restart resumes in paused state — never marked completed
      rec.status === 'downloading' ? { ...rec, status: 'paused' } : rec
    );
  } catch {
    return [];
  }
}

export function saveDownloadRecords(records: DownloadRecord[]): void {
  try {
    window.localStorage.setItem(METADATA_KEY, JSON.stringify(records));
  } catch {
    // ignore metadata quota error
  }
}

export async function estimateStorageUsage(): Promise<{
  usageBytes: number | null;
  quotaBytes: number | null;
  lowStorage: boolean;
}> {
  if (typeof navigator === 'undefined' || !navigator.storage?.estimate) {
    return { usageBytes: null, quotaBytes: null, lowStorage: false };
  }
  try {
    const est = await navigator.storage.estimate();
    const usage = typeof est.usage === 'number' ? est.usage : null;
    const quota = typeof est.quota === 'number' ? est.quota : null;
    const remaining = usage !== null && quota !== null ? quota - usage : null;
    // Warn if under 120 MB remaining or > 90% full
    const lowStorage =
      (remaining !== null && remaining < 120 * 1024 * 1024) ||
      (usage !== null && quota !== null && quota > 0 && usage / quota > 0.9);
    return { usageBytes: usage, quotaBytes: quota, lowStorage };
  } catch {
    return { usageBytes: null, quotaBytes: null, lowStorage: false };
  }
}

export function isWifiConnectionOrUnknown(): boolean {
  const nav = navigator as Navigator & {
    connection?: { type?: string; effectiveType?: string; saveData?: boolean };
  };
  const type = nav.connection?.type;
  if (!type) return true; // Desktop/Safari does not expose type
  return type === 'wifi' || type === 'ethernet';
}

export async function hasPersistedAudioFile(audioUrl: string): Promise<boolean> {
  const idbEntry = await idbGetAudio(audioUrl);
  if (idbEntry && idbEntry.blob && idbEntry.blob.size >= MIN_VALID_AUDIO_BYTES) {
    return true;
  }
  if (typeof window !== 'undefined' && 'caches' in window) {
    try {
      const cache = await caches.open(LEGACY_CACHE_NAME);
      const match = await cache.match(audioUrl);
      if (match) return true;
    } catch {
      // ignore
    }
  }
  return false;
}

/**
 * Reconciles metadata records against actual persisted IndexedDB / Cache API bytes.
 * Ensures a missing or evicted file is NEVER shown as "completed / Downloaded".
 */
export async function verifyPersistedDownloads(
  records: DownloadRecord[]
): Promise<{ records: DownloadRecord[]; changed: boolean }> {
  let changed = false;
  const verified = await Promise.all(
    records.map(async (rec) => {
      if (rec.status !== 'completed') return rec;
      const exists = await hasPersistedAudioFile(rec.audioUrl);
      if (exists) return rec;
      changed = true;
      return {
        ...rec,
        status: 'failed' as const,
        progress: 0,
        errorMessage: 'Browser Storage ထဲမှ ဖိုင်ပျောက်ဆုံးနေပါသည်။ ထပ်မံ Download လုပ်ပါ။',
      };
    })
  );
  return { records: verified, changed };
}

export async function startOfflineDownload(
  audio: DhammaAudio,
  callbacks: {
    onProgress: (patch: Partial<DownloadRecord>) => void;
    onComplete: (bytes: number) => void;
    onError: (message: string, paused?: boolean) => void;
  }
): Promise<'completed' | 'paused' | 'failed'> {
  if (!audio.downloadable) {
    callbacks.onError('ဤတရားတော်ကို Offline Download ပြုလုပ်ခွင့် ပိတ်ထားပါသည်။');
    return 'failed';
  }
  if (!/^https?:\/\//i.test(audio.audioUrl || '')) {
    callbacks.onError('Audio URL မမှန်ကန်ပါ။');
    return 'failed';
  }
  if (typeof window === 'undefined' || !('indexedDB' in window)) {
    callbacks.onError('ဤ Browser တွင် IndexedDB Offline Storage မပံ့ပိုးပါ။');
    return 'failed';
  }

  activeControllers.get(audio.id)?.abort();
  const controller = new AbortController();
  activeControllers.set(audio.id, controller);

  let resumeBaseBlob: Blob | null = null;
  let resumeContentType = 'audio/mpeg';
  let knownTotalBytes: number | null = null;
  const sessionChunks: Uint8Array[] = [];
  let sessionReceived = 0;

  try {
    void requestPersistentStorage();

    // Load any saved partial bytes so Pause -> Resume continues via HTTP Range
    const existingPartial = await idbGetPartial(audio.audioUrl);
    const existingBytes = existingPartial?.blob?.size ?? 0;

    const isAllowlistedArchive = /^https?:\/\/(www\.)?dhammadownload\.com\//i.test(
      audio.audioUrl
    );
    const fetchUrl = isAllowlistedArchive
      ? `/api/media/stream?url=${encodeURIComponent(audio.audioUrl)}`
      : audio.audioUrl;

    const headers: Record<string, string> = {};
    if (existingBytes > 0) {
      headers['Range'] = `bytes=${existingBytes}-`;
    }

    const response = await fetch(fetchUrl, {
      method: 'GET',
      mode: isAllowlistedArchive ? 'same-origin' : 'cors',
      cache: 'no-store',
      headers,
      signal: controller.signal,
    });

    if (response.status === 416 && existingPartial) {
      // Stale partial range — clear partial and ask caller to retry cleanly
      await idbDeletePartial(audio.audioUrl);
      callbacks.onError('Download Range မကိုက်ညီပါ။ ထပ်မံနှိပ်၍ စတင်ပါ။');
      return 'failed';
    }

    if (!response.ok) {
      if (response.status === 404) {
        await idbDeletePartial(audio.audioUrl);
        callbacks.onError('မူရင်း Server တွင် Audio ဖိုင်မတွေ့ပါ (HTTP 404)');
      } else if (response.status === 403 || response.status === 401) {
        callbacks.onError(`Server မှ Download ခွင့်ပြုချက် မပေးပါ (HTTP ${response.status})`);
      } else if (response.status === 429) {
        callbacks.onError('တောင်းဆိုမှု များလွန်းသဖြင့် ခေတ္တစောင့်ပြီး ထပ်မံကြိုးစားပါ (HTTP 429)');
      } else {
        callbacks.onError(`Download မအောင်မြင်ပါ (HTTP ${response.status})`);
      }
      return 'failed';
    }

    const isPartialAppend = response.status === 206 && existingBytes > 0 && Boolean(existingPartial);
    if (isPartialAppend && existingPartial) {
      resumeBaseBlob = existingPartial.blob;
      resumeContentType = existingPartial.contentType || 'audio/mpeg';
    } else if (existingBytes > 0) {
      // Server ignored Range and returned full 200 OK — discard old partial
      await idbDeletePartial(audio.audioUrl);
    }

    const contentType = response.headers.get('content-type') || resumeContentType || 'audio/mpeg';
    resumeContentType = contentType;
    if (isDisallowedContentType(contentType)) {
      await idbDeletePartial(audio.audioUrl);
      callbacks.onError(`Audio ဖိုင်အစစ် မဟုတ်ပါ (${contentType})`);
      return 'failed';
    }

    const contentRange = response.headers.get('content-range');
    const rangeTotalMatch = contentRange?.match(/\/(\d+)$/);
    const totalHeader = response.headers.get('content-length');
    const parsedLen = totalHeader ? Number.parseInt(totalHeader, 10) : null;
    const baseOffset = isPartialAppend ? existingBytes : 0;
    const totalBytes = rangeTotalMatch
      ? Number.parseInt(rangeTotalMatch[1], 10)
      : parsedLen && Number.isFinite(parsedLen) && parsedLen > 0
        ? baseOffset + parsedLen
        : existingPartial?.totalBytes ?? null;
    knownTotalBytes = totalBytes;

    // Pre-check remaining browser storage quota for remaining bytes if file size is known
    if (totalBytes && navigator.storage?.estimate) {
      try {
        const est = await navigator.storage.estimate();
        if (typeof est.quota === 'number' && typeof est.usage === 'number') {
          const remaining = est.quota - est.usage;
          const needed = Math.max(0, totalBytes - baseOffset);
          if (needed > remaining - 16 * 1024 * 1024) {
            callbacks.onError(
              'Browser Storage နေရာလွတ် မလုံလောက်ပါ။ မလိုအပ်သော Offline ဖိုင်အချို့ကို ဖျက်ပြီး ထပ်မံကြိုးစားပါ။'
            );
            return 'failed';
          }
        }
      } catch {
        // continue and rely on QuotaExceededError catch
      }
    }

    if (baseOffset > 0 && totalBytes && totalBytes > 0) {
      callbacks.onProgress({
        status: 'downloading',
        bytesDownloaded: baseOffset,
        totalBytes,
        progress: Math.min(99, Math.round((baseOffset / totalBytes) * 100)),
        errorMessage: null,
      });
    }

    let merged: Blob;

    if (!response.body) {
      const tailBlob = await response.blob();
      sessionReceived = tailBlob.size;
      merged = resumeBaseBlob
        ? new Blob([resumeBaseBlob, tailBlob], { type: contentType })
        : tailBlob;
    } else {
      const reader = response.body.getReader();
      let lastEmit = Date.now();
      let lastBytes = baseOffset;

      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        if (value) {
          sessionChunks.push(value);
          sessionReceived += value.byteLength;
          const totalReceived = baseOffset + sessionReceived;
          const now = Date.now();
          const dt = now - lastEmit;
          if (dt > 280) {
            const bytesPerSec = Math.max(0, Math.round(((totalReceived - lastBytes) * 1000) / dt));
            lastEmit = now;
            lastBytes = totalReceived;
            const pct =
              totalBytes && totalBytes > 0
                ? Math.min(99, Math.round((totalReceived / totalBytes) * 100))
                : 0;
            callbacks.onProgress({
              status: 'downloading',
              bytesDownloaded: totalReceived,
              totalBytes,
              bytesPerSec,
              progress: pct,
              errorMessage: null,
            });
          }
        }
      }
      const parts: BlobPart[] = resumeBaseBlob
        ? [resumeBaseBlob, ...(sessionChunks as BlobPart[])]
        : (sessionChunks as BlobPart[]);
      merged = new Blob(parts, { type: contentType });
    }

    // Verify real non-empty audio file
    if (merged.size < MIN_VALID_AUDIO_BYTES) {
      await idbDeletePartial(audio.audioUrl);
      callbacks.onError('Audio ဖိုင်အရွယ်အစား မပြည့်စုံပါ (ဖိုင်ပျက် သို့မဟုတ် 0 bytes)');
      return 'failed';
    }

    // Verify full byte count when Content-Length / Content-Range was provided
    if (totalBytes && merged.size < totalBytes) {
      // Save partial progress so next tap resumes instead of starting over
      await idbPutPartial({
        audioUrl: audio.audioUrl,
        audioId: audio.id,
        contentType,
        totalBytes,
        updatedAt: Date.now(),
        blob: merged,
      });
      callbacks.onError(
        `ဖိုင် Download မပြည့်စုံဘဲ ပြတ်တောက်သွားပါသည် (${Math.round((merged.size / totalBytes) * 100)}% သိမ်းထားပြီး — ဆက်လက် Download လုပ်နိုင်သည်)`
      );
      return 'failed';
    }

    // Inspect first 16 bytes to ensure response isn't a disguised HTML/JSON error page
    const headBuf = new Uint8Array(await merged.slice(0, 16).arrayBuffer());
    const ctLower = contentType.toLowerCase();
    const isExplicitAudioMime = ctLower.startsWith('audio/') || ctLower.includes('ogg');
    if (!looksLikeValidAudioHeader(headBuf) && !isExplicitAudioMime) {
      await idbDeletePartial(audio.audioUrl);
      callbacks.onError('Download ရရှိသောဖိုင်သည် ဖွင့်နိုင်သော Audio format မဟုတ်ပါ။');
      return 'failed';
    }

    // Persist verified complete Blob to IndexedDB `audioFiles` store
    await idbPutAudio({
      audioUrl: audio.audioUrl,
      audioId: audio.id,
      contentType,
      size: merged.size,
      savedAt: Date.now(),
      blob: merged,
    });

    // Read-back integrity check before ever reporting "completed"
    const stored = await idbGetAudio(audio.audioUrl);
    if (!stored || !stored.blob || stored.blob.size !== merged.size) {
      callbacks.onError('IndexedDB ထဲသို့ သိမ်းဆည်းမှု အတည်မပြုနိုင်ပါ။ ထပ်မံကြိုးစားပါ။');
      return 'failed';
    }

    // Promote complete: remove any temporary partial entry
    await idbDeletePartial(audio.audioUrl);

    callbacks.onComplete(stored.blob.size);
    return 'completed';
  } catch (err: unknown) {
    const e = err as { name?: string };
    // Persist downloaded partial chunks on Pause/Abort so Resume continues via HTTP Range
    if (sessionReceived > 0 || resumeBaseBlob) {
      const parts: BlobPart[] = resumeBaseBlob
        ? [resumeBaseBlob, ...(sessionChunks as BlobPart[])]
        : (sessionChunks as BlobPart[]);
      const partialBlob = new Blob(parts, { type: resumeContentType });
      if (partialBlob.size > 0) {
        await idbPutPartial({
          audioUrl: audio.audioUrl,
          audioId: audio.id,
          contentType: resumeContentType,
          totalBytes: knownTotalBytes,
          updatedAt: Date.now(),
          blob: partialBlob,
        });
        const pct =
          knownTotalBytes && knownTotalBytes > 0
            ? Math.min(99, Math.round((partialBlob.size / knownTotalBytes) * 100))
            : 0;
        callbacks.onProgress({
          bytesDownloaded: partialBlob.size,
          totalBytes: knownTotalBytes,
          bytesPerSec: null,
          progress: pct,
        });
      }
    }

    if (e?.name === 'AbortError') {
      callbacks.onError('Download ခေတ္တရပ်ထားပါသည်', true);
      return 'paused';
    }
    if (isQuotaError(err)) {
      callbacks.onError(
        'Browser Storage ပြည့်နေပါသည်။ သိမ်းဆည်းထားသော ဖိုင်အချို့ကို ဖျက်ပြီးမှ ထပ်မံ Download လုပ်ပါ။'
      );
      return 'failed';
    }
    if (typeof navigator !== 'undefined' && navigator.onLine === false) {
      callbacks.onError('အင်တာနက် ချိတ်ဆက်မှု ပြတ်တောက်နေပါသည်။');
      return 'failed';
    }
    callbacks.onError(
      'Network သို့မဟုတ် CORS ခွင့်ပြုချက်ကြောင့် Download မအောင်မြင်ပါ။ ထပ်မံကြိုးစားပါ။'
    );
    return 'failed';
  } finally {
    activeControllers.delete(audio.id);
  }
}

export function pauseOrCancelDownload(audioId: string): void {
  const controller = activeControllers.get(audioId);
  if (controller) {
    controller.abort();
    activeControllers.delete(audioId);
  }
}

export function pauseAllActiveDownloads(): void {
  for (const controller of activeControllers.values()) {
    controller.abort();
  }
  activeControllers.clear();
}

export async function removeOfflineAudio(audioUrl: string): Promise<void> {
  await Promise.all([idbDeleteAudio(audioUrl), idbDeletePartial(audioUrl)]);
  if (typeof window !== 'undefined' && 'caches' in window) {
    try {
      const cache = await caches.open(LEGACY_CACHE_NAME);
      await cache.delete(audioUrl);
    } catch {
      // ignore
    }
  }
}

export async function clearAllOfflineAudio(): Promise<void> {
  await idbClearAll();
  if (typeof window !== 'undefined' && 'caches' in window) {
    try {
      await caches.delete(LEGACY_CACHE_NAME);
    } catch {
      // ignore
    }
  }
}

export async function getOfflinePlaybackBlobUrl(audioUrl: string): Promise<string | null> {
  // 1. Prefer verified IndexedDB persistent storage
  const idbEntry = await idbGetAudio(audioUrl);
  if (idbEntry && idbEntry.blob && idbEntry.blob.size >= MIN_VALID_AUDIO_BYTES) {
    return URL.createObjectURL(idbEntry.blob);
  }
  // 2. Transparent fallback for legacy Cache API downloads
  if (typeof window !== 'undefined' && 'caches' in window) {
    try {
      const cache = await caches.open(LEGACY_CACHE_NAME);
      const match = await cache.match(audioUrl);
      if (!match) return null;
      const blob = await match.blob();
      if (blob.size < MIN_VALID_AUDIO_BYTES) return null;
      return URL.createObjectURL(blob);
    } catch {
      return null;
    }
  }
  return null;
}
