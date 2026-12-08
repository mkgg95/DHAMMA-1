export type AudioFormat = 'MP3' | 'M4A' | 'WAV' | 'OGG';

export type AppTab = 'home' | 'dhamma' | 'teachers' | 'saved' | 'settings';

export type RepeatMode = 'off' | 'one' | 'all';

export interface Teacher {
  id: string;
  name: string;
  titleHonorific: string;
  monastery: string;
  lineage: string;
  birthYear: string;
  bio: string;
  photoUrl: string;
  audioCount: number;
  featured: boolean;
  sortOrder: number;
  createdAt: number;
  updatedAt: number;
  updatedBy: string;
  sourceId?: string;
  sourceName?: string;
  indexed?: boolean;
  verified?: boolean;
  lastSyncedAt?: number;
}

export interface DhammaCategory {
  id: string;
  name: string;
  slug: string;
  description: string;
  sortOrder: number;
  audioCount?: number;
  createdAt: number;
  updatedAt: number;
}

export interface DhammaAudio {
  id: string;
  title: string;
  teacherId: string;
  teacherName: string;
  categoryId: string;
  categoryName: string;
  audioUrl: string;
  coverUrl: string;
  durationSec: number;
  format: AudioFormat;
  description: string;
  playCount: number;
  featured: boolean;
  published: boolean;
  downloadable: boolean;
  createdAt: number;
  updatedAt: number;
  updatedBy: string;
  sourceId?: string;
  sourceName?: string;
  playableStatus?: 'playable' | 'broken' | 'unchecked';
  verified?: boolean;
}

export interface FavoriteItem {
  id: string;
  ownerId: string;
  itemType: 'audio' | 'teacher';
  itemId: string;
  title: string;
  subtitle: string;
  createdAt: number;
}

export interface Playlist {
  id: string;
  ownerId: string;
  name: string;
  description: string;
  audioIds: string[];
  createdAt: number;
  updatedAt: number;
}

export interface UserAppSettings {
  theme: 'dark' | 'light';
  audioQuality: 'standard' | 'high';
  defaultSpeed: number;
  wifiOnlyDownload: boolean;
  notificationsEnabled: boolean;
  updatedAt: number;
}

export interface PlaybackProgress {
  audioId: string;
  title: string;
  teacherId?: string;
  teacherName: string;
  categoryId?: string;
  categoryName?: string;
  audioUrl?: string;
  format?: AudioFormat;
  coverUrl: string;
  positionSec: number;
  durationSec: number;
  completed: boolean;
  updatedAt: number;
}

export type DownloadStatus = 'downloading' | 'paused' | 'completed' | 'failed';

export interface DownloadRecord {
  audioId: string;
  title: string;
  teacherName: string;
  coverUrl: string;
  audioUrl: string;
  format: AudioFormat;
  durationSec: number;
  status: DownloadStatus;
  progress: number; // 0..100
  bytesDownloaded: number;
  totalBytes: number | null;
  bytesPerSec?: number | null;
  errorMessage: string | null;
  downloadedAt: number;
}

export const DEFAULT_APP_SETTINGS: UserAppSettings = {
  theme: 'light',
  audioQuality: 'high',
  defaultSpeed: 1,
  wifiOnlyDownload: false,
  notificationsEnabled: true,
  updatedAt: Date.now(),
};

export interface LibraryStats {
  totalSayadaws: number;
  indexedSayadaws: number;
  sayadawsWithPhotos: number;
  totalAudios: number;
  duplicatesSkipped: number;
  verifiedPlayableCount: number;
  brokenCount: number;
  lastSyncAt: number | null;
  syncInProgress: boolean;
  syncCompletedCount: number;
  syncTargetTotal: number;
  syncLastError: string | null;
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

export interface LibraryOverview {
  stats: LibraryStats;
  heroTalk: DhammaAudio | null;
  featuredSayadaws: Teacher[];
  popularSayadaws: Teacher[];
  latestAudios: DhammaAudio[];
  popularAudios: DhammaAudio[];
  categories: Array<DhammaCategory & { audioCount: number }>;
  sources: SourceRecord[];
}

export interface PaginatedResult<T> {
  page: number;
  pageSize: number;
  total: number;
  totalPages: number;
  items: T[];
}

export const CANONICAL_CATEGORIES: Array<{
  id: string;
  name: string;
  slug: string;
  description: string;
  sortOrder: number;
}> = [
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

// Schema constraint constants synced verbatim with firebase-blueprint.json
export const SCHEMA_LIMITS = {
  TEACHER_NAME_MAX: 160,
  TEACHER_HONORIFIC_MAX: 200,
  TEACHER_MONASTERY_MAX: 200,
  TEACHER_LINEAGE_MAX: 120,
  TEACHER_BIRTH_MAX: 60,
  TEACHER_BIO_MAX: 3000,
  URL_MAX: 1024,
  CATEGORY_NAME_MAX: 120,
  CATEGORY_SLUG_MAX: 80,
  CATEGORY_DESC_MAX: 400,
  AUDIO_TITLE_MAX: 240,
  AUDIO_DESC_MAX: 2000,
  PLAYLIST_NAME_MAX: 120,
  PLAYLIST_DESC_MAX: 400,
  PLAYLIST_ITEMS_MAX: 150,
  ID_PATTERN: /^[a-zA-Z0-9_-]+$/,
  SLUG_PATTERN: /^[a-z0-9-]+$/,
  HTTPS_PATTERN: /^https:\/\//,
} as const;
