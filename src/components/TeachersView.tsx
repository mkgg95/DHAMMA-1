import { useEffect, useState } from 'react';
import {
  ArrowLeft,
  Check,
  Download,
  Heart,
  Loader2,
  Pause,
  Play,
  Search,
  Share2,
  X,
} from 'lucide-react';
import { resolveCoverForCategory } from '../lib/mediaAssets';
import { fetchPaginatedSayadaws, fetchSayadawDetail } from '../services/libraryApi';
import type {
  DhammaAudio,
  DhammaCategory,
  DownloadRecord,
  Teacher,
} from '../types/app';
import { formatTime } from '../utils/format';
import { LoadMoreBar } from './PaginationBar';
import { TeacherAvatar } from './TeacherAvatar';

interface TeachersViewProps {
  customTeachers: Teacher[]; // Admin-curated Firestore teachers
  customAudios: DhammaAudio[]; // Admin-curated Firestore audios
  categories: DhammaCategory[];
  selectedTeacher: Teacher | null;
  favoriteTeacherIds: Set<string>;
  favoriteAudioIds: Set<string>;
  downloadsById: Map<string, DownloadRecord>;
  currentAudioId: string | null;
  isPlaying: boolean;
  onSelectTeacher: (teacher: Teacher | null) => void;
  onToggleFavoriteTeacher: (teacher: Teacher) => void;
  onToggleFavoriteAudio: (audio: DhammaAudio) => void;
  onPlayAudio: (audio: DhammaAudio, queueList: DhammaAudio[]) => void;
  onDownload: (audio: DhammaAudio) => void;
  onBatchDownload: (audios: DhammaAudio[]) => void;
  onShareTeacher: (teacher: Teacher) => void;
}

const SAYADAW_PAGE_SIZE = 24;
const AUDIO_PAGE_SIZE = 30;

function formatDateMm(ts?: number): string {
  if (!ts || ts <= 0) return '';
  try {
    return new Date(ts).toLocaleDateString('en-GB', {
      year: 'numeric',
      month: 'short',
      day: 'numeric',
    });
  } catch {
    return '';
  }
}

