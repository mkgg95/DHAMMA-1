const DEFAULT_KEYWORDS = [
  'တရား', 'ဓမ္မ', 'live', 'dhamma', 'sayadaw', 'ဆရာတော်', 'ပရိတ်', 'ဝိပဿနာ', 'တရားပွဲ', 'ဓမ္မသဘင်'
];

function decodeXmlEntities(text) {
  return String(text || '')
    .replace(/&amp;/g, '&')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&#39;/g, "'");
}

function matchTag(block, tagRegex) {
  const m = block.match(tagRegex);
  return m ? decodeXmlEntities(m[1].trim()) : '';
}

export function parseYouTubeOrAtomXml(xml, source) {
  const entries = [];
  const entryRegex = /<entry\b[^>]*>([\s\S]*?)<\/entry>/gi;
  let m;
  while ((m = entryRegex.exec(xml)) !== null) {
    const block = m[1];
    const title = matchTag(block, /<title[^>]*>([\s\S]*?)<\/title>/i);
    const linkMatch = block.match(/<link\b[^>]*href=["']([^"']+)["']/i);
    const link = linkMatch ? decodeXmlEntities(linkMatch[1].trim()) : '';
    const published = matchTag(block, /<(?:published|updated)[^>]*>([\s\S]*?)<\/(?:published|updated)>/i);
    const thumbMatch = block.match(/<media:thumbnail\b[^>]*url=["']([^"']+)["']/i);
    const thumb = thumbMatch ? decodeXmlEntities(thumbMatch[1].trim()) : '';
    const desc = matchTag(block, /<media:description[^>]*>([\s\S]*?)<\/media:description>/i);

    if (!title || !link) continue;
    const customKws = source.keywordsFilter
      ? source.keywordsFilter.split(',').map((s) => s.trim().toLowerCase()).filter(Boolean)
      : [];
    const kws = customKws.length > 0 ? customKws : DEFAULT_KEYWORDS;
    const hay = `${title} ${desc}`.toLowerCase();
    if (!kws.some((kw) => hay.includes(kw))) continue;

    const publishedMs = Date.parse(published) || 0;
    entries.push({
      title,
      sayadawName: source.name,
      eventDateText: published,
      startTimeEpochMs: publishedMs,
      posterUrl: thumb,
      description: desc.slice(0, 500),
      sourcePlatform: source.platform || 'YOUTUBE',
      sourcePageName: source.name,
      sourceUrl: link,
      liveUrl: link,
      verificationStatus: 'PENDING'
    });
  }
  return entries;
}

export function parseJsonFeedPayload(rawJson, source) {
  const parsed = JSON.parse(rawJson);
  const arr = Array.isArray(parsed)
    ? parsed
    : (parsed.items || parsed.events || parsed.data || []);
  if (!Array.isArray(arr)) return [];

  return arr
    .filter((item) => item && item.title)
    .map((item) => ({
      title: String(item.title).trim(),
      sayadawName: String(item.sayadawName || source.name).trim(),
      eventDateText: String(item.eventDateText || item.publishedAt || '').trim(),
      startTimeEpochMs: Number(item.startTimeEpochMs || Date.parse(item.startsAt || '') || 0),
      endTimeEpochMs: Number(item.endTimeEpochMs || Date.parse(item.endsAt || '') || 0),
      location: String(item.location || '').trim(),
      organizer: String(item.organizer || source.name).trim(),
      description: String(item.description || '').trim(),
      posterUrl: String(item.posterUrl || item.imageUrl || '').trim(),
      sourcePlatform: source.platform || 'WEBSITE',
      sourcePageName: source.name,
      sourceUrl: String(item.sourceUrl || source.feedOrPageUrl || '').trim(),
      liveUrl: String(item.liveUrl || item.sourceUrl || '').trim(),
      verificationStatus: 'PENDING'
    }));
}

async function fetchYoutubeDataApi(source, apiKey) {
  if (!apiKey || !source.channelOrPageId) return null;
  const searchUrl = new URL('https://www.googleapis.com/youtube/v3/search');
  searchUrl.searchParams.set('part', 'snippet');
  searchUrl.searchParams.set('channelId', source.channelOrPageId);
  searchUrl.searchParams.set('type', 'video');
  searchUrl.searchParams.set('order', 'date');
  searchUrl.searchParams.set('maxResults', '15');
  searchUrl.searchParams.set('key', apiKey);

  const res = await fetch(searchUrl, { signal: AbortSignal.timeout(12000) });
  if (!res.ok) throw new Error(`YouTube API HTTP ${res.status}`);
  const data = await res.json();
  const items = Array.isArray(data.items) ? data.items : [];
  return items.map((it) => {
    const vid = it?.id?.videoId;
    const snip = it?.snippet || {};
    const liveFlag = snip.liveBroadcastContent;
    const watchUrl = vid ? `https://www.youtube.com/watch?v=${vid}` : source.feedOrPageUrl;
    return {
      title: String(snip.title || '').trim(),
      sayadawName: String(snip.channelTitle || source.name).trim(),
      eventDateText: String(snip.publishedAt || '').trim(),
      startTimeEpochMs: Date.parse(snip.publishedAt || '') || 0,
      description: String(snip.description || '').trim(),
      posterUrl: snip?.thumbnails?.high?.url || snip?.thumbnails?.default?.url || '',
      sourcePlatform: 'YOUTUBE',
      sourcePageName: source.name,
      sourceUrl: watchUrl,
      liveUrl: watchUrl,
      lifecycleStatus: liveFlag === 'live' ? 'LIVE_NOW' : liveFlag === 'upcoming' ? 'UPCOMING' : 'UPCOMING',
      verificationStatus: 'PENDING'
    };
  }).filter((e) => e.title);
}

