import { useEffect, useState } from 'react';
import {
  Check,
  Download,
  Heart,
  LayoutGrid,
  List,
  ListPlus,
  Loader2,
  Pause,
  Play,
  Plus,
  Search,
  X,
} from 'lucide-react';
import { DHAMMA_TOPIC_FILTERS } from '../data/paritta11';
import { resolveCoverForCategory } from '../lib/mediaAssets';
import { fetchPaginatedAudios } from '../services/libraryApi';
import type {
  DhammaAudio,
  DhammaCategory,
  DownloadRecord,
  Playlist,
} from '../types/app';
import { formatTime } from '../utils/format';
import { LoadMoreBar } from './PaginationBar';
import { ParittaSection } from './ParittaSection';

interface LibraryViewProps {
  customAudios: DhammaAudio[]; // Admin-curated Firestore audios
  categories: DhammaCategory[];
  initialCategoryId: string;
  searchHistory: string[];
  favoriteAudioIds: Set<string>;
  downloadsById: Map<string, DownloadRecord>;
  playlists: Playlist[];
  currentAudioId: string | null;
  isPlaying: boolean;
  onAddSearchHistory: (term: string) => void;
  onClearSearchHistory: () => void;
  onCategoryChange: (categoryId: string) => void;
  onPlayAudio: (audio: DhammaAudio, queueList: DhammaAudio[]) => void;
  onToggleFavorite: (audio: DhammaAudio) => void;
  onDownload: (audio: DhammaAudio) => void;
  onCancelDownload: (audioId: string) => void;
  onAddToPlaylist: (playlistId: string, audioId: string) => void;
  onCreatePlaylistWithAudio: (name: string, audioId: string) => void;
}

const PAGE_SIZE = 30;

const SUTTA_VIRTUAL_CATEGORIES: ReadonlyArray<{ id: string; name: string; keyword: string }> = [
  { id: 'cat-mangala', name: 'မင်္ဂလာသုတ်', keyword: 'မင်္ဂလ' },
  { id: 'cat-ratana', name: 'ရတနသုတ်', keyword: 'ရတန' },
  { id: 'cat-metta', name: 'မေတ္တသုတ်', keyword: 'မေတ္တ' },
  { id: 'cat-dhammacakka', name: 'ဓမ္မစကြာသုတ်', keyword: 'ဓမ္မစကြာ' },
];

