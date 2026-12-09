import type {
  AudioSearchResult,
  DirectoryEntry,
  MatchStatus,
  SourceDescriptor,
  SourceOutcomeState,
  SourceSearchOutcome,
} from '../../src/types/dhamma.ts';
import { fetchAllowlistedHtml, type FetchErrorKind } from '../security.ts';
import { expandSearchQuery, type ExpandedQuery } from './bilingualMap.ts';
import {
  parseDhammaDownloadAudioPage,
  parseDhammaDownloadDirectory,
  type ParsedAudioLink,
} from './DhammaDownloadParser.ts';

export interface AdapterSearchOutput {
  results: AudioSearchResult[];
  outcome: SourceSearchOutcome;
}

export interface AdapterBrowseOutput {
  pageTitle: string;
  results: AudioSearchResult[];
  outcome: SourceSearchOutcome;
}

export interface DhammaSourceAdapter {
  readonly descriptor: SourceDescriptor;
  getDirectory(forceRefresh?: boolean): Promise<{
    entries: DirectoryEntry[];
    error: string | null;
    state: SourceOutcomeState;
    fromCache: boolean;
  }>;
  search(query: string, options?: { maxPagesToScan?: number }): Promise<AdapterSearchOutput>;
  browsePage(pageUrl: string, sayadawHint?: string): Promise<AdapterBrowseOutput>;
  canHandleUrl(url: string): boolean;
}

function mapFetchErrorToState(kind?: FetchErrorKind): SourceOutcomeState {
  switch (kind) {
    case 'timeout':
      return 'timeout';
    case 'website_unavailable':
      return 'website_unavailable';
    case 'invalid_html':
      return 'invalid_html';
    default:
      return 'network_error';
  }
}

// High-coverage priority Sayadaw pages scanned first when a user searches a general Dhamma topic
const PRIORITY_MYANMAR_SLUGS = [
  'mogoksayadaw-mp3.htm',
  'sayadaw-unyanissara-mp3-myanmar.htm',
  'dr-nandamalabhivamsa-mp3-myanmar.htm',
  'chanting-mp3.htm',
  'pilotsayadawjeyapandita-mp3.htm',
  'oxfordsayadaw-dr-k-dhammasami-mp3inmyanmar.htm',
  'ashin-sandadika-mp3.htm',
  'aungsan-sayadaw-mp3.htm',
  'mrauk-u-sayadaw-waryamainda-mp3.htm',
  'sayadaw-u-thumingala-mp3.htm',
  'moneleisayadawuthanwara-mp3.htm',
];

const PRIORITY_ENGLISH_SLUGS = [
  'sayadaw-ujotika-mp3-english.htm',
  'oxfordsayadaw-dr-k-dhammasami-mp3-english.htm',
  'chanmyaysayadaw-ashin-janakabhivamsa-mp3-english.htm',
  'dr-ashin-dhammapiya-mp3-english.htm',
  'dr-mehmtinmon-mp3-english.htm',
  'sayadaw-u-silananda-wma-english.htm',
  'paauk-sayadaw-wma-english.htm',
];

function scoreDirectoryEntry(entry: DirectoryEntry, expanded: ExpandedQuery): number {
  const nameLower = entry.name.toLowerCase().normalize('NFC');
  const slugLower = entry.englishSlug.toLowerCase();
  const urlLower = entry.pageUrl.toLowerCase();
  let score = 0;

  if (nameLower.includes(expanded.normalized) || slugLower.includes(expanded.normalized)) {
    score += 120;
  }

  for (const tok of expanded.tokens) {
    if (nameLower.includes(tok)) score += 60;
    if (slugLower.includes(tok)) score += 50;
    if (urlLower.includes(tok)) score += 30;
  }

  for (const exp of expanded.expandedTokens) {
    if (nameLower.includes(exp)) score += 35;
    if (slugLower.includes(exp)) score += 28;
    if (urlLower.includes(exp)) score += 16;
  }

  return score;
}

