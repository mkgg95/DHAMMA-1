import type {
  AudioSearchResult,
  DirectoryEntry,
  SearchResponse,
  SearchSuggestion,
  SourceDescriptor,
  SourceSearchOutcome,
} from '../../src/types/dhamma.ts';
import { KEYWORD_ALIAS_GROUPS } from './bilingualMap.ts';
import { canonicalizeAudioUrl } from './DhammaDownloadParser.ts';
import {
  DhammaDownloadAbhidhammaEnglishSource,
  DhammaDownloadAbhidhammaMyanmarSource,
  DhammaDownloadEnglishSource,
  DhammaDownloadMyanmarSource,
  FutureWebsiteSource,
  type DhammaSourceAdapter,
} from './DhammaDownloadSource.ts';

class SourceRegistry {
  private readonly adapters: DhammaSourceAdapter[] = [
    new DhammaDownloadMyanmarSource(),
    new DhammaDownloadEnglishSource(),
    new DhammaDownloadAbhidhammaMyanmarSource(),
    new DhammaDownloadAbhidhammaEnglishSource(),
    new FutureWebsiteSource(),
  ];

  listDescriptors(): SourceDescriptor[] {
    return this.adapters.map((a) => a.descriptor);
  }

  getAdapter(id: string): DhammaSourceAdapter | undefined {
    return this.adapters.find((a) => a.descriptor.id === id);
  }

  async getAllDirectories(options?: { sourceIds?: string[]; forceRefresh?: boolean }): Promise<{
    entries: DirectoryEntry[];
    errors: Array<{ sourceId: string; sourceName: string; message: string }>;
  }> {
    const selected = this.resolveSelectedAdapters(options?.sourceIds);
    const settled = await Promise.allSettled(
      selected.map(async (adapter) => ({
        adapter,
        res: await adapter.getDirectory(options?.forceRefresh),
      }))
    );

    const entries: DirectoryEntry[] = [];
    const seen = new Set<string>();
    const errors: Array<{ sourceId: string; sourceName: string; message: string }> = [];

    for (const item of settled) {
      if (item.status === 'fulfilled') {
        const { adapter, res } = item.value;
        if (res.error) {
          errors.push({
            sourceId: adapter.descriptor.id,
            sourceName: adapter.descriptor.name,
            message: res.error,
          });
        }
        for (const entry of res.entries) {
          const key = canonicalizeAudioUrl(entry.pageUrl);
          if (seen.has(key)) continue;
          seen.add(key);
          entries.push(entry);
        }
      }
    }

    return { entries, errors };
  }

  async getSuggestions(rawQuery: string): Promise<SearchSuggestion[]> {
    const q = rawQuery.normalize('NFC').toLowerCase().trim();
    const suggestions: SearchSuggestion[] = [];
    const seenTexts = new Set<string>();

    // Pull live directory entries (fast from memory cache after first hit)
    const { entries } = await this.getAllDirectories();

    if (!q) {
      // Top curated real Sayadaw suggestions from live directory
      const featuredSlugs = [
        'mogoksayadaw-mp3.htm',
        'sayadaw-unyanissara-mp3-myanmar.htm',
        'dr-nandamalabhivamsa-mp3-myanmar.htm',
        'sayadaw-ujotika-mp3-english.htm',
        'oxfordsayadaw-dr-k-dhammasami-mp3inmyanmar.htm',
        'pilotsayadawjeyapandita-mp3.htm',
      ];
      for (const slug of featuredSlugs) {
        const match = entries.find((e) => e.pageUrl.toLowerCase().endsWith('/' + slug));
        if (match && !seenTexts.has(match.name.toLowerCase())) {
          seenTexts.add(match.name.toLowerCase());
          suggestions.push({
            text: match.name,
            subtitle: `${match.englishSlug} · ${match.sourceName}`,
            type: 'sayadaw',
            pageUrl: match.pageUrl,
            sourceId: match.sourceId,
            language: match.language,
          });
        }
      }
      return suggestions.slice(0, 8);
    }

    // 1. Live Sayadaw directory matches
    for (const entry of entries) {
      const nameLower = entry.name.toLowerCase().normalize('NFC');
      const slugLower = entry.englishSlug.toLowerCase();
      if (nameLower.includes(q) || slugLower.includes(q)) {
        const key = nameLower;
        if (seenTexts.has(key)) continue;
        seenTexts.add(key);
        suggestions.push({
          text: entry.name,
          subtitle: `${entry.englishSlug} · ${entry.sourceName}`,
          type: 'sayadaw',
          pageUrl: entry.pageUrl,
          sourceId: entry.sourceId,
          language: entry.language,
        });
        if (suggestions.length >= 6) break;
      }
    }

    // 2. Bilingual Dhamma topic / Sayadaw alias matches
    for (const group of KEYWORD_ALIAS_GROUPS) {
      const terms = [...group.my, ...group.en].map((t) => t.toLowerCase().normalize('NFC'));
      if (terms.some((t) => t.includes(q) || q.includes(t))) {
        const key = group.displayLabel.toLowerCase();
        if (seenTexts.has(key)) continue;
        seenTexts.add(key);
        suggestions.push({
          text: group.displayLabel,
          subtitle: group.subtitle,
          type: 'topic',
          language: 'my',
        });
        if (suggestions.length >= 10) break;
      }
    }

    return suggestions.slice(0, 10);
  }

