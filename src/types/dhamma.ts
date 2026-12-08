export type MatchStatus =
  | 'title_match'
  | 'sayadaw_match'
  | 'section_match'
  | 'keyword_match'
  | 'url_match'
  | 'directory_browse';

export type AudioFormat = 'MP3' | 'M4A' | 'WMA' | 'WAV' | 'OGG' | 'UNKNOWN';

export interface AudioSearchResult {
  id: string;
  title: string;
  sayadaw: string;
  section: string | null;
  duration: number | null;
  format: AudioFormat;
  sourceId: string;
  sourceName: string;
  sourceUrl: string;
  audioUrl: string;
  matchStatus: MatchStatus;
  language: 'my' | 'en';
  score: number;
  playableInBrowser: boolean;
}

export interface DirectoryEntry {
  id: string;
  name: string;
  englishSlug: string;
  pageUrl: string;
  sourceId: string;
  sourceName: string;
  language: 'my' | 'en';
  category: string;
}

export interface SourceDescriptor {
  id: string;
  name: string;
  baseUrl: string;
  directoryUrl: string;
  language: 'my' | 'en' | 'multi';
  configured: boolean;
  defaultEnabled: boolean;
  searchStrategy: string;
  description: string;
  adapterClass: string;
}

export type SourceOutcomeState =
  | 'ok'
  | 'partial'
  | 'empty'
  | 'timeout'
  | 'network_error'
  | 'website_unavailable'
  | 'invalid_html'
  | 'disabled'
  | 'unconfigured';

export interface SourceSearchOutcome {
  sourceId: string;
  sourceName: string;
  baseUrl: string;
  state: SourceOutcomeState;
  pagesScanned: number;
  totalCandidatePages: number;
  matchesFound: number;
  durationMs: number;
  errorMessage: string | null;
  fromCache: boolean;
}

export interface SearchResponse {
  query: string;
  mode: 'search' | 'browse';
  browsePageUrl: string | null;
  browsePageTitle: string | null;
  page: number;
  pageSize: number;
  totalResults: number;
  totalPages: number;
  duplicatesRemoved: number;
  results: AudioSearchResult[];
  sources: SourceSearchOutcome[];
  searchedAt: string;
  rateLimitRemaining: number;
}

export interface SearchSuggestion {
  text: string;
  subtitle: string;
  type: 'sayadaw' | 'topic';
  pageUrl?: string;
  sourceId?: string;
  language: 'my' | 'en';
}

export interface AudioInspectResult {
  audioUrl: string;
  reachable: boolean;
  status: number | null;
  contentType: string | null;
  contentLength: number | null;
  acceptRanges: boolean;
  error: string | null;
}

export interface PlaybackHistoryItem {
  result: AudioSearchResult;
  positionSec: number;
  durationSec: number | null;
  updatedAt: number;
  completed: boolean;
}

export type ActiveTab = 'search' | 'directory' | 'listening' | 'sources';
