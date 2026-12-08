import type {
  AudioInspectResult,
  DirectoryEntry,
  SearchResponse,
  SearchSuggestion,
  SourceDescriptor,
} from '../types/dhamma';

export class ApiError extends Error {
  readonly status: number | null;
  readonly isOffline: boolean;
  readonly isRateLimited: boolean;
  readonly retryAfterSec: number | null;

  constructor(
    message: string,
    opts?: {
      status?: number | null;
      isOffline?: boolean;
      isRateLimited?: boolean;
      retryAfterSec?: number | null;
    }
  ) {
    super(message);
    this.name = 'ApiError';
    this.status = opts?.status ?? null;
    this.isOffline = Boolean(opts?.isOffline);
    this.isRateLimited = Boolean(opts?.isRateLimited);
    this.retryAfterSec = opts?.retryAfterSec ?? null;
  }
}

async function fetchJson<T>(url: string, signal?: AbortSignal): Promise<T> {
  if (typeof navigator !== 'undefined' && navigator.onLine === false) {
    throw new ApiError('အင်တာနက် ချိတ်ဆက်မှု မရှိပါ။ ချိတ်ဆက်မှုကို စစ်ဆေးပြီး ထပ်မံကြိုးစားပါ။', {
      isOffline: true,
    });
  }

  let response: Response;
  try {
    response = await fetch(url, {
      method: 'GET',
      headers: { Accept: 'application/json' },
      signal,
    });
  } catch (err: unknown) {
    const e = err as { name?: string };
    if (e?.name === 'AbortError') {
      throw err;
    }
    throw new ApiError(
      'Server သို့မဟုတ် အင်တာနက် ချိတ်ဆက်၍ မရနိုင်ပါ။ ခဏအကြာတွင် ထပ်မံကြိုးစားပါ။',
      { isOffline: typeof navigator !== 'undefined' && navigator.onLine === false }
    );
  }

  const contentType = response.headers.get('content-type') || '';
  const isJson = contentType.includes('application/json');
  const body = isJson ? await response.json().catch(() => null) : null;

  if (!response.ok) {
    const retryAfter = Number.parseInt(response.headers.get('retry-after') || '', 10);
    const message =
      (body && typeof body.error === 'string' && body.error) ||
      `တောင်းဆိုမှု မအောင်မြင်ပါ (HTTP ${response.status})`;
    throw new ApiError(message, {
      status: response.status,
      isRateLimited: response.status === 429,
      retryAfterSec: Number.isFinite(retryAfter) ? retryAfter : null,
    });
  }

  if (!body) {
    throw new ApiError('Server မှ မမှန်ကန်သော အဖြေ ပြန်လည်ရရှိပါသည်။', { status: response.status });
  }

  return body as T;
}

export async function searchLiveDhamma(params: {
  query: string;
  page?: number;
  pageSize?: number;
  sourceIds?: string[];
  signal?: AbortSignal;
}): Promise<SearchResponse> {
  const qs = new URLSearchParams();
  qs.set('q', params.query.trim());
  qs.set('page', String(params.page ?? 1));
  qs.set('pageSize', String(params.pageSize ?? 20));
  if (params.sourceIds) {
    qs.set('sources', params.sourceIds.length > 0 ? params.sourceIds.join(',') : 'none');
  }
  return fetchJson<SearchResponse>(`/api/search?${qs.toString()}`, params.signal);
}

export async function browseSayadawPage(params: {
  pageUrl: string;
  sayadaw?: string;
  sourceId?: string;
  filterQuery?: string;
  page?: number;
  pageSize?: number;
  signal?: AbortSignal;
}): Promise<SearchResponse> {
  const qs = new URLSearchParams();
  qs.set('pageUrl', params.pageUrl);
  if (params.sayadaw) qs.set('sayadaw', params.sayadaw);
  if (params.sourceId) qs.set('sources', params.sourceId);
  if (params.filterQuery?.trim()) qs.set('q', params.filterQuery.trim());
  qs.set('page', String(params.page ?? 1));
  qs.set('pageSize', String(params.pageSize ?? 20));
  return fetchJson<SearchResponse>(`/api/search?${qs.toString()}`, params.signal);
}

export async function fetchSuggestions(
  query: string,
  signal?: AbortSignal
): Promise<SearchSuggestion[]> {
  const qs = new URLSearchParams();
  qs.set('q', query);
  const data = await fetchJson<{ suggestions: SearchSuggestion[] }>(
    `/api/suggestions?${qs.toString()}`,
    signal
  );
  return data.suggestions ?? [];
}

export async function fetchDirectory(params?: {
  sourceIds?: string[];
  query?: string;
  refresh?: boolean;
  signal?: AbortSignal;
}): Promise<{
  total: number;
  entries: DirectoryEntry[];
  errors: Array<{ sourceId: string; sourceName: string; message: string }>;
}> {
  const qs = new URLSearchParams();
  if (params?.sourceIds && params.sourceIds.length > 0) {
    qs.set('sources', params.sourceIds.join(','));
  }
  if (params?.query?.trim()) qs.set('q', params.query.trim());
  if (params?.refresh) qs.set('refresh', '1');
  return fetchJson(`/api/directory?${qs.toString()}`, params?.signal);
}

export async function fetchSources(signal?: AbortSignal): Promise<{
  sources: SourceDescriptor[];
  cache: { entries: number; ttlMinutes: number; maxConcurrent: number };
}> {
  return fetchJson('/api/sources', signal);
}

export async function checkSourceConnectivity(
  sourceId: string,
  signal?: AbortSignal
): Promise<{
  sourceId: string;
  reachable: boolean;
  state: string;
  directoryCount: number;
  durationMs: number;
  error: string | null;
}> {
  return fetchJson(`/api/sources/${encodeURIComponent(sourceId)}/check`, signal);
}

export async function inspectAudioUrl(
  audioUrl: string,
  signal?: AbortSignal
): Promise<AudioInspectResult> {
  const qs = new URLSearchParams();
  qs.set('url', audioUrl);
  return fetchJson<AudioInspectResult>(`/api/audio/inspect?${qs.toString()}`, signal);
}
