import { useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  Download,
  HardDrive,
  Heart,
  ListMusic,
  Pause,
  Play,
  Plus,
  RotateCw,
  Search,
  Trash2,
  X,
} from 'lucide-react';
import { resolveCoverForCategory } from '../lib/mediaAssets';
import type {
  DhammaAudio,
  DownloadRecord,
  Playlist,
  Teacher,
} from '../types/app';
import { formatBytes, formatTime } from '../utils/format';
import { TeacherAvatar } from './TeacherAvatar';

interface SavedViewProps {
  audios: DhammaAudio[];
  teachers: Teacher[];
  favoriteAudioIds: Set<string>;
  favoriteTeacherIds: Set<string>;
  playlists: Playlist[];
  downloads: DownloadRecord[];
  storageInfo: { usageBytes: number | null; quotaBytes: number | null; lowStorage: boolean };
  currentAudioId: string | null;
  isPlaying: boolean;
  onPlayAudio: (audio: DhammaAudio, queueList: DhammaAudio[]) => void;
  onSelectTeacher: (teacher: Teacher) => void;
  onToggleFavoriteAudio: (audio: DhammaAudio) => void;
  onToggleFavoriteTeacher: (teacher: Teacher) => void;
  onCreatePlaylist: (name: string, description: string) => void;
  onDeletePlaylist: (playlistId: string) => void;
  onRemoveFromPlaylist: (playlistId: string, audioId: string) => void;
  onRetryDownload: (audio: DhammaAudio) => void;
  onPauseDownload: (audioId: string) => void;
  onPauseAllDownloads?: () => void;
  onDeleteDownload: (record: DownloadRecord) => void;
  onDeleteAllDownloads?: () => void;
}

function formatDownloadDate(ts: number): string {
  if (!ts || ts <= 0) return '';
  try {
    const d = new Date(ts);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  } catch {
    return '';
  }
}

