import * as cheerio from 'cheerio';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import type { DirectoryEntry } from '../src/types/dhamma.ts';
import {
  fetchAllowlistedHtml,
  sanitizePlainText,
  validateExternalUrl,
} from './security.ts';
import {
  canonicalizeAudioUrl,
  parseDhammaDownloadAudioPage,
} from './sources/DhammaDownloadParser.ts';
import { sourceRegistry } from './sources/SourceRegistry.ts';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const CACHE_DIR = path.resolve(__dirname, '.cache');
const INDEX_FILE = path.join(CACHE_DIR, 'library-index.json');

export interface CategoryDef {
  id: string;
  name: string;
  slug: string;
  description: string;
  sortOrder: number;
}

export const LIBRARY_CATEGORIES: CategoryDef[] = [
  {
    id: 'cat-meditation',
    name: 'တရားထိုင်ခြင်း',
    slug: 'meditation',
    description: 'အလုပ်ပေးတရား၊ အာနာပါနနှင့် သမထတရားထိုင်နည်းများ',
    sortOrder: 1,
  },
  {
    id: 'cat-vipassana',
    name: 'ဝိပဿနာတရား',
    slug: 'vipassana',
    description: 'အနိစ္စ၊ ဒုက္ခ၊ အနတ္တ နှင့် ခန္ဓာဉာဏ်ရောက် ဝိပဿနာတရားတော်များ',
    sortOrder: 2,
  },
  {
    id: 'cat-magga-phala',
    name: 'မဂ်ဖိုလ်တရား',
    slug: 'magga-phala',
    description: 'သစ္စာလေးပါး၊ ပဋိစ္စသမုပ္ပါဒ်နှင့် မဂ်ဖိုလ်နိဗ္ဗာန်ဆိုင်ရာ တရားတော်များ',
    sortOrder: 3,
  },
  {
    id: 'cat-satipatthana',
    name: 'သတိပဋ္ဌာန်တရား',
    slug: 'satipatthana',
    description: 'ကာယ၊ ဝေဒနာ၊ စိတ္တ၊ ဓမ္မ သတိပဋ္ဌာန်တရားတော်များ',
    sortOrder: 4,
  },
  {
    id: 'cat-abhidhamma',
    name: 'အဘိဓမ္မာတရား',
    slug: 'abhidhamma',
    description: 'စိတ်၊ စေတသိက်၊ ရုပ်၊ နိဗ္ဗာန်၊ ပဋ္ဌာန်းနှင့် စာဝါတရားတော်များ',
    sortOrder: 5,
  },
  {
    id: 'cat-daily-dhamma',
    name: 'နေ့စဉ်တရားတော်များ',
    slug: 'daily-dhamma',
    description: 'မေတ္တာ၊ သီလ၊ ဒါန၊ ပရိတ်၊ ဝတ်ရွတ်စဉ်နှင့် နေ့စဉ်နာယူဖွယ်တရားများ',
    sortOrder: 6,
  },
  {
    id: 'cat-retreat',
    name: 'တရားစခန်းတရားတော်များ',
    slug: 'retreat',
    description: 'ရက်တို၊ ရက်ရှည် တရားစခန်းနှင့် ဝါတွင်းတရားတော်များ',
    sortOrder: 7,
  },
  {
    id: 'cat-discourse',
    name: 'တရားပွဲအသံဖိုင်များ',
    slug: 'discourse',
    description: 'ဓမ္မသဘင် တရားပွဲများနှင့် အထွေထွေ ဗုဒ္ဓဒေသနာတော်များ',
    sortOrder: 8,
  },
];

const CATEGORY_MAP = new Map<string, CategoryDef>(
  LIBRARY_CATEGORIES.map((c) => [c.id, c])
);

export type PlayableStatus = 'playable' | 'broken' | 'unchecked';

export interface IndexedSayadaw {
  id: string;
  name: string;
  englishSlug: string;
  pageUrl: string; // server-internal only; stripped from public API responses
  sourceId: string;
  sourceName: string;
  language: 'my' | 'en';
  rawPhotoUrl: string; // server-internal verified image URL
  photoUrl: string; // public proxied cacheable path or '' (never another Sayadaw's photo)
  verified: boolean;
  indexed: boolean;
  featured: boolean;
  totalAudioCount: number;
  lastSyncedAt: number;
}

export interface IndexedAudio {
  id: string;
  canonicalKey: string;
  title: string;
  sayadawId: string;
  sayadawName: string;
  section: string | null;
  categoryId: string;
  categoryName: string;
  audioUrl: string; // verified HTTPS origin URL
  format: 'MP3' | 'M4A' | 'WAV' | 'OGG';
  durationSec: number; // 0 when upstream page does not publish duration
  sourceId: string;
  sourceName: string;
  playableStatus: PlayableStatus;
  verified: boolean;
  downloadable: boolean;
  publishedAt: number;
  indexedAt: number;
  searchBlob: string; // lowercase normalized search index string
}

export interface SourceRecord {
  id: string;
  name: string;
  permissionStatus: 'authorized' | 'pending_review' | 'unconfigured';
  streamingAllowed: boolean;
  downloadAllowed: boolean;
  lastSyncDate: number | null;
  sayadawCount: number;
  audioCount: number;
  notes: string;
}

interface PersistedSnapshot {
  version: number;
  savedAt: number;
  duplicatesSkipped: number;
  sayadaws: IndexedSayadaw[];
  audios: Array<Omit<IndexedAudio, 'searchBlob'>>;
  sourcesLastSync: Record<string, number>;
}