function scoreAudioLink(
  link: ParsedAudioLink,
  expanded: ExpandedQuery,
  sayadawDirScore: number
): { score: number; matchStatus: MatchStatus } | null {
  const titleLower = link.title.toLowerCase().normalize('NFC');
  const sayadawLower = link.sayadaw.toLowerCase().normalize('NFC');
  const sectionLower = (link.section || '').toLowerCase().normalize('NFC');
  const fileLower = link.filenameText.toLowerCase();
  const urlLower = link.audioUrl.toLowerCase();

  let score = 0;
  let titleHit = false;
  let sectionHit = false;
  let sayadawHit = sayadawDirScore >= 50;
  let urlHit = false;

  if (titleLower.includes(expanded.normalized)) {
    score += 140;
    titleHit = true;
  }
  if (sayadawLower.includes(expanded.normalized)) {
    score += 90;
    sayadawHit = true;
  }
  if (sectionLower && sectionLower.includes(expanded.normalized)) {
    score += 75;
    sectionHit = true;
  }
  if (fileLower.includes(expanded.normalized) || urlLower.includes(expanded.normalized)) {
    score += 55;
    urlHit = true;
  }

  let baseTokensMatched = 0;
  for (const tok of expanded.tokens) {
    let matchedThis = false;
    if (titleLower.includes(tok)) {
      score += 55;
      titleHit = true;
      matchedThis = true;
    }
    if (sectionLower && sectionLower.includes(tok)) {
      score += 32;
      sectionHit = true;
      matchedThis = true;
    }
    if (sayadawLower.includes(tok)) {
      score += 28;
      sayadawHit = true;
      matchedThis = true;
    }
    if (fileLower.includes(tok)) {
      score += 22;
      urlHit = true;
      matchedThis = true;
    }
    if (matchedThis) baseTokensMatched += 1;
  }

  // Bilingual expanded tokens (e.g. "Mogok" matching "မိုးကုတ်")
  let expandedHit = false;
  for (const exp of expanded.expandedTokens) {
    if (expanded.tokens.includes(exp)) continue;
    if (titleLower.includes(exp)) {
      score += 32;
      titleHit = true;
      expandedHit = true;
    } else if (sectionLower && sectionLower.includes(exp)) {
      score += 20;
      sectionHit = true;
      expandedHit = true;
    } else if (fileLower.includes(exp)) {
      score += 18;
      urlHit = true;
      expandedHit = true;
    } else if (sayadawLower.includes(exp)) {
      score += 18;
      sayadawHit = true;
      expandedHit = true;
    }
  }

  // If the user explicitly searched a Sayadaw's name and this track is on that Sayadaw's official page
  if (sayadawDirScore >= 50) {
    score += Math.min(60, Math.round(sayadawDirScore * 0.4));
    // If multi-word query has additional topic tokens alongside Sayadaw name, boost tracks matching all tokens
    if (expanded.tokens.length > 1 && baseTokensMatched === expanded.tokens.length) {
      score += 60;
    }
  }

  if (score <= 0) return null;

  // Prefer browser-playable MP3/M4A slightly above legacy WMA in tie-breaks
  if (link.playableInBrowser) {
    score += 4;
  }

  let matchStatus: MatchStatus = 'keyword_match';
  if (titleHit) {
    matchStatus = 'title_match';
  } else if (sectionHit) {
    matchStatus = 'section_match';
  } else if (sayadawHit) {
    matchStatus = 'sayadaw_match';
  } else if (urlHit) {
    matchStatus = 'url_match';
  } else if (expandedHit) {
    matchStatus = 'keyword_match';
  }

  return { score, matchStatus };
}

class BaseDhammaDownloadAdapter implements DhammaSourceAdapter {
  readonly descriptor: SourceDescriptor;
  private readonly prioritySlugs: string[];
  private readonly categoryLabel: string;

