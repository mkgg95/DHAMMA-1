import { useState } from 'react';
import {
  Bookmark,
  Check,
  ChevronDown,
  ChevronUp,
  Copy,
  ExternalLink,
  Pause,
  Play,
} from 'lucide-react';
import type { AudioSearchResult, PlaybackHistoryItem } from '../types/dhamma';
import { formatMatchStatus, formatTime, isSafeHttpUrl } from '../utils/format';

interface SearchResultRowProps {
  item: AudioSearchResult;
  index: number;
  isCurrent: boolean;
  isPlaying: boolean;
  knownDurationSec: number | null;
  resumeItem?: PlaybackHistoryItem;
  isBookmarked: boolean;
  onPlay: (item: AudioSearchResult) => void;
  onToggleBookmark: (item: AudioSearchResult) => void;
  onBrowseSayadawPage: (sourceUrl: string, sayadaw: string, sourceId: string) => void;
}

export function SearchResultRow({
  item,
  index,
  isCurrent,
  isPlaying,
  knownDurationSec,
  resumeItem,
  isBookmarked,
  onPlay,
  onToggleBookmark,
  onBrowseSayadawPage,
}: SearchResultRowProps) {
  const [expanded, setExpanded] = useState(false);
  const [copiedUrl, setCopiedUrl] = useState(false);

  const effectiveDuration = knownDurationSec ?? item.duration ?? resumeItem?.durationSec ?? null;
  const resumePercent =
    resumeItem && resumeItem.durationSec && resumeItem.durationSec > 0
      ? Math.min(100, Math.round((resumeItem.positionSec / resumeItem.durationSec) * 100))
      : 0;

  const safeSourceUrl = isSafeHttpUrl(item.sourceUrl) ? item.sourceUrl : '#';
  const safeAudioUrl = isSafeHttpUrl(item.audioUrl) ? item.audioUrl : '#';

  const handleCopyAudioUrl = async () => {
    try {
      await navigator.clipboard.writeText(item.audioUrl);
      setCopiedUrl(true);
      window.setTimeout(() => setCopiedUrl(false), 1800);
    } catch {
      // clipboard blocked in sandbox
    }
  };

  return (
    <article
      className={`group rounded-2xl transition-colors duration-150 px-4 py-4 sm:px-5 ${
        isCurrent
          ? 'bg-[#D9A14A]/[0.09] dark:bg-[#D9A14A]/[0.08] ring-1 ring-[#D9A14A]/35'
          : 'hover:bg-slate-900/[0.03] dark:hover:bg-white/[0.035]'
      }`}
    >
      <div className="flex items-start gap-3.5 sm:gap-4">
        {/* Play / Pause primary trigger (>= 44px touch target) */}
        <button
          type="button"
          onClick={() => onPlay(item)}
          aria-label={isCurrent && isPlaying ? `ခေတ္တရပ်ရန်: ${item.title}` : `ဖွင့်ရန်: ${item.title}`}
          className={`mt-0.5 shrink-0 w-11 h-11 rounded-full flex items-center justify-center transition-transform duration-150 active:scale-95 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#D9A14A] ${
            isCurrent
              ? 'bg-[#D9A14A] text-[#0B0E12] shadow-md shadow-[#D9A14A]/25'
              : 'bg-slate-900/[0.06] dark:bg-white/[0.08] text-slate-900 dark:text-[#F2EFE9] hover:bg-[#D9A14A] hover:text-[#0B0E12]'
          }`}
        >
          {isCurrent && isPlaying ? (
            <Pause className="w-4 h-4 fill-current" />
          ) : (
            <Play className="w-4 h-4 fill-current translate-x-[1px]" />
          )}
        </button>

        {/* Primary text column */}
        <div className="min-w-0 flex-1">
          <div className="flex items-baseline gap-2">
            <span className="font-mono-tabular text-xs text-slate-400 dark:text-[#7E7A72] shrink-0">
              {String(index).padStart(2, '0')}.
            </span>
            <h3
              onClick={() => onPlay(item)}
              className={`cursor-pointer text-[15px] sm:text-base font-semibold leading-relaxed break-words ${
                isCurrent
                  ? 'text-[#A06D1F] dark:text-[#ECC278]'
                  : 'text-slate-900 dark:text-[#F2EFE9] group-hover:text-[#A06D1F] dark:group-hover:text-[#ECC278]'
              }`}
            >
              {item.title}
            </h3>
          </div>

          {/* Sayadaw + Section */}
          <div className="mt-1 flex flex-wrap items-center gap-x-2 gap-y-0.5 text-[13.5px] text-slate-600 dark:text-[#B9B4AA]">
            <button
              type="button"
              onClick={() => onBrowseSayadawPage(item.sourceUrl, item.sayadaw, item.sourceId)}
              className="text-left hover:text-[#A06D1F] dark:hover:text-[#ECC278] hover:underline underline-offset-4 transition-colors"
            >
              {item.sayadaw}
            </button>
            {item.section && item.section !== item.sayadaw && (
              <>
                <span aria-hidden="true" className="text-slate-300 dark:text-white/20">
                  ·
                </span>
                <span className="text-slate-500 dark:text-[#8E8980] truncate max-w-[42ch]">
                  {item.section}
                </span>
              </>
            )}
          </div>

          {/* Clean unboxed metadata row (zero pills, typographic · separators) */}
          <div className="mt-1.5 flex flex-wrap items-center gap-x-2 gap-y-1 text-xs text-slate-500 dark:text-[#8E8980]">
            <span className="font-mono-tabular font-medium text-slate-700 dark:text-[#CFCAC0]">
              {item.format}
            </span>
            <span aria-hidden="true">·</span>
            <span className="font-mono-tabular">
              {effectiveDuration !== null ? formatTime(effectiveDuration) : 'ကြာချိန် မူရင်းတွင် မပါဝင်ပါ'}
            </span>
            <span aria-hidden="true">·</span>
            <span>{item.sourceName}</span>
            <span aria-hidden="true">·</span>
            <span>{formatMatchStatus(item.matchStatus)}</span>
            {!item.playableInBrowser && (
              <>
                <span aria-hidden="true">·</span>
                <span className="text-amber-700 dark:text-amber-400">
                  Browser တွင် {item.format} တိုက်ရိုက်မဖွင့်နိုင်ပါ (မူရင်း Link ဖြင့်ဖွင့်ပါ)
                </span>
              </>
            )}
          </div>

          {/* Resume indicator bar if previously listened */}
          {resumeItem && resumeItem.positionSec > 5 && !resumeItem.completed && (
            <div className="mt-2.5 flex items-center gap-3 max-w-xs">
              <div className="h-1 flex-1 rounded-full bg-slate-900/10 dark:bg-white/10 overflow-hidden">
                <div
                  className="h-full bg-[#D9A14A] rounded-full"
                  style={{ width: `${Math.max(4, resumePercent)}%` }}
                />
              </div>
              <span className="font-mono-tabular text-[11px] text-[#A06D1F] dark:text-[#E5B363] shrink-0">
                {formatTime(resumeItem.positionSec)} မှ ဆက်နာယူရန်
              </span>
            </div>
          )}

          {/* Expandable real origin URLs & audio details */}
          {expanded && (
            <div className="mt-3 pt-3 border-t border-slate-900/[0.07] dark:border-white/[0.08] space-y-2 text-xs">
              <div className="flex flex-col sm:flex-row sm:items-baseline gap-1 sm:gap-2">
                <span className="text-slate-500 dark:text-[#8E8980] shrink-0 sm:w-32">
                  မူရင်း Website URL
                </span>
                <a
                  href={safeSourceUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="font-mono-tabular text-[11.5px] text-[#A06D1F] dark:text-[#E5B363] hover:underline break-all"
                >
                  {item.sourceUrl}
                </a>
              </div>
              <div className="flex flex-col sm:flex-row sm:items-baseline gap-1 sm:gap-2">
                <span className="text-slate-500 dark:text-[#8E8980] shrink-0 sm:w-32">
                  Direct Audio URL
                </span>
                <div className="flex items-start gap-2 min-w-0 flex-1">
                  <a
                    href={safeAudioUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="font-mono-tabular text-[11.5px] text-slate-700 dark:text-[#CFCAC0] hover:text-[#D9A14A] hover:underline break-all"
                  >
                    {item.audioUrl}
                  </a>
                  <button
                    type="button"
                    onClick={handleCopyAudioUrl}
                    aria-label="Audio URL ကူးယူရန်"
                    className="shrink-0 p-1 rounded text-slate-500 dark:text-[#9E9A90] hover:text-slate-900 dark:hover:text-white transition-colors"
                  >
                    {copiedUrl ? <Check className="w-3.5 h-3.5 text-emerald-500" /> : <Copy className="w-3.5 h-3.5" />}
                  </button>
                </div>
              </div>
            </div>
          )}
        </div>

        {/* Right utility actions (>= 40-44px hitboxes) */}
        <div className="flex items-center shrink-0 -mr-1">
          <button
            type="button"
            onClick={() => onToggleBookmark(item)}
            aria-label={isBookmarked ? 'သိမ်းဆည်းမှု ဖြုတ်ရန်' : 'သိမ်းဆည်းရန်'}
            className={`w-10 h-10 sm:w-11 sm:h-11 rounded-xl flex items-center justify-center transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#D9A14A] ${
              isBookmarked
                ? 'text-[#D9A14A]'
                : 'text-slate-400 dark:text-[#7E7A72] hover:text-slate-900 dark:hover:text-[#F2EFE9]'
            }`}
          >
            <Bookmark className={`w-4 h-4 ${isBookmarked ? 'fill-current' : ''}`} />
          </button>

          <a
            href={safeSourceUrl}
            target="_blank"
            rel="noopener noreferrer"
            aria-label="မူရင်း Website ဖွင့်ရန်"
            title="မူရင်း Website ဖွင့်ရန်"
            className="w-10 h-10 sm:w-11 sm:h-11 rounded-xl flex items-center justify-center text-slate-400 dark:text-[#7E7A72] hover:text-slate-900 dark:hover:text-[#F2EFE9] transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#D9A14A]"
          >
            <ExternalLink className="w-4 h-4" />
          </a>

          <button
            type="button"
            onClick={() => setExpanded((prev) => !prev)}
            aria-expanded={expanded}
            aria-label={expanded ? 'အသေးစိတ် ပိတ်ရန်' : 'URL အသေးစိတ် ကြည့်ရန်'}
            className="w-10 h-10 sm:w-11 sm:h-11 rounded-xl flex items-center justify-center text-slate-400 dark:text-[#7E7A72] hover:text-slate-900 dark:hover:text-[#F2EFE9] transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#D9A14A]"
          >
            {expanded ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
          </button>
        </div>
      </div>
    </article>
  );
}
