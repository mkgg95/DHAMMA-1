import type {
  AudioSearchResult,
  MatchStatus,
  PlaybackHistoryItem,
  SourceOutcomeState,
} from '../types/dhamma';

export function isSafeHttpUrl(rawUrl: string): boolean {
  if (!rawUrl) return false;
  try {
    const parsed = new URL(rawUrl);
    return parsed.protocol === 'https:' || parsed.protocol === 'http:';
  } catch {
    return false;
  }
}

export function formatTime(seconds: number | null | undefined): string {
  if (seconds === null || seconds === undefined || !Number.isFinite(seconds) || seconds < 0) {
    return '--:--';
  }
  const total = Math.floor(seconds);
  const hrs = Math.floor(total / 3600);
  const mins = Math.floor((total % 3600) / 60);
  const secs = total % 60;
  const pad = (n: number) => String(n).padStart(2, '0');
  if (hrs > 0) {
    return `${hrs}:${pad(mins)}:${pad(secs)}`;
  }
  return `${pad(mins)}:${pad(secs)}`;
}

export function formatBytes(bytes: number | null | undefined): string {
  if (!bytes || !Number.isFinite(bytes) || bytes <= 0) return 'မသိရှိပါ';
  const mb = bytes / (1024 * 1024);
  if (mb >= 1) return `${mb.toFixed(1)} MB`;
  const kb = bytes / 1024;
  return `${kb.toFixed(0)} KB`;
}

export function formatMatchStatus(status: MatchStatus): string {
  switch (status) {
    case 'title_match':
      return 'တရားခေါင်းစဉ် တိုက်ဆိုင်တွေ့ရှိ';
    case 'sayadaw_match':
      return 'ဆရာတော်အမည် တိုက်ဆိုင်တွေ့ရှိ';
    case 'section_match':
      return 'အပိုင်းခေါင်းစဉ် တိုက်ဆိုင်တွေ့ရှိ';
    case 'url_match':
      return 'ဖိုင်အမည် တိုက်ဆိုင်တွေ့ရှိ';
    case 'directory_browse':
      return 'မူရင်း Directory စာမျက်နှာမှ';
    case 'keyword_match':
    default:
      return 'Keyword တိုက်ဆိုင်တွေ့ရှိ';
  }
}

export function formatSourceOutcome(state: SourceOutcomeState): string {
  switch (state) {
    case 'ok':
      return 'ချိတ်ဆက်မှု အောင်မြင်';
    case 'partial':
      return 'တစ်စိတ်တစ်ပိုင်း တွေ့ရှိ';
    case 'empty':
      return 'ရလဒ် မတွေ့ရှိ';
    case 'timeout':
      return 'အချိန်ကျော်လွန် (Timeout)';
    case 'website_unavailable':
      return 'Website ယာယီမရနိုင်ပါ';
    case 'invalid_html':
      return 'HTML ဖွဲ့စည်းပုံ မမှန်ကန်ပါ';
    case 'network_error':
      return 'Network အမှားအယွင်း';
    case 'disabled':
      return 'ပိတ်ထားသည်';
    case 'unconfigured':
      return 'မချိတ်ဆက်ရသေးပါ';
  }
}

export function formatRelativeTime(timestamp: number): string {
  const diffSec = Math.max(0, Math.floor((Date.now() - timestamp) / 1000));
  if (diffSec < 60) return 'ယခုလေးတင်';
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) return `${diffMin} မိနစ်အကြာက`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return `${diffHr} နာရီအကြာက`;
  const diffDay = Math.floor(diffHr / 24);
  return `${diffDay} ရက်အကြာက`;
}

// LocalStorage persistence keys (client-side only: history, continue listening, bookmarks, theme, source toggles)
const KEYS = {
  SEARCH_HISTORY: 'dhamma_pro_search_history_v1',
  PLAYBACK_HISTORY: 'dhamma_pro_playback_history_v1',
  BOOKMARKS: 'dhamma_pro_bookmarks_v1',
  ENABLED_SOURCES: 'dhamma_pro_enabled_sources_v1',
  DURATIONS: 'dhamma_pro_known_durations_v1',
  THEME: 'dhamma_pro_theme_v1',
};

function safeReadJson<T>(key: string, fallback: T): T {
  try {
    const raw = window.localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

function safeWriteJson<T>(key: string, value: T): void {
  try {
    window.localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // ignore storage quota errors gracefully
  }
}

export function loadSearchHistory(): string[] {
  const items = safeReadJson<unknown>(KEYS.SEARCH_HISTORY, []);
  if (!Array.isArray(items)) return [];
  return items.filter((i): i is string => typeof i === 'string' && i.trim().length > 0).slice(0, 20);
}

export function saveSearchHistory(items: string[]): void {
  safeWriteJson(KEYS.SEARCH_HISTORY, items.slice(0, 20));
}

export function loadPlaybackHistory(): PlaybackHistoryItem[] {
  const items = safeReadJson<unknown>(KEYS.PLAYBACK_HISTORY, []);
  if (!Array.isArray(items)) return [];
  return (items as PlaybackHistoryItem[])
    .filter((i) => i && i.result && typeof i.result.audioUrl === 'string' && isSafeHttpUrl(i.result.audioUrl))
    .slice(0, 50);
}

export function savePlaybackHistory(items: PlaybackHistoryItem[]): void {
  safeWriteJson(KEYS.PLAYBACK_HISTORY, items.slice(0, 50));
}

export function loadBookmarks(): AudioSearchResult[] {
  const items = safeReadJson<unknown>(KEYS.BOOKMARKS, []);
  if (!Array.isArray(items)) return [];
  return (items as AudioSearchResult[])
    .filter((i) => i && typeof i.audioUrl === 'string' && isSafeHttpUrl(i.audioUrl))
    .slice(0, 100);
}

export function saveBookmarks(items: AudioSearchResult[]): void {
  safeWriteJson(KEYS.BOOKMARKS, items.slice(0, 100));
}

export function loadEnabledSources(): string[] | null {
  const items = safeReadJson<unknown>(KEYS.ENABLED_SOURCES, null);
  if (!Array.isArray(items)) return null;
  return items.filter((i): i is string => typeof i === 'string');
}

export function saveEnabledSources(ids: string[]): void {
  safeWriteJson(KEYS.ENABLED_SOURCES, ids);
}

export function loadKnownDurations(): Record<string, number> {
  return safeReadJson<Record<string, number>>(KEYS.DURATIONS, {});
}

export function saveKnownDuration(audioUrl: string, durationSec: number): Record<string, number> {
  const current = loadKnownDurations();
  if (Number.isFinite(durationSec) && durationSec > 0) {
    current[audioUrl] = Math.round(durationSec);
    // Keep map bounded
    const keys = Object.keys(current);
    if (keys.length > 400) {
      delete current[keys[0]];
    }
    safeWriteJson(KEYS.DURATIONS, current);
  }
  return current;
}

export function loadTheme(): 'dark' | 'light' {
  try {
    const stored = window.localStorage.getItem(KEYS.THEME);
    if (stored === 'light' || stored === 'dark') return stored;
  } catch {
    // ignore
  }
  return 'dark';
}

export function saveTheme(theme: 'dark' | 'light'): void {
  try {
    window.localStorage.setItem(KEYS.THEME, theme);
  } catch {
    // ignore
  }
}