  constructor(
    descriptor: SourceDescriptor,
    prioritySlugs: string[],
    categoryLabel: string
  ) {
    this.descriptor = descriptor;
    this.prioritySlugs = prioritySlugs;
    this.categoryLabel = categoryLabel;
  }

  canHandleUrl(url: string): boolean {
    try {
      const parsed = new URL(url);
      const host = parsed.hostname.toLowerCase();
      return host === 'dhammadownload.com' || host === 'www.dhammadownload.com';
    } catch {
      return false;
    }
  }

  async getDirectory(forceRefresh = false): Promise<{
    entries: DirectoryEntry[];
    error: string | null;
    state: SourceOutcomeState;
    fromCache: boolean;
  }> {
    const fetched = await fetchAllowlistedHtml(this.descriptor.directoryUrl, { forceRefresh });
    if (!fetched.ok) {
      return {
        entries: [],
        error: fetched.errorMessage ?? 'Directory page ကို ဖတ်ရှု၍ မရပါ',
        state: mapFetchErrorToState(fetched.errorKind),
        fromCache: fetched.fromCache,
      };
    }

    const entries = parseDhammaDownloadDirectory(fetched.html, fetched.finalUrl, {
      sourceId: this.descriptor.id,
      sourceName: this.descriptor.name,
      language: this.descriptor.language === 'en' ? 'en' : 'my',
      category: this.categoryLabel,
    });

    // Guarantee MogokSayadaw-mp3.htm is always present in Myanmar directory
    if (this.descriptor.id === 'dhammadownload-mm') {
      const hasMogok = entries.some((e) => e.pageUrl.toLowerCase().includes('mogoksayadaw-mp3.htm'));
      if (!hasMogok) {
        entries.unshift({
          id: 'mogok-primary',
          name: 'မိုးကုတ်ဆရာတော်ဘုရားကြီး',
          englishSlug: 'Mogok Sayadaw',
          pageUrl: 'https://www.dhammadownload.com/MogokSayadaw-mp3.htm',
          sourceId: this.descriptor.id,
          sourceName: this.descriptor.name,
          language: 'my',
          category: this.categoryLabel,
        });
      }
    }

    return {
      entries,
      error: null,
      state: entries.length > 0 ? 'ok' : 'invalid_html',
      fromCache: fetched.fromCache,
    };
  }

  async browsePage(pageUrl: string, sayadawHint?: string): Promise<AdapterBrowseOutput> {
    const start = Date.now();
    const fetched = await fetchAllowlistedHtml(pageUrl);
    if (!fetched.ok) {
      return {
        pageTitle: sayadawHint || pageUrl,
        results: [],
        outcome: {
          sourceId: this.descriptor.id,
          sourceName: this.descriptor.name,
          baseUrl: this.descriptor.baseUrl,
          state: mapFetchErrorToState(fetched.errorKind),
          pagesScanned: 0,
          totalCandidatePages: 1,
          matchesFound: 0,
          durationMs: Date.now() - start,
          errorMessage: fetched.errorMessage ?? 'စာမျက်နှာ ဖတ်ရှု၍ မရပါ',
          fromCache: fetched.fromCache,
        },
      };
    }

    const parsed = parseDhammaDownloadAudioPage(
      fetched.html,
      fetched.finalUrl,
      sayadawHint || ''
    );
    const results: AudioSearchResult[] = parsed.links.map((link, idx) => ({
      id: link.id,
      title: link.title,
      sayadaw: link.sayadaw,
      section: link.section,
      duration: null, // Not published in dhammadownload.com HTML; hydrated by <audio> metadata on playback
      format: link.format,
      sourceId: this.descriptor.id,
      sourceName: this.descriptor.name,
      sourceUrl: link.sourceUrl,
      audioUrl: link.audioUrl,
      matchStatus: 'directory_browse',
      language: this.descriptor.language === 'en' ? 'en' : 'my',
      score: Math.max(1, 10000 - idx),
      playableInBrowser: link.playableInBrowser,
    }));

    return {
      pageTitle: sayadawHint || parsed.pageTitle,
      results,
      outcome: {
        sourceId: this.descriptor.id,
        sourceName: this.descriptor.name,
        baseUrl: this.descriptor.baseUrl,
        state: results.length > 0 ? 'ok' : 'empty',
        pagesScanned: 1,
        totalCandidatePages: 1,
        matchesFound: results.length,
        durationMs: Date.now() - start,
        errorMessage: null,
        fromCache: fetched.fromCache,
      },
    };
  }