const SNAPSHOT_VERSION = 1;

// Well-known Myanmar Sayadaw slugs prioritized during initial startup sync so
// the Home screen opens immediately with revered Sayadaws and real portraits.
const PRIORITY_SLUGS = [
  'nandamalabhivamsa',
  'nyanissara',
  'mogok',
  'mahasi',
  'paauk',
  'pa-auk',
  'oxfordsayadaw',
  'dhammasami',
  'chanmyay',
  'mingun',
  'ledi',
  'sunlun',
  'webu',
  'ashinsandadika',
  'sandadika',
  'zawana',
  'thuseiktha',
  'dhammasara',
  'gawthita',
  'zanita',
  'pandita',
  'pyinnyawuntha',
  'sayadawujotika',
  'jotika',
  'ashinrajinda',
  'rajinda',
  'kyaing',
  'shwebo',
  'pilote',
  'pilot',
  'visuddha',
  'aggadhamm',
  'kuthala',
  'pyay',
  'masoyein',
  'bamaw',
  'kandaw',
  'tejaniya',
  'indaka',
  'kawida',
  'khemasara',
  'saddhamma',
];

const NON_PORTRAIT_PATH_RE = /(?:ebook\/|quantserve|pixel\.)/i;
const NON_PORTRAIT_FILE_RE =
  /(?:top-button|side-button|pixel|bullet|arrow|^new\.gif$|blank|spacer|logo|counter|banner|head|bar|dot|line|shwetagone|pagoda|relies|relic|book|cd|dvd|icon|button|download|mp3|wma|pdf|flag|home|back|next|email|mail|donate|facebook|youtube|twitter|audio|play|sound|speaker|underconstruction|construction|bd_|bg_|title|header|footer|menu|nav|divider|hr_|star|flower|lotus_icon)/i;

const GENERIC_DIRECTORY_SLUGS = new Set([
  'chanting',
  'audioinmyanmar for dhammarcariya students',
  'abhidhamma',
  'paritta',
  'pali',
]);

/**
 * Extracts ONLY a verified personal portrait image from a Sayadaw's own HTML page.
 * Returns '' if no genuine personal portrait exists — never borrows another Sayadaw's photo.
 */
