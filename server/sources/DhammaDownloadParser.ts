import * as cheerio from 'cheerio';
import crypto from 'node:crypto';
import type { AudioFormat, DirectoryEntry } from '../../src/types/dhamma.ts';
import { sanitizePlainText, validateExternalUrl } from '../security.ts';

const NAV_PAGE_EXCLUSIONS = new Set<string>([
  'index.htm',
  'index.html',
  'audioinmyanmar.htm',
  'audioinenglish.htm',
  'videoinmyanmar.htm',
  'videoinenglish.htm',
  'ebook-myanmar.htm',
  'ebook-english.htm',
  'abhidhammainmyanmar.htm',
  'abhidhammainenglish.htm',
  'dhammadownload-news.htm',
  'contribute-to-dhammadownload.htm',
  'suggestion-cbox.htm',
  'contact.htm',
  'usefullinks.htm',
  'live.htm',
  'mp3-library.htm',
]);

const AUDIO_EXT_RE = /\.(mp3|m4a|wma|wav|ogg)(?:$|[?#])/i;
const BROWSER_PLAYABLE_FORMATS = new Set<AudioFormat>(['MP3', 'M4A', 'WAV', 'OGG']);

export interface ParsedAudioLink {
  id: string;
  title: string;
  sayadaw: string;
  section: string | null;
  format: AudioFormat;
  playableInBrowser: boolean;
  audioUrl: string;
  canonicalAudioKey: string;
  sourceUrl: string;
  filenameText: string;
}

export function detectAudioFormat(url: string): AudioFormat {
  const match = url.match(AUDIO_EXT_RE);
  if (!match) return 'UNKNOWN';
  const ext = match[1].toUpperCase();
  if (ext === 'MP3' || ext === 'M4A' || ext === 'WMA' || ext === 'WAV' || ext === 'OGG') {
    return ext;
  }
  return 'UNKNOWN';
}

export function canonicalizeAudioUrl(url: string): string {
  try {
    const parsed = new URL(url);
    const host = parsed.hostname.toLowerCase().replace(/^www\./, '');
    let pathname = parsed.pathname;
    try {
      pathname = decodeURIComponent(pathname);
    } catch {
      // keep raw pathname if malformed percent-encoding
    }
    return `${host}${pathname.toLowerCase().replace(/\/+/g, '/')}`;
  } catch {
    return url.toLowerCase().trim();
  }
}

function makeStableId(input: string): string {
  return crypto.createHash('sha1').update(input).digest('hex').slice(0, 16);
}

function humanizeSlug(filename: string): string {
  const withoutExt = filename.replace(/\.(htm|html|mp3|m4a|wma|wav|ogg)$/i, '');
  let decoded = withoutExt;
  try {
    decoded = decodeURIComponent(withoutExt);
  } catch {
    // keep raw
  }
  return sanitizePlainText(
    decoded
      .replace(/[-_]+/g, ' ')
      .replace(/\bmp3\b/gi, '')
      .replace(/\binmyanmar\b/gi, '')
      .replace(/\bmyanmar\b/gi, '')
      .replace(/\benglish\b/gi, '')
      .replace(/\baudio\b/gi, '')
      .replace(/\bwma\b/gi, '')
  );
}

/**
 * Parses a dhammadownload.com directory HTML page (AudioInMyanmar.htm, AudioInEnglish.htm, etc.)
 * based on the verified live table/anchor structure.
 */
export function parseDhammaDownloadDirectory(
  html: string,
  directoryUrl: string,
  meta: { sourceId: string; sourceName: string; language: 'my' | 'en'; category: string }
): DirectoryEntry[] {
  const $ = cheerio.load(html);
  const byUrl = new Map<string, DirectoryEntry>();

  $('a[href]').each((_, el) => {
    const rawHref = ($(el).attr('href') || '').trim();
    if (!rawHref || rawHref.startsWith('#') || rawHref.startsWith('mailto:')) return;
    if (!/\.htm[l]?$/i.test(rawHref.split(/[?#]/)[0])) return;

    const validated = validateExternalUrl(rawHref, directoryUrl);
    if (!validated.valid || !validated.url) return;

    const fileName = validated.url.split('/').pop()?.split(/[?#]/)[0] || '';
    const lowerFile = fileName.toLowerCase();
    if (!fileName || NAV_PAGE_EXCLUSIONS.has(lowerFile)) return;

    // Exclude video or ebook pages accidentally linked in sidebars
    if (/(?:video|ebook|vcd|dvd|pdf)/i.test(lowerFile) && !/(?:mp3|audio|wma)/i.test(lowerFile)) {
      return;
    }

    // Grab anchor text; if dhammadownload splits the first letter into its own <a> tag
    // (as seen in Chanting-mp3.htm: <a>ဝ</a>...<a>တ်ရွတ်စဉ်...</a>), combine sibling text inside same <td>/<tr> when identical href.
    const anchorText = sanitizePlainText($(el).text());
    const englishSlug = humanizeSlug(fileName);
    const key = canonicalizeAudioUrl(validated.url);

    const existing = byUrl.get(key);
    if (existing) {
      // Combine split Myanmar anchor fragments pointing to the exact same href (e.g. <a>ဝ</a> + <a>တ်ရွတ်စဉ်...</a>)
      if (anchorText && !existing.name.includes(anchorText)) {
        if (existing.name.length <= 2) {
          existing.name = sanitizePlainText(`${existing.name}${anchorText}`);
        } else if (anchorText.length > existing.name.length) {
          existing.name = anchorText;
        }
      }
      return;
    }

    const displayName = anchorText.length >= 1 ? anchorText : englishSlug;
    if (!displayName) return;

    // Filter out obvious non-directory micro navigation labels
    if (['home', 'back', 'top', 'next', 'more', 'here', 'click here', 'news'].includes(displayName.toLowerCase())) {
      return;
    }

    byUrl.set(key, {
      id: makeStableId(key),
      name: displayName,
      englishSlug: englishSlug || fileName,
      pageUrl: validated.url,
      sourceId: meta.sourceId,
      sourceName: meta.sourceName,
      language: meta.language,
      category: meta.category,
    });
  });

  return Array.from(byUrl.values());
}

/**
 * Parses an individual Sayadaw audio HTML page on dhammadownload.com (e.g., MogokSayadaw-mp3.htm).
 * Extracts strictly real audio links, titles, and preceding section headings — never fabricates duration.
 */
export function parseDhammaDownloadAudioPage(
  html: string,
  pageUrl: string,
  fallbackSayadaw: string
): { pageTitle: string; links: ParsedAudioLink[] } {
  const $ = cheerio.load(html);
  const rawPageTitle = sanitizePlainText($('title').first().text());
  const sayadawName = fallbackSayadaw || rawPageTitle || humanizeSlug(pageUrl.split('/').pop() || 'Unknown');

  const links: ParsedAudioLink[] = [];
  const seenKeys = new Set<string>();
  let currentSection: string | null = null;

  // Walk paragraphs, headings, table cells and anchors in document order so we capture section labels accurately
  $('h1, h2, h3, h4, p, td, li').each((_, block) => {
    const $block = $(block);
    // Avoid double-processing outer layout wrapper cells that contain nested tables/paragraphs
    if ($block.is('td') && $block.find('table, p').length > 0) {
      return;
    }

    const audioAnchors = $block.find('a[href]').filter((__, a) => {
      const href = ($(a).attr('href') || '').trim();
      return AUDIO_EXT_RE.test(href);
    });

    if (audioAnchors.length === 0) {
      // Check if this block acts as a clean section heading (e.g. "အလုပ်ပေးတရားတော် အမှတ်(၁)")
      if ($block.find('a[href]').length === 0) {
        const headingText = sanitizePlainText($block.text());
        if (
          headingText.length >= 4 &&
          headingText.length <= 140 &&
          !headingText.toLowerCase().includes('right click') &&
          !headingText.toLowerCase().includes('copyright') &&
          !headingText.toLowerCase().includes('adobe')
        ) {
          const hasBoldOrLarge =
            $block.is('h1, h2, h3, h4') ||
            $block.find('b, strong, font[size="5"], font[size="6"], font[size="4"]').length > 0;
          if (hasBoldOrLarge) {
            currentSection = headingText;
          }
        }
      }
      return;
    }

    audioAnchors.each((__, anchor) => {
      const rawHref = ($(anchor).attr('href') || '').trim();
      const validated = validateExternalUrl(rawHref, pageUrl);
      if (!validated.valid || !validated.url) return;

      const format = detectAudioFormat(validated.url);
      if (format === 'UNKNOWN') return;

      const canonicalKey = canonicalizeAudioUrl(validated.url);
      if (seenKeys.has(canonicalKey)) return;
      seenKeys.add(canonicalKey);

      let anchorText = sanitizePlainText($(anchor).text());

      // Some dhammadownload rows wrap only "MP3" / "Download" in the <a> tag while putting the talk title in the same <td>/<p>
      if (!anchorText || /^(mp3|wma|m4a|download|play|audio|listen|\d+\.?)$/i.test(anchorText)) {
        const parentRowText = sanitizePlainText($block.text())
          .replace(/\b(mp3|wma|download|right click.*)\b/gi, '')
          .trim();
        if (parentRowText.length >= 3 && parentRowText.length <= 220) {
          anchorText = parentRowText;
        }
      }

      const rawFilename = validated.url.split('/').pop()?.split(/[?#]/)[0] || '';
      const filenameText = humanizeSlug(rawFilename);
      const finalTitle = anchorText.length >= 2 ? anchorText : filenameText || rawFilename;

      links.push({
        id: makeStableId(canonicalKey),
        title: finalTitle,
        sayadaw: sayadawName,
        section: currentSection,
        format,
        playableInBrowser: BROWSER_PLAYABLE_FORMATS.has(format),
        audioUrl: validated.url,
        canonicalAudioKey: canonicalKey,
        sourceUrl: pageUrl,
        filenameText,
      });
    });
  });

  // Fallback sweep in case an audio <a> lives directly under <body>/<div> outside <p>/<td>
  $('a[href]').each((_, anchor) => {
    const rawHref = ($(anchor).attr('href') || '').trim();
    if (!AUDIO_EXT_RE.test(rawHref)) return;

    const validated = validateExternalUrl(rawHref, pageUrl);
    if (!validated.valid || !validated.url) return;

    const canonicalKey = canonicalizeAudioUrl(validated.url);
    if (seenKeys.has(canonicalKey)) return;
    seenKeys.add(canonicalKey);

    const format = detectAudioFormat(validated.url);
    if (format === 'UNKNOWN') return;

    const anchorText = sanitizePlainText($(anchor).text());
    const rawFilename = validated.url.split('/').pop()?.split(/[?#]/)[0] || '';
    const filenameText = humanizeSlug(rawFilename);
    const finalTitle = anchorText.length >= 2 ? anchorText : filenameText || rawFilename;

    links.push({
      id: makeStableId(canonicalKey),
      title: finalTitle,
      sayadaw: sayadawName,
      section: null,
      format,
      playableInBrowser: BROWSER_PLAYABLE_FORMATS.has(format),
      audioUrl: validated.url,
      canonicalAudioKey: canonicalKey,
      sourceUrl: pageUrl,
      filenameText,
    });
  });

  return {
    pageTitle: rawPageTitle || sayadawName,
    links,
  };
}
