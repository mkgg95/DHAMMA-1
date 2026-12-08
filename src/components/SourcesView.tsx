import { useState } from 'react';
import {
  CheckCircle2,
  ExternalLink,
  Loader2,
  Moon,
  RefreshCw,
  Sun,
  Trash2,
  XCircle,
} from 'lucide-react';
import { checkSourceConnectivity } from '../services/dhammaApi';
import type { SourceDescriptor } from '../types/dhamma';
import { isSafeHttpUrl } from '../utils/format';

interface SourceCheckState {
  loading: boolean;
  reachable?: boolean;
  directoryCount?: number;
  durationMs?: number;
  error?: string | null;
}

interface SourcesViewProps {
  sources: SourceDescriptor[];
  enabledSourceIds: string[];
  onToggleSource: (sourceId: string) => void;
  searchHistoryCount: number;
  onClearSearchHistory: () => void;
  theme: 'dark' | 'light';
  onToggleTheme: () => void;
}

export function SourcesView({
  sources,
  enabledSourceIds,
  onToggleSource,
  searchHistoryCount,
  onClearSearchHistory,
  theme,
  onToggleTheme,
}: SourcesViewProps) {
  const [checks, setChecks] = useState<Record<string, SourceCheckState>>({});

  const runCheck = async (sourceId: string) => {
    setChecks((prev) => ({ ...prev, [sourceId]: { loading: true } }));
    try {
      const res = await checkSourceConnectivity(sourceId);
      setChecks((prev) => ({
        ...prev,
        [sourceId]: {
          loading: false,
          reachable: res.reachable,
          directoryCount: res.directoryCount,
          durationMs: res.durationMs,
          error: res.error,
        },
      }));
    } catch (err: unknown) {
      const e = err as { message?: string };
      setChecks((prev) => ({
        ...prev,
        [sourceId]: {
          loading: false,
          reachable: false,
          error: e?.message || 'ချိတ်ဆက်မှု စစ်ဆေး၍ မရပါ',
        },
      }));
    }
  };

  return (
    <section className="space-y-6">
      <div>
        <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-slate-900 dark:text-[#F2EFE9]">
          Website Sources နှင့် ဆက်တင်များ
        </h1>
        <p className="mt-1.5 text-sm text-slate-600 dark:text-[#9E9A90]">
          Website တစ်ခုချင်းစီကို သီးခြား Source Adapter နှင့် HTML Parser ဖြင့် ချိတ်ဆက်ထားပါသည်။ Source တစ်ခု ချိတ်ဆက်မရပါက အခြား Source များဖြင့် ဆက်လက်ရှာဖွေနိုင်ပါသည်။
        </p>
      </div>

      {/* Multi-Website Source Adapters */}
      <div className="space-y-3">
        {sources.map((src) => {
          const isEnabled = enabledSourceIds.includes(src.id);
          const check = checks[src.id];

          return (
            <div key={src.id} className="glass-panel rounded-2xl p-5 space-y-3">
              <div className="flex items-start justify-between gap-4">
                <div className="min-w-0">
                  <h2 className="text-base font-semibold text-slate-900 dark:text-[#F2EFE9]">
                    {src.name}
                  </h2>
                  <p className="mt-1 text-sm text-slate-600 dark:text-[#9E9A90] leading-relaxed">
                    {src.description}
                  </p>
                </div>

                {src.configured ? (
                  <button
                    type="button"
                    role="switch"
                    aria-checked={isEnabled}
                    onClick={() => onToggleSource(src.id)}
                    className={`shrink-0 px-3.5 h-10 rounded-xl text-xs font-medium transition-colors whitespace-nowrap ${
                      isEnabled
                        ? 'bg-[#D9A14A] text-[#0B0E12]'
                        : 'bg-slate-900/[0.07] dark:bg-white/[0.08] text-slate-600 dark:text-[#9E9A90]'
                    }`}
                  >
                    {isEnabled ? 'ဖွင့်ထားသည်' : 'ပိတ်ထားသည်'}
                  </button>
                ) : (
                  <span className="shrink-0 text-xs text-slate-400 dark:text-[#7E7A72] pt-1">
                    Standby Slot
                  </span>
                )}
              </div>

              <div className="flex flex-wrap items-center gap-x-2.5 gap-y-1 text-xs text-slate-500 dark:text-[#8E8980]">
                <span className="font-mono-tabular">{src.adapterClass}</span>
                <span aria-hidden="true">·</span>
                <span>{src.searchStrategy}</span>
                {src.directoryUrl && isSafeHttpUrl(src.directoryUrl) && (
                  <>
                    <span aria-hidden="true">·</span>
                    <a
                      href={src.directoryUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1 text-[#A06D1F] dark:text-[#E5B363] hover:underline"
                    >
                      မူရင်း Directory ဖွင့်ရန်
                      <ExternalLink className="w-3 h-3" />
                    </a>
                  </>
                )}
              </div>

              {src.configured && (
                <div className="pt-2 border-t border-slate-900/[0.06] dark:border-white/[0.07] flex flex-wrap items-center justify-between gap-3">
                  <button
                    type="button"
                    onClick={() => runCheck(src.id)}
                    disabled={check?.loading}
                    className="inline-flex items-center gap-2 px-3 py-1.5 rounded-lg bg-slate-900/[0.05] dark:bg-white/[0.06] hover:bg-slate-900/[0.09] dark:hover:bg-white/[0.1] text-xs font-medium text-slate-700 dark:text-[#E2DDD4] transition-colors disabled:opacity-50"
                  >
                    {check?.loading ? (
                      <Loader2 className="w-3.5 h-3.5 animate-spin" />
                    ) : (
                      <RefreshCw className="w-3.5 h-3.5" />
                    )}
                    တိုက်ရိုက်ချိတ်ဆက်မှု စစ်ဆေးရန်
                  </button>

                  {check && !check.loading && (
                    <div className="inline-flex items-center gap-1.5 text-xs">
                      {check.reachable ? (
                        <>
                          <CheckCircle2 className="w-4 h-4 text-emerald-500 shrink-0" />
                          <span className="text-emerald-700 dark:text-emerald-400 font-mono-tabular">
                            အောင်မြင် ({check.directoryCount} စာမျက်နှာ · {check.durationMs}ms)
                          </span>
                        </>
                      ) : (
                        <>
                          <XCircle className="w-4 h-4 text-red-500 shrink-0" />
                          <span className="text-red-600 dark:text-red-400">
                            {check.error || 'ချိတ်ဆက်မရပါ'}
                          </span>
                        </>
                      )}
                    </div>
                  )}
                </div>
              )}
            </div>
          );
        })}
      </div>

      {/* Preferences & Privacy */}
      <div className="glass-panel rounded-2xl divide-y divide-slate-900/[0.06] dark:divide-white/[0.07]">
        <div className="p-5 flex items-center justify-between gap-4">
          <div>
            <p className="text-sm font-semibold text-slate-900 dark:text-[#F2EFE9]">
              အရောင်ပုံစံ (Appearance)
            </p>
            <p className="text-xs text-slate-500 dark:text-[#8E8980] mt-0.5">
              {theme === 'dark' ? 'Obsidian Liquid Glass (Dark)' : 'Alabaster Liquid Glass (Light)'}
            </p>
          </div>
          <button
            type="button"
            onClick={onToggleTheme}
            className="inline-flex items-center gap-2 px-4 h-10 rounded-xl bg-slate-900/[0.06] dark:bg-white/[0.08] text-xs font-medium text-slate-800 dark:text-[#E2DDD4] hover:border-[#D9A14A]/40 transition-colors"
          >
            {theme === 'dark' ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
            {theme === 'dark' ? 'Light Mode' : 'Dark Mode'}
          </button>
        </div>

        <div className="p-5 flex items-center justify-between gap-4">
          <div>
            <p className="text-sm font-semibold text-slate-900 dark:text-[#F2EFE9]">
              ရှာဖွေမှုမှတ်တမ်း (Search History)
            </p>
            <p className="text-xs text-slate-500 dark:text-[#8E8980] mt-0.5 font-mono-tabular">
              သိမ်းဆည်းထားသော Keyword {searchHistoryCount} ခု (Browser အတွင်း၌သာ သိမ်းထားသည်)
            </p>
          </div>
          <button
            type="button"
            onClick={onClearSearchHistory}
            disabled={searchHistoryCount === 0}
            className="inline-flex items-center gap-2 px-4 h-10 rounded-xl bg-slate-900/[0.06] dark:bg-white/[0.08] text-xs font-medium text-slate-700 dark:text-[#E2DDD4] hover:text-red-500 transition-colors disabled:opacity-40"
          >
            <Trash2 className="w-4 h-4" />
            ဖျက်ရန်
          </button>
        </div>

        <div className="p-5 text-xs text-slate-500 dark:text-[#8E8980] leading-relaxed">
          မူပိုင်ခွင့်နှင့် တာဝန်ယူမှု: Dhamma Audio Pro သည် မည်သည့် Audio ဖိုင်ကိုမျှ မိမိ Server ပေါ်သို့ ကူးယူသိမ်းဆည်းခြင်း (Re-hosting) မပြုလုပ်ပါ။ မူရင်း Website ၏ HTML Directory ကို polite rate limit ဖြင့်သာ ဖတ်ရှုပြီး Audio များကို မူရင်း HTTPS Server မှ တိုက်ရိုက် Stream ဖွင့်ပေးပါသည်။
        </div>
      </div>
    </section>
  );
}
