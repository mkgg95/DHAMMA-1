import { useState } from 'react';
import { Bookmark, ExternalLink, Pause, Play, Trash2 } from 'lucide-react';
import type { AudioSearchResult, PlaybackHistoryItem } from '../types/dhamma';
import { formatRelativeTime, formatTime, isSafeHttpUrl } from '../utils/format';

interface ListeningViewProps {
  playbackHistory: PlaybackHistoryItem[];
  bookmarks: AudioSearchResult[];
  currentTrackUrl: string | null;
  isPlaying: boolean;
  onPlay: (item: AudioSearchResult, resumeSec?: number) => void;
  onRemoveHistoryItem: (audioUrl: string) => void;
  onClearHistory: () => void;
  onToggleBookmark: (item: AudioSearchResult) => void;
}

export function ListeningView({
  playbackHistory,
  bookmarks,
  currentTrackUrl,
  isPlaying,
  onPlay,
  onRemoveHistoryItem,
  onClearHistory,
  onToggleBookmark,
}: ListeningViewProps) {
  const [section, setSection] = useState<'continue' | 'bookmarks'>('continue');

  return (
    <section className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-slate-900 dark:text-[#F2EFE9]">
            ဆက်လက်နာယူရန်
          </h1>
          <p className="mt-1.5 text-sm text-slate-600 dark:text-[#9E9A90]">
            နားထောင်လက်စ တရားတော်များ၏ အချိန်မှတ်တမ်းနှင့် သိမ်းဆည်းထားသော Link များ (Audio ဖိုင်ကို မူရင်း Server မှသာ တိုက်ရိုက် Stream ဖွင့်ပါသည်)။
          </p>
        </div>

        <div className="inline-flex items-center p-1 rounded-xl bg-slate-900/[0.06] dark:bg-white/[0.06] self-start sm:self-auto shrink-0">
          <button
            type="button"
            onClick={() => setSection('continue')}
            className={`px-3.5 py-2 rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
              section === 'continue'
                ? 'bg-white dark:bg-[#D9A14A] text-slate-900 dark:text-[#0B0E12] shadow-sm'
                : 'text-slate-600 dark:text-[#B9B4AA] hover:text-slate-900 dark:hover:text-white'
            }`}
          >
            နားထောင်လက်စ ({playbackHistory.length})
          </button>
          <button
            type="button"
            onClick={() => setSection('bookmarks')}
            className={`px-3.5 py-2 rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
              section === 'bookmarks'
                ? 'bg-white dark:bg-[#D9A14A] text-slate-900 dark:text-[#0B0E12] shadow-sm'
                : 'text-slate-600 dark:text-[#B9B4AA] hover:text-slate-900 dark:hover:text-white'
            }`}
          >
            သိမ်းဆည်းထားသော ({bookmarks.length})
          </button>
        </div>
      </div>

      {section === 'continue' ? (
        playbackHistory.length === 0 ? (
          <div className="glass-panel rounded-2xl p-12 text-center text-sm text-slate-500 dark:text-[#9E9A90]">
            နားထောင်ထားသော တရားတော် မှတ်တမ်း မရှိသေးပါ။ ရှာဖွေရန် စာမျက်နှာမှ တရားတစ်ပုဒ်ကို စတင်ဖွင့်ပါ။
          </div>
        ) : (
          <div className="space-y-3">
            <div className="flex justify-end">
              <button
                type="button"
                onClick={onClearHistory}
                className="text-xs text-slate-500 dark:text-[#9E9A90] hover:text-red-500 transition-colors"
              >
                မှတ်တမ်းအားလုံး ဖျက်ရန်
              </button>
            </div>
            <div className="glass-panel rounded-2xl divide-y divide-slate-900/[0.06] dark:divide-white/[0.07]">
              {playbackHistory.map((entry) => {
                const active = currentTrackUrl === entry.result.audioUrl;
                const pct =
                  entry.durationSec && entry.durationSec > 0
                    ? Math.min(100, Math.round((entry.positionSec / entry.durationSec) * 100))
                    : 0;

                return (
                  <div
                    key={entry.result.audioUrl}
                    className="p-4 sm:p-5 flex items-start gap-3.5 sm:gap-4"
                  >
                    <button
                      type="button"
                      onClick={() => onPlay(entry.result, entry.completed ? 0 : entry.positionSec)}
                      aria-label={`ဆက်ဖွင့်ရန်: ${entry.result.title}`}
                      className={`shrink-0 w-11 h-11 rounded-full flex items-center justify-center transition-colors ${
                        active
                          ? 'bg-[#D9A14A] text-[#0B0E12]'
                          : 'bg-slate-900/[0.06] dark:bg-white/[0.08] text-slate-900 dark:text-[#F2EFE9] hover:bg-[#D9A14A] hover:text-[#0B0E12]'
                      }`}
                    >
                      {active && isPlaying ? (
                        <Pause className="w-4 h-4 fill-current" />
                      ) : (
                        <Play className="w-4 h-4 fill-current translate-x-[1px]" />
                      )}
                    </button>

                    <div className="min-w-0 flex-1">
                      <h3 className="text-[15px] font-semibold text-slate-900 dark:text-[#F2EFE9] leading-relaxed">
                        {entry.result.title}
                      </h3>
                      <div className="mt-1 flex flex-wrap items-center gap-x-2 text-xs text-slate-500 dark:text-[#8E8980]">
                        <span>{entry.result.sayadaw}</span>
                        <span aria-hidden="true">·</span>
                        <span>{entry.result.sourceName}</span>
                        <span aria-hidden="true">·</span>
                        <span>{formatRelativeTime(entry.updatedAt)}</span>
                      </div>

                      <div className="mt-2.5 flex items-center gap-3 max-w-sm">
                        <div className="h-1 flex-1 rounded-full bg-slate-900/10 dark:bg-white/10 overflow-hidden">
                          <div
                            className="h-full bg-[#D9A14A] rounded-full"
                            style={{ width: `${entry.completed ? 100 : Math.max(4, pct)}%` }}
                          />
                        </div>
                        <span className="font-mono-tabular text-[11px] text-slate-600 dark:text-[#CFCAC0] shrink-0">
                          {entry.completed
                            ? 'နာယူပြီးစီး'
                            : `${formatTime(entry.positionSec)} / ${formatTime(entry.durationSec)}`}
                        </span>
                      </div>
                    </div>

                    <div className="flex items-center shrink-0">
                      <a
                        href={isSafeHttpUrl(entry.result.sourceUrl) ? entry.result.sourceUrl : '#'}
                        target="_blank"
                        rel="noopener noreferrer"
                        aria-label="မူရင်း Website ဖွင့်ရန်"
                        className="w-10 h-10 rounded-xl flex items-center justify-center text-slate-400 dark:text-[#7E7A72] hover:text-slate-900 dark:hover:text-white"
                      >
                        <ExternalLink className="w-4 h-4" />
                      </a>
                      <button
                        type="button"
                        onClick={() => onRemoveHistoryItem(entry.result.audioUrl)}
                        aria-label="မှတ်တမ်းမှ ဖယ်ရှားရန်"
                        className="w-10 h-10 rounded-xl flex items-center justify-center text-slate-400 dark:text-[#7E7A72] hover:text-red-500"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        )
      ) : bookmarks.length === 0 ? (
        <div className="glass-panel rounded-2xl p-12 text-center text-sm text-slate-500 dark:text-[#9E9A90]">
          သိမ်းဆည်းထားသော တရားတော် မရှိသေးပါ။
        </div>
      ) : (
        <div className="glass-panel rounded-2xl divide-y divide-slate-900/[0.06] dark:divide-white/[0.07]">
          {bookmarks.map((item) => {
            const active = currentTrackUrl === item.audioUrl;
            return (
              <div key={item.audioUrl} className="p-4 sm:p-5 flex items-start gap-3.5 sm:gap-4">
                <button
                  type="button"
                  onClick={() => onPlay(item)}
                  aria-label={`ဖွင့်ရန်: ${item.title}`}
                  className={`shrink-0 w-11 h-11 rounded-full flex items-center justify-center transition-colors ${
                    active
                      ? 'bg-[#D9A14A] text-[#0B0E12]'
                      : 'bg-slate-900/[0.06] dark:bg-white/[0.08] text-slate-900 dark:text-[#F2EFE9] hover:bg-[#D9A14A] hover:text-[#0B0E12]'
                  }`}
                >
                  {active && isPlaying ? (
                    <Pause className="w-4 h-4 fill-current" />
                  ) : (
                    <Play className="w-4 h-4 fill-current translate-x-[1px]" />
                  )}
                </button>
                <div className="min-w-0 flex-1">
                  <h3 className="text-[15px] font-semibold text-slate-900 dark:text-[#F2EFE9] leading-relaxed">
                    {item.title}
                  </h3>
                  <div className="mt-1 flex flex-wrap items-center gap-x-2 text-xs text-slate-500 dark:text-[#8E8980]">
                    <span>{item.sayadaw}</span>
                    <span aria-hidden="true">·</span>
                    <span className="font-mono-tabular">{item.format}</span>
                    <span aria-hidden="true">·</span>
                    <span>{item.sourceName}</span>
                  </div>
                </div>
                <div className="flex items-center shrink-0">
                  <a
                    href={isSafeHttpUrl(item.sourceUrl) ? item.sourceUrl : '#'}
                    target="_blank"
                    rel="noopener noreferrer"
                    aria-label="မူရင်း Website ဖွင့်ရန်"
                    className="w-10 h-10 rounded-xl flex items-center justify-center text-slate-400 dark:text-[#7E7A72] hover:text-slate-900 dark:hover:text-white"
                  >
                    <ExternalLink className="w-4 h-4" />
                  </a>
                  <button
                    type="button"
                    onClick={() => onToggleBookmark(item)}
                    aria-label="သိမ်းဆည်းမှု ဖြုတ်ရန်"
                    className="w-10 h-10 rounded-xl flex items-center justify-center text-[#D9A14A]"
                  >
                    <Bookmark className="w-4 h-4 fill-current" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </section>
  );
}