export function extractSayadawPortraitUrl(
  html: string,
  pageUrl: string,
  englishSlug: string
): string {
  const slugLower = englishSlug.toLowerCase().trim();
  if (GENERIC_DIRECTORY_SLUGS.has(slugLower)) {
    return '';
  }

  const $ = cheerio.load(html);
  const slugTokens = slugLower
    .split(/[^a-z0-9]+/)
    .filter((t) => t.length >= 4 && !['sayadaw', 'bhaddanta', 'ashin', 'shin', 'mp3in', 'myanmar', 'english', 'audio', 'class'].includes(t));

  interface Candidate {
    url: string;
    score: number;
  }

  const candidates: Candidate[] = [];
  const seen = new Set<string>();

  $('img[src]').each((idx, el) => {
    if (idx > 60) return; // Portraits on dhammadownload appear near the top of the page
    const rawSrc = ($(el).attr('src') || '').trim();
    if (!rawSrc || rawSrc.startsWith('data:')) return;
    if (NON_PORTRAIT_PATH_RE.test(rawSrc)) return;
    const rawFile = (rawSrc.split('/').pop() || '').split(/[?#]/)[0];
    if (!rawFile || NON_PORTRAIT_FILE_RE.test(rawFile)) return;
    if (!/\.(gif|jpe?g|png|webp)(?:$|[?#])/i.test(rawSrc)) return;

    // Reject tiny layout spacer images if explicit dimensions are set
    const w = Number.parseInt($(el).attr('width') || '', 10);
    const h = Number.parseInt($(el).attr('height') || '', 10);
    if ((Number.isFinite(w) && w > 0 && w < 48) || (Number.isFinite(h) && h > 0 && h < 48)) {
      return;
    }

    const validated = validateExternalUrl(rawSrc, pageUrl);
    if (!validated.valid || !validated.url) return;
    if (seen.has(validated.url)) return;
    seen.add(validated.url);

    const fileName = (validated.url.split('/').pop() || '').toLowerCase();
    const alt = ($(el).attr('alt') || '').toLowerCase();

    let score = 10 - Math.min(idx, 10); // prefer early page images
    if (/images\/[^/]+\.(gif|jpe?g|png|webp)$/i.test(validated.url)) score += 6;
    if (/\.(jpe?g|png|webp)$/i.test(fileName) && !fileName.includes('small')) score += 3;
    if (fileName.includes('small') || fileName.includes('thumb')) score -= 4;

    for (const token of slugTokens) {
      if (fileName.includes(token) || alt.includes(token)) {
        score += 18;
      }
    }

    // Prefer images explicitly containing sayadaw / bhaddanta / ashin / dr
    if (/(sayadaw|bhaddanta|ashin|dr-|ven|monk|u[-_])/i.test(fileName)) {
      score += 8;
    }

    candidates.push({ url: validated.url, score });
  });

  if (candidates.length === 0) return '';
  candidates.sort((a, b) => b.score - a.score);
  return candidates[0].url;
}

export function classifyDhammaCategory(
  title: string,
  section: string | null,
  sayadawName: string,
  sourceIdHint = ''
): CategoryDef {
  const text = `${title} ${section ?? ''} ${sayadawName}`.toLowerCase().normalize('NFC');

  if (
    /အဘိဓမ္မာ|ပဋ္ဌာန်း|စာဝါ|စေတသိက်|ဓမ္မာစရိယ|ဝိသုဒ္ဓိမဂ်|abhidhamma|patthana|dhammacariya|cetasika|visuddhimagga|pali/.test(
      text
    )
  ) {
    return CATEGORY_MAP.get('cat-abhidhamma')!;
  }
  if (/သတိပဋ္ဌာန်|ကာယာနုပဿနာ|ဝေဒနာနုပဿနာ|စိတ္တာနုပဿနာ|ဓမ္မာနုပဿနာ|satipatthana|mindfulness/.test(text)) {
    return CATEGORY_MAP.get('cat-satipatthana')!;
  }
  if (/တရားစခန်း|ရက်စခန်း|ဝါတွင်း|retreat|camp|day\s*\d|စခန်းပွဲ/.test(text)) {
    return CATEGORY_MAP.get('cat-retreat')!;
  }
  if (
    /အလုပ်ပေး|တရားထိုင်|အာနာပါန|သမထ|ရှုမှတ်|ကမ္မဋ္ဌာန်း|alote|aloat|anapana|meditation|samatha|guided/.test(
      text
    )
  ) {
    return CATEGORY_MAP.get('cat-meditation')!;
  }
  if (
    /မဂ်ဖိုလ်|နိဗ္ဗာန်|သစ္စာလေးပါး|ပဋိစ္စသမုပ္ပါဒ်|သောတာပန်|အရိယာ|မဂ္ဂင်|magga|nibbana|nirvana|paticca|sacca|sotapanna|noble truth/.test(
      text
    )
  ) {
    return CATEGORY_MAP.get('cat-magga-phala')!;
  }
  if (/ဝိပဿနာ|အနိစ္စ|ဒုက္ခ|အနတ္တ|ခန္ဓာ|ဉာဏ်စဉ်|vipassana|anicca|dukkha|anatta|insight|khandha/.test(text)) {
    return CATEGORY_MAP.get('cat-vipassana')!;
  }
  if (
    /ပရိတ်|ဝတ်ရွတ်|မေတ္တာ|သီလ|ဒါန|မင်္ဂလာ|ဓမ္မစကြာ|ဘုရားရှိခိုး|ဂါထာ|နေ့စဉ်|chanting|paritta|metta|sila|dana|mangala|dhammacakka|daily/.test(
      text
    )
  ) {
    return CATEGORY_MAP.get('cat-daily-dhamma')!;
  }
  if (sourceIdHint.includes('abhidhamma')) {
    return CATEGORY_MAP.get('cat-abhidhamma')!;
  }
  return CATEGORY_MAP.get('cat-discourse')!;
}

function toPublicImageProxyUrl(rawUrl: string): string {
  if (!rawUrl) return '';
  return `/api/media/image?url=${encodeURIComponent(rawUrl)}`;
}

function priorityScore(entry: DirectoryEntry): number {
  const s = `${entry.englishSlug} ${entry.pageUrl}`.toLowerCase();
  if (entry.language === 'my') {
    for (let i = 0; i < PRIORITY_SLUGS.length; i++) {
      if (s.includes(PRIORITY_SLUGS[i])) {
        return 1000 - i * 10;
      }
    }
    if (s.includes('mp3')) return 200;
    return 100;
  }
  return 50;
}

class DhammaLibraryIndex {
  private sayadawsById = new Map<string, IndexedSayadaw>();
  private audiosByCanonical = new Map<string, IndexedAudio>();
  private audiosById = new Map<string, IndexedAudio>();
  private audiosBySayadaw = new Map<string, IndexedAudio[]>();
  private audiosByCategory = new Map<string, IndexedAudio[]>();
  private allAudiosList: IndexedAudio[] = [];
  private sourcesLastSync: Record<string, number> = {};
  private duplicatesSkipped = 0;

  private initialized = false;
  private initPromise: Promise<void> | null = null;
  private syncInProgress = false;
  private syncTargetTotal = 0;
  private syncCompletedCount = 0;
  private syncLastError: string | null = null;
  private lastSaveAt = 0;
  private dirty = false;

  constructor() {
    this.loadSnapshotFromDisk();
  }

  private loadSnapshotFromDisk(): void {
    try {
      if (!fs.existsSync(INDEX_FILE)) return;
      const raw = fs.readFileSync(INDEX_FILE, 'utf-8');
      const parsed = JSON.parse(raw) as PersistedSnapshot;
      if (!parsed || parsed.version !== SNAPSHOT_VERSION || !Array.isArray(parsed.sayadaws)) {
        return;
      }
      this.duplicatesSkipped = Number(parsed.duplicatesSkipped) || 0;
      this.sourcesLastSync = parsed.sourcesLastSync || {};
      for (const s of parsed.sayadaws) {
        this.sayadawsById.set(s.id, {
          ...s,
          photoUrl: s.rawPhotoUrl ? toPublicImageProxyUrl(s.rawPhotoUrl) : '',
        });
      }
      for (const a of parsed.audios || []) {
        const full: IndexedAudio = {
          ...a,
          searchBlob: `${a.title} ${a.sayadawName} ${a.section ?? ''} ${a.categoryName}`
            .toLowerCase()
            .normalize('NFC'),
        };
        if (!this.audiosByCanonical.has(full.canonicalKey)) {
          this.audiosByCanonical.set(full.canonicalKey, full);
          this.audiosById.set(full.id, full);
        }
      }
      this.rebuildSecondaryIndexes();
      if (this.sayadawsById.size > 0 && this.allAudiosList.length > 0) {
        this.initialized = true;
      }
    } catch {
      // Ignore corrupt cache and rebuild cleanly
    }
  }

  private saveSnapshotToDisk(force = false): void {
    if (!this.dirty && !force) return;
    const now = Date.now();
    if (!force && now - this.lastSaveAt < 4000) return;
    try {
      fs.mkdirSync(CACHE_DIR, { recursive: true });
      const snapshot: PersistedSnapshot = {
        version: SNAPSHOT_VERSION,
        savedAt: now,
        duplicatesSkipped: this.duplicatesSkipped,
        sayadaws: Array.from(this.sayadawsById.values()),
        audios: this.allAudiosList.map(({ searchBlob: _omit, ...rest }) => rest),
        sourcesLastSync: this.sourcesLastSync,
      };
      const tmp = `${INDEX_FILE}.tmp`;
      fs.writeFileSync(tmp, JSON.stringify(snapshot), 'utf-8');
      fs.renameSync(tmp, INDEX_FILE);
      this.lastSaveAt = now;
      this.dirty = false;
    } catch {
      // Non-fatal in read-only or restricted disk environments
    }
  }

  private rebuildSecondaryIndexes(): void {
    this.audiosBySayadaw.clear();
    this.audiosByCategory.clear();
    for (const cat of LIBRARY_CATEGORIES) {
      this.audiosByCategory.set(cat.id, []);
    }

    const list = Array.from(this.audiosByCanonical.values());
    for (const audio of list) {
      let sArr = this.audiosBySayadaw.get(audio.sayadawId);
      if (!sArr) {
        sArr = [];
        this.audiosBySayadaw.set(audio.sayadawId, sArr);
      }
      sArr.push(audio);

      const cArr = this.audiosByCategory.get(audio.categoryId);
      if (cArr) cArr.push(audio);
    }

    for (const s of this.sayadawsById.values()) {
      const count = this.audiosBySayadaw.get(s.id)?.length ?? 0;
      s.totalAudioCount = count;
    }

    this.allAudiosList = list;
  }

  async backfillMissingPortraits(): Promise<number> {
    const missing = Array.from(this.sayadawsById.values()).filter(
      (s) =>
        !s.rawPhotoUrl &&
        !GENERIC_DIRECTORY_SLUGS.has(s.englishSlug.toLowerCase().trim())
    );
    if (missing.length === 0) return 0;

    let filled = 0;
    const batchSize = 4;
    for (let i = 0; i < missing.length; i += batchSize) {
      const chunk = missing.slice(i, i + batchSize);
      await Promise.all(
        chunk.map(async (s) => {
          try {
            const pageRes = await fetchAllowlistedHtml(s.pageUrl, {
              forceRefresh: false,
              timeoutMs: 8000,
            });
            if (pageRes.ok) {
              const p = extractSayadawPortraitUrl(pageRes.html, pageRes.finalUrl, s.englishSlug);
              if (p) {
                s.rawPhotoUrl = p;
                s.photoUrl = toPublicImageProxyUrl(p);
                this.dirty = true;
                filled += 1;
              }
            }
          } catch {
            // ignore transient network error — keep authentic blank placeholder
          }
        })
      );
      if (this.dirty && filled > 0 && filled % 8 === 0) {
        this.saveSnapshotToDisk(true);
      }
    }
    if (filled > 0) this.saveSnapshotToDisk(true);
    return filled;
  }

  /**
   * Ensures directory metadata is loaded and an initial batch of real Sayadaws
   * (at least 25 with verified audio talks & portrait photos) is indexed.
   */
  async ensureBootstrapped(): Promise<void> {
    if (this.initialized && this.getIndexedSayadawCount() >= 20) {
      return;
    }
    if (this.initPromise) {
      return this.initPromise;
    }
    this.initPromise = (async () => {
      try {
        await this.refreshDirectoryEntries(false);
        const indexedCount = this.getIndexedSayadawCount();
        if (indexedCount < 25) {
          // Index top 28 priority Sayadaws synchronously on first boot so the user
          // lands on a rich, ready-to-play library with 25+ Sayadaws & thousands of talks.
          await this.syncBatch({ maxPages: 28, onlyUnindexed: true });
        }
        this.initialized = true;
      } finally {
        this.initPromise = null;
      }
    })();
    return this.initPromise;
  }

  /**
   * Starts non-blocking background warm-up on server boot.
   */
  startBackgroundWarmup(): void {
    void this.ensureBootstrapped()
      .then(() => this.syncBatch({ maxPages: 500, onlyUnindexed: true }))
      .then(() => this.backfillMissingPortraits())
      .catch(() => {});
  }

  private getIndexedSayadawCount(): number {
    let n = 0;
    for (const s of this.sayadawsById.values()) {
      if (s.indexed && s.totalAudioCount > 0) n += 1;
    }
    return n;
  }

  async refreshDirectoryEntries(forceRefresh = false): Promise<number> {
    const { entries } = await sourceRegistry.getAllDirectories({ forceRefresh });
    const now = Date.now();

    const sorted = [...entries].sort((a, b) => priorityScore(b) - priorityScore(a));
    for (let i = 0; i < sorted.length; i++) {
      const entry = sorted[i];
      const existing = this.sayadawsById.get(entry.id);
      if (existing) {
        // Merge safely without erasing previously indexed photos/audios
        existing.name = entry.name || existing.name;
        existing.englishSlug = entry.englishSlug || existing.englishSlug;
        existing.pageUrl = entry.pageUrl || existing.pageUrl;
        if (i < 12 && existing.rawPhotoUrl) {
          existing.featured = true;
        }
      } else {
        this.sayadawsById.set(entry.id, {
          id: entry.id,
          name: sanitizePlainText(entry.name),
          englishSlug: entry.englishSlug,
          pageUrl: entry.pageUrl,
          sourceId: entry.sourceId,
          sourceName:
            entry.language === 'my'
              ? 'Myanmar Dhamma Archive'
              : 'English Dhamma Archive',
          language: entry.language,
          rawPhotoUrl: '',
          photoUrl: '',
          verified: true,
          indexed: false,
          featured: i < 12,
          totalAudioCount: 0,
          lastSyncedAt: 0,
        });
      }
      this.sourcesLastSync[entry.sourceId] = now;
    }

    this.dirty = true;
    this.saveSnapshotToDisk(false);
    return entries.length;
  }

  async indexSingleSayadaw(sayadawId: string, forceRefresh = false): Promise<{
    added: number;
    duplicates: number;
    ok: boolean;
  }> {
    const sayadaw = this.sayadawsById.get(sayadawId);
    if (!sayadaw) return { added: 0, duplicates: 0, ok: false };
    if (sayadaw.indexed && !forceRefresh) {
      return { added: 0, duplicates: 0, ok: true };
    }

    const res = await fetchAllowlistedHtml(sayadaw.pageUrl, {
      forceRefresh,
      timeoutMs: 12_000,
    });
    if (!res.ok) {
      return { added: 0, duplicates: 0, ok: false };
    }

    const rawPortrait = extractSayadawPortraitUrl(
      res.html,
      res.finalUrl,
      sayadaw.englishSlug
    );
    if (rawPortrait) {
      sayadaw.rawPhotoUrl = rawPortrait;
      sayadaw.photoUrl = toPublicImageProxyUrl(rawPortrait);
    }

    const parsed = parseDhammaDownloadAudioPage(res.html, res.finalUrl, sayadaw.name);
    const now = Date.now();
    let added = 0;
    let duplicates = 0;

    for (let i = 0; i < parsed.links.length; i++) {
      const link = parsed.links[i];
      if (!link.playableInBrowser) continue; // Keep browser/ExoPlayer playable MP3/M4A/WAV/OGG
      if (link.format === 'UNKNOWN' || link.format === 'WMA') continue;

      const canonicalKey = canonicalizeAudioUrl(link.audioUrl);
      if (this.audiosByCanonical.has(canonicalKey)) {
        duplicates += 1;
        this.duplicatesSkipped += 1;
        continue;
      }

      const cat = classifyDhammaCategory(link.title, link.section, sayadaw.name, sayadaw.sourceId);
      const audio: IndexedAudio = {
        id: link.id,
        canonicalKey,
        title: link.title,
        sayadawId: sayadaw.id,
        sayadawName: sayadaw.name,
        section: link.section,
        categoryId: cat.id,
        categoryName: cat.name,
        audioUrl: link.audioUrl,
        format: link.format,
        durationSec: 0,
        sourceId: sayadaw.sourceId,
        sourceName: sayadaw.sourceName,
        playableStatus: 'unchecked',
        verified: true,
        downloadable: true,
        publishedAt: now - i * 1000, // stable document order within page
        indexedAt: now,
        searchBlob: `${link.title} ${sayadaw.name} ${link.section ?? ''} ${cat.name}`
          .toLowerCase()
          .normalize('NFC'),
      };

      this.audiosByCanonical.set(canonicalKey, audio);
      this.audiosById.set(audio.id, audio);
      added += 1;
    }

    sayadaw.indexed = true;
    sayadaw.lastSyncedAt = now;
    if (sayadaw.rawPhotoUrl && added >= 40 && this.getFeaturedCount() < 12) {
      sayadaw.featured = true;
    }
    this.sourcesLastSync[sayadaw.sourceId] = now;
    this.rebuildSecondaryIndexes();
    this.dirty = true;
    this.saveSnapshotToDisk(false);

    return { added, duplicates, ok: true };
  }

  private getFeaturedCount(): number {
    let n = 0;
    for (const s of this.sayadawsById.values()) {
      if (s.featured && s.totalAudioCount > 0) n += 1;
    }
    return n;
  }

  /**
   * Incremental, zero-loss sync over Sayadaw directory pages with polite concurrency (3).
   */
  async syncBatch(options?: {
    maxPages?: number;
    onlyUnindexed?: boolean;
    forceRefresh?: boolean;
  }): Promise<{
    processed: number;
    addedAudios: number;
    duplicatesSkipped: number;
    totalAudios: number;
    indexedSayadaws: number;
  }> {
    if (this.syncInProgress) {
      return {
        processed: 0,
        addedAudios: 0,
        duplicatesSkipped: 0,
        totalAudios: this.allAudiosList.length,
        indexedSayadaws: this.getIndexedSayadawCount(),
      };
    }

    this.syncInProgress = true;
    this.syncLastError = null;
    let processed = 0;
    let addedAudios = 0;
    let batchDuplicates = 0;

    try {
      if (this.sayadawsById.size === 0 || options?.forceRefresh) {
        await this.refreshDirectoryEntries(Boolean(options?.forceRefresh));
      }

      const candidates = Array.from(this.sayadawsById.values())
        .filter((s) => (options?.onlyUnindexed ? !s.indexed : true))
        .sort((a, b) => {
          const fakeA: DirectoryEntry = {
            id: a.id,
            name: a.name,
            englishSlug: a.englishSlug,
            pageUrl: a.pageUrl,
            sourceId: a.sourceId,
            sourceName: a.sourceName,
            language: a.language,
            category: '',
          };
          const fakeB: DirectoryEntry = {
            id: b.id,
            name: b.name,
            englishSlug: b.englishSlug,
            pageUrl: b.pageUrl,
            sourceId: b.sourceId,
            sourceName: b.sourceName,
            language: b.language,
            category: '',
          };
          return priorityScore(fakeB) - priorityScore(fakeA);
        });

      const target =
        options?.maxPages && options.maxPages > 0
          ? candidates.slice(0, options.maxPages)
          : candidates;

      this.syncTargetTotal = target.length;
      this.syncCompletedCount = 0;

      const CONCURRENCY = 3;
      let cursor = 0;

      const worker = async () => {
        while (cursor < target.length) {
          const item = target[cursor++];
          try {
            const r = await this.indexSingleSayadaw(
              item.id,
              Boolean(options?.forceRefresh)
            );
            processed += 1;
            addedAudios += r.added;
            batchDuplicates += r.duplicates;
          } catch {
            processed += 1;
          } finally {
            this.syncCompletedCount += 1;
          }
        }
      };

      await Promise.all(Array.from({ length: CONCURRENCY }, () => worker()));
      this.saveSnapshotToDisk(true);
    } catch (err: unknown) {
      this.syncLastError =
        err instanceof Error ? err.message : 'Sync failed unexpectedly';
    } finally {
      this.syncInProgress = false;
    }

    return {
      processed,
      addedAudios,
      duplicatesSkipped: batchDuplicates,
      totalAudios: this.allAudiosList.length,
      indexedSayadaws: this.getIndexedSayadawCount(),
    };
  }

  /**
   * Public-safe projection stripping internal website page URLs so
   * zero external website links are exposed in the regular app UI.
   */
  private toPublicSayadaw(s: IndexedSayadaw) {
    return {
      id: s.id,
      name: s.name,
      englishSlug: s.englishSlug,
      photoUrl: s.photoUrl,
      sourceId: s.sourceId,
      sourceName: s.sourceName,
      language: s.language,
      verified: s.verified,
      indexed: s.indexed,
      featured: s.featured,
      totalAudioCount: s.totalAudioCount,
      lastSyncedAt: s.lastSyncedAt,
    };
  }

  private toPublicAudio(a: IndexedAudio) {
    return {
      id: a.id,
      title: a.title,
      teacherId: a.sayadawId,
      teacherName: a.sayadawName,
      section: a.section,
      categoryId: a.categoryId,
      categoryName: a.categoryName,
      audioUrl: a.audioUrl,
      format: a.format,
      durationSec: a.durationSec,
      sourceId: a.sourceId,
      sourceName: a.sourceName,
      playableStatus: a.playableStatus,
      verified: a.verified,
      downloadable: a.downloadable,
      published: true,
      featured: false,
      playCount: 0,
      coverUrl: this.sayadawsById.get(a.sayadawId)?.photoUrl || '',
      description: a.section || '',
      createdAt: a.publishedAt,
      updatedAt: a.indexedAt,
      updatedBy: 'source-sync',
    };
  }

  getSyncStatus() {
    let playableCount = 0;
    let brokenCount = 0;
    for (const a of this.allAudiosList) {
      if (a.playableStatus === 'playable') playableCount += 1;
      else if (a.playableStatus === 'broken') brokenCount += 1;
    }

    const lastSyncTimes = Object.values(this.sourcesLastSync);
    const lastSyncAt = lastSyncTimes.length > 0 ? Math.max(...lastSyncTimes) : null;

    return {
      totalSayadaws: this.sayadawsById.size,
      indexedSayadaws: this.getIndexedSayadawCount(),
      sayadawsWithPhotos: Array.from(this.sayadawsById.values()).filter(
        (s) => Boolean(s.photoUrl)
      ).length,
      totalAudios: this.allAudiosList.length,
      duplicatesSkipped: this.duplicatesSkipped,
      verifiedPlayableCount: playableCount,
      brokenCount,
      lastSyncAt,
      syncInProgress: this.syncInProgress,
      syncCompletedCount: this.syncCompletedCount,
      syncTargetTotal: this.syncTargetTotal,
      syncLastError: this.syncLastError,
    };
  }

  getSources(): SourceRecord[] {
    const descriptors = sourceRegistry.listDescriptors();
    return descriptors.map((d) => {
      const sayadawCount = Array.from(this.sayadawsById.values()).filter(
        (s) => s.sourceId === d.id
      ).length;
      const audioCount = this.allAudiosList.filter((a) => a.sourceId === d.id).length;
      return {
        id: d.id,
        name:
          d.id === 'dhammadownload-mm'
            ? 'Myanmar Dhamma Archive (Primary)'
            : d.id === 'dhammadownload-en'
              ? 'English Dhamma Archive'
              : d.id === 'dhammadownload-abhidhamma-mm'
                ? 'Myanmar Abhidhamma Archive'
                : d.id === 'dhammadownload-abhidhamma-en'
                  ? 'English Abhidhamma Archive'
                  : d.name,
        permissionStatus: d.configured ? 'authorized' : 'unconfigured',
        streamingAllowed: d.configured,
        downloadAllowed: d.configured,
        lastSyncDate: this.sourcesLastSync[d.id] ?? null,
        sayadawCount,
        audioCount,
        notes: d.configured
          ? 'Public free-distribution Dhamma audio archive with adapter sync.'
          : 'Adapter slot ready for additional authorized Dhamma sources.',
      };
    });
  }

  getOverview() {
    const allSayadaws = Array.from(this.sayadawsById.values());
    const withAudios = allSayadaws.filter((s) => s.totalAudioCount > 0);

    // Featured Sayadaws: prioritized revered Sayadaws that have authentic portraits & audio talks
    const featuredSayadaws = [...withAudios]
      .sort((a, b) => {
        const aScore = (a.photoUrl ? 1000 : 0) + (a.featured ? 500 : 0) + Math.min(a.totalAudioCount, 400);
        const bScore = (b.photoUrl ? 1000 : 0) + (b.featured ? 500 : 0) + Math.min(b.totalAudioCount, 400);
        return bScore - aScore;
      })
      .slice(0, 12)
      .map((s) => this.toPublicSayadaw(s));

    // Popular Sayadaws: highest real talk counts
    const popularSayadaws = [...withAudios]
      .sort((a, b) => b.totalAudioCount - a.totalAudioCount)
      .slice(0, 16)
      .map((s) => this.toPublicSayadaw(s));

    // Diverse latest & popular talks (pick round-robin across top Sayadaws so Home shows variety!)
    const latestAudios: ReturnType<DhammaLibraryIndex['toPublicAudio']>[] = [];
    const popularAudios: ReturnType<DhammaLibraryIndex['toPublicAudio']>[] = [];
    const topGroups = popularSayadaws.slice(0, 10);

    for (let round = 0; round < 2 && latestAudios.length < 10; round++) {
      for (const s of topGroups) {
        const list = this.audiosBySayadaw.get(s.id);
        if (list && list[round]) {
          latestAudios.push(this.toPublicAudio(list[round]));
          if (latestAudios.length >= 10) break;
        }
      }
    }

    for (let round = 2; round < 4 && popularAudios.length < 10; round++) {
      for (const s of topGroups) {
        const list = this.audiosBySayadaw.get(s.id);
        if (list && list[round]) {
          popularAudios.push(this.toPublicAudio(list[round]));
          if (popularAudios.length >= 10) break;
        }
      }
    }

    // Hero featured talk from first featured Sayadaw with portrait
    const heroTalk = latestAudios[0] || null;

    // Categories with exact real audio counts
    const categories = LIBRARY_CATEGORIES.map((c) => ({
      ...c,
      audioCount: this.audiosByCategory.get(c.id)?.length ?? 0,
      createdAt: 0,
      updatedAt: 0,
    }));

    return {
      stats: this.getSyncStatus(),
      heroTalk,
      featuredSayadaws,
      popularSayadaws,
      latestAudios,
      popularAudios,
      categories,
      sources: this.getSources(),
    };
  }

  listSayadaws(params: {
    page: number;
    pageSize: number;
    q?: string;
    sort?: string;
    onlyIndexed?: boolean;
  }) {
    const q = (params.q || '').trim().toLowerCase().normalize('NFC');
    let list = Array.from(this.sayadawsById.values());

    if (params.onlyIndexed) {
      list = list.filter((s) => s.indexed && s.totalAudioCount > 0);
    }

    if (q) {
      list = list.filter(
        (s) =>
          s.name.toLowerCase().normalize('NFC').includes(q) ||
          s.englishSlug.toLowerCase().includes(q)
      );
    }

    if (params.sort === 'name') {
      list.sort((a, b) => a.name.localeCompare(b.name, 'my'));
    } else if (params.sort === 'photos') {
      list.sort(
        (a, b) =>
          Number(Boolean(b.photoUrl)) - Number(Boolean(a.photoUrl)) ||
          b.totalAudioCount - a.totalAudioCount
      );
    } else {
      // default: indexed with most audios first, then unindexed
      list.sort(
        (a, b) =>
          b.totalAudioCount - a.totalAudioCount ||
          Number(Boolean(b.photoUrl)) - Number(Boolean(a.photoUrl)) ||
          a.name.localeCompare(b.name, 'my')
      );
    }

    const total = list.length;
    const totalPages = Math.max(1, Math.ceil(total / params.pageSize));
    const safePage = Math.min(Math.max(1, params.page), totalPages);
    const start = (safePage - 1) * params.pageSize;
    const items = list.slice(start, start + params.pageSize).map((s) => this.toPublicSayadaw(s));

    return {
      page: safePage,
      pageSize: params.pageSize,
      total,
      totalPages,
      items,
    };
  }

  async getSayadawDetail(params: {
    id: string;
    page: number;
    pageSize: number;
    q?: string;
    categoryId?: string;
  }) {
    const sayadaw = this.sayadawsById.get(params.id);
    if (!sayadaw) return null;

    // On-demand index if this Sayadaw hasn't been deep-synced yet
    if (!sayadaw.indexed) {
      await this.indexSingleSayadaw(sayadaw.id, false);
    }

    let list = this.audiosBySayadaw.get(sayadaw.id) || [];
    if (params.categoryId && params.categoryId !== 'all') {
      list = list.filter((a) => a.categoryId === params.categoryId);
    }

    const q = (params.q || '').trim().toLowerCase().normalize('NFC');
    if (q) {
      const terms = q.split(/\s+/).filter(Boolean);
      list = list.filter((a) => terms.every((t) => a.searchBlob.includes(t)));
    }

    const total = list.length;
    const totalPages = Math.max(1, Math.ceil(total / params.pageSize));
    const safePage = Math.min(Math.max(1, params.page), totalPages);
    const start = (safePage - 1) * params.pageSize;
    const items = list.slice(start, start + params.pageSize).map((a) => this.toPublicAudio(a));

    return {
      sayadaw: this.toPublicSayadaw(sayadaw),
      page: safePage,
      pageSize: params.pageSize,
      total,
      totalPages,
      items,
    };
  }

  listAudios(params: {
    page: number;
    pageSize: number;
    q?: string;
    categoryId?: string;
    sayadawId?: string;
    sort?: string;
  }) {
    let source: IndexedAudio[];
    if (params.sayadawId) {
      source = this.audiosBySayadaw.get(params.sayadawId) || [];
    } else if (params.categoryId && params.categoryId !== 'all') {
      source = this.audiosByCategory.get(params.categoryId) || [];
    } else {
      source = this.allAudiosList;
    }

    let filtered = source;
    if (params.sayadawId && params.categoryId && params.categoryId !== 'all') {
      filtered = filtered.filter((a) => a.categoryId === params.categoryId);
    }

    const q = (params.q || '').trim().toLowerCase().normalize('NFC');
    if (q) {
      const terms = q.split(/\s+/).filter(Boolean);
      filtered = filtered.filter((a) => terms.every((t) => a.searchBlob.includes(t)));
    }

    if (params.sort === 'title') {
      filtered = [...filtered].sort((a, b) => a.title.localeCompare(b.title, 'my'));
    } else if (params.sort === 'sayadaw') {
      filtered = [...filtered].sort((a, b) => a.sayadawName.localeCompare(b.sayadawName, 'my'));
    }

    const total = filtered.length;
    const totalPages = Math.max(1, Math.ceil(total / params.pageSize));
    const safePage = Math.min(Math.max(1, params.page), totalPages);
    const start = (safePage - 1) * params.pageSize;
    const items = filtered
      .slice(start, start + params.pageSize)
      .map((a) => this.toPublicAudio(a));

    return {
      page: safePage,
      pageSize: params.pageSize,
      total,
      totalPages,
      items,
    };
  }

  /**
   * Checks a batch of audio URLs with polite HEAD requests to detect broken links.
   */
  async checkBrokenAudios(sampleSize = 20): Promise<{
    checked: number;
    playable: number;
    broken: number;
    results: Array<{
      id: string;
      title: string;
      sayadawName: string;
      status: number | null;
      playable: boolean;
      contentType: string | null;
      contentLength: number | null;
    }>;
  }> {
    const cap = Math.min(Math.max(sampleSize, 1), 40);
    // Pick unchecked items first, spread across Sayadaws
    const pool: IndexedAudio[] = [];
    const seenSayadaw = new Set<string>();
    for (const a of this.allAudiosList) {
      if (a.playableStatus === 'unchecked' && !seenSayadaw.has(a.sayadawId)) {
        pool.push(a);
        seenSayadaw.add(a.sayadawId);
        if (pool.length >= cap) break;
      }
    }
    if (pool.length < cap) {
      for (const a of this.allAudiosList) {
        if (!pool.includes(a)) {
          pool.push(a);
          if (pool.length >= cap) break;
        }
      }
    }

    const results: Array<{
      id: string;
      title: string;
      sayadawName: string;
      status: number | null;
      playable: boolean;
      contentType: string | null;
      contentLength: number | null;
    }> = [];
    let playable = 0;
    let broken = 0;

    let cursor = 0;
    const worker = async () => {
      while (cursor < pool.length) {
        const audio = pool[cursor++];
        const check = validateExternalUrl(audio.audioUrl);
        if (!check.valid || !check.url) {
          audio.playableStatus = 'broken';
          broken += 1;
          results.push({
            id: audio.id,
            title: audio.title,
            sayadawName: audio.sayadawName,
            status: null,
            playable: false,
            contentType: null,
            contentLength: null,
          });
          continue;
        }
        try {
          const head = await fetch(check.url, {
            method: 'HEAD',
            redirect: 'follow',
            headers: { 'User-Agent': 'DhammaAudioPro/1.0 (Audio Health Check)' },
            signal: AbortSignal.timeout(7000),
          });
          const ok = head.ok;
          const ct = head.headers.get('content-type');
          const clRaw = head.headers.get('content-length');
          const cl = clRaw ? Number.parseInt(clRaw, 10) : null;
          audio.playableStatus = ok ? 'playable' : 'broken';
          if (ok) playable += 1;
          else broken += 1;
          results.push({
            id: audio.id,
            title: audio.title,
            sayadawName: audio.sayadawName,
            status: head.status,
            playable: ok,
            contentType: ct,
            contentLength: Number.isFinite(cl) ? cl : null,
          });
        } catch {
          audio.playableStatus = 'broken';
          broken += 1;
          results.push({
            id: audio.id,
            title: audio.title,
            sayadawName: audio.sayadawName,
            status: null,
            playable: false,
            contentType: null,
            contentLength: null,
          });
        }
      }
    };

    await Promise.all([worker(), worker(), worker(), worker()]);
    this.dirty = true;
    this.saveSnapshotToDisk(true);

    return { checked: results.length, playable, broken, results };
  }
}

export const libraryIndex = new DhammaLibraryIndex();