export function LibraryView({
  customAudios,
  categories,
  initialCategoryId,
  searchHistory,
  favoriteAudioIds,
  downloadsById,
  playlists,
  currentAudioId,
  isPlaying,
  onAddSearchHistory,
  onClearSearchHistory,
  onCategoryChange,
  onPlayAudio,
  onToggleFavorite,
  onDownload,
  onCancelDownload,
  onAddToPlaylist,
  onCreatePlaylistWithAudio,
}: LibraryViewProps) {
  const [query, setQuery] = useState('');
  const [debouncedQ, setDebouncedQ] = useState('');
  const [categoryId, setCategoryId] = useState(initialCategoryId || 'all');
  const [sortBy, setSortBy] = useState<'latest' | 'title' | 'sayadaw' | 'offline'>('latest');
  const [viewMode, setViewMode] = useState<'list' | 'grid'>('list');
  const [page, setPage] = useState(1);

  const [items, setItems] = useState<DhammaAudio[]>([]);
  const [total, setTotal] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [loading, setLoading] = useState(false);

  const [playlistModalAudio, setPlaylistModalAudio] = useState<DhammaAudio | null>(null);
  const [newPlaylistName, setNewPlaylistName] = useState('');

  useEffect(() => {
    setCategoryId(initialCategoryId || 'all');
    setPage(1);
  }, [initialCategoryId]);

  useEffect(() => {
    const t = window.setTimeout(() => {
      const clean = query.trim();
      setDebouncedQ(clean);
      setPage(1);
    }, 280);
    return () => window.clearTimeout(t);
  }, [query]);

  useEffect(() => {
    if (categoryId === 'cat-paritta') {
      setLoading(false);
      return;
    }
    if (sortBy === 'offline') {
      const qLow = debouncedQ.toLowerCase().normalize('NFC');
      const offlineRecords = Array.from(downloadsById.values()).filter(
        (d) => d.status === 'completed'
      );
      let offlineList: DhammaAudio[] = offlineRecords.map((d) => ({
        id: d.audioId,
        title: d.title,
        teacherId: 'offline',
        teacherName: d.teacherName,
        categoryId: 'cat-discourse',
        categoryName: 'Offline',
        audioUrl: d.audioUrl,
        coverUrl: d.coverUrl,
        durationSec: d.durationSec,
        format: d.format,
        description: '',
        playCount: 0,
        featured: false,
        published: true,
        downloadable: true,
        createdAt: d.downloadedAt,
        updatedAt: d.downloadedAt,
        updatedBy: 'local',
      }));
      if (qLow) {
        offlineList = offlineList.filter(
          (a) =>
            a.title.toLowerCase().normalize('NFC').includes(qLow) ||
            a.teacherName.toLowerCase().normalize('NFC').includes(qLow)
        );
      }
      const tp = Math.max(1, Math.ceil(offlineList.length / PAGE_SIZE));
      const sp = Math.min(page, tp);
      setItems(offlineList.slice(0, sp * PAGE_SIZE));
      setTotal(offlineList.length);
      setTotalPages(tp);
      setLoading(false);
      return;
    }

    let cancelled = false;
    setLoading(true);
    if (page === 1) {
      setItems([]);
    }
    const virtualSutta = SUTTA_VIRTUAL_CATEGORIES.find((s) => s.id === categoryId);
    const effectiveQ = virtualSutta
      ? debouncedQ
        ? `${virtualSutta.keyword} ${debouncedQ}`
        : virtualSutta.keyword
      : debouncedQ || undefined;
    const effectiveCategoryId = virtualSutta ? 'all' : categoryId;

    void fetchPaginatedAudios({
      page,
      pageSize: PAGE_SIZE,
      q: effectiveQ,
      categoryId: effectiveCategoryId,
      sort: sortBy,
    })
      .then((res) => {
        if (cancelled) return;
        let nextItems = res.items;
        if (page === 1 && customAudios.length > 0) {
          const qLow = (effectiveQ || '').toLowerCase().normalize('NFC');
          const matchedCustom = customAudios.filter((a) => {
            if (effectiveCategoryId !== 'all' && a.categoryId !== effectiveCategoryId) return false;
            if (!qLow) return true;
            return (
              a.title.toLowerCase().normalize('NFC').includes(qLow) ||
              a.teacherName.toLowerCase().normalize('NFC').includes(qLow)
            );
          });
          const seen = new Set(nextItems.map((i) => i.id));
          nextItems = [...matchedCustom.filter((c) => !seen.has(c.id)), ...nextItems];
        }
        if (page === 1) {
          setItems(nextItems);
        } else {
          setItems((prev) => {
            const seen = new Set(prev.map((i) => i.id));
            return [...prev, ...nextItems.filter((n) => !seen.has(n.id))];
          });
        }
        setTotal(res.total);
        setTotalPages(res.totalPages);
      })
      .catch(() => {
        if (cancelled) return;
        const qLow = (effectiveQ || '').toLowerCase().normalize('NFC');
        const offlineFallback: DhammaAudio[] = Array.from(downloadsById.values())
          .filter((d) => d.status === 'completed')
          .map((d) => ({
            id: d.audioId,
            title: d.title,
            teacherId: 'offline',
            teacherName: d.teacherName,
            categoryId: 'cat-discourse',
            categoryName: 'Offline',
            audioUrl: d.audioUrl,
            coverUrl: d.coverUrl,
            durationSec: d.durationSec,
            format: d.format,
            description: '',
            playCount: 0,
            featured: false,
            published: true,
            downloadable: true,
            createdAt: d.downloadedAt,
            updatedAt: d.downloadedAt,
            updatedBy: 'local',
          }));
        const mergedPool = new Map<string, DhammaAudio>();
        for (const a of customAudios) mergedPool.set(a.id, a);
        for (const o of offlineFallback) {
          if (!mergedPool.has(o.id)) mergedPool.set(o.id, o);
        }
        const filteredFallback = Array.from(mergedPool.values()).filter((a) => {
          if (effectiveCategoryId !== 'all' && a.categoryId !== effectiveCategoryId) return false;
          if (!qLow) return true;
          const terms = qLow.split(/\s+/).filter(Boolean);
          const hay = `${a.title} ${a.teacherName} ${a.categoryName}`.toLowerCase().normalize('NFC');
          return terms.every((t) => hay.includes(t));
        });
        setItems(filteredFallback.slice(0, PAGE_SIZE));
        setTotal(filteredFallback.length);
        setTotalPages(Math.max(1, Math.ceil(filteredFallback.length / PAGE_SIZE)));
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [page, debouncedQ, categoryId, sortBy, downloadsById, customAudios]);

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const clean = query.trim();
    if (clean) {
      onAddSearchHistory(clean);
      setDebouncedQ(clean);
      setPage(1);
    }
  };

  return (
    <section className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-slate-900 dark:text-[#F2EFE9]">
            တရားတော်များ
          </h1>
          <p className="mt-1 text-sm text-[#5E4E3E] font-mono-tabular">
            {sortBy === 'offline'
              ? `Offline သိမ်းဆည်းထားသော တရားတော် ${total.toLocaleString('en-US')} ပုဒ်`
              : `စုစုပေါင်း တရားတော် ${total.toLocaleString('en-US')} ပုဒ်`}
          </p>
        </div>

        <div className="flex items-center gap-2">
          <select
            value={sortBy}
            onChange={(e) => {
              setSortBy(e.target.value as 'latest' | 'title' | 'sayadaw' | 'offline');
              setPage(1);
            }}
            aria-label="စီစဉ်ပုံ"
            className="h-10 px-3 rounded-xl glass-panel text-xs font-medium bg-transparent dark:bg-[#141922] focus:outline-none focus:ring-2 focus:ring-[#D9A14A]/50"
          >
            <option value="latest">နောက်ဆုံးထည့်သွင်းမှု</option>
            <option value="title">တရားအမည်အလိုက်</option>
            <option value="sayadaw">ဆရာတော်အမည်အလိုက်</option>
            <option value="offline">Offline ဖိုင်များသာ</option>
          </select>

          <div className="inline-flex p-1 rounded-xl glass-panel">
            <button
              type="button"
              onClick={() => setViewMode('list')}
              aria-label="List view"
              className={`w-8 h-8 rounded-lg flex items-center justify-center ${
                viewMode === 'list'
                  ? 'bg-[#D9A14A] text-[#0B0E12]'
                  : 'text-slate-500 dark:text-[#9E9A90]'
              }`}
            >
              <List className="w-4 h-4" />
            </button>
            <button
              type="button"
              onClick={() => setViewMode('grid')}
              aria-label="Grid view"
              className={`w-8 h-8 rounded-lg flex items-center justify-center ${
                viewMode === 'grid'
                  ? 'bg-[#D9A14A] text-[#0B0E12]'
                  : 'text-slate-500 dark:text-[#9E9A90]'
              }`}
            >
              <LayoutGrid className="w-4 h-4" />
            </button>
          </div>
        </div>
      </div>

      {/* Search Bar */}
      <form onSubmit={handleSearchSubmit} className="relative">
        <Search className="w-4 h-4 text-slate-400 absolute left-4 top-1/2 -translate-y-1/2" />
        <input
          type="text"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="တရားအမည်၊ ဆရာတော်အမည် သို့မဟုတ် Keyword ရိုက်ထည့်ပါ (မြန်မာ / English)..."
          className="w-full h-12 pl-11 pr-10 rounded-2xl glass-panel text-sm placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#D9A14A]/50"
        />
        {query && (
          <button
            type="button"
            onClick={() => {
              setQuery('');
              setDebouncedQ('');
              setPage(1);
            }}
            aria-label="ရှာဖွေမှု ရှင်းရန်"
            className="absolute right-3 top-1/2 -translate-y-1/2 w-7 h-7 rounded-lg flex items-center justify-center text-slate-400 hover:text-slate-200"
          >
            <X className="w-4 h-4" />
          </button>
        )}
      </form>

      {/* Recent Search History (clean inline links, no pill clutter) */}
      {!query && searchHistory.length > 0 && (
        <div className="flex flex-wrap items-center gap-x-3 gap-y-1.5 text-xs text-slate-500 dark:text-[#9E9A90]">
          <span>မကြာသေးမီ:</span>
          {searchHistory.slice(0, 6).map((term) => (
            <button
              key={term}
              type="button"
              onClick={() => {
                setQuery(term);
                setDebouncedQ(term);
                setPage(1);
              }}
              className="hover:text-[#A06D1F] dark:hover:text-[#ECC278] underline-offset-4 hover:underline"
            >
              {term}
            </button>
          ))}
          <button
            type="button"
            onClick={onClearSearchHistory}
            className="text-[11px] text-slate-400 hover:text-red-400 ml-1"
          >
            ရှင်းရန်
          </button>
        </div>
      )}

      {/* Interactive Category Selector (includes dedicated ပရိတ်ကြီး ၁၁ သုတ်) */}
      <div className="flex gap-2 overflow-x-auto pb-1 -mx-1 px-1">
        <button
          type="button"
          onClick={() => {
            setCategoryId('all');
            onCategoryChange('all');
            setPage(1);
          }}
          className={`px-3.5 h-9 rounded-xl text-xs font-medium whitespace-nowrap shrink-0 transition-colors ${
            categoryId === 'all'
              ? 'bg-[#9F742C] text-[#FCFBF7] font-semibold'
              : 'glass-panel text-[#3D2E20] hover:border-[#9F742C]/45'
          }`}
        >
          အားလုံး
        </button>

        <button
          type="button"
          onClick={() => {
            setCategoryId('cat-paritta');
            onCategoryChange('cat-paritta');
            setQuery('');
            setDebouncedQ('');
            setPage(1);
          }}
          className={`px-3.5 h-9 rounded-xl text-xs font-medium whitespace-nowrap shrink-0 transition-colors ${
            categoryId === 'cat-paritta'
              ? 'bg-[#9F742C] text-[#FCFBF7] font-semibold'
              : 'glass-panel text-[#3D2E20] hover:border-[#9F742C]/45'
          }`}
        >
          ပရိတ်ကြီး ၁၁ သုတ်
          <span className="ml-1.5 font-mono-tabular opacity-80">11</span>
        </button>

        {SUTTA_VIRTUAL_CATEGORIES.map((sutta) => {
          const active = categoryId === sutta.id;
          return (
            <button
              key={sutta.id}
              type="button"
              onClick={() => {
                setCategoryId(sutta.id);
                onCategoryChange(sutta.id);
                setPage(1);
              }}
              className={`px-3.5 h-9 rounded-xl text-xs font-medium whitespace-nowrap shrink-0 transition-colors ${
                active
                  ? 'bg-[#9F742C] text-[#FCFBF7] font-semibold'
                  : 'glass-panel text-[#3D2E20] hover:border-[#9F742C]/45'
              }`}
            >
              {sutta.name}
            </button>
          );
        })}

        {categories.map((cat) => {
          const active = categoryId === cat.id;
          return (
            <button
              key={cat.id}
              type="button"
              onClick={() => {
                setCategoryId(cat.id);
                onCategoryChange(cat.id);
                setPage(1);
              }}
              className={`px-3.5 h-9 rounded-xl text-xs font-medium whitespace-nowrap shrink-0 transition-colors ${
                active
                  ? 'bg-[#9F742C] text-[#FCFBF7] font-semibold'
                  : 'glass-panel text-[#3D2E20] hover:border-[#9F742C]/45'
              }`}
            >
              {cat.name}
              {typeof cat.audioCount === 'number' && cat.audioCount > 0 ? (
                <span className="ml-1.5 font-mono-tabular opacity-75">
                  {cat.audioCount.toLocaleString('en-US')}
                </span>
              ) : null}
            </button>
          );
        })}
      </div>

      {/* Quick Dhamma Topic Filters (verified live indexed audio topics) */}
      {categoryId !== 'cat-paritta' && (
        <div className="flex items-center gap-1.5 overflow-x-auto pb-0.5 -mx-1 px-1">
          <span className="text-[11px] font-medium text-[#7E6E5C] whitespace-nowrap shrink-0 mr-1">
            အကြောင်းအရာ:
          </span>
          {DHAMMA_TOPIC_FILTERS.map((topic) => {
            const active = debouncedQ === topic.query;
            return (
              <button
                key={topic.query}
                type="button"
                onClick={() => {
                  if (active) {
                    setQuery('');
                    setDebouncedQ('');
                  } else {
                    setQuery(topic.query);
                    setDebouncedQ(topic.query);
                    setCategoryId('all');
                    onCategoryChange('all');
                    setPage(1);
                  }
                }}
                className={`px-2.5 h-7 rounded-lg text-[11px] font-medium whitespace-nowrap shrink-0 transition-colors ${
                  active
                    ? 'bg-[#805B1E] text-[#FCFBF7]'
                    : 'bg-[#EDE6D8] text-[#4E3F32] hover:bg-[#E3DAC8]'
                }`}
              >
                {topic.label}
              </button>
            );
          })}
        </div>
      )}

      {/* Results List / Grid / Paritta 11 Suttas */}
      {categoryId === 'cat-paritta' ? (
        <ParittaSection
          favoriteAudioIds={favoriteAudioIds}
          downloadsById={downloadsById}
          currentAudioId={currentAudioId}
          isPlaying={isPlaying}
          onPlayAudio={onPlayAudio}
          onToggleFavorite={onToggleFavorite}
          onDownload={onDownload}
          onCancelDownload={onCancelDownload}
        />
      ) : loading && page === 1 ? (
        <div className="glass-panel rounded-2xl p-12 flex flex-col items-center justify-center gap-3 text-[#5E4E3E]">
          <Loader2 className="w-6 h-6 animate-spin text-[#9F742C]" />
          <p className="text-xs">တရားတော်စာရင်း ရယူနေပါသည်...</p>
        </div>
      ) : items.length === 0 ? (
        <div className="glass-panel rounded-2xl p-12 text-center space-y-2">
          <p className="text-base font-semibold text-slate-900 dark:text-[#F2EFE9]">
            {sortBy === 'offline'
              ? 'Offline Download လုပ်ထားသော တရားတော် မရှိသေးပါ'
              : 'ကိုက်ညီသော တရားတော် မတွေ့ရှိပါ'}
          </p>
          <p className="text-xs text-slate-500 dark:text-[#8E8980]">
            {sortBy === 'offline'
              ? 'တရားတော်တစ်ပုဒ်ချင်းစီ၏ Download ခလုတ်ကို နှိပ်၍ Offline နားထောင်နိုင်ပါသည်။'
              : 'အခြား Keyword သို့မဟုတ် အမျိုးအစားဖြင့် ထပ်မံရှာဖွေကြည့်ပါ။'}
          </p>
        </div>
      ) : viewMode === 'list' ? (
        <div className="glass-panel rounded-2xl divide-y divide-slate-900/[0.06] dark:divide-white/[0.07]">
          {items.map((audio) => {
            const active = currentAudioId === audio.id;
            const fav = favoriteAudioIds.has(audio.id);
            const dl = downloadsById.get(audio.id);
            return (
              <div key={audio.id} className="p-3.5 sm:px-5 flex items-center gap-3 overflow-hidden">
                <button
                  type="button"
                  onClick={() => onPlayAudio(audio, items)}
                  aria-label={`ဖွင့်ရန်: ${audio.title}`}
                  className="relative w-12 h-12 rounded-xl overflow-hidden shrink-0 group bg-[#171C24]"
                >
                  <img
                    src={resolveCoverForCategory(audio.categoryId, audio.coverUrl)}
                    alt={audio.teacherName}
                    referrerPolicy="no-referrer"
                    loading="lazy"
                    className="w-full h-full object-cover"
                  />
                  <span
                    className={`absolute inset-0 flex items-center justify-center ${
                      active ? 'bg-black/60' : 'bg-black/30 group-hover:bg-black/50'
                    }`}
                  >
                    {active && isPlaying ? (
                      <Pause className="w-4 h-4 text-[#ECC278] fill-current" />
                    ) : (
                      <Play className="w-4 h-4 text-white fill-current translate-x-[1px]" />
                    )}
                  </span>
                </button>

                <button
                  type="button"
                  onClick={() => onPlayAudio(audio, items)}
                  className="min-w-0 flex-1 text-left overflow-hidden"
                >
                  <p
                    className={`text-sm font-semibold line-clamp-2 sm:line-clamp-1 leading-[1.55] break-words ${
                      active
                        ? 'text-[#A06D1F] dark:text-[#ECC278]'
                        : 'text-slate-900 dark:text-[#F2EFE9]'
                    }`}
                  >
                    {audio.title}
                  </p>
                  <p className="text-xs text-slate-500 dark:text-[#8E8980] truncate mt-0.5 leading-normal font-mono-tabular">
                    {audio.teacherName} · {audio.categoryName} · {audio.format}
                    {audio.durationSec > 0 ? ` · ${formatTime(audio.durationSec)}` : ''}
                  </p>
                </button>

                <button
                  type="button"
                  onClick={() => setPlaylistModalAudio(audio)}
                  aria-label="Playlist ထဲထည့်ရန်"
                  className="w-9 h-9 rounded-lg hidden sm:flex items-center justify-center text-slate-400 hover:text-[#D9A14A] shrink-0"
                >
                  <ListPlus className="w-4 h-4" />
                </button>

                <button
                  type="button"
                  onClick={() => onToggleFavorite(audio)}
                  aria-label="အကြိုက်ဆုံး"
                  className={`w-9 h-9 rounded-lg flex items-center justify-center shrink-0 ${
                    fav ? 'text-[#D9A14A]' : 'text-slate-400 dark:text-[#7E7A72]'
                  }`}
                >
                  <Heart className={`w-4 h-4 ${fav ? 'fill-current' : ''}`} />
                </button>

                <button
                  type="button"
                  onClick={() => {
                    if (dl?.status === 'downloading') onCancelDownload(audio.id);
                    else if (dl?.status !== 'completed') onDownload(audio);
                  }}
                  aria-label="Offline Download"
                  className={`w-9 h-9 rounded-lg flex items-center justify-center shrink-0 text-[11px] font-mono-tabular ${
                    dl?.status === 'completed'
                      ? 'text-emerald-500'
                      : dl?.status === 'downloading'
                        ? 'text-[#D9A14A]'
                        : 'text-slate-400 hover:text-[#D9A14A]'
                  }`}
                >
                  {dl?.status === 'completed' ? (
                    <Check className="w-4 h-4" />
                  ) : dl?.status === 'downloading' ? (
                    <span>{dl.progress}%</span>
                  ) : (
                    <Download className="w-4 h-4" />
                  )}
                </button>
              </div>
            );
          })}
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {items.map((audio) => {
            const active = currentAudioId === audio.id;
            const fav = favoriteAudioIds.has(audio.id);
            const dl = downloadsById.get(audio.id);
            return (
              <div key={audio.id} className="glass-panel rounded-2xl p-4 flex flex-col justify-between gap-3 h-full overflow-hidden">
                <div className="flex items-start gap-3 min-w-0">
                  <button
                    type="button"
                    onClick={() => onPlayAudio(audio, items)}
                    className="relative w-14 h-14 rounded-xl overflow-hidden shrink-0 group bg-[#171C24]"
                  >
                    <img
                      src={resolveCoverForCategory(audio.categoryId, audio.coverUrl)}
                      alt={audio.teacherName}
                      referrerPolicy="no-referrer"
                      loading="lazy"
                      className="w-full h-full object-cover"
                    />
                    <span className="absolute inset-0 flex items-center justify-center bg-black/35 group-hover:bg-black/55">
                      {active && isPlaying ? (
                        <Pause className="w-4 h-4 text-[#ECC278] fill-current" />
                      ) : (
                        <Play className="w-4 h-4 text-white fill-current translate-x-[1px]" />
                      )}
                    </span>
                  </button>
                  <button
                    type="button"
                    onClick={() => onPlayAudio(audio, items)}
                    className="min-w-0 flex-1 text-left overflow-hidden"
                  >
                    <p
                      className={`text-sm font-semibold line-clamp-2 leading-[1.55] break-words ${
                        active
                          ? 'text-[#A06D1F] dark:text-[#ECC278]'
                          : 'text-slate-900 dark:text-[#F2EFE9]'
                      }`}
                    >
                      {audio.title}
                    </p>
                    <p className="text-xs text-slate-500 dark:text-[#8E8980] truncate mt-1 leading-normal">
                      {audio.teacherName}
                    </p>
                  </button>
                </div>
                <div className="flex items-center justify-between gap-2 pt-2 border-t border-slate-900/[0.06] dark:border-white/[0.07] text-[11px] text-slate-500 dark:text-[#8E8980] min-w-0">
                  <span className="truncate min-w-0">
                    {audio.categoryName} · {audio.format}
                  </span>
                  <div className="flex items-center gap-1 shrink-0">
                    <button
                      type="button"
                      onClick={() => setPlaylistModalAudio(audio)}
                      aria-label="Playlist"
                      className="w-8 h-8 rounded-lg flex items-center justify-center hover:text-[#D9A14A]"
                    >
                      <ListPlus className="w-3.5 h-3.5" />
                    </button>
                    <button
                      type="button"
                      onClick={() => onToggleFavorite(audio)}
                      aria-label="အကြိုက်ဆုံး"
                      className={`w-8 h-8 rounded-lg flex items-center justify-center ${
                        fav ? 'text-[#D9A14A]' : ''
                      }`}
                    >
                      <Heart className={`w-3.5 h-3.5 ${fav ? 'fill-current' : ''}`} />
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        if (dl?.status === 'downloading') onCancelDownload(audio.id);
                        else if (dl?.status !== 'completed') onDownload(audio);
                      }}
                      aria-label="Download"
                      className={`w-8 h-8 rounded-lg flex items-center justify-center ${
                        dl?.status === 'completed' ? 'text-emerald-500' : ''
                      }`}
                    >
                      {dl?.status === 'completed' ? (
                        <Check className="w-3.5 h-3.5" />
                      ) : (
                        <Download className="w-3.5 h-3.5" />
                      )}
                    </button>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Smooth Load More Footer (No Page Numbers) */}
      {categoryId !== 'cat-paritta' && (
        <LoadMoreBar
          loadedCount={items.length}
          totalCount={total}
          hasMore={page < totalPages}
          loading={loading && page > 1}
          unitLabel="ပုဒ်"
          onLoadMore={() => setPage((p) => p + 1)}
        />
      )}

      {/* Add to Playlist Modal */}
      {playlistModalAudio && (
        <div
          className="fixed inset-0 z-50 bg-black/60 backdrop-blur-sm flex items-center justify-center p-4"
          onClick={(e) => {
            if (e.target === e.currentTarget) setPlaylistModalAudio(null);
          }}
        >
          <div className="glass-elevated max-w-sm w-full rounded-3xl p-5 space-y-4">
            <div className="flex items-center justify-between gap-2">
              <h2 className="text-sm font-semibold truncate">Playlist ထဲသို့ ထည့်ရန်</h2>
              <button
                type="button"
                onClick={() => setPlaylistModalAudio(null)}
                className="w-8 h-8 rounded-lg flex items-center justify-center text-slate-400"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <p className="text-xs text-slate-500 dark:text-[#9E9A90] truncate">
              {playlistModalAudio.title}
            </p>

            {playlists.length > 0 && (
              <div className="space-y-1.5 max-h-48 overflow-y-auto">
                {playlists.map((pl) => {
                  const already = pl.audioIds.includes(playlistModalAudio.id);
                  return (
                    <button
                      key={pl.id}
                      type="button"
                      disabled={already}
                      onClick={() => {
                        onAddToPlaylist(pl.id, playlistModalAudio.id);
                        setPlaylistModalAudio(null);
                      }}
                      className="w-full px-3.5 py-2.5 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.06] flex items-center justify-between text-xs font-medium disabled:opacity-50"
                    >
                      <span className="truncate">{pl.name}</span>
                      {already ? (
                        <Check className="w-4 h-4 text-emerald-500 shrink-0" />
                      ) : (
                        <Plus className="w-4 h-4 text-[#D9A14A] shrink-0" />
                      )}
                    </button>
                  );
                })}
              </div>
            )}

            <form
              onSubmit={(e) => {
                e.preventDefault();
                const name = newPlaylistName.trim();
                if (!name) return;
                onCreatePlaylistWithAudio(name, playlistModalAudio.id);
                setNewPlaylistName('');
                setPlaylistModalAudio(null);
              }}
              className="flex gap-2 pt-2 border-t border-slate-900/[0.07] dark:border-white/[0.08]"
            >
              <input
                type="text"
                value={newPlaylistName}
                onChange={(e) => setNewPlaylistName(e.target.value)}
                placeholder="Playlist အသစ်အမည်..."
                className="flex-1 h-9 px-3 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.06] text-xs focus:outline-none focus:ring-2 focus:ring-[#D9A14A]/50"
              />
              <button
                type="submit"
                className="px-3.5 h-9 rounded-xl bg-[#D9A14A] text-[#0B0E12] text-xs font-semibold"
              >
                ဖန်တီး
              </button>
            </form>
          </div>
        </div>
      )}
    </section>
  );
}