export function TeachersView({
  customTeachers,
  customAudios,
  categories,
  selectedTeacher,
  favoriteTeacherIds,
  favoriteAudioIds,
  downloadsById,
  currentAudioId,
  isPlaying,
  onSelectTeacher,
  onToggleFavoriteTeacher,
  onToggleFavoriteAudio,
  onPlayAudio,
  onDownload,
  onBatchDownload,
  onShareTeacher,
}: TeachersViewProps) {
  // Directory pagination state
  const [directoryQuery, setDirectoryQuery] = useState('');
  const [debouncedDirQ, setDebouncedDirQ] = useState('');
  const [dirSort, setDirSort] = useState<'popular' | 'photos' | 'name'>('popular');
  const [dirPage, setDirPage] = useState(1);
  const [dirItems, setDirItems] = useState<Teacher[]>([]);
  const [dirTotal, setDirTotal] = useState(0);
  const [dirTotalPages, setDirTotalPages] = useState(1);
  const [dirLoading, setDirLoading] = useState(false);

  // Selected Sayadaw detail pagination state
  const [profileTeacher, setProfileTeacher] = useState<Teacher | null>(selectedTeacher);
  const [teacherAudioQuery, setTeacherAudioQuery] = useState('');
  const [debouncedAudioQ, setDebouncedAudioQ] = useState('');
  const [teacherCatId, setTeacherCatId] = useState('all');
  const [audioPage, setAudioPage] = useState(1);
  const [audioItems, setAudioItems] = useState<DhammaAudio[]>([]);
  const [audioTotal, setAudioTotal] = useState(0);
  const [audioTotalPages, setAudioTotalPages] = useState(1);
  const [audioLoading, setAudioLoading] = useState(false);
  const [batchQueuedNotice, setBatchQueuedNotice] = useState<string | null>(null);

  useEffect(() => {
    const t = window.setTimeout(() => {
      setDebouncedDirQ(directoryQuery.trim());
      setDirPage(1);
    }, 260);
    return () => window.clearTimeout(t);
  }, [directoryQuery]);

  useEffect(() => {
    const t = window.setTimeout(() => {
      setDebouncedAudioQ(teacherAudioQuery.trim());
      setAudioPage(1);
    }, 260);
    return () => window.clearTimeout(t);
  }, [teacherAudioQuery]);

  // Reset detail filters when switching Sayadaw
  useEffect(() => {
    setProfileTeacher(selectedTeacher);
    setTeacherAudioQuery('');
    setDebouncedAudioQ('');
    setTeacherCatId('all');
    setAudioPage(1);
    setBatchQueuedNotice(null);
  }, [selectedTeacher]);

  // Fetch paginated Sayadaw directory from server index
  useEffect(() => {
    if (selectedTeacher) return;
    let cancelled = false;
    setDirLoading(true);
    void fetchPaginatedSayadaws({
      page: dirPage,
      pageSize: SAYADAW_PAGE_SIZE,
      q: debouncedDirQ || undefined,
      sort: dirSort,
    })
      .then((res) => {
        if (cancelled) return;
        let items = res.items;
        // Prepend matching Admin-curated Firestore teachers on page 1
        if (dirPage === 1 && customTeachers.length > 0) {
          const qLow = debouncedDirQ.toLowerCase().normalize('NFC');
          const matchedCustom = customTeachers.filter((ct) =>
            !qLow ? true : ct.name.toLowerCase().normalize('NFC').includes(qLow)
          );
          const existingIds = new Set(items.map((i) => i.id));
          items = [...matchedCustom.filter((c) => !existingIds.has(c.id)), ...items];
        }
        if (dirPage === 1) {
          setDirItems(items);
        } else {
          setDirItems((prev) => {
            const seen = new Set(prev.map((i) => i.id));
            return [...prev, ...items.filter((n) => !seen.has(n.id))];
          });
        }
        setDirTotal(res.total + customTeachers.length);
        setDirTotalPages(res.totalPages);
      })
      .catch(() => {
        if (!cancelled) {
          setDirItems(customTeachers);
          setDirTotal(customTeachers.length);
          setDirTotalPages(1);
        }
      })
      .finally(() => {
        if (!cancelled) setDirLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [selectedTeacher, dirPage, debouncedDirQ, dirSort, customTeachers]);

  // Fetch paginated talks for selected Sayadaw (on-demand indexes if needed)
  useEffect(() => {
    if (!selectedTeacher) return;
    const isCustom = customTeachers.some((t) => t.id === selectedTeacher.id);
    if (isCustom) {
      const qLow = debouncedAudioQ.toLowerCase().normalize('NFC');
      let list = customAudios.filter((a) => a.teacherId === selectedTeacher.id);
      if (teacherCatId !== 'all') list = list.filter((a) => a.categoryId === teacherCatId);
      if (qLow) {
        list = list.filter(
          (a) =>
            a.title.toLowerCase().normalize('NFC').includes(qLow) ||
            a.categoryName.toLowerCase().normalize('NFC').includes(qLow)
        );
      }
      const totalPages = Math.max(1, Math.ceil(list.length / AUDIO_PAGE_SIZE));
      const safePage = Math.min(audioPage, totalPages);
      setAudioItems(list.slice(0, safePage * AUDIO_PAGE_SIZE));
      setAudioTotal(list.length);
      setAudioTotalPages(totalPages);
      return;
    }

    let cancelled = false;
    setAudioLoading(true);
    void fetchSayadawDetail({
      id: selectedTeacher.id,
      page: audioPage,
      pageSize: AUDIO_PAGE_SIZE,
      q: debouncedAudioQ || undefined,
      categoryId: teacherCatId,
    })
      .then((detail) => {
        if (cancelled) return;
        setProfileTeacher(detail.sayadaw);
        if (audioPage === 1) {
          setAudioItems(detail.items);
        } else {
          setAudioItems((prev) => {
            const seen = new Set(prev.map((i) => i.id));
            return [...prev, ...detail.items.filter((n) => !seen.has(n.id))];
          });
        }
        setAudioTotal(detail.total);
        setAudioTotalPages(detail.totalPages);
      })
      .catch(() => {
        if (!cancelled) {
          setAudioItems([]);
          setAudioTotal(0);
          setAudioTotalPages(1);
        }
      })
      .finally(() => {
        if (!cancelled) setAudioLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [
    selectedTeacher,
    audioPage,
    debouncedAudioQ,
    teacherCatId,
    customTeachers,
    customAudios,
  ]);

  if (selectedTeacher) {
    const activeTeacher = profileTeacher || selectedTeacher;
    const isFavTeacher = favoriteTeacherIds.has(activeTeacher.id);
    const updatedLabel = formatDateMm(activeTeacher.lastSyncedAt || activeTeacher.updatedAt);

    const remainingDownloadable = audioItems.filter((a) => {
      const rec = downloadsById.get(a.id);
      return a.downloadable && rec?.status !== 'completed' && rec?.status !== 'downloading';
    });

    const handleDownloadBatch = () => {
      if (remainingDownloadable.length === 0) {
        setBatchQueuedNotice('ဤစာမျက်နှာရှိ တရားတော်အားလုံး Download လုပ်ပြီးသား ဖြစ်နေပါသည်။');
      } else {
        onBatchDownload(remainingDownloadable);
        setBatchQueuedNotice(
          `တရားတော် ${remainingDownloadable.length} ပုဒ်လုံးကို Offline Download စတင်ထားပါသည်။ (သိမ်းဆည်းထားသည် → Offline တွင် အခြေအနေကြည့်နိုင်သည်)`
        );
      }
      window.setTimeout(() => setBatchQueuedNotice(null), 4500);
    };

    return (
      <section className="space-y-6">
        <button
          type="button"
          onClick={() => onSelectTeacher(null)}
          className="inline-flex items-center gap-1.5 text-xs font-medium text-slate-600 dark:text-[#A9A49A] hover:text-[#D9A14A] transition-colors"
        >
          <ArrowLeft className="w-4 h-4" />
          ဆရာတော်ကြီးများ စာရင်းသို့ ပြန်သွားရန်
        </button>

        {/* Sayadaw Profile Header Card */}
        <div className="glass-panel rounded-3xl p-6 sm:p-8 flex flex-col sm:flex-row gap-6 items-start">
          <TeacherAvatar
            name={activeTeacher.name}
            photoUrl={activeTeacher.photoUrl}
            size="xl"
            shape="portrait"
          />

          <div className="min-w-0 flex-1 space-y-3">
            <div>
              {activeTeacher.titleHonorific && (
                <p className="text-xs font-medium text-[#A06D1F] dark:text-[#E5B363]">
                  {activeTeacher.titleHonorific}
                </p>
              )}
              <h1 className="text-2xl sm:text-3xl font-semibold text-slate-900 dark:text-[#F2EFE9] mt-0.5 leading-snug">
                {activeTeacher.name}
              </h1>
            </div>

            <div className="flex flex-wrap items-center gap-x-2.5 gap-y-1 text-xs text-slate-600 dark:text-[#B9B4AA]">
              <span className="font-mono-tabular font-medium text-[#A06D1F] dark:text-[#E5B363]">
                တရားတော် {(activeTeacher.audioCount || audioTotal).toLocaleString('en-US')} ပုဒ်
              </span>
              {activeTeacher.sourceName && (
                <>
                  <span aria-hidden="true">·</span>
                  <span>{activeTeacher.sourceName}</span>
                </>
              )}
              {updatedLabel && (
                <>
                  <span aria-hidden="true">·</span>
                  <span className="font-mono-tabular">နောက်ဆုံးပြင်ဆင် {updatedLabel}</span>
                </>
              )}
              {activeTeacher.monastery && (
                <>
                  <span aria-hidden="true">·</span>
                  <span>{activeTeacher.monastery}</span>
                </>
              )}
              {activeTeacher.birthYear && (
                <>
                  <span aria-hidden="true">·</span>
                  <span className="font-mono-tabular">{activeTeacher.birthYear}</span>
                </>
              )}
            </div>

            {activeTeacher.bio ? (
              <p className="text-sm text-slate-700 dark:text-[#CFCAC0] leading-relaxed whitespace-pre-line">
                {activeTeacher.bio}
              </p>
            ) : (
              <p className="text-xs text-slate-500 dark:text-[#8E8980]">
                အတည်ပြုပြီးသော ကိုယ်ရေးအကျဉ်းကို Admin မှ ထပ်မံဖြည့်စွက်နိုင်ပါသည်။
              </p>
            )}

            <div className="pt-1 flex flex-wrap items-center gap-2.5">
              {audioItems.length > 0 && (
                <button
                  type="button"
                  onClick={() => onPlayAudio(audioItems[0], audioItems)}
                  className="inline-flex items-center gap-2 px-5 h-10 rounded-xl bg-[#D9A14A] text-[#0B0E12] text-xs font-semibold hover:bg-[#E5B363] transition-colors"
                >
                  <Play className="w-3.5 h-3.5 fill-current" />
                  တရားတော် စဖွင့်ရန်
                </button>
              )}
              <button
                type="button"
                onClick={() => onToggleFavoriteTeacher(activeTeacher)}
                className={`inline-flex items-center gap-1.5 px-4 h-10 rounded-xl text-xs font-medium transition-colors ${
                  isFavTeacher
                    ? 'bg-[#D9A14A]/20 text-[#A06D1F] dark:text-[#ECC278] border border-[#D9A14A]/40'
                    : 'bg-slate-900/[0.06] dark:bg-white/[0.08] text-slate-700 dark:text-[#E2DDD4]'
                }`}
              >
                <Heart className={`w-3.5 h-3.5 ${isFavTeacher ? 'fill-current' : ''}`} />
                {isFavTeacher ? 'သိမ်းဆည်းပြီး' : 'အကြိုက်ဆုံး'}
              </button>
              {audioItems.length > 0 && (
                <button
                  type="button"
                  onClick={handleDownloadBatch}
                  className="inline-flex items-center gap-1.5 px-4 h-10 rounded-xl text-xs font-medium bg-[#EFE7D8] text-[#2D2218] hover:bg-[#E5D9C3] transition-colors"
                >
                  <Download className="w-3.5 h-3.5" strokeWidth={1.8} />
                  {remainingDownloadable.length > 0
                    ? `Download All (${remainingDownloadable.length} ပုဒ်)`
                    : 'အားလုံး Download ပြီးစီး'}
                </button>
              )}
              <button
                type="button"
                onClick={() => onShareTeacher(activeTeacher)}
                className="inline-flex items-center gap-1.5 px-4 h-10 rounded-xl text-xs font-medium bg-[#EFE7D8] text-[#2D2218] hover:bg-[#E5D9C3] transition-colors"
              >
                <Share2 className="w-3.5 h-3.5 text-[#8C6423]" strokeWidth={1.8} />
                မျှဝေရန်
              </button>
            </div>

            {batchQueuedNotice && (
              <p className="text-xs text-[#A06D1F] dark:text-[#E5B363]">{batchQueuedNotice}</p>
            )}
          </div>
        </div>

        {/* Search & Category Filter inside Sayadaw's Talks */}
        <div className="flex flex-col sm:flex-row gap-3">
          <div className="relative flex-1">
            <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={teacherAudioQuery}
              onChange={(e) => setTeacherAudioQuery(e.target.value)}
              placeholder="ဤဆရာတော်၏ တရားတော်များအတွင်း ရှာဖွေရန်..."
              className="w-full h-11 pl-10 pr-9 rounded-xl glass-panel text-sm placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#D9A14A]/50"
            />
            {teacherAudioQuery && (
              <button
                type="button"
                onClick={() => setTeacherAudioQuery('')}
                aria-label="ရှင်းရန်"
                className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-200"
              >
                <X className="w-4 h-4" />
              </button>
            )}
          </div>

          <select
            value={teacherCatId}
            onChange={(e) => {
              setTeacherCatId(e.target.value);
              setAudioPage(1);
            }}
            aria-label="တရားအမျိုးအစား"
            className="h-11 px-3.5 rounded-xl glass-panel text-xs font-medium bg-transparent dark:bg-[#141922] focus:outline-none focus:ring-2 focus:ring-[#D9A14A]/50"
          >
            <option value="all">အမျိုးအစားအားလုံး</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </div>

        {/* Paginated Talks List */}
        {audioLoading && audioPage === 1 ? (
          <div className="glass-panel rounded-2xl p-12 flex flex-col items-center justify-center gap-3 text-slate-500 dark:text-[#9E9A90]">
            <Loader2 className="w-6 h-6 animate-spin text-[#D9A14A]" />
            <p className="text-xs">ဆရာတော်၏ တရားတော်စာရင်း ရယူနေပါသည်...</p>
          </div>
        ) : audioItems.length === 0 ? (
          <div className="glass-panel rounded-2xl p-10 text-center text-sm text-slate-500 dark:text-[#8E8980]">
            ကိုက်ညီသော တရားတော်အသံဖိုင် မတွေ့ရှိပါ။
          </div>
        ) : (
          <>
            <div className="flex items-center justify-between text-xs text-slate-500 dark:text-[#8E8980] font-mono-tabular">
              <span>စုစုပေါင်း {audioTotal.toLocaleString('en-US')} ပုဒ်</span>
              <span>
                ပြသထားသည် {audioItems.length.toLocaleString('en-US')} / {audioTotal.toLocaleString('en-US')} ပုဒ်
              </span>
            </div>

            <div className="glass-panel rounded-2xl divide-y divide-slate-900/[0.06] dark:divide-white/[0.07]">
              {audioItems.map((audio, idx) => {
                const active = currentAudioId === audio.id;
                const fav = favoriteAudioIds.has(audio.id);
                const dl = downloadsById.get(audio.id);
                const rowNum = (audioPage - 1) * AUDIO_PAGE_SIZE + idx + 1;
                return (
                  <div key={audio.id} className="p-3.5 sm:px-5 flex items-center gap-3">
                    <span className="font-mono-tabular text-[11px] text-slate-400 dark:text-[#7E7A72] w-8 text-right shrink-0 hidden sm:inline">
                      {rowNum}
                    </span>
                    <button
                      type="button"
                      onClick={() => onPlayAudio(audio, audioItems)}
                      aria-label={`ဖွင့်ရန်: ${audio.title}`}
                      className="relative w-11 h-11 rounded-xl overflow-hidden shrink-0 group bg-[#171C24]"
                    >
                      <img
                        src={resolveCoverForCategory(audio.categoryId, activeTeacher.photoUrl)}
                        alt={audio.title}
                        referrerPolicy="no-referrer"
                        loading="lazy"
                        className="w-full h-full object-cover"
                      />
                      <span
                        className={`absolute inset-0 flex items-center justify-center ${
                          active ? 'bg-black/60' : 'bg-black/35 group-hover:bg-black/55'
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
                      onClick={() => onPlayAudio(audio, audioItems)}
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
                        {audio.categoryName} · {audio.format}
                        {audio.durationSec > 0 ? ` · ${formatTime(audio.durationSec)}` : ''}
                        {audio.description ? ` · ${audio.description}` : ''}
                      </p>
                    </button>

                    <button
                      type="button"
                      onClick={() => onToggleFavoriteAudio(audio)}
                      aria-label="အကြိုက်ဆုံး"
                      className={`w-9 h-9 rounded-lg flex items-center justify-center shrink-0 ${
                        fav ? 'text-[#D9A14A]' : 'text-slate-400 dark:text-[#7E7A72]'
                      }`}
                    >
                      <Heart className={`w-4 h-4 ${fav ? 'fill-current' : ''}`} />
                    </button>

                    <button
                      type="button"
                      onClick={() => onDownload(audio)}
                      disabled={dl?.status === 'downloading' || dl?.status === 'completed'}
                      aria-label="Offline Download"
                      title={
                        dl?.status === 'completed'
                          ? 'Offline သိမ်းပြီး'
                          : dl?.status === 'downloading'
                            ? `${dl.progress}%`
                            : 'Offline Download'
                      }
                      className={`w-9 h-9 rounded-lg flex items-center justify-center shrink-0 text-xs font-mono-tabular ${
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

            <LoadMoreBar
              loadedCount={audioItems.length}
              totalCount={audioTotal}
              hasMore={audioPage < audioTotalPages}
              loading={audioLoading && audioPage > 1}
              unitLabel="ပုဒ်"
              onLoadMore={() => setAudioPage((p) => p + 1)}
            />
          </>
        )}
      </section>
    );
  }

  // Sayadaw Directory View (Paginated)
  return (
    <section className="space-y-6">
      <div>
        <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-slate-900 dark:text-[#F2EFE9]">
          ဆရာတော်ကြီးများ
        </h1>
        <p className="mt-1 text-sm text-slate-600 dark:text-[#9E9A90]">
          စုစုပေါင်း ဆရာတော်{' '}
          <span className="font-mono-tabular">{dirTotal.toLocaleString('en-US')}</span> ပါး · ပုံကိုနှိပ်၍ တရားတော်များ နာယူနိုင်ပါသည်
        </p>
      </div>

      <div className="flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={directoryQuery}
            onChange={(e) => setDirectoryQuery(e.target.value)}
            placeholder="ဆရာတော်ဘွဲ့အမည်ဖြင့် ရှာဖွေရန် (မြန်မာ / English)..."
            className="w-full h-11 pl-10 pr-9 rounded-xl glass-panel text-sm placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#D9A14A]/50"
          />
          {directoryQuery && (
            <button
              type="button"
              onClick={() => setDirectoryQuery('')}
              aria-label="ရှင်းရန်"
              className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400"
            >
              <X className="w-4 h-4" />
            </button>
          )}
        </div>

        <select
          value={dirSort}
          onChange={(e) => {
            setDirSort(e.target.value as 'popular' | 'photos' | 'name');
            setDirPage(1);
          }}
          aria-label="စီစဉ်ပုံ"
          className="h-11 px-3.5 rounded-xl glass-panel text-xs font-medium bg-transparent dark:bg-[#141922] focus:outline-none focus:ring-2 focus:ring-[#D9A14A]/50"
        >
          <option value="popular">တရားအများဆုံးအလိုက်</option>
          <option value="photos">ဓာတ်ပုံရှိသူ ဦးစားပေး</option>
          <option value="name">အမည်အလိုက်</option>
        </select>
      </div>

      {dirLoading && dirItems.length === 0 ? (
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
          {[1, 2, 3, 4, 5, 6, 7, 8].map((n) => (
            <div
              key={n}
              className="h-48 rounded-2xl bg-slate-900/[0.05] dark:bg-white/[0.04] animate-pulse"
            />
          ))}
        </div>
      ) : dirItems.length === 0 ? (
        <div className="glass-panel rounded-2xl p-12 text-center text-sm text-slate-500 dark:text-[#8E8980]">
          ကိုက်ညီသော ဆရာတော် Profile မတွေ့ရှိပါ။
        </div>
      ) : (
        <>
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
            {dirItems.map((teacher) => {
              const isFav = favoriteTeacherIds.has(teacher.id);
              return (
                <div
                  key={teacher.id}
                  className="glass-panel card-lift rounded-2xl p-3.5 sm:p-4 flex flex-col items-center text-center gap-3 relative group h-full overflow-hidden"
                >
                  <button
                    type="button"
                    onClick={() => onToggleFavoriteTeacher(teacher)}
                    aria-label="အကြိုက်ဆုံး"
                    className={`absolute top-2 right-2 w-8 h-8 rounded-lg flex items-center justify-center ${
                      isFav ? 'text-[#D9A14A]' : 'text-slate-400/70 hover:text-[#D9A14A]'
                    }`}
                  >
                    <Heart className={`w-3.5 h-3.5 ${isFav ? 'fill-current' : ''}`} />
                  </button>

                  <button
                    type="button"
                    onClick={() => onSelectTeacher(teacher)}
                    className="flex flex-col items-center gap-2.5 w-full min-w-0 pt-1 flex-1"
                  >
                    <TeacherAvatar
                      name={teacher.name}
                      photoUrl={teacher.photoUrl}
                      size="lg"
                      shape="circle"
                    />
                    <div className="min-w-0 w-full space-y-1 px-0.5">
                      <p className="text-[13px] sm:text-sm font-semibold text-slate-900 dark:text-[#F2EFE9] line-clamp-2 leading-[1.55] break-words group-hover:text-[#A06D1F] dark:group-hover:text-[#ECC278]">
                        {teacher.name}
                      </p>
                      <p className="text-[11px] font-mono-tabular text-slate-500 dark:text-[#8E8980] truncate">
                        {teacher.indexed
                          ? `တရား ${teacher.audioCount.toLocaleString('en-US')} ပုဒ်`
                          : 'နှိပ်၍ စာရင်းဖွင့်ရန်'}
                      </p>
                    </div>
                  </button>
                </div>
              );
            })}
          </div>

          <LoadMoreBar
            loadedCount={dirItems.length}
            totalCount={dirTotal}
            hasMore={dirPage < dirTotalPages}
            loading={dirLoading && dirPage > 1}
            unitLabel="ပါး"
            onLoadMore={() => setDirPage((p) => p + 1)}
          />
        </>
      )}
    </section>
  );
}
