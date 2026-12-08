import { ArrowUp, ChevronDown, Loader2 } from 'lucide-react';

interface LoadMoreBarProps {
  loadedCount: number;
  totalCount: number;
  hasMore: boolean;
  loading?: boolean;
  unitLabel?: string;
  onLoadMore: () => void;
}

/**
 * Clean, page-number-free continuous feed footer matched to DHAMMA AUDIO's serene palette.
 * Replaces multi-page pagination with a smooth "Load More" button, progress bar, and scroll-to-top.
 */
export function LoadMoreBar({
  loadedCount,
  totalCount,
  hasMore,
  loading = false,
  unitLabel = 'ပုဒ်',
  onLoadMore,
}: LoadMoreBarProps) {
  if (totalCount <= 0) return null;
  if (!hasMore && loadedCount <= 30) return null;

  const pct = totalCount > 0 ? Math.min(100, Math.round((loadedCount / totalCount) * 100)) : 100;
  const remaining = Math.max(0, totalCount - loadedCount);

  return (
    <div className="pt-4 pb-2 flex flex-col items-center justify-center gap-3">
      {/* Subtle progress summary */}
      <div className="w-full max-w-xs space-y-1.5 text-center">
        <p className="text-[11.5px] font-mono-tabular text-[#6A543E]">
          {loadedCount.toLocaleString('en-US')} / {totalCount.toLocaleString('en-US')} {unitLabel} ပြသထားသည်
        </p>
        <div className="h-1 w-full rounded-full bg-[#E5DCCB] overflow-hidden">
          <div
            className="h-full rounded-full bg-[#9F742C] transition-all duration-300"
            style={{ width: `${Math.max(4, pct)}%` }}
          />
        </div>
      </div>

      {/* Actions */}
      <div className="inline-flex items-center gap-2">
        {hasMore ? (
          <button
            type="button"
            disabled={loading}
            onClick={onLoadMore}
            className="inline-flex items-center justify-center gap-2 h-10 px-5 rounded-xl bg-[#9F742C] text-[#FCFBF7] text-xs font-semibold hover:bg-[#876021] active:scale-[0.98] transition-all shadow-xs disabled:opacity-60 whitespace-nowrap"
          >
            {loading ? (
              <>
                <Loader2 className="w-4 h-4 animate-spin" strokeWidth={2.2} />
                <span>ထပ်မံရယူနေပါသည်...</span>
              </>
            ) : (
              <>
                <span>နောက်ထပ် ကြည့်ရန်</span>
                <span className="font-mono-tabular text-[11px] opacity-85">
                  (+{Math.min(30, remaining)})
                </span>
                <ChevronDown className="w-4 h-4" strokeWidth={2.2} />
              </>
            )}
          </button>
        ) : (
          <span className="text-xs font-medium text-[#7E6E5C] px-3 py-2">
            အားလုံး ပြသပြီးပါပြီ
          </span>
        )}

        {loadedCount > 30 && (
          <button
            type="button"
            onClick={() => window.scrollTo({ top: 0, behavior: 'smooth' })}
            aria-label="အပေါ်ဆုံးသို့ သွားရန်"
            className="inline-flex items-center justify-center gap-1 h-10 px-3.5 rounded-xl bg-[#EDE6D8] border border-[#4A3928]/10 text-[#3D2E20] text-xs font-semibold hover:bg-[#E3DAC8] active:scale-[0.97] transition-all whitespace-nowrap"
          >
            <ArrowUp className="w-3.5 h-3.5" strokeWidth={2.2} />
            <span>အပေါ်သို့</span>
          </button>
        )}
      </div>
    </div>
  );
}