export function SavedView({
  audios,
  teachers,
  favoriteAudioIds,
  favoriteTeacherIds,
  playlists,
  downloads,
  storageInfo,
  currentAudioId,
  isPlaying,
  onPlayAudio,
  onSelectTeacher,
  onToggleFavoriteAudio,
  onToggleFavoriteTeacher,
  onCreatePlaylist,
  onDeletePlaylist,
  onRemoveFromPlaylist,
  onRetryDownload,
  onPauseDownload,
  onPauseAllDownloads,
  onDeleteDownload,
  onDeleteAllDownloads,
}: SavedViewProps) {
  const [subTab, setSubTab] = useState<'favorites' | 'playlists' | 'downloads'>('favorites');
  const [searchQuery, setSearchQuery] = useState('');
  const [newName, setNewName] = useState('');
  const [newDesc, setNewDesc] = useState('');
  const [showCreateForm, setShowCreateForm] = useState(false);
  const [pendingDelete, setPendingDelete] = useState<
    { mode: 'single'; record: DownloadRecord } | { mode: 'all' } | null
  >(null);

  useEffect(() => {
    if (!pendingDelete) return;
    const onIntercept = (e: Event) => {
      e.preventDefault();
      setPendingDelete(null);
    };
    window.addEventListener('dhamma:back-intercept', onIntercept);
    return () => window.removeEventListener('dhamma:back-intercept', onIntercept);
  }, [pendingDelete]);

  const query = searchQuery.trim().toLowerCase();

  const audioById = useMemo(() => new Map(audios.map((a) => [a.id, a])), [audios]);

  const favAudios = useMemo(
    () => audios.filter((a) => favoriteAudioIds.has(a.id)),
    [audios, favoriteAudioIds]
  );
  const favTeachers = useMemo(
    () => teachers.filter((t) => favoriteTeacherIds.has(t.id)),
    [teachers, favoriteTeacherIds]
  );
  const completedDownloads = useMemo(
    () => downloads.filter((d) => d.status === 'completed'),
    [downloads]
  );

  const filteredFavTeachers = useMemo(
    () =>
      query
        ? favTeachers.filter((t) => t.name.toLowerCase().includes(query))
        : favTeachers,
    [favTeachers, query]
  );

  const filteredFavAudios = useMemo(
    () =>
      query
        ? favAudios.filter(
            (a) =>
              a.title.toLowerCase().includes(query) ||
              a.teacherName.toLowerCase().includes(query) ||
              a.categoryName.toLowerCase().includes(query)
          )
        : favAudios,
    [favAudios, query]
  );

  const filteredPlaylists = useMemo(() => {
    if (!query) return playlists;
    return playlists.filter((pl) => {
      if (pl.name.toLowerCase().includes(query)) return true;
      if (pl.description && pl.description.toLowerCase().includes(query)) return true;
      return pl.audioIds.some((id) => {
        const a = audioById.get(id);
        return (
          a &&
          (a.title.toLowerCase().includes(query) ||
            a.teacherName.toLowerCase().includes(query))
        );
      });
    });
  }, [playlists, query, audioById]);

  const filteredDownloads = useMemo(
    () =>
      query
        ? downloads.filter(
            (d) =>
              d.title.toLowerCase().includes(query) ||
              d.teacherName.toLowerCase().includes(query)
          )
        : downloads,
    [downloads, query]
  );

  const totalDownloadedBytes = completedDownloads.reduce(
    (sum, d) => sum + (d.bytesDownloaded || d.totalBytes || 0),
    0
  );

  const tabs = [
    {
      id: 'favorites' as const,
      label: 'အကြိုက်ဆုံး',
      count: favAudios.length + favTeachers.length,
      icon: Heart,
    },
    {
      id: 'playlists' as const,
      label: 'Playlist',
      count: playlists.length,
      icon: ListMusic,
    },
    {
      id: 'downloads' as const,
      label: 'Offline',
      count: completedDownloads.length,
      icon: Download,
    },
  ];

  return (
    <section className="space-y-5">
      {/* Header */}
      <div className="space-y-1">
        <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-[#2D2218] leading-tight">
          သိမ်းဆည်းထားသည်
        </h1>
        <p className="text-sm text-[#6B5A4A] leading-relaxed">
          အကြိုက်ဆုံး တရားတော်များ၊ ကိုယ်ပိုင် Playlist နှင့် Offline ဖိုင်များ
        </p>
      </div>

      {/* Sub-Tabs & In-Page Search Bar */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div
          role="tablist"
          aria-label="သိမ်းဆည်းထားသည် အမျိုးအစားများ"
          className="grid grid-cols-3 sm:inline-flex items-center p-1 rounded-2xl bg-[#EFE7D8] border border-[#6E553C]/12 w-full sm:w-auto gap-1"
        >
          {tabs.map((t) => {
            const Icon = t.icon;
            const active = subTab === t.id;
            return (
              <button
                key={t.id}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => setSubTab(t.id)}
                className={`inline-flex items-center justify-center gap-1.5 px-3 py-2 rounded-xl text-xs font-semibold whitespace-nowrap transition-all ${
                  active
                    ? 'bg-[#AD8037] text-[#FCF9F2] shadow-xs'
                    : 'text-[#5C4A38] hover:text-[#2D2218] hover:bg-[#FCF9F2]/60'
                }`}
              >
                <Icon className={`w-3.5 h-3.5 shrink-0 ${active && t.id === 'favorites' ? 'fill-current' : ''}`} strokeWidth={2} />
                <span>{t.label}</span>
                <span
                  className={`font-mono-tabular text-[11px] px-1.5 py-0.5 rounded-md leading-none ${
                    active ? 'bg-[#FCF9F2]/20 text-[#FCF9F2]' : 'bg-[#6E553C]/10 text-[#6B5A4A]'
                  }`}
                >
                  {t.count}
                </span>
              </button>
            );
          })}
        </div>

        {/* Search Input */}
        <div className="relative w-full sm:w-72">
          <Search
            className="w-4 h-4 text-[#8C7A68] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none"
            strokeWidth={1.9}
          />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="သိမ်းဆည်းထားသည်ထဲ ရှာဖွေရန်..."
            aria-label="သိမ်းဆည်းထားသည်များအတွင်း ရှာဖွေရန်"
            className="w-full h-10 pl-10 pr-9 rounded-xl bg-[#FCF9F2] border border-[#6E553C]/16 text-xs sm:text-[13px] text-[#2D2218] placeholder:text-[#8C7A68] focus:outline-none focus:ring-2 focus:ring-[#AD8037]/45 focus:border-[#AD8037]/50 transition-shadow"
          />
          {searchQuery && (
            <button
              type="button"
              onClick={() => setSearchQuery('')}
              aria-label="ရှာဖွေမှု ရှင်းရန်"
              className="w-7 h-7 rounded-lg flex items-center justify-center text-[#7A6855] hover:bg-[#EFE7D8] hover:text-[#2D2218] absolute right-1.5 top-1/2 -translate-y-1/2"
            >
              <X className="w-3.5 h-3.5" strokeWidth={2} />
            </button>
          )}
        </div>
      </div>

      {/* FAVORITES */}
      {subTab === 'favorites' && (
        <div className="space-y-6">
          {filteredFavTeachers.length > 0 && (
            <div className="space-y-2.5">
              <div className="flex items-center justify-between px-1">
                <h2 className="text-xs font-semibold text-[#8C6423]">
                  အကြိုက်ဆုံး ဆရာတော်များ ({filteredFavTeachers.length})
                </h2>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
                {filteredFavTeachers.map((teacher) => (
                  <div
                    key={teacher.id}
                    className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 p-3.5 flex items-center gap-3 overflow-hidden shadow-[0_2px_10px_-6px_rgba(45,34,24,0.12)]"
                  >
                    <button
                      type="button"
                      onClick={() => onSelectTeacher(teacher)}
                      className="flex items-center gap-3 min-w-0 flex-1 text-left"
                    >
                      <TeacherAvatar name={teacher.name} photoUrl={teacher.photoUrl} size="sm" />
                      <span className="text-sm font-semibold text-[#2D2218] leading-[1.55] line-clamp-2 break-words">
                        {teacher.name}
                      </span>
                    </button>
                    <button
                      type="button"
                      onClick={() => onToggleFavoriteTeacher(teacher)}
                      aria-label="အကြိုက်ဆုံးမှ ဖြုတ်ရန်"
                      className="w-9 h-9 rounded-xl bg-[#AD8037]/12 flex items-center justify-center text-[#AD8037] hover:bg-[#AD8037]/20 transition-colors shrink-0"
                    >
                      <Heart className="w-4 h-4 fill-current" />
                    </button>
                  </div>
                ))}
              </div>
            </div>
          )}

          <div className="space-y-2.5">
            <div className="flex items-center justify-between px-1">
              <h2 className="text-xs font-semibold text-[#8C6423]">
                အကြိုက်ဆုံး တရားတော်များ ({filteredFavAudios.length})
              </h2>
            </div>
            {favAudios.length === 0 ? (
              <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 p-10 text-center space-y-2">
                <div className="w-11 h-11 rounded-2xl bg-[#EFE7D8] text-[#8B6220] flex items-center justify-center mx-auto">
                  <Heart className="w-5 h-5" strokeWidth={1.8} />
                </div>
                <p className="text-sm font-medium text-[#3D2E20]">
                  အကြိုက်ဆုံး သိမ်းဆည်းထားသော တရားတော် မရှိသေးပါ
                </p>
                <p className="text-xs text-[#7A6855]">
                  တရားတော်ဖွင့်နေစဉ် သို့မဟုတ် စာရင်းထဲမှ နှလုံးသားပုံကို နှိပ်၍ သိမ်းဆည်းနိုင်ပါသည်။
                </p>
              </div>
            ) : filteredFavAudios.length === 0 ? (
              <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 p-8 text-center text-sm text-[#7A6855]">
                “{searchQuery}” နှင့် ကိုက်ညီသော အကြိုက်ဆုံး တရားတော် မတွေ့ပါ။
              </div>
            ) : (
              <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 divide-y divide-[#6E553C]/10 overflow-hidden shadow-[0_2px_12px_-8px_rgba(45,34,24,0.14)]">
                {filteredFavAudios.map((audio) => {
                  const active = currentAudioId === audio.id;
                  return (
                    <div
                      key={audio.id}
                      className={`p-3.5 sm:p-4 flex items-center gap-3.5 transition-colors ${
                        active ? 'bg-[#F6EFE0]/80' : 'hover:bg-[#F7F2E7]/60'
                      }`}
                    >
                      <button
                        type="button"
                        onClick={() => onPlayAudio(audio, filteredFavAudios)}
                        aria-label={active && isPlaying ? 'ခေတ္တရပ်ရန်' : 'ဖွင့်ရန်'}
                        className={`w-10 h-10 sm:w-11 sm:h-11 rounded-full flex items-center justify-center shrink-0 transition-all active:scale-95 ${
                          active
                            ? 'bg-[#AD8037] text-[#FCF9F2] shadow-xs'
                            : 'bg-[#EFE7D8] text-[#2D2218] hover:bg-[#AD8037] hover:text-[#FCF9F2]'
                        }`}
                      >
                        {active && isPlaying ? (
                          <Pause className="w-4 h-4 fill-current" />
                        ) : (
                          <Play className="w-4 h-4 fill-current translate-x-[1px]" />
                        )}
                      </button>
                      <button
                        type="button"
                        onClick={() => onPlayAudio(audio, filteredFavAudios)}
                        className="min-w-0 flex-1 text-left"
                      >
                        <p
                          className={`text-sm font-semibold leading-[1.55] line-clamp-2 break-words ${
                            active ? 'text-[#8B6220]' : 'text-[#2D2218]'
                          }`}
                        >
                          {audio.title}
                        </p>
                        <p className="text-xs text-[#6B5A4A] truncate mt-0.5 font-mono-tabular">
                          {audio.teacherName}
                          {audio.durationSec > 0 ? ` · ${formatTime(audio.durationSec)}` : ''}
                        </p>
                      </button>
                      <button
                        type="button"
                        onClick={() => onToggleFavoriteAudio(audio)}
                        aria-label="အကြိုက်ဆုံးမှ ဖြုတ်ရန်"
                        className="w-9 h-9 rounded-xl bg-[#AD8037]/10 flex items-center justify-center text-[#AD8037] hover:bg-[#AD8037]/20 transition-colors shrink-0"
                      >
                        <Heart className="w-4 h-4 fill-current" />
                      </button>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      )}

      {/* PLAYLISTS */}
      {subTab === 'playlists' && (
        <div className="space-y-4">
          <div className="flex items-center justify-between gap-2 px-1">
            <h2 className="text-xs font-semibold text-[#8C6423]">
              ကိုယ်ပိုင် Playlist များ ({filteredPlaylists.length})
            </h2>
            <button
              type="button"
              onClick={() => setShowCreateForm((s) => !s)}
              className="inline-flex items-center gap-1.5 px-3.5 h-9 rounded-xl bg-[#AD8037] text-[#FCF9F2] text-xs font-semibold hover:bg-[#996F2D] active:scale-[0.98] transition-all shrink-0"
            >
              <Plus className="w-4 h-4" strokeWidth={2.2} />
              <span>Playlist အသစ်</span>
            </button>
          </div>

          {showCreateForm && (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!newName.trim()) return;
                onCreatePlaylist(newName.trim(), newDesc.trim());
                setNewName('');
                setNewDesc('');
                setShowCreateForm(false);
              }}
              className="rounded-2xl bg-[#FCF9F2] border border-[#AD8037]/30 p-4 sm:p-5 space-y-3 shadow-xs"
            >
              <p className="text-xs font-semibold text-[#2D2218]">Playlist အသစ်ဖန်တီးရန်</p>
              <input
                type="text"
                required
                maxLength={120}
                value={newName}
                onChange={(e) => setNewName(e.target.value)}
                placeholder="Playlist အမည် (ဥပမာ - ညအိပ်ရာဝင် တရားတော်များ)"
                className="w-full h-11 px-3.5 rounded-xl bg-[#F3EBDC] border border-[#6E553C]/12 text-sm text-[#2D2218] placeholder:text-[#8C7A68] focus:outline-none focus:ring-2 focus:ring-[#AD8037]/50"
              />
              <input
                type="text"
                maxLength={400}
                value={newDesc}
                onChange={(e) => setNewDesc(e.target.value)}
                placeholder="မှတ်ချက် (မထည့်လည်းရပါသည်)"
                className="w-full h-11 px-3.5 rounded-xl bg-[#F3EBDC] border border-[#6E553C]/12 text-sm text-[#2D2218] placeholder:text-[#8C7A68] focus:outline-none focus:ring-2 focus:ring-[#AD8037]/50"
              />
              <div className="flex items-center gap-2 justify-end pt-1">
                <button
                  type="button"
                  onClick={() => setShowCreateForm(false)}
                  className="px-4 h-9 rounded-xl text-xs font-medium text-[#6B5A4A] bg-[#EFE7D8] hover:bg-[#E4D8C1] transition-colors"
                >
                  ပယ်ဖျက်ရန်
                </button>
                <button
                  type="submit"
                  className="px-5 h-9 rounded-xl bg-[#AD8037] text-[#FCF9F2] text-xs font-semibold hover:bg-[#996F2D] transition-colors"
                >
                  သိမ်းဆည်းမည်
                </button>
              </div>
            </form>
          )}

          {playlists.length === 0 ? (
            <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 p-10 text-center space-y-2">
              <div className="w-11 h-11 rounded-2xl bg-[#EFE7D8] text-[#8B6220] flex items-center justify-center mx-auto">
                <ListMusic className="w-5 h-5" strokeWidth={1.8} />
              </div>
              <p className="text-sm font-medium text-[#3D2E20]">
                ကိုယ်ပိုင် Playlist မဖန်တီးရသေးပါ
              </p>
              <p className="text-xs text-[#7A6855]">
                မိမိနှစ်သက်ရာ တရားတော်များကို အုပ်စုလိုက် စုစည်းနာယူနိုင်ရန် Playlist အသစ်ဖန်တီးပါ။
              </p>
            </div>
          ) : filteredPlaylists.length === 0 ? (
            <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 p-8 text-center text-sm text-[#7A6855]">
              “{searchQuery}” နှင့် ကိုက်ညီသော Playlist မတွေ့ပါ။
            </div>
          ) : (
            <div className="space-y-3.5">
              {filteredPlaylists.map((pl) => {
                const tracks = pl.audioIds
                  .map((id) => audioById.get(id))
                  .filter((a): a is DhammaAudio => Boolean(a));
                return (
                  <div
                    key={pl.id}
                    className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 p-4 sm:p-5 space-y-3 overflow-hidden shadow-[0_2px_10px_-6px_rgba(45,34,24,0.12)]"
                  >
                    <div className="flex items-start justify-between gap-3">
                      <div className="min-w-0 flex-1">
                        <h3 className="text-base font-semibold text-[#2D2218] leading-[1.5] break-words">
                          {pl.name}
                        </h3>
                        <p className="text-xs text-[#6B5A4A] mt-0.5 break-words">
                          {tracks.length} ပုဒ်{pl.description ? ` · ${pl.description}` : ''}
                        </p>
                      </div>
                      <div className="flex items-center gap-1.5 shrink-0">
                        {tracks.length > 0 && (
                          <button
                            type="button"
                            onClick={() => onPlayAudio(tracks[0], tracks)}
                            className="inline-flex items-center gap-1.5 px-3.5 h-9 rounded-xl bg-[#AD8037] text-[#FCF9F2] text-xs font-semibold hover:bg-[#996F2D] active:scale-[0.97] transition-all"
                          >
                            <Play className="w-3.5 h-3.5 fill-current" />
                            <span>ဖွင့်မည်</span>
                          </button>
                        )}
                        <button
                          type="button"
                          onClick={() => onDeletePlaylist(pl.id)}
                          aria-label="Playlist ဖျက်ရန်"
                          className="w-9 h-9 rounded-xl flex items-center justify-center text-[#8C7A68] hover:bg-red-50 hover:text-red-600 transition-colors"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      </div>
                    </div>

                    {tracks.length > 0 && (
                      <div className="divide-y divide-[#6E553C]/10 pt-2 border-t border-[#6E553C]/10">
                        {tracks.map((audio, idx) => (
                          <div key={audio.id} className="py-2.5 flex items-center gap-3">
                            <span className="font-mono-tabular text-[11px] font-medium text-[#8C7A68] w-5 text-center shrink-0">
                              {idx + 1}
                            </span>
                            <button
                              type="button"
                              onClick={() => onPlayAudio(audio, tracks)}
                              className="min-w-0 flex-1 text-left"
                            >
                              <p className="text-sm font-medium text-[#2D2218] leading-[1.55] line-clamp-1 break-words">
                                {audio.title}
                              </p>
                              <p className="text-xs text-[#6B5A4A] truncate">
                                {audio.teacherName}
                              </p>
                            </button>
                            <button
                              type="button"
                              onClick={() => onRemoveFromPlaylist(pl.id, audio.id)}
                              aria-label="Playlist မှ ဖယ်ရှားရန်"
                              className="w-8 h-8 rounded-lg flex items-center justify-center text-[#8C7A68] hover:bg-red-50 hover:text-red-600 transition-colors shrink-0"
                            >
                              <X className="w-3.5 h-3.5" />
                            </button>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* OFFLINE DOWNLOADS */}
      {subTab === 'downloads' && (() => {
        const allActiveOrPaused = downloads.filter(
          (d) => d.status === 'downloading' || d.status === 'paused'
        );
        const allFailed = downloads.filter((d) => d.status === 'failed');

        const activeOrPaused = filteredDownloads.filter(
          (d) => d.status === 'downloading' || d.status === 'paused'
        );
        const completedList = filteredDownloads.filter((d) => d.status === 'completed');
        const failedDownloads = filteredDownloads.filter((d) => d.status === 'failed');

        const toLiveAudio = (rec: DownloadRecord): DhammaAudio =>
          audioById.get(rec.audioId) || {
            id: rec.audioId,
            title: rec.title,
            teacherId: 'offline',
            teacherName: rec.teacherName,
            categoryId: 'cat-general',
            categoryName: 'Offline Library',
            audioUrl: rec.audioUrl,
            coverUrl: rec.coverUrl,
            durationSec: rec.durationSec,
            format: rec.format,
            description: '',
            playCount: 0,
            featured: false,
            published: true,
            downloadable: true,
            createdAt: rec.downloadedAt,
            updatedAt: rec.downloadedAt,
            updatedBy: '',
          };

        const renderRow = (rec: DownloadRecord) => {
          const liveAudio = toLiveAudio(rec);
          const completedQueue = completedDownloads.map(toLiveAudio);
          const isCurrent = currentAudioId === rec.audioId;
          return (
            <div
              key={rec.audioId}
              className={`p-3.5 sm:p-4 flex items-start gap-3.5 overflow-hidden transition-colors ${
                isCurrent ? 'bg-[#F6EFE0]/80' : 'hover:bg-[#F7F2E7]/60'
              }`}
            >
              <img
                src={resolveCoverForCategory(liveAudio.categoryId, rec.coverUrl)}
                alt={rec.title}
                referrerPolicy="no-referrer"
                className="w-12 h-12 rounded-xl object-cover object-top bg-[#EFE7D8] border border-[#6E553C]/12 shrink-0"
              />
              <div className="min-w-0 flex-1">
                <p
                  className={`text-sm font-semibold leading-[1.55] line-clamp-2 break-words ${
                    isCurrent ? 'text-[#8B6220]' : 'text-[#2D2218]'
                  }`}
                >
                  {rec.title}
                </p>
                <p className="text-xs text-[#6B5A4A] mt-0.5 font-mono-tabular leading-relaxed break-words">
                  {rec.teacherName} ·{' '}
                  {rec.status === 'completed'
                    ? `သိမ်းပြီး (${formatBytes(rec.bytesDownloaded)})${rec.downloadedAt ? ` · ${formatDownloadDate(rec.downloadedAt)}` : ''}`
                    : rec.status === 'downloading'
                      ? `Downloading ${rec.progress}%${rec.bytesDownloaded > 0 ? ` (${formatBytes(rec.bytesDownloaded)}${rec.totalBytes ? ` / ${formatBytes(rec.totalBytes)}` : ''})` : ''}${rec.bytesPerSec && rec.bytesPerSec > 0 ? ` · ${formatBytes(rec.bytesPerSec)}/s` : ''}`
                      : rec.status === 'paused'
                        ? rec.errorMessage === 'Download စောင့်ဆိုင်းနေသည်...'
                          ? 'စောင့်ဆိုင်းနေသည်'
                          : rec.bytesDownloaded > 0
                            ? `ခေတ္တရပ်ထားသည် ${rec.progress}% (${formatBytes(rec.bytesDownloaded)}${rec.totalBytes ? ` / ${formatBytes(rec.totalBytes)}` : ''})`
                            : 'ခေတ္တရပ်ထားသည်'
                        : 'Download မအောင်မြင်ပါ'}
                </p>
                {(rec.status === 'downloading' || (rec.status === 'paused' && rec.bytesDownloaded > 0)) && (
                  <div className="mt-2 h-1.5 rounded-full bg-[#6E553C]/15 overflow-hidden max-w-xs">
                    <div
                      className={`h-full transition-all ${rec.status === 'downloading' ? 'bg-[#AD8037]' : 'bg-[#AD8037]/50'}`}
                      style={{ width: `${Math.max(4, rec.progress)}%` }}
                    />
                  </div>
                )}
                {rec.errorMessage && rec.status === 'failed' && (
                  <p className="mt-1 text-[11px] text-red-700 leading-relaxed break-words">
                    အကြောင်းရင်း: {rec.errorMessage}
                  </p>
                )}
                {rec.errorMessage &&
                  rec.status === 'paused' &&
                  rec.errorMessage !== 'Download စောင့်ဆိုင်းနေသည်...' && (
                    <p className="mt-1 text-[11px] text-[#8B6220] leading-relaxed break-words">
                      {rec.errorMessage}
                    </p>
                  )}
              </div>
              <div className="flex items-center gap-1 shrink-0 pt-0.5">
                {rec.status === 'completed' && (
                  <button
                    type="button"
                    onClick={() => onPlayAudio(liveAudio, completedQueue)}
                    aria-label="Offline ဖွင့်ရန်"
                    className="w-10 h-10 rounded-full bg-[#AD8037] text-[#FCF9F2] flex items-center justify-center hover:bg-[#996F2D] active:scale-95 transition-all shadow-xs"
                  >
                    {isCurrent && isPlaying ? (
                      <Pause className="w-4 h-4 fill-current" />
                    ) : (
                      <Play className="w-4 h-4 fill-current translate-x-[1px]" />
                    )}
                  </button>
                )}
                {rec.status === 'downloading' && (
                  <button
                    type="button"
                    onClick={() => onPauseDownload(rec.audioId)}
                    aria-label="Download ခေတ္တရပ်ရန်"
                    className="w-10 h-10 rounded-full bg-[#EFE7D8] text-[#2D2218] flex items-center justify-center hover:bg-[#E4D7BE] transition-colors"
                  >
                    <Pause className="w-4 h-4" />
                  </button>
                )}
                {(rec.status === 'paused' || rec.status === 'failed') && (
                  <button
                    type="button"
                    onClick={() => onRetryDownload(liveAudio)}
                    aria-label="ပြန်စမ်းရန်"
                    className="w-10 h-10 rounded-full bg-[#EFE7D8] text-[#8B6220] flex items-center justify-center hover:bg-[#E4D7BE] transition-colors"
                  >
                    <RotateCw className="w-4 h-4" />
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => setPendingDelete({ mode: 'single', record: rec })}
                  aria-label="ဖျက်ရန်"
                  className="w-9 h-9 rounded-xl flex items-center justify-center text-[#8C7A68] hover:bg-red-50 hover:text-red-600 transition-colors"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </div>
          );
        };

        return (
          <div className="space-y-4">
            {/* Compact Offline Storage Summary Card */}
            <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/14 p-4 sm:p-5 space-y-2.5 shadow-[0_2px_10px_-6px_rgba(45,34,24,0.12)]">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div className="flex items-start gap-3 min-w-0">
                  <span className="w-10 h-10 rounded-xl bg-[#EFE7D8] text-[#8B6220] flex items-center justify-center shrink-0">
                    <HardDrive className="w-5 h-5" strokeWidth={1.85} />
                  </span>
                  <div className="min-w-0">
                    <p className="text-sm font-semibold text-[#2D2218]">
                      Offline သိုလှောင်မှု (IndexedDB)
                    </p>
                    <p className="text-xs text-[#6B5A4A] font-mono-tabular mt-0.5 break-words">
                      ပြီးစီး {completedDownloads.length} ပုဒ် ({formatBytes(totalDownloadedBytes)})
                      {storageInfo.quotaBytes
                        ? ` · စုစုပေါင်း ${formatBytes(storageInfo.usageBytes)} / ${formatBytes(storageInfo.quotaBytes)}`
                        : ''}
                    </p>
                  </div>
                </div>
                <div className="flex flex-wrap items-center gap-2 shrink-0">
                  {storageInfo.lowStorage && (
                    <div className="inline-flex items-center gap-1.5 text-xs font-medium text-amber-800 bg-amber-100/70 px-2.5 py-1 rounded-lg">
                      <AlertTriangle className="w-3.5 h-3.5 shrink-0" />
                      <span>Storage ပြည့်လုနီးပါပြီ</span>
                    </div>
                  )}
                  {allActiveOrPaused.some((d) => d.status === 'downloading') && onPauseAllDownloads && (
                    <button
                      type="button"
                      onClick={onPauseAllDownloads}
                      className="inline-flex items-center gap-1.5 px-3 h-9 rounded-xl text-xs font-semibold bg-[#EFE7D8] text-[#2D2218] hover:bg-[#E4D7BE] transition-colors"
                    >
                      <Pause className="w-3.5 h-3.5" />
                      <span>အားလုံးရပ်ရန်</span>
                    </button>
                  )}
                  {downloads.length > 0 && onDeleteAllDownloads && (
                    <button
                      type="button"
                      onClick={() => setPendingDelete({ mode: 'all' })}
                      className="inline-flex items-center gap-1.5 px-3 h-9 rounded-xl text-xs font-semibold bg-red-50 border border-red-200/80 text-red-700 hover:bg-red-100 transition-colors"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                      <span>အားလုံးဖျက်ရန်</span>
                    </button>
                  )}
                </div>
              </div>
              <p className="text-[11.5px] text-[#7A6855] leading-relaxed">
                ပြီးစီး {completedDownloads.length} · ကျန်ရှိ {allActiveOrPaused.length} · မအောင်မြင် {allFailed.length} — ဤ Browser/PWA ထဲတွင် သိမ်းထားသော ဖိုင်များကို Internet ပိတ်ထားလည်း နာယူနိုင်ပါသည်။
              </p>
            </div>

            {downloads.length === 0 ? (
              <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 p-10 text-center space-y-2">
                <div className="w-11 h-11 rounded-2xl bg-[#EFE7D8] text-[#8B6220] flex items-center justify-center mx-auto">
                  <Download className="w-5 h-5" strokeWidth={1.8} />
                </div>
                <p className="text-sm font-medium text-[#3D2E20]">
                  Download လုပ်ထားသော တရားတော် မရှိသေးပါ
                </p>
                <p className="text-xs text-[#7A6855] leading-relaxed">
                  တရားတော်များ သို့မဟုတ် ဆရာတော်စာမျက်နှာမှ Offline Download ပြုလုပ်နိုင်ပါသည်။
                </p>
              </div>
            ) : filteredDownloads.length === 0 ? (
              <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 p-8 text-center text-sm text-[#7A6855]">
                “{searchQuery}” နှင့် ကိုက်ညီသော Offline တရားတော် မတွေ့ပါ။
              </div>
            ) : (
              <>
                {activeOrPaused.length > 0 && (
                  <div className="space-y-2">
                    <h2 className="text-xs font-semibold text-[#8B6220] px-1">
                      Download လုပ်နေဆဲ / စောင့်ဆိုင်းနေသည် ({activeOrPaused.length})
                    </h2>
                    <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 divide-y divide-[#6E553C]/10 overflow-hidden">
                      {activeOrPaused.map(renderRow)}
                    </div>
                  </div>
                )}

                {completedList.length > 0 && (
                  <div className="space-y-2">
                    <h2 className="text-xs font-semibold text-emerald-800 px-1 inline-flex items-center gap-1.5">
                      <CheckCircle2 className="w-3.5 h-3.5" strokeWidth={2} />
                      <span>Offline နားထောင်နိုင်သော တရားတော်များ ({completedList.length})</span>
                    </h2>
                    <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 divide-y divide-[#6E553C]/10 overflow-hidden">
                      {completedList.map(renderRow)}
                    </div>
                  </div>
                )}

                {failedDownloads.length > 0 && (
                  <div className="space-y-2">
                    <div className="flex items-center justify-between px-1 gap-2">
                      <h2 className="text-xs font-semibold text-red-700 flex items-center gap-1.5">
                        <AlertTriangle className="w-3.5 h-3.5 shrink-0" />
                        <span>မအောင်မြင်သော တရားတော်များ ({failedDownloads.length})</span>
                      </h2>
                      <button
                        type="button"
                        onClick={() => {
                          failedDownloads.forEach((rec) => onRetryDownload(toLiveAudio(rec)));
                        }}
                        className="text-xs font-semibold text-[#8B6220] hover:underline inline-flex items-center gap-1 shrink-0"
                      >
                        <RotateCw className="w-3.5 h-3.5" />
                        <span>အားလုံးပြန်စမ်းရန်</span>
                      </button>
                    </div>
                    <div className="rounded-2xl bg-[#FCF9F2] border border-red-300/60 divide-y divide-[#6E553C]/10 overflow-hidden">
                      {failedDownloads.map(renderRow)}
                    </div>
                  </div>
                )}
              </>
            )}

            {/* Inline Delete Confirmation Dialog */}
            {pendingDelete && (
              <div
                className="fixed inset-0 z-[75] bg-[#241A11]/55 backdrop-blur-sm flex items-center justify-center p-4"
                onClick={(e) => {
                  if (e.target === e.currentTarget) setPendingDelete(null);
                }}
              >
                <div className="glass-elevated w-full max-w-sm rounded-3xl p-6 space-y-4 text-[#2D2218]">
                  <h3 className="text-base font-bold text-[#2D2218] leading-snug">
                    {pendingDelete.mode === 'all'
                      ? 'Download ဖိုင်အားလုံး ဖျက်မှာ သေချာပါသလား?'
                      : 'ဤ Offline ဖိုင်ကို ဖျက်မှာ သေချာပါသလား?'}
                  </h3>
                  <p className="text-xs text-[#6B5A4A] leading-relaxed break-words">
                    {pendingDelete.mode === 'all'
                      ? `သိမ်းဆည်းထားသော တရားတော် ${downloads.length} ပုဒ်လုံးကို ဤ Browser Storage မှ ဖယ်ရှားပါမည်။`
                      : `“${pendingDelete.record.title}” ကို Offline Storage မှ ဖယ်ရှားပါမည်။`}
                  </p>
                  <div className="flex items-center justify-end gap-2 pt-1">
                    <button
                      type="button"
                      onClick={() => setPendingDelete(null)}
                      className="h-10 px-4 rounded-xl bg-[#EFE7D8] text-[#2D2218] text-xs font-semibold hover:bg-[#E4D7BE] transition-colors"
                    >
                      မဖျက်ပါ
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        if (pendingDelete.mode === 'all') {
                          onDeleteAllDownloads?.();
                        } else {
                          onDeleteDownload(pendingDelete.record);
                        }
                        setPendingDelete(null);
                      }}
                      className="h-10 px-4 rounded-xl bg-red-600 text-white text-xs font-semibold hover:bg-red-700 transition-colors"
                    >
                      ဖျက်မည်
                    </button>
                  </div>
                </div>
              </div>
            )}
          </div>
        );
      })()}
    </section>
  );
}