  async search(params: {
    query: string;
    page: number;
    pageSize: number;
    sourceIds?: string[];
    rateLimitRemaining: number;
  }): Promise<SearchResponse> {
    const activeAdapters = this.resolveSelectedAdapters(params.sourceIds);
    const activeIds = new Set(activeAdapters.map((a) => a.descriptor.id));

    const outcomes: SourceSearchOutcome[] = [];
    const rawResults: AudioSearchResult[] = [];

    // Mark disabled or unconfigured sources honestly
    for (const adapter of this.adapters) {
      if (!adapter.descriptor.configured) {
        outcomes.push({
          sourceId: adapter.descriptor.id,
          sourceName: adapter.descriptor.name,
          baseUrl: adapter.descriptor.baseUrl,
          state: 'unconfigured',
          pagesScanned: 0,
          totalCandidatePages: 0,
          matchesFound: 0,
          durationMs: 0,
          errorMessage: null,
          fromCache: true,
        });
      } else if (!activeIds.has(adapter.descriptor.id)) {
        outcomes.push({
          sourceId: adapter.descriptor.id,
          sourceName: adapter.descriptor.name,
          baseUrl: adapter.descriptor.baseUrl,
          state: 'disabled',
          pagesScanned: 0,
          totalCandidatePages: 0,
          matchesFound: 0,
          durationMs: 0,
          errorMessage: null,
          fromCache: true,
        });
      }
    }

    // Fault-isolated parallel search across enabled adapters: if one fails, others still return results
    const settled = await Promise.allSettled(
      activeAdapters.map(async (adapter) => ({
        adapter,
        output: await adapter.search(params.query),
      }))
    );

    for (let i = 0; i < settled.length; i += 1) {
      const item = settled[i];
      if (item.status === 'fulfilled') {
        outcomes.push(item.value.output.outcome);
        rawResults.push(...item.value.output.results);
      } else {
        const failedAdapter = activeAdapters[i];
        outcomes.push({
          sourceId: failedAdapter.descriptor.id,
          sourceName: failedAdapter.descriptor.name,
          baseUrl: failedAdapter.descriptor.baseUrl,
          state: 'network_error',
          pagesScanned: 0,
          totalCandidatePages: 0,
          matchesFound: 0,
          durationMs: 0,
          errorMessage: 'Source Adapter ရှာဖွေမှု မအောင်မြင်ပါ',
          fromCache: false,
        });
      }
    }

    // Deduplicate across all sources by canonical audio URL, keeping highest relevance score
    const dedupMap = new Map<string, AudioSearchResult>();
    let duplicatesRemoved = 0;

    for (const r of rawResults) {
      const key = canonicalizeAudioUrl(r.audioUrl);
      const existing = dedupMap.get(key);
      if (!existing) {
        dedupMap.set(key, r);
      } else {
        duplicatesRemoved += 1;
        if (r.score > existing.score) {
          dedupMap.set(key, r);
        }
      }
    }

    const sorted = Array.from(dedupMap.values()).sort((a, b) => {
      if (b.score !== a.score) return b.score - a.score;
      return a.title.localeCompare(b.title);
    });

    const totalResults = sorted.length;
    const totalPages = Math.max(1, Math.ceil(totalResults / params.pageSize));
    const safePage = Math.min(Math.max(1, params.page), totalPages);
    const startIdx = (safePage - 1) * params.pageSize;
    const pageSlice = sorted.slice(startIdx, startIdx + params.pageSize);

    return {
      query: params.query,
      mode: 'search',
      browsePageUrl: null,
      browsePageTitle: null,
      page: safePage,
      pageSize: params.pageSize,
      totalResults,
      totalPages,
      duplicatesRemoved,
      results: pageSlice,
      sources: outcomes,
      searchedAt: new Date().toISOString(),
      rateLimitRemaining: params.rateLimitRemaining,
    };
  }

