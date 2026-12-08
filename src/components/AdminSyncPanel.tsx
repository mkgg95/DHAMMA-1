import { useCallback, useEffect, useState } from 'react';
import {
  Activity,
  CheckCircle2,
  Database,
  Loader2,
  RefreshCw,
  ShieldAlert,
  ShieldCheck,
} from 'lucide-react';
import {
  fetchAdminSyncStatus,
  runAdminBrokenAudioCheck,
  triggerAdminSync,
} from '../services/libraryApi';
import type { LibraryStats, SourceRecord } from '../types/app';
import { formatBytes } from '../utils/format';

interface BrokenCheckRow {
  id: string;
  title: string;
  sayadawName: string;
  status: number | null;
  playable: boolean;
  contentType: string | null;
  contentLength: number | null;
}

interface AdminSyncPanelProps {
  onSynced?: () => void;
}

export function AdminSyncPanel({ onSynced }: AdminSyncPanelProps) {
  const [stats, setStats] = useState<LibraryStats | null>(null);
  const [sources, setSources] = useState<SourceRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [syncMsg, setSyncMsg] = useState<string | null>(null);
  const [errMsg, setErrMsg] = useState<string | null>(null);
  const [checkingBroken, setCheckingBroken] = useState(false);
  const [brokenReport, setBrokenReport] = useState<{
    checked: number;
    playable: number;
    broken: number;
    results: BrokenCheckRow[];
  } | null>(null);

  const loadStatus = useCallback(async () => {
    setErrMsg(null);
    try {
      const data = await fetchAdminSyncStatus();
      setStats(data.stats);
      setSources(data.sources);
    } catch {
      setErrMsg('Server Sync Status ရယူရာတွင် အခက်အခဲရှိပါသည်။ Verified Admin အကောင့်ဖြစ်ကြောင်း စစ်ဆေးပါ။');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadStatus();
  }, [loadStatus]);

  // Poll every 2.5s while a background sync is active
  useEffect(() => {
    if (!stats?.syncInProgress) return;
    const id = window.setInterval(() => {
      void loadStatus().then(() => {
        onSynced?.();
      });
    }, 2500);
    return () => window.clearInterval(id);
  }, [stats?.syncInProgress, loadStatus, onSynced]);

  const handleTriggerSync = async (maxPages: number, forceRefresh = false) => {
    setErrMsg(null);
    setSyncMsg(null);
    try {
      const res = await triggerAdminSync({
        maxPages,
        onlyUnindexed: !forceRefresh,
        forceRefresh,
      });
      setStats(res.stats);
      setSyncMsg(res.message);
      window.setTimeout(() => void loadStatus(), 1200);
    } catch {
      setErrMsg('Sync စတင်ရာတွင် မအောင်မြင်ပါ။');
    }
  };

  const handleCheckBroken = async () => {
    setCheckingBroken(true);
    setErrMsg(null);
    try {
      const report = await runAdminBrokenAudioCheck(20);
      setBrokenReport(report);
      await loadStatus();
    } catch {
      setErrMsg('Broken Audio URL စစ်ဆေးမှု မအောင်မြင်ပါ။');
    } finally {
      setCheckingBroken(false);
    }
  };

  if (loading && !stats) {
    return (
      <div className="glass-panel rounded-2xl p-10 flex items-center justify-center gap-2 text-xs text-slate-400">
        <Loader2 className="w-4 h-4 animate-spin text-[#D9A14A]" />
        Sync Status စစ်ဆေးနေပါသည်...
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {syncMsg && (
        <div className="rounded-xl bg-emerald-500/12 border border-emerald-500/30 px-4 py-3 text-xs text-emerald-700 dark:text-emerald-300 flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4 shrink-0" />
          <span>{syncMsg}</span>
        </div>
      )}
      {errMsg && (
        <div className="rounded-xl bg-red-500/12 border border-red-500/30 px-4 py-3 text-xs text-red-700 dark:text-red-300">
          {errMsg}
        </div>
      )}

      {/* Honest Live Content & Duplicate Metrics */}
      {stats && (
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-3">
          <div className="glass-panel rounded-2xl p-4">
            <p className="text-[11px] text-slate-500 dark:text-[#9E9A90]">စာရင်းသွင်းပြီး တရားတော်</p>
            <p className="text-2xl font-semibold font-mono-tabular text-[#A06D1F] dark:text-[#ECC278] mt-1">
              {stats.totalAudios.toLocaleString('en-US')}
            </p>
            <p className="text-[11px] text-slate-500 dark:text-[#8E8980] mt-0.5 font-mono-tabular">
              Duplicates ဖယ်ရှားပြီး: {stats.duplicatesSkipped.toLocaleString('en-US')}
            </p>
          </div>
          <div className="glass-panel rounded-2xl p-4">
            <p className="text-[11px] text-slate-500 dark:text-[#9E9A90]">ဆရာတော် Profile</p>
            <p className="text-2xl font-semibold font-mono-tabular mt-1">
              {stats.indexedSayadaws} / {stats.totalSayadaws}
            </p>
            <p className="text-[11px] text-slate-500 dark:text-[#8E8980] mt-0.5 font-mono-tabular">
              ဓာတ်ပုံရရှိပြီး: {stats.sayadawsWithPhotos} ပါး
            </p>
          </div>
          <div className="glass-panel rounded-2xl p-4">
            <p className="text-[11px] text-slate-500 dark:text-[#9E9A90]">စစ်ဆေးပြီး အသံဖိုင်</p>
            <p className="text-2xl font-semibold font-mono-tabular text-emerald-500 mt-1">
              {stats.verifiedPlayableCount.toLocaleString('en-US')}
            </p>
            <p className="text-[11px] text-slate-500 dark:text-[#8E8980] mt-0.5 font-mono-tabular">
              Broken: {stats.brokenCount}
            </p>
          </div>
          <div className="glass-panel rounded-2xl p-4">
            <p className="text-[11px] text-slate-500 dark:text-[#9E9A90]">နောက်ဆုံး Sync</p>
            <p className="text-sm font-semibold font-mono-tabular mt-2">
              {stats.lastSyncAt
                ? new Date(stats.lastSyncAt).toLocaleString('en-GB', {
                    month: 'short',
                    day: 'numeric',
                    hour: '2-digit',
                    minute: '2-digit',
                  })
                : 'မရှိသေးပါ'}
            </p>
            <p className="text-[11px] text-slate-500 dark:text-[#8E8980] mt-1">
              {stats.syncInProgress
                ? `Syncing ${stats.syncCompletedCount}/${stats.syncTargetTotal}...`
                : 'အဆင်သင့်'}
            </p>
          </div>
        </div>
      )}

      {/* Sync Controls */}
      <div className="glass-panel rounded-2xl p-5 space-y-4">
        <div className="flex items-center gap-2">
          <Database className="w-4 h-4 text-[#D9A14A]" />
          <h2 className="text-sm font-semibold">Incremental Content Sync & Duplicate Guard</h2>
        </div>
        <p className="text-xs text-slate-500 dark:text-[#9E9A90] leading-relaxed">
          Sync အသစ်ပြုလုပ်တိုင်း ရှိပြီးသား Data များကို မဖျက်ဘဲ Canonical URL ဖြင့် Duplicate စစ်ဆေးကာ တရားတော်အသစ်များကိုသာ ပေါင်းထည့်ပါသည်။
        </p>

        {stats?.syncInProgress && stats.syncTargetTotal > 0 && (
          <div className="space-y-1.5">
            <div className="flex justify-between text-xs font-mono-tabular text-[#E5B363]">
              <span>Background Sync လုပ်ဆောင်နေပါသည်...</span>
              <span>
                {stats.syncCompletedCount} / {stats.syncTargetTotal}
              </span>
            </div>
            <div className="h-2 rounded-full bg-slate-900/10 dark:bg-white/10 overflow-hidden">
              <div
                className="h-full bg-[#D9A14A] transition-all duration-300"
                style={{
                  width: `${Math.min(
                    100,
                    Math.round((stats.syncCompletedCount / stats.syncTargetTotal) * 100)
                  )}%`,
                }}
              />
            </div>
          </div>
        )}

        <div className="flex flex-wrap gap-2.5">
          <button
            type="button"
            disabled={stats?.syncInProgress}
            onClick={() => void handleTriggerSync(35, false)}
            className="inline-flex items-center gap-2 px-4 h-10 rounded-xl bg-[#D9A14A] text-[#0B0E12] text-xs font-semibold hover:bg-[#E5B363] disabled:opacity-50"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${stats?.syncInProgress ? 'animate-spin' : ''}`} />
            နောက်ထပ် ၃၅ ပါး Sync လုပ်ရန်
          </button>
          <button
            type="button"
            disabled={stats?.syncInProgress}
            onClick={() => void handleTriggerSync(150, false)}
            className="inline-flex items-center gap-2 px-4 h-10 rounded-xl bg-slate-900/[0.06] dark:bg-white/[0.08] text-xs font-medium hover:text-[#D9A14A] disabled:opacity-50"
          >
            ကျန်ဆရာတော်အားလုံး Sync လုပ်ရန်
          </button>
          <button
            type="button"
            onClick={() => void loadStatus()}
            className="inline-flex items-center gap-2 px-3.5 h-10 rounded-xl bg-slate-900/[0.06] dark:bg-white/[0.08] text-xs font-medium"
          >
            Status ပြန်စစ်ရန်
          </button>
        </div>
      </div>

      {/* Registered Source Adapters */}
      <div className="glass-panel rounded-2xl divide-y divide-slate-900/[0.06] dark:divide-white/[0.07]">
        <div className="p-4 sm:px-5 flex items-center justify-between">
          <h2 className="text-sm font-semibold">Registered Source Adapters</h2>
          <span className="text-[11px] font-mono-tabular text-slate-500 dark:text-[#8E8980]">
            {sources.length} sources
          </span>
        </div>
        {sources.map((src) => (
          <div key={src.id} className="p-4 sm:px-5 flex flex-col sm:flex-row sm:items-center justify-between gap-2">
            <div className="min-w-0">
              <p className="text-sm font-medium flex items-center gap-1.5">
                {src.permissionStatus === 'authorized' ? (
                  <ShieldCheck className="w-4 h-4 text-emerald-500 shrink-0" />
                ) : (
                  <ShieldAlert className="w-4 h-4 text-slate-400 shrink-0" />
                )}
                <span className="truncate">{src.name}</span>
              </p>
              <p className="text-xs text-slate-500 dark:text-[#8E8980] mt-0.5">{src.notes}</p>
            </div>
            <div className="text-xs font-mono-tabular text-slate-500 dark:text-[#9E9A90] shrink-0">
              {src.sayadawCount} ပါး · {src.audioCount.toLocaleString('en-US')} ပုဒ် ·{' '}
              {src.streamingAllowed ? 'Stream OK' : 'Pending'} ·{' '}
              {src.downloadAllowed ? 'DL OK' : 'Locked'}
            </div>
          </div>
        ))}
      </div>

      {/* Broken Audio URL Checker */}
      <div className="glass-panel rounded-2xl p-5 space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <h2 className="text-sm font-semibold flex items-center gap-2">
              <Activity className="w-4 h-4 text-[#D9A14A]" />
              Broken Audio URL Checker (Live HEAD Test)
            </h2>
            <p className="text-xs text-slate-500 dark:text-[#9E9A90] mt-0.5">
              ဆရာတော်အသီးသီး၏ အသံဖိုင် ၂၀ ပုဒ်ကို HTTP HEAD ဖြင့် အမှန်တကယ် ဖွင့်နိုင်/မနိုင် စစ်ဆေးပါသည်။
            </p>
          </div>
          <button
            type="button"
            disabled={checkingBroken}
            onClick={() => void handleCheckBroken()}
            className="inline-flex items-center gap-2 px-4 h-10 rounded-xl bg-slate-900/[0.07] dark:bg-white/[0.09] text-xs font-semibold hover:text-[#D9A14A] disabled:opacity-50 shrink-0"
          >
            {checkingBroken ? (
              <Loader2 className="w-3.5 h-3.5 animate-spin" />
            ) : (
              <Activity className="w-3.5 h-3.5" />
            )}
            {checkingBroken ? 'စစ်ဆေးနေသည်...' : 'တရား ၂၀ ပုဒ် စစ်ဆေးရန်'}
          </button>
        </div>

        {brokenReport && (
          <div className="space-y-3">
            <p className="text-xs font-mono-tabular text-slate-600 dark:text-[#CFCAC0]">
              စစ်ဆေးပြီး: {brokenReport.checked} · Playable:{' '}
              <span className="text-emerald-500 font-semibold">{brokenReport.playable}</span> · Broken:{' '}
              <span className="text-red-400 font-semibold">{brokenReport.broken}</span>
            </p>
            <div className="max-h-72 overflow-y-auto divide-y divide-slate-900/[0.06] dark:divide-white/[0.07] rounded-xl border border-slate-900/[0.08] dark:border-white/[0.08]">
              {brokenReport.results.map((r) => (
                <div key={r.id} className="px-3.5 py-2.5 flex items-center justify-between gap-3 text-xs">
                  <div className="min-w-0">
                    <p className="font-medium truncate">{r.title}</p>
                    <p className="text-[11px] text-slate-500 dark:text-[#8E8980] truncate">
                      {r.sayadawName}
                    </p>
                  </div>
                  <span
                    className={`font-mono-tabular text-[11px] shrink-0 ${
                      r.playable ? 'text-emerald-500' : 'text-red-400'
                    }`}
                  >
                    {r.playable
                      ? `HTTP ${r.status}${r.contentLength ? ` · ${formatBytes(r.contentLength)}` : ''}`
                      : `FAIL (${r.status ?? 'ERR'})`}
                  </span>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
