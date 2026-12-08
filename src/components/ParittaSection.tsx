import { useEffect, useState } from 'react';
import {
  BookOpen,
  Check,
  ChevronDown,
  ChevronUp,
  Download,
  Heart,
  Loader2,
  Pause,
  Play,
} from 'lucide-react';
import { PARITTA_11_SUTTAS, type ParittaSuttaDef } from '../data/paritta11';
import { resolveCoverForCategory } from '../lib/mediaAssets';
import { fetchPaginatedAudios } from '../services/libraryApi';
import type { DhammaAudio, DownloadRecord } from '../types/app';
import { formatTime } from '../utils/format';

interface ParittaSectionProps {
  favoriteAudioIds: Set<string>;
  downloadsById: Map<string, DownloadRecord>;
  currentAudioId: string | null;
  isPlaying: boolean;
  onPlayAudio: (audio: DhammaAudio, queueList: DhammaAudio[]) => void;
  onToggleFavorite: (audio: DhammaAudio) => void;
  onDownload: (audio: DhammaAudio) => void;
  onCancelDownload: (audioId: string) => void;
}

interface SuttaAudioResult {
  items: DhammaAudio[];
  total: number;
}

export function ParittaSection({
  favoriteAudioIds,
  downloadsById,
  currentAudioId,
  isPlaying,
  onPlayAudio,
  onToggleFavorite,
  onDownload,
  onCancelDownload,
}: ParittaSectionProps) {
  const [loading, setLoading] = useState(true);
  const [suttaMap, setSuttaMap] = useState<Record<string, SuttaAudioResult>>({});
  const [fullSetAudios, setFullSetAudios] = useState<DhammaAudio[]>([]);
  const [openTextId, setOpenTextId] = useState<string | null>(null);
  const [expandedAudioId, setExpandedAudioId] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);

    (async () => {
      try {
        const [fullRes, ...perSutta] = await Promise.all([
          fetchPaginatedAudios({ q: 'ပရိတ်', page: 1, pageSize: 20, sort: 'latest' }),
          ...PARITTA_11_SUTTAS.map((s) =>
            fetchPaginatedAudios({ q: s.query, page: 1, pageSize: 8, sort: 'latest' })
              .then((res) => ({ id: s.id, sutta: s, res }))
              .catch(() => ({ id: s.id, sutta: s, res: { items: [] as DhammaAudio[], total: 0 } }))
          ),
        ]);

        if (cancelled) return;

        const nextMap: Record<string, SuttaAudioResult> = {};
        for (const entry of perSutta) {
          // Only keep genuinely relevant matches (zero unrelated/fake audio)
          const filtered = entry.res.items.filter((a) => {
            const hay = `${a.title} ${a.description || ''}`.toLowerCase();
            return entry.sutta.matchKeywords.some((kw) => hay.includes(kw.toLowerCase()));
          });
          nextMap[entry.id] = {
            items: filtered,
            total: filtered.length > 0 ? Math.max(filtered.length, entry.res.total) : 0,
          };
        }

        setFullSetAudios(fullRes.items);
        setSuttaMap(nextMap);
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();

    return () => {
      cancelled = true;
    };
  }, []);

  const allPrimaryAudios: DhammaAudio[] = PARITTA_11_SUTTAS.map(
    (s) => suttaMap[s.id]?.items[0]
  ).filter((a): a is DhammaAudio => Boolean(a));

  const availableSuttaCount = PARITTA_11_SUTTAS.filter(
    (s) => (suttaMap[s.id]?.items.length ?? 0) > 0
  ).length;

  const renderAudioActions = (audio: DhammaAudio, queueList: DhammaAudio[]) => {
    const active = currentAudioId === audio.id;
    const fav = favoriteAudioIds.has(audio.id);
    const dl = downloadsById.get(audio.id);

    return (
      <div className="flex items-center gap-1 shrink-0">
        <button
          type="button"
          onClick={() => onPlayAudio(audio, queueList)}
          aria-label={active && isPlaying ? 'ခေတ္တရပ်ရန်' : 'ဖွင့်ရန်'}
          className={`w-9 h-9 aspect-square rounded-full flex items-center justify-center transition-colors shrink-0 ${
            active
              ? 'bg-[#9F742C] text-[#FCFBF7]'
              : 'bg-[#EDE6D8] text-[#241C14] hover:bg-[#9F742C] hover:text-[#FCFBF7]'
          }`}
        >
          {active && isPlaying ? (
            <Pause className="w-4 h-4 fill-current" />
          ) : (
            <Play className="w-4 h-4 fill-current translate-x-[0.5px]" />
          )}
        </button>

        <button
          type="button"
          onClick={() => onToggleFavorite(audio)}
          aria-label="အကြိုက်ဆုံး"
          className={`w-9 h-9 aspect-square rounded-full flex items-center justify-center transition-colors shrink-0 ${
            fav
              ? 'bg-[#9F742C]/15 text-[#9F742C]'
              : 'text-[#6A543E] hover:bg-[#EDE6D8]'
          }`}
        >
          <Heart className={`w-4 h-4 ${fav ? 'fill-current' : ''}`} strokeWidth={1.9} />
        </button>

        <button
          type="button"
          onClick={() => {
            if (dl?.status === 'downloading') {
              onCancelDownload(audio.id);
            } else if (dl?.status !== 'completed') {
              onDownload(audio);
            }
          }}
          disabled={!audio.downloadable && dl?.status !== 'completed'}
          aria-label="Offline Download"
          className={`w-9 h-9 aspect-square rounded-full flex items-center justify-center transition-colors shrink-0 disabled:opacity-35 ${
            dl?.status === 'completed'
              ? 'bg-emerald-700/12 text-emerald-800'
              : dl?.status === 'downloading'
                ? 'bg-[#9F742C]/15 text-[#805B1E]'
                : 'text-[#6A543E] hover:bg-[#EDE6D8]'
          }`}
        >
          {dl?.status === 'downloading' ? (
            <span className="font-mono-tabular text-[10px] font-bold">{dl.progress}%</span>
          ) : dl?.status === 'completed' ? (
            <Check className="w-4 h-4" strokeWidth={2.2} />
          ) : (
            <Download className="w-4 h-4" strokeWidth={1.9} />
          )}
        </button>
      </div>
    );
  };

  return (
    <div className="space-y-6">
      {/* Header Summary Card */}
      <div className="glass-panel rounded-2xl p-4 sm:p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="space-y-1 min-w-0">
          <h2 className="text-lg font-semibold text-[#241C14]">
            ပရိတ်ကြီး ၁၁ သုတ် (Maha Paritta)
          </h2>
          <p className="text-xs text-[#5E4E3E] leading-relaxed">
            {loading
              ? 'တရားဝင် Audio Library မှ အသံဖိုင်အစစ်များ စစ်ဆေးနေပါသည်...'
              : `၁၁ သုတ်လုံး၏ ပါဠိ/မြန်မာ စာသားပါဝင်ပြီး လက်ရှိ Index တွင် သီးသန့်အသံဖိုင် ${availableSuttaCount}/11 သုတ်နှင့် ပရိတ်ကြီးစုစည်းမှု ${fullSetAudios.length} ပုဒ် အမှန်တကယ် ရရှိနိုင်ပါသည်။`}
          </p>
        </div>
        {!loading && allPrimaryAudios.length > 0 && (
          <button
            type="button"
            onClick={() => onPlayAudio(allPrimaryAudios[0], allPrimaryAudios)}
            className="inline-flex items-center justify-center gap-2 px-4 h-10 rounded-xl bg-[#9F742C] text-[#FCFBF7] text-xs font-semibold hover:bg-[#876021] active:scale-[0.98] transition-all shrink-0"
          >
            <Play className="w-3.5 h-3.5 fill-current" />
            <span>ရရှိသောသုတ်များ ဆက်ဖွင့်ရန်</span>
          </button>
        )}
      </div>

      {loading ? (
        <div className="glass-panel rounded-2xl p-12 flex flex-col items-center justify-center gap-3 text-[#5E4E3E]">
          <Loader2 className="w-6 h-6 animate-spin text-[#9F742C]" />
          <p className="text-xs">ပရိတ်ကြီး ၁၁ သုတ် အသံဖိုင်များ ရယူနေပါသည်...</p>
        </div>
      ) : (
        <>
          {/* 11 Canonical Sutta Cards */}
          <div className="space-y-3">
            {PARITTA_11_SUTTAS.map((sutta: ParittaSuttaDef) => {
              const entry = suttaMap[sutta.id] || { items: [], total: 0 };
              const primary = entry.items[0] || null;
              const extraAudios = entry.items.slice(1);
              const textOpen = openTextId === sutta.id;
              const moreOpen = expandedAudioId === sutta.id;

              return (
                <div
                  key={sutta.id}
                  className="glass-panel rounded-2xl overflow-hidden transition-colors"
                >
                  <div className="p-4 sm:p-5 flex items-start gap-3.5">
                    {/* Number Badge */}
                    <span className="w-10 h-10 aspect-square rounded-xl bg-[#EDE6D8] border border-[#9F742C]/22 text-[#805B1E] font-mono-tabular text-sm font-bold flex items-center justify-center shrink-0">
                      {sutta.number}
                    </span>

                    <div className="min-w-0 flex-1 space-y-1">
                      <div className="flex flex-wrap items-baseline gap-x-2 gap-y-0.5">
                        <h3 className="text-[15px] font-semibold text-[#241C14] leading-snug">
                          {sutta.name}
                        </h3>
                        <span className="text-[11px] font-mono-tabular text-[#7E6E5C]">
                          {sutta.paliName}
                        </span>
                      </div>
                      <p className="text-xs text-[#5E4E3E] leading-[1.6] break-words">
                        {sutta.benefit}
                      </p>

                      {primary ? (
                        <div className="pt-1.5 flex items-center gap-2 text-[11.5px] text-[#6A543E] min-w-0">
                          <img
                            src={resolveCoverForCategory(primary.categoryId, primary.coverUrl)}
                            alt={primary.teacherName}
                            referrerPolicy="no-referrer"
                            className="w-6 h-6 rounded-md object-cover shrink-0 bg-[#EDE6D8]"
                          />
                          <span className="truncate font-medium text-[#241C14]">
                            {primary.teacherName}
                          </span>
                          {primary.durationSec > 0 && (
                            <span className="font-mono-tabular text-[#7E6E5C] shrink-0">
                              · {formatTime(primary.durationSec)}
                            </span>
                          )}
                          {entry.total > 1 && (
                            <span className="font-mono-tabular text-[#805B1E] shrink-0">
                              · {entry.total} ပုဒ်
                            </span>
                          )}
                        </div>
                      ) : (
                        <p className="pt-1 text-[11.5px] text-[#7E6E5C]">
                          သီးသန့်အသံဖိုင် မရှိသေးပါ — အောက်ပါ ပရိတ်ကြီး (၁၁) သုတ် စုစည်းမှုတွင် နာယူနိုင်ပါသည်။
                        </p>
                      )}

                      {/* Action Chips: Read Text & More Recordings */}
                      <div className="pt-2 flex flex-wrap items-center gap-2">
                        <button
                          type="button"
                          onClick={() => setOpenTextId(textOpen ? null : sutta.id)}
                          className={`inline-flex items-center gap-1.5 px-3 h-8 rounded-lg text-[11.5px] font-semibold transition-colors ${
                            textOpen
                              ? 'bg-[#9F742C] text-[#FCFBF7]'
                              : 'bg-[#EDE6D8] text-[#3D2E20] hover:bg-[#E3DAC8]'
                          }`}
                        >
                          <BookOpen className="w-3.5 h-3.5" strokeWidth={1.9} />
                          <span>{textOpen ? 'စာသားပိတ်ရန်' : 'စာသားဖတ်ရန်'}</span>
                        </button>

                        {extraAudios.length > 0 && (
                          <button
                            type="button"
                            onClick={() => setExpandedAudioId(moreOpen ? null : sutta.id)}
                            className="inline-flex items-center gap-1 px-2.5 h-8 rounded-lg text-[11.5px] font-medium text-[#805B1E] hover:bg-[#EDE6D8] transition-colors"
                          >
                            <span>အခြားအသံဖိုင် ({extraAudios.length})</span>
                            {moreOpen ? (
                              <ChevronUp className="w-3.5 h-3.5" />
                            ) : (
                              <ChevronDown className="w-3.5 h-3.5" />
                            )}
                          </button>
                        )}
                      </div>
                    </div>

                    {/* Real Audio Controls (only rendered when genuine audio exists) */}
                    {primary && renderAudioActions(primary, entry.items)}
                  </div>

                  {/* Expandable Pali & Myanmar Text */}
                  {textOpen && (
                    <div className="px-4 sm:px-5 pb-4 sm:pb-5 pt-3 border-t border-[#4A3928]/10 bg-[#F7F3EA] space-y-2.5">
                      <p className="text-[12.5px] font-semibold text-[#805B1E] whitespace-pre-line leading-[1.85]">
                        {sutta.paliExcerpt}
                      </p>
                      <p className="text-xs text-[#2E241A] whitespace-pre-line leading-[1.8]">
                        {sutta.myanmarText}
                      </p>
                    </div>
                  )}

                  {/* Extra Real Recordings for this Sutta */}
                  {moreOpen && extraAudios.length > 0 && (
                    <div className="border-t border-[#4A3928]/10 divide-y divide-[#4A3928]/8 bg-[#FAF7F0]">
                      {extraAudios.map((audio) => (
                        <div
                          key={audio.id}
                          className="px-4 sm:px-5 py-3 flex items-center gap-3 overflow-hidden"
                        >
                          <button
                            type="button"
                            onClick={() => onPlayAudio(audio, entry.items)}
                            className="min-w-0 flex-1 text-left"
                          >
                            <p className="text-xs sm:text-[13px] font-semibold text-[#241C14] leading-[1.55] line-clamp-2 break-words">
                              {audio.title}
                            </p>
                            <p className="text-[11px] text-[#5E4E3E] truncate mt-0.5 font-mono-tabular">
                              {audio.teacherName}
                              {audio.durationSec > 0 ? ` · ${formatTime(audio.durationSec)}` : ''}
                            </p>
                          </button>
                          {renderAudioActions(audio, entry.items)}
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              );
            })}
          </div>

          {/* Complete Paritta Recordings Collection (Real Live Index) */}
          {fullSetAudios.length > 0 && (
            <div className="space-y-2.5 pt-2">
              <div className="flex items-center justify-between px-1">
                <h3 className="text-xs font-semibold text-[#805B1E]">
                  ပရိတ်ကြီး (၁၁) သုတ် အပြည့်အစုံနှင့် ပါဠိအနက် အသံဖိုင်များ ({fullSetAudios.length})
                </h3>
                <button
                  type="button"
                  onClick={() => onPlayAudio(fullSetAudios[0], fullSetAudios)}
                  className="text-xs font-semibold text-[#805B1E] hover:underline"
                >
                  အားလုံးဖွင့်မည်
                </button>
              </div>
              <div className="glass-panel rounded-2xl divide-y divide-[#4A3928]/10 overflow-hidden">
                {fullSetAudios.map((audio) => (
                  <div
                    key={audio.id}
                    className="p-3.5 sm:px-5 flex items-center gap-3 overflow-hidden"
                  >
                    <img
                      src={resolveCoverForCategory(audio.categoryId, audio.coverUrl)}
                      alt={audio.teacherName}
                      referrerPolicy="no-referrer"
                      className="w-11 h-11 rounded-xl object-cover shrink-0 bg-[#EDE6D8]"
                    />
                    <button
                      type="button"
                      onClick={() => onPlayAudio(audio, fullSetAudios)}
                      className="min-w-0 flex-1 text-left"
                    >
                      <p className="text-sm font-semibold text-[#241C14] leading-[1.55] line-clamp-2 break-words">
                        {audio.title}
                      </p>
                      <p className="text-xs text-[#5E4E3E] truncate mt-0.5 font-mono-tabular">
                        {audio.teacherName}
                        {audio.durationSec > 0 ? ` · ${formatTime(audio.durationSec)}` : ''}
                      </p>
                    </button>
                    {renderAudioActions(audio, fullSetAudios)}
                  </div>
                ))}
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
}
