import { auth } from '../lib/firebase';
import type {
  DhammaAudio,
  LibraryOverview,
  LibraryStats,
  PaginatedResult,
  SourceRecord,
  Teacher,
} from '../types/app';

interface RawPublicSayadaw {
  id: string;
  name: string;
  englishSlug: string;
  photoUrl: string;
  sourceId: string;
  sourceName: string;
  language: 'my' | 'en';
  verified: boolean;
  indexed: boolean;
  featured: boolean;
  totalAudioCount: number;
  lastSyncedAt: number;
}

export function mapPublicSayadawToTeacher(raw: RawPublicSayadaw): Teacher {
  return {
    id: raw.id,
    name: raw.name,
    titleHonorific: raw.language === 'en' ? 'English Dhamma' : '',
    monastery: '',
    lineage: '',
    birthYear: '',
    bio: '',
    photoUrl: raw.photoUrl || '',
    audioCount: raw.totalAudioCount || 0,
    featured: raw.featured,
    sortOrder: 0,
    createdAt: raw.lastSyncedAt || 0,
    updatedAt: raw.lastSyncedAt || 0,
    updatedBy: 'source-sync',
    sourceId: raw.sourceId,
    sourceName: raw.sourceName,
    indexed: raw.indexed,
    verified: raw.verified,
    lastSyncedAt: raw.lastSyncedAt,
  };
}

export async function fetchLibraryOverview(): Promise<LibraryOverview> {
  const res = await fetch('/api/library/overview');
  if (!res.ok) {
    throw new Error(`Overview request failed (${res.status})`);
  }
  const data = (await res.json()) as Omit<
    LibraryOverview,
    'featuredSayadaws' | 'popularSayadaws'
  > & {
    featuredSayadaws: RawPublicSayadaw[];
    popularSayadaws: RawPublicSayadaw[];
  };
  return {
    ...data,
    featuredSayadaws: (data.featuredSayadaws || []).map(mapPublicSayadawToTeacher),
    popularSayadaws: (data.popularSayadaws || []).map(mapPublicSayadawToTeacher),
  };
}

export async function fetchPaginatedSayadaws(params: {
  page: number;
  pageSize?: number;
  q?: string;
  sort?: 'popular' | 'name' | 'photos';
  onlyIndexed?: boolean;
}): Promise<PaginatedResult<Teacher>> {
  const qs = new URLSearchParams();
  qs.set('page', String(params.page));
  qs.set('pageSize', String(params.pageSize ?? 24));
  if (params.q) qs.set('q', params.q);
  if (params.sort) qs.set('sort', params.sort);
  if (params.onlyIndexed) qs.set('indexed', '1');

  const res = await fetch(`/api/library/sayadaws?${qs.toString()}`);
  if (!res.ok) throw new Error(`Sayadaws request failed (${res.status})`);
  const data = (await res.json()) as PaginatedResult<RawPublicSayadaw>;
  return {
    ...data,
    items: (data.items || []).map(mapPublicSayadawToTeacher),
  };
}

export async function fetchSayadawDetail(params: {
  id: string;
  page: number;
  pageSize?: number;
  q?: string;
  categoryId?: string;
}): Promise<{
  sayadaw: Teacher;
  page: number;
  pageSize: number;
  total: number;
  totalPages: number;
  items: DhammaAudio[];
}> {
  const qs = new URLSearchParams();
  qs.set('page', String(params.page));
  qs.set('pageSize', String(params.pageSize ?? 30));
  if (params.q) qs.set('q', params.q);
  if (params.categoryId && params.categoryId !== 'all') qs.set('category', params.categoryId);

  const res = await fetch(
    `/api/library/sayadaws/${encodeURIComponent(params.id)}?${qs.toString()}`
  );
  if (!res.ok) throw new Error(`Sayadaw detail request failed (${res.status})`);
  const data = (await res.json()) as {
    sayadaw: RawPublicSayadaw;
    page: number;
    pageSize: number;
    total: number;
    totalPages: number;
    items: DhammaAudio[];
  };
  return {
    ...data,
    sayadaw: mapPublicSayadawToTeacher(data.sayadaw),
  };
}

export async function fetchPaginatedAudios(params: {
  page: number;
  pageSize?: number;
  q?: string;
  categoryId?: string;
  sayadawId?: string;
  sort?: 'latest' | 'title' | 'sayadaw';
}): Promise<PaginatedResult<DhammaAudio>> {
  const qs = new URLSearchParams();
  qs.set('page', String(params.page));
  qs.set('pageSize', String(params.pageSize ?? 30));
  if (params.q) qs.set('q', params.q);
  if (params.categoryId && params.categoryId !== 'all') qs.set('category', params.categoryId);
  if (params.sayadawId) qs.set('sayadawId', params.sayadawId);
  if (params.sort) qs.set('sort', params.sort);

  const res = await fetch(`/api/library/audios?${qs.toString()}`);
  if (!res.ok) throw new Error(`Audios request failed (${res.status})`);
  return (await res.json()) as PaginatedResult<DhammaAudio>;
}

async function getAdminAuthHeader(): Promise<Record<string, string>> {
  const user = auth.currentUser;
  if (!user) throw new Error('Admin sign-in required');
  const token = await user.getIdToken();
  return {
    Authorization: `Bearer ${token}`,
    'Content-Type': 'application/json',
  };
}

export async function fetchAdminSyncStatus(): Promise<{
  stats: LibraryStats;
  sources: SourceRecord[];
}> {
  const headers = await getAdminAuthHeader();
  const res = await fetch('/api/admin/sync/status', { headers });
  if (!res.ok) throw new Error(`Sync status failed (${res.status})`);
  return (await res.json()) as { stats: LibraryStats; sources: SourceRecord[] };
}

export async function triggerAdminSync(options: {
  maxPages: number;
  onlyUnindexed?: boolean;
  forceRefresh?: boolean;
}): Promise<{ started: boolean; message: string; stats: LibraryStats }> {
  const headers = await getAdminAuthHeader();
  const res = await fetch('/api/admin/sync', {
    method: 'POST',
    headers,
    body: JSON.stringify(options),
  });
  if (!res.ok) throw new Error(`Sync trigger failed (${res.status})`);
  return (await res.json()) as { started: boolean; message: string; stats: LibraryStats };
}

export async function runAdminBrokenAudioCheck(sampleSize = 20): Promise<{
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
  const headers = await getAdminAuthHeader();
  const res = await fetch('/api/admin/check-broken', {
    method: 'POST',
    headers,
    body: JSON.stringify({ sampleSize }),
  });
  if (!res.ok) throw new Error(`Broken audio check failed (${res.status})`);
  return (await res.json()) as {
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
  };
}