async function fetchMetaGraphPage(source, graphToken) {
  if (!graphToken || !source.channelOrPageId) return null;
  const graphUrl = new URL(`https://graph.facebook.com/v20.0/${encodeURIComponent(source.channelOrPageId)}/posts`);
  graphUrl.searchParams.set('fields', 'id,message,created_time,permalink_url,full_picture');
  graphUrl.searchParams.set('limit', '15');
  graphUrl.searchParams.set('access_token', graphToken);

  const res = await fetch(graphUrl, { signal: AbortSignal.timeout(12000) });
  if (!res.ok) throw new Error(`Meta Graph API HTTP ${res.status}`);
  const data = await res.json();
  const posts = Array.isArray(data.data) ? data.data : [];
  return posts
    .filter((p) => p.message && DEFAULT_KEYWORDS.some((kw) => p.message.toLowerCase().includes(kw)))
    .map((p) => {
      const firstLine = String(p.message).split('\n')[0].trim().slice(0, 120);
      return {
        title: firstLine || `${source.name} Dhamma Live`,
        sayadawName: source.name,
        eventDateText: String(p.created_time || '').trim(),
        startTimeEpochMs: Date.parse(p.created_time || '') || 0,
        description: String(p.message || '').trim().slice(0, 500),
        posterUrl: String(p.full_picture || '').trim(),
        sourcePlatform: 'FACEBOOK',
        sourcePageName: source.name,
        sourceUrl: String(p.permalink_url || source.feedOrPageUrl).trim(),
        liveUrl: String(p.permalink_url || source.feedOrPageUrl).trim(),
        verificationStatus: 'PENDING'
      };
    });
}

export async function runDiscoveryForAllSources(store, env = process.env) {
  const sources = store.listSources().filter((s) => s.active);
  const summary = {
    sourcesChecked: sources.length,
    fetchedTotal: 0,
    insertedTotal: 0,
    dedupedTotal: 0,
    logs: []
  };

  for (const source of sources) {
    let fetchedCount = 0;
    let insertedCount = 0;
    let dedupedCount = 0;
    let status = 'SUCCESS';
    let errorMessage = '';

    try {
      let candidates = null;
      if (source.platform === 'YOUTUBE' && env.YOUTUBE_DATA_API_KEY && source.channelOrPageId) {
        candidates = await fetchYoutubeDataApi(source, env.YOUTUBE_DATA_API_KEY);
      } else if (source.platform === 'FACEBOOK' && env.META_GRAPH_ACCESS_TOKEN && source.channelOrPageId) {
        candidates = await fetchMetaGraphPage(source, env.META_GRAPH_ACCESS_TOKEN);
      }

      if (!candidates) {
        const res = await fetch(source.feedOrPageUrl, {
          headers: { 'User-Agent': 'DhammaAudioDiscoveryBot/1.0' },
          signal: AbortSignal.timeout(12000)
        });
        if (!res.ok) throw new Error(`HTTP ${res.status} from ${source.feedOrPageUrl}`);
        const text = await res.text();
        const trimmed = text.trim();
        if (trimmed.startsWith('{') || trimmed.startsWith('[')) {
          candidates = parseJsonFeedPayload(trimmed, source);
        } else {
          candidates = parseYouTubeOrAtomXml(trimmed, source);
        }
      }

      fetchedCount = candidates.length;
      for (const candidate of candidates) {
        const result = store.upsertEvent(candidate, { defaultStatus: 'PENDING' });
        if (result.inserted) insertedCount += 1;
        else dedupedCount += 1;
      }

      source.lastPolledAt = Date.now();
      store.save();
    } catch (err) {
      status = 'ERROR';
      errorMessage = err?.message || 'Discovery failed';
    }

    const log = store.recordDiscoveryLog({
      sourceId: source.id,
      sourceName: source.name,
      fetchedCount,
      insertedCount,
      dedupedCount,
      status,
      errorMessage
    });
    summary.fetchedTotal += fetchedCount;
    summary.insertedTotal += insertedCount;
    summary.dedupedTotal += dedupedCount;
    summary.logs.push(log);
  }

  return summary;
}