  async search(
    query: string,
    options?: { maxPagesToScan?: number }
  ): Promise<AdapterSearchOutput> {
    const start = Date.now();
    const expanded = expandSearchQuery(query);
    const dirResult = await this.getDirectory(false);

    if (dirResult.error || dirResult.entries.length === 0) {
      return {
        results: [],
        outcome: {
          sourceId: this.descriptor.id,
          sourceName: this.descriptor.name,
          baseUrl: this.descriptor.baseUrl,
          state: dirResult.state,
          pagesScanned: 0,
          totalCandidatePages: 0,
          matchesFound: 0,
          durationMs: Date.now() - start,
          errorMessage: dirResult.error ?? 'Directory စာရင်း မတွေ့ရှိပါ',
          fromCache: dirResult.fromCache,
        },
      };
    }

    const scoredEntries = dirResult.entries.map((entry) => ({
      entry,
      dirScore: scoreDirectoryEntry(entry, expanded),
      priorityIdx: this.prioritySlugs.findIndex((slug) =>
        entry.pageUrl.toLowerCase().endsWith('/' + slug)
      ),
    }));

    const directSayadawMatches = scoredEntries
      .filter((item) => item.dirScore > 0)
      .sort((a, b) => b.dirScore - a.dirScore);

    const maxPages = options?.maxPagesToScan ?? (directSayadawMatches.length > 0 ? 6 : 9);
    const candidates: Array<{ entry: DirectoryEntry; dirScore: number }> = [];
    const chosenUrls = new Set<string>();

    for (const item of directSayadawMatches) {
      if (candidates.length >= maxPages) break;
      chosenUrls.add(item.entry.pageUrl);
      candidates.push({ entry: item.entry, dirScore: item.dirScore });
    }

    // Fill remaining budget with high-value priority Sayadaw pages for topic/title searches
    if (candidates.length < maxPages) {
      const priorityOrdered = scoredEntries
        .filter((item) => !chosenUrls.has(item.entry.pageUrl))
        .sort((a, b) => {
          const pa = a.priorityIdx === -1 ? 999 : a.priorityIdx;
          const pb = b.priorityIdx === -1 ? 999 : b.priorityIdx;
          return pa - pb;
        });

      for (const item of priorityOrdered) {
        if (candidates.length >= maxPages) break;
        chosenUrls.add(item.entry.pageUrl);
        candidates.push({ entry: item.entry, dirScore: item.dirScore });
      }
    }

    const results: AudioSearchResult[] = [];
    let pagesScanned = 0;
    let failedPages = 0;
    let allFromCache = dirResult.fromCache;
    let lastError: string | null = null;
    let lastErrorState: SourceOutcomeState = 'network_error';

    // Controlled polite batching (respects global upstream concurrency cap of 3)
    const settled = await Promise.allSettled(
      candidates.map(async ({ entry, dirScore }) => {
        const fetched = await fetchAllowlistedHtml(entry.pageUrl);
        if (!fetched.ok) {
          failedPages += 1;
          lastError = fetched.errorMessage ?? 'စာမျက်နှာ ဖတ်ရှု၍ မရပါ';
          lastErrorState = mapFetchErrorToState(fetched.errorKind);
          return [];
        }
        if (!fetched.fromCache) allFromCache = false;
        pagesScanned += 1;

        const parsed = parseDhammaDownloadAudioPage(fetched.html, fetched.finalUrl, entry.name);
        const matched: AudioSearchResult[] = [];

        for (const link of parsed.links) {
          const scored = scoreAudioLink(link, expanded, dirScore);
          if (!scored) continue;
          matched.push({
            id: link.id,
            title: link.title,
            sayadaw: link.sayadaw,
            section: link.section,
            duration: null, // Honest: origin HTML does not publish duration
            format: link.format,
            sourceId: this.descriptor.id,
            sourceName: this.descriptor.name,
            sourceUrl: link.sourceUrl,
            audioUrl: link.audioUrl,
            matchStatus: scored.matchStatus,
            language: this.descriptor.language === 'en' ? 'en' : 'my',
            score: scored.score,
            playableInBrowser: link.playableInBrowser,
          });
        }
        return matched;
      })
    );

    for (const item of settled) {
      if (item.status === 'fulfilled') {
        results.push(...item.value);
      } else {
        failedPages += 1;
      }
    }

    let state: SourceOutcomeState = 'ok';
    if (pagesScanned === 0 && failedPages > 0) {
      state = lastErrorState;
    } else if (failedPages > 0 && results.length > 0) {
      state = 'partial';
    } else if (results.length === 0) {
      state = 'empty';
    }

    return {
      results,
      outcome: {
        sourceId: this.descriptor.id,
        sourceName: this.descriptor.name,
        baseUrl: this.descriptor.baseUrl,
        state,
        pagesScanned,
        totalCandidatePages: dirResult.entries.length,
        matchesFound: results.length,
        durationMs: Date.now() - start,
        errorMessage: pagesScanned === 0 ? lastError : failedPages > 0 ? `${failedPages} စာမျက်နှာ ချိတ်ဆက်မရပါ` : null,
        fromCache: allFromCache,
      },
    };
  }
}