  async browsePage(params: {
    pageUrl: string;
    sourceId?: string;
    sayadawHint?: string;
    page: number;
    pageSize: number;
    filterQuery?: string;
    rateLimitRemaining: number;
  }): Promise<SearchResponse> {
    const adapter =
      (params.sourceId ? this.getAdapter(params.sourceId) : undefined) ||
      this.adapters.find((a) => a.descriptor.configured && a.canHandleUrl(params.pageUrl));

    if (!adapter || !adapter.descriptor.configured) {
      return {
        query: params.filterQuery || '',
        mode: 'browse',
        browsePageUrl: params.pageUrl,
        browsePageTitle: params.sayadawHint || null,
        page: 1,
        pageSize: params.pageSize,
        totalResults: 0,
        totalPages: 1,
        duplicatesRemoved: 0,
        results: [],
        sources: [],
        searchedAt: new Date().toISOString(),
        rateLimitRemaining: params.rateLimitRemaining,
      };
    }

    const output = await adapter.browsePage(params.pageUrl, params.sayadawHint);

    // Optional in-page filter
    const filterNorm = (params.filterQuery || '').normalize('NFC').toLowerCase().trim();
    const filtered = filterNorm
      ? output.results.filter(
          (r) =>
            r.title.toLowerCase().normalize('NFC').includes(filterNorm) ||
            (r.section || '').toLowerCase().normalize('NFC').includes(filterNorm) ||
            r.audioUrl.toLowerCase().includes(filterNorm)
        )
      : output.results;

    const totalResults = filtered.length;
    const totalPages = Math.max(1, Math.ceil(totalResults / params.pageSize));
    const safePage = Math.min(Math.max(1, params.page), totalPages);
    const startIdx = (safePage - 1) * params.pageSize;

    return {
      query: params.filterQuery || '',
      mode: 'browse',
      browsePageUrl: params.pageUrl,
      browsePageTitle: output.pageTitle,
      page: safePage,
      pageSize: params.pageSize,
      totalResults,
      totalPages,
      duplicatesRemoved: 0,
      results: filtered.slice(startIdx, startIdx + params.pageSize),
      sources: [output.outcome],
      searchedAt: new Date().toISOString(),
      rateLimitRemaining: params.rateLimitRemaining,
    };
  }

  private resolveSelectedAdapters(sourceIds?: string[]): DhammaSourceAdapter[] {
    const configured = this.adapters.filter((a) => a.descriptor.configured);
    if (!sourceIds || sourceIds.length === 0) {
      return configured.filter((a) => a.descriptor.defaultEnabled);
    }
    const idSet = new Set(sourceIds);
    return configured.filter((a) => idSet.has(a.descriptor.id));
  }
}

export const sourceRegistry = new SourceRegistry();
