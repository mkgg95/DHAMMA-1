import { useEffect, useState } from 'react';
import {
  AlertCircle,
  ChevronRight,
  ExternalLink,
  Loader2,
  RefreshCw,
  Search,
} from 'lucide-react';
import { fetchDirectory } from '../services/dhammaApi';
import type { DirectoryEntry } from '../types/dhamma';
import { isSafeHttpUrl } from '../utils/format';

interface DirectoryViewProps {
  enabledSourceIds: string[];
  onBrowseEntry: (entry: DirectoryEntry) => void;
}

export function DirectoryView({ enabledSourceIds, onBrowseEntry }: DirectoryViewProps) {
  const [entries, setEntries] = useState<DirectoryEntry[]>([]);
  const [errors, setErrors] = useState<Array<{ sourceId: string; sourceName: string; message: string }>>([]);
  const [loading, setLoading] = useState(true);
  const [fatalError, setFatalError] = useState<string | null>(null);
  const [filter, setFilter] = useState('');
  const [langFilter, setLangFilter] = useState<'all' | 'my' | 'en'>('all');

  const load = async (forceRefresh = false, signal?: AbortSignal) => {
    setLoading(true);
    setFatalError(null);
    try {
      const data = await fetchDirectory({
        sourceIds: enabledSourceIds.length > 0 ? enabledSourceIds : undefined,
        refresh: forceRefresh,
        signal,
      });
      setEntries(data.entries);
      setErrors(data.errors);
    } catch (err: unknown) {
      const e = err as { name?: string; message?: string };
      if (e?.name === 'AbortError') return;
      setFatalError(e?.message || 'Directory စာရင်း ရယူ၍ မရနိုင်ပါ။');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    const controller = new AbortController();
    load(false, controller.signal);
    return () => controller.abort();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [enabledSourceIds.join(',')]);

  const normalizedFilter = filter.normalize('NFC').toLowerCase().trim();
  const visibleEntries = entries.filter((entry) => {
    if (langFilter !== 'all' && entry.language !== langFilter) return false;
    if (!normalizedFilter) return true;
    return (
      entry.name.toLowerCase().normalize('NFC').includes(normalizedFilter) ||
      entry.englishSlug.toLowerCase().includes(normalizedFilter)
    );
  });

  return (
    <section className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-slate-900 dark:text-[#F2EFE9] text-balance">
            ဆရာတော်ကြီးများ Directory
          </h1>
          <p className="mt-1.5 text-sm text-slate-600 dark:text-[#9E9A90]">
            dhammadownload.com ၏ မူရင်း Audio Directory စာမျက်နှာများမှ တိုက်ရိုက်ဖတ်ရှုထားသော စာရင်းဖြစ်ပါသည်။
          </p>
        </div>

        <button
          type="button"
          onClick={() => load(true)}
          disabled={loading}
          className="self-start sm:self-auto inline-flex items-center gap-2 px-4 py-2.5 rounded-xl glass-panel text-xs font-medium text-slate-800 dark:text-[#E2DDD4] hover:border-[#D9A14A]/40 transition-colors whitespace-nowrap shrink-0 disabled:opacity-50"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
          ပြန်လည်ဖတ်ရှုရန်
        </button>
      </div>

      {/* Filter bar + language segmented control */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-3">
        <div className="relative flex-1">
          <Search className="w-4 h-4 text-slate-400 dark:text-[#7E7A72] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="search"
            value={filter}
            onChange={(e) => setFilter(e.target.value)}
            placeholder="ဆရာတော်အမည်ဖြင့် စစ်ထုတ်ရန် (မြန်မာ / English)..."
            className="w-full h-11 pl-10 pr-4 rounded-xl glass-panel text-sm text-slate-900 dark:text-[#F2EFE9] placeholder:text-slate-400 dark:placeholder:text-[#7E7A72] focus:outline-none focus:ring-2 focus:ring-[#D9A14A]/60"
          />
        </div>

        <div className="inline-flex items-center p-1 rounded-xl bg-slate-900/[0.06] dark:bg-white/[0.06] self-start sm:self-auto shrink-0">
          {(
            [
              { id: 'all', label: 'အားလုံး' },
              { id: 'my', label: 'မြန်မာ' },
              { id: 'en', label: 'English' },
            ] as const
          ).map((tab) => (
            <button
              key={tab.id}
              type="button"
              onClick={() => setLangFilter(tab.id)}
              className={`px-3.5 py-2 rounded-lg text-xs font-medium transition-colors whitespace-nowrap ${
                langFilter === tab.id
                  ? 'bg-white dark:bg-[#D9A14A] text-slate-900 dark:text-[#0B0E12] shadow-sm'
                  : 'text-slate-600 dark:text-[#B9B4AA] hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>
      </div>

      {errors.length > 0 && (
        <div className="rounded-xl bg-amber-500/10 border border-amber-500/25 p-3.5 text-xs text-amber-800 dark:text-amber-300 space-y-1">
          {errors.map((err) => (
            <p key={err.sourceId}>
              {err.sourceName}: {err.message}
            </p>
          ))}
        </div>
      )}

      {fatalError ? (
        <div className="glass-panel rounded-2xl p-8 text-center space-y-3">
          <AlertCircle className="w-7 h-7 text-red-500 mx-auto" />
          <p className="text-sm text-slate-800 dark:text-[#E2DDD4]">{fatalError}</p>
          <button
            type="button"
            onClick={() => load(true)}
            className="px-4 py-2 rounded-xl bg-[#D9A14A] text-[#0B0E12] text-xs font-semibold hover:bg-[#E5B363] transition-colors"
          >
            ထပ်မံကြိုးစားရန်
          </button>
        </div>
      ) : loading && entries.length === 0 ? (
        <div className="glass-panel rounded-2xl p-12 flex flex-col items-center justify-center gap-3 text-slate-500 dark:text-[#9E9A90]">
          <Loader2 className="w-6 h-6 animate-spin text-[#D9A14A]" />
          <p className="text-sm">မူရင်း Directory စာမျက်နှာများကို ဖတ်ရှုနေပါသည်...</p>
        </div>
      ) : visibleEntries.length === 0 ? (
        <div className="glass-panel rounded-2xl p-10 text-center text-sm text-slate-500 dark:text-[#9E9A90]">
          ကိုက်ညီသော ဆရာတော်စာရင်း မတွေ့ရှိပါ။
        </div>
      ) : (
        <>
          <p className="text-xs text-slate-500 dark:text-[#8E8980] font-mono-tabular">
            စုစုပေါင်း {visibleEntries.length} စာမျက်နှာ
          </p>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {visibleEntries.map((entry) => (
              <div
                key={entry.id}
                className="glass-panel rounded-2xl p-4 flex items-center justify-between gap-3 hover:border-[#D9A14A]/40 transition-colors"
              >
                <button
                  type="button"
                  onClick={() => onBrowseEntry(entry)}
                  className="min-w-0 flex-1 text-left focus-visible:outline-none"
                >
                  <p className="text-[15px] font-semibold text-slate-900 dark:text-[#F2EFE9] leading-snug break-words">
                    {entry.name}
                  </p>
                  <div className="mt-1 flex flex-wrap items-center gap-x-2 text-xs text-slate-500 dark:text-[#8E8980]">
                    <span className="truncate max-w-[28ch]">{entry.englishSlug}</span>
                    <span aria-hidden="true">·</span>
                    <span>{entry.language === 'my' ? 'Myanmar' : 'English'}</span>
                  </div>
                </button>
                <div className="flex items-center shrink-0">
                  <a
                    href={isSafeHttpUrl(entry.pageUrl) ? entry.pageUrl : '#'}
                    target="_blank"
                    rel="noopener noreferrer"
                    aria-label="မူရင်း Website ဖွင့်ရန်"
                    className="w-10 h-10 rounded-xl flex items-center justify-center text-slate-400 dark:text-[#7E7A72] hover:text-slate-900 dark:hover:text-white transition-colors"
                  >
                    <ExternalLink className="w-4 h-4" />
                  </a>
                  <button
                    type="button"
                    onClick={() => onBrowseEntry(entry)}
                    aria-label={`${entry.name} တရားတော်များ ကြည့်ရန်`}
                    className="w-10 h-10 rounded-xl flex items-center justify-center text-slate-500 dark:text-[#9E9A90] hover:text-[#D9A14A] transition-colors"
                  >
                    <ChevronRight className="w-4 h-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        </>
      )}
    </section>
  );
}