export class DhammaDownloadMyanmarSource extends BaseDhammaDownloadAdapter {
  constructor() {
    super(
      {
        id: 'dhammadownload-mm',
        name: 'Dhamma Download (Myanmar)',
        baseUrl: 'https://www.dhammadownload.com/',
        directoryUrl: 'https://www.dhammadownload.com/AudioInMyanmar.htm',
        language: 'my',
        configured: true,
        defaultEnabled: true,
        searchStrategy: 'Live Directory Crawl (HTML Table Parser)',
        description:
          'မူရင်း AudioInMyanmar.htm နှင့် ဆရာတော်ကြီးများ၏ MP3 စာမျက်နှာများ (MogokSayadaw-mp3.htm အပါအဝင်) ကို တိုက်ရိုက်ဖတ်ရှုရှာဖွေပါသည်။',
        adapterClass: 'DhammaDownloadMyanmarSource',
      },
      PRIORITY_MYANMAR_SLUGS,
      'Myanmar Audio Directory'
    );
  }
}

export class DhammaDownloadEnglishSource extends BaseDhammaDownloadAdapter {
  constructor() {
    super(
      {
        id: 'dhammadownload-en',
        name: 'Dhamma Download (English)',
        baseUrl: 'https://www.dhammadownload.com/',
        directoryUrl: 'https://www.dhammadownload.com/AudioInEnglish.htm',
        language: 'en',
        configured: true,
        defaultEnabled: true,
        searchStrategy: 'Live Directory Crawl (HTML Table Parser)',
        description:
          'English ဘာသာဖြင့် ဟောကြားထားသော AudioInEnglish.htm Directory စာမျက်နှာများကို တိုက်ရိုက်ဖတ်ရှုရှာဖွေပါသည်။',
        adapterClass: 'DhammaDownloadEnglishSource',
      },
      PRIORITY_ENGLISH_SLUGS,
      'English Audio Directory'
    );
  }
}

export class DhammaDownloadAbhidhammaMyanmarSource extends BaseDhammaDownloadAdapter {
  constructor() {
    super(
      {
        id: 'dhammadownload-abhidhamma-mm',
        name: 'Dhamma Download (Abhidhamma Myanmar)',
        baseUrl: 'https://www.dhammadownload.com/',
        directoryUrl: 'https://www.dhammadownload.com/AbhidhammaInMyanmar.htm',
        language: 'my',
        configured: true,
        defaultEnabled: true,
        searchStrategy: 'Live Abhidhamma Directory Crawl (HTML Table Parser)',
        description:
          'AbhidhammaInMyanmar.htm မှ ဆရာတော်ကြီးများ၏ အဘိဓမ္မာနှင့် ပဋ္ဌာန်းတရားတော် စာဝါများကို တိုက်ရိုက်ဖတ်ရှုရှာဖွေပါသည်။',
        adapterClass: 'DhammaDownloadAbhidhammaMyanmarSource',
      },
      PRIORITY_MYANMAR_SLUGS,
      'Myanmar Abhidhamma Directory'
    );
  }
}

export class DhammaDownloadAbhidhammaEnglishSource extends BaseDhammaDownloadAdapter {
  constructor() {
    super(
      {
        id: 'dhammadownload-abhidhamma-en',
        name: 'Dhamma Download (Abhidhamma English)',
        baseUrl: 'https://www.dhammadownload.com/',
        directoryUrl: 'https://www.dhammadownload.com/AbhidhammaInEnglish.htm',
        language: 'en',
        configured: true,
        defaultEnabled: true,
        searchStrategy: 'Live Abhidhamma Directory Crawl (HTML Table Parser)',
        description:
          'AbhidhammaInEnglish.htm မှ English ဘာသာ အဘိဓမ္မာသင်တန်း တရားတော်များကို တိုက်ရိုက်ဖတ်ရှုရှာဖွေပါသည်။',
        adapterClass: 'DhammaDownloadAbhidhammaEnglishSource',
      },
      PRIORITY_ENGLISH_SLUGS,
      'English Abhidhamma Directory'
    );
  }
}

/**
 * Extensible placeholder adapter demonstrating how future Dhamma websites
 * can be registered without modifying core search/player logic.
 * Returns empty results honestly when queried until a real verified source URL is added.
 */
export class FutureWebsiteSource implements DhammaSourceAdapter {
  readonly descriptor: SourceDescriptor = {
    id: 'future-dhamma-source',
    name: 'Additional Dhamma Source (Standby)',
    baseUrl: '',
    directoryUrl: '',
    language: 'multi',
    configured: false,
    defaultEnabled: false,
    searchStrategy: 'Adapter Interface Ready',
    description:
      'နောက်ထပ် Dhamma Website အသစ်များကို သီးခြား HTML Parser ဖြင့် ထပ်မံချိတ်ဆက်နိုင်ရန် ပြင်ဆင်ထားသော Adapter Slot ဖြစ်ပါသည်။',
    adapterClass: 'FutureWebsiteSource',
  };

  canHandleUrl(): boolean {
    return false;
  }

  async getDirectory() {
    return {
      entries: [],
      error: null,
      state: 'unconfigured' as SourceOutcomeState,
      fromCache: true,
    };
  }

  async browsePage(pageUrl: string): Promise<AdapterBrowseOutput> {
    return {
      pageTitle: pageUrl,
      results: [],
      outcome: {
        sourceId: this.descriptor.id,
        sourceName: this.descriptor.name,
        baseUrl: '',
        state: 'unconfigured',
        pagesScanned: 0,
        totalCandidatePages: 0,
        matchesFound: 0,
        durationMs: 0,
        errorMessage: 'Website Source အသစ် မချိတ်ဆက်ရသေးပါ',
        fromCache: true,
      },
    };
  }

  async search(): Promise<AdapterSearchOutput> {
    return {
      results: [],
      outcome: {
        sourceId: this.descriptor.id,
        sourceName: this.descriptor.name,
        baseUrl: '',
        state: 'unconfigured',
        pagesScanned: 0,
        totalCandidatePages: 0,
        matchesFound: 0,
        durationMs: 0,
        errorMessage: 'Website Source အသစ် မချိတ်ဆက်ရသေးပါ',
        fromCache: true,
      },
    };
  }
}
