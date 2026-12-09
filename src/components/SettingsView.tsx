import { useEffect, useState } from 'react';
import {
  ArrowLeft,
  Bell,
  ChevronRight,
  Download,
  ExternalLink,
  HardDrive,
  Headphones,
  Heart,
  Info,
  LogOut,
  MessageCircle,
  Moon,
  Share2,
  ShieldCheck,
  Trash2,
} from 'lucide-react';
import { APP_IMAGES } from '../lib/mediaAssets';
import type { LibraryStats, UserAppSettings } from '../types/app';
import { formatBytes } from '../utils/format';
import {
  SacredCloseIcon,
  SacredDownloadIcon,
  SacredSpeedIcon,
  SacredVolumeIcon,
} from './SacredIcons';

// Dedicated developer contact target — opened via button action only, never shown as text.
const DEVELOPER_FACEBOOK_URL = 'https://www.facebook.com/share/1J4Y2i5YDc/link';

interface SettingsViewProps {
  settings: UserAppSettings;
  storageInfo: { usageBytes: number | null; quotaBytes: number | null; lowStorage: boolean };
  downloadCount: number;
  searchHistoryCount: number;
  stats?: LibraryStats | null;
  categoryCount?: number;
  onUpdateSettings: (patch: Partial<UserAppSettings>) => void;
  onClearCache: () => Promise<void>;
  onShareApp: () => void;
  onBack?: () => void;
  onRequestExit?: () => void;
}

export function SettingsView({
  settings,
  storageInfo,
  downloadCount,
  searchHistoryCount,
  stats,
  categoryCount = 8,
  onUpdateSettings,
  onClearCache,
  onShareApp,
  onBack,
  onRequestExit,
}: SettingsViewProps) {
  const [aboutOpen, setAboutOpen] = useState(false);
  const [clearing, setClearing] = useState(false);
  const [clearedNotice, setClearedNotice] = useState(false);

  // Sub-dialog back navigation: Back closes About modal first, returning to Settings
  useEffect(() => {
    if (!aboutOpen) return;
    const onIntercept = (e: Event) => {
      e.preventDefault();
      setAboutOpen(false);
    };
    window.addEventListener('dhamma:back-intercept', onIntercept);
    return () => window.removeEventListener('dhamma:back-intercept', onIntercept);
  }, [aboutOpen]);

  const handleClear = async () => {
    setClearing(true);
    try {
      await onClearCache();
      setClearedNotice(true);
      window.setTimeout(() => setClearedNotice(false), 2400);
    } finally {
      setClearing(false);
    }
  };

  return (
    <section className="space-y-6 max-w-2xl">
      {onBack && (
        <button
          type="button"
          onClick={onBack}
          className="inline-flex items-center gap-1.5 text-xs font-medium text-[#6B5A4A] hover:text-[#8C6423] transition-colors"
        >
          <ArrowLeft className="w-4 h-4" />
          ပင်မသို့ ပြန်သွားရန်
        </button>
      )}
      <div>
        <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-[#2D2218]">
          ဆက်တင်
        </h1>
        <p className="mt-1 text-sm text-[#6B5A4A]">
          အသံဖွင့်စနစ်၊ Download စီမံခန့်ခွဲမှုနှင့် App အချက်အလက်
        </p>
      </div>

      {/* 1. အသံဖွင့်ခြင်းဆိုင်ရာ ဆက်တင် */}
      <div className="space-y-2.5">
        <h2 className="text-xs font-semibold text-[#8C6423] px-1">
          အသံဖွင့်ခြင်းဆိုင်ရာ ဆက်တင်
        </h2>
        <div className="glass-panel rounded-2xl divide-y divide-[#5C442A]/10">
          <div className="p-4 sm:p-5 flex items-center justify-between gap-4">
            <div className="flex items-start gap-3 min-w-0">
              <span className="sacred-icon-badge w-9 h-9 rounded-xl flex items-center justify-center shrink-0">
                <SacredVolumeIcon className="w-[17px] h-[17px]" />
              </span>
              <div className="min-w-0">
                <p className="text-sm font-semibold text-[#2D2218]">အသံအရည်အသွေး</p>
                <p className="text-xs text-[#6B5A4A] mt-0.5">
                  အင်တာနက်မြန်နှုန်းနှင့် ကိုက်ညီသော အသံအရည်အသွေး
                </p>
              </div>
            </div>
            <div className="inline-flex p-1 rounded-xl bg-[#EFE7D8] shrink-0">
              {(['standard', 'high'] as const).map((q) => (
                <button
                  key={q}
                  type="button"
                  onClick={() => onUpdateSettings({ audioQuality: q })}
                  className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-colors ${
                    settings.audioQuality === q
                      ? 'bg-[#AD8037] text-[#FCF9F3] shadow-sm'
                      : 'text-[#6B5A4A] hover:text-[#2D2218]'
                  }`}
                >
                  {q === 'standard' ? 'ပုံမှန်' : 'အမြင့်'}
                </button>
              ))}
            </div>
          </div>

          <div className="p-4 sm:p-5 flex items-center justify-between gap-4">
            <div className="flex items-start gap-3 min-w-0">
              <span className="sacred-icon-badge w-9 h-9 rounded-xl flex items-center justify-center shrink-0">
                <SacredSpeedIcon className="w-[17px] h-[17px]" />
              </span>
              <div className="min-w-0">
                <p className="text-sm font-semibold text-[#2D2218]">မူလအသံဖွင့်နှုန်း</p>
                <p className="text-xs text-[#6B5A4A] mt-0.5">
                  တရားတော်အသစ် စဖွင့်ချိန် အသုံးပြုမည့် အမြန်နှုန်း
                </p>
              </div>
            </div>
            <select
              value={settings.defaultSpeed}
              onChange={(e) => onUpdateSettings({ defaultSpeed: Number(e.target.value) })}
              aria-label="မူလအသံဖွင့်နှုန်း"
              className="h-10 px-3 rounded-xl bg-[#EFE7D8] text-[#2D2218] text-xs font-mono-tabular border border-[#5C442A]/10 focus:outline-none focus:ring-2 focus:ring-[#AD8037]/50 shrink-0"
            >
              {[0.75, 1, 1.25, 1.5, 1.75, 2].map((s) => (
                <option key={s} value={s}>
                  {s}x
                </option>
              ))}
            </select>
          </div>

          <div className="p-4 sm:p-5 flex items-center justify-between gap-4">
            <div className="flex items-start gap-3 min-w-0">
              <span className="sacred-icon-badge w-9 h-9 rounded-xl flex items-center justify-center shrink-0">
                <Bell className="w-4 h-4" strokeWidth={1.75} />
              </span>
              <div className="min-w-0">
                <p className="text-sm font-semibold text-[#2D2218]">
                  အသံဖွင့် အသိပေးချက် (Notification)
                </p>
                <p className="text-xs text-[#6B5A4A] mt-0.5">
                  Notification Bar နှင့် Lock Screen ထိန်းချုပ်မှုများ
                </p>
              </div>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={settings.notificationsEnabled}
              onClick={() =>
                onUpdateSettings({ notificationsEnabled: !settings.notificationsEnabled })
              }
              className={`px-3.5 h-9 rounded-xl text-xs font-medium transition-colors shrink-0 ${
                settings.notificationsEnabled
                  ? 'bg-[#AD8037] text-[#FCF9F3]'
                  : 'bg-[#EFE7D8] text-[#6B5A4A]'
              }`}
            >
              {settings.notificationsEnabled ? 'ဖွင့်ထားသည်' : 'ပိတ်ထားသည်'}
            </button>
          </div>
        </div>
      </div>

      {/* 2. Download & Cache စီမံခန့်ခွဲမှု */}
      <div className="space-y-2.5">
        <h2 className="text-xs font-semibold text-[#8C6423] px-1">
          Download နှင့် သိုလှောင်မှု စီမံခန့်ခွဲမှု
        </h2>
        <div className="glass-panel rounded-2xl divide-y divide-[#5C442A]/10">
          <div className="p-4 sm:p-5 flex items-center justify-between gap-4">
            <div className="flex items-start gap-3 min-w-0">
              <span className="sacred-icon-badge w-9 h-9 rounded-xl flex items-center justify-center shrink-0">
                <SacredDownloadIcon className="w-[17px] h-[17px]" />
              </span>
              <div className="min-w-0">
                <p className="text-sm font-semibold text-[#2D2218]">
                  Wi-Fi ဖြင့်သာ Download လုပ်ရန်
                </p>
                <p className="text-xs text-[#6B5A4A] mt-0.5">
                  မိုဘိုင်းဒေတာ မကုန်စေရန် Wi-Fi ချိတ်မှသာ သိမ်းဆည်းမည်
                </p>
              </div>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={settings.wifiOnlyDownload}
              onClick={() => onUpdateSettings({ wifiOnlyDownload: !settings.wifiOnlyDownload })}
              className={`px-3.5 h-9 rounded-xl text-xs font-medium transition-colors shrink-0 ${
                settings.wifiOnlyDownload
                  ? 'bg-[#AD8037] text-[#FCF9F3]'
                  : 'bg-[#EFE7D8] text-[#6B5A4A]'
              }`}
            >
              {settings.wifiOnlyDownload ? 'ဖွင့်ထားသည်' : 'ပိတ်ထားသည်'}
            </button>
          </div>

          <div className="p-4 sm:p-5 flex items-center justify-between gap-4">
            <div className="flex items-start gap-3 min-w-0">
              <span className="sacred-icon-badge w-9 h-9 rounded-xl flex items-center justify-center shrink-0">
                <Trash2 className="w-4 h-4" strokeWidth={1.75} />
              </span>
              <div className="min-w-0">
                <p className="text-sm font-semibold text-[#2D2218]">Cache ရှင်းလင်းခြင်း</p>
                <p className="text-xs text-[#6B5A4A] mt-0.5 font-mono-tabular">
                  Offline {downloadCount} ဖိုင် · ရှာဖွေမှုမှတ်တမ်း {searchHistoryCount} ခု
                  {storageInfo.usageBytes !== null
                    ? ` · ${formatBytes(storageInfo.usageBytes)}`
                    : ''}
                </p>
                <p className="text-[11px] text-[#8A7866] mt-1">
                  အကြိုက်ဆုံးများ၊ Playlist နှင့် Offline ဖိုင်များကို စက်အတွင်း၌သာ သိမ်းဆည်းထားပါသည်။
                </p>
              </div>
            </div>
            <button
              type="button"
              onClick={() => void handleClear()}
              disabled={clearing}
              className="inline-flex items-center gap-1.5 px-3.5 h-10 rounded-xl bg-[#EFE7D8] text-[#2D2218] text-xs font-medium hover:bg-[#E6DAC5] transition-colors shrink-0 disabled:opacity-50"
            >
              <Trash2 className="w-3.5 h-3.5" strokeWidth={1.75} />
              {clearedNotice ? 'ရှင်းလင်းပြီး' : 'ရှင်းလင်းရန်'}
            </button>
          </div>
        </div>
      </div>

      {/* 3. App အချက်အလက်နှင့် ဆက်သွယ်ရန် */}
      <div className="space-y-2.5">
        <h2 className="text-xs font-semibold text-[#8C6423] px-1">
          App အချက်အလက်နှင့် ဆက်သွယ်ရန်
        </h2>
        <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/14 divide-y divide-[#6E553C]/10 overflow-hidden shadow-[0_2px_12px_-8px_rgba(45,34,24,0.14)]">
          {/* App အကြောင်း */}
          <button
            type="button"
            onClick={() => setAboutOpen(true)}
            className="w-full p-4 sm:p-5 flex items-center justify-between gap-3 text-left hover:bg-[#F5EEE0] active:bg-[#EFE7D8] transition-colors"
          >
            <span className="flex items-center gap-3.5 min-w-0">
              <span className="w-10 h-10 rounded-xl bg-[#EFE7D8] text-[#8B6220] flex items-center justify-center shrink-0">
                <Info className="w-[18px] h-[18px]" strokeWidth={1.9} />
              </span>
              <span className="min-w-0">
                <span className="block text-sm font-semibold text-[#2D2218]">
                  App အကြောင်း (အသေးစိတ်)
                </span>
                <span className="block text-xs text-[#6B5A4A] mt-0.5 truncate">
                  ရည်ရွယ်ချက်၊ လုပ်ဆောင်ချက်များ၊ ကိုယ်ရေးလုံခြုံမှုနှင့် Version 1.0.0
                </span>
              </span>
            </span>
            <ChevronRight className="w-4 h-4 text-[#8C7A68] shrink-0" strokeWidth={2} />
          </button>

          {/* မျှဝေရန် */}
          <button
            type="button"
            onClick={onShareApp}
            className="w-full p-4 sm:p-5 flex items-center justify-between gap-3 text-left hover:bg-[#F5EEE0] active:bg-[#EFE7D8] transition-colors"
          >
            <span className="flex items-center gap-3.5 min-w-0">
              <span className="w-10 h-10 rounded-xl bg-[#EFE7D8] text-[#8B6220] flex items-center justify-center shrink-0">
                <Share2 className="w-[18px] h-[18px]" strokeWidth={1.9} />
              </span>
              <span className="min-w-0">
                <span className="block text-sm font-semibold text-[#2D2218]">
                  DHAMMA AUDIO ကို မျှဝေရန်
                </span>
                <span className="block text-xs text-[#6B5A4A] mt-0.5 truncate">
                  မိတ်ဆွေ၊ မိသားစုများထံ တရားတော် App ကို ဓမ္မဒါန မျှဝေပါ
                </span>
              </span>
            </span>
            <ChevronRight className="w-4 h-4 text-[#8C7A68] shrink-0" strokeWidth={2} />
          </button>

          {/* Developer ကို ဆက်သွယ်ရန် */}
          <a
            href={DEVELOPER_FACEBOOK_URL}
            target="_blank"
            rel="noopener noreferrer"
            draggable={false}
            aria-label="Developer ကို ဆက်သွယ်ရန်"
            className="w-full p-4 sm:p-5 flex items-center justify-between gap-3 text-left bg-[#FAF4E7] hover:bg-[#F2E8D3] active:bg-[#EAE0C8] transition-colors"
          >
            <span className="flex items-center gap-3.5 min-w-0">
              <span className="w-10 h-10 rounded-xl bg-[#AD8037] text-[#FCF9F2] flex items-center justify-center shrink-0 shadow-xs">
                <MessageCircle className="w-[18px] h-[18px]" strokeWidth={1.9} />
              </span>
              <span className="min-w-0">
                <span className="block text-sm font-semibold text-[#2D2218]">
                  Developer ကို ဆက်သွယ်ရန်
                </span>
                <span className="block text-xs text-[#6B5A4A] mt-0.5 truncate">
                  အကြံပြုချက်၊ တရားတော်တောင်းဆိုမှုနှင့် အမှားပြင်ဆင်မှုများအတွက်
                </span>
              </span>
            </span>
            <span className="inline-flex items-center gap-1 px-2.5 h-8 rounded-lg bg-[#AD8037] text-[#FCF9F2] text-[11px] font-semibold shrink-0">
              <span>ဆက်သွယ်</span>
              <ExternalLink className="w-3 h-3" strokeWidth={2.2} />
            </span>
          </a>

          {onRequestExit && (
            <button
              type="button"
              onClick={onRequestExit}
              className="w-full p-4 sm:p-5 flex items-center justify-between gap-3 text-left hover:bg-[#F5EEE0] active:bg-[#EFE7D8] transition-colors"
            >
              <span className="flex items-center gap-3.5 min-w-0">
                <span className="w-10 h-10 rounded-xl bg-[#EFE7D8] text-[#8B6220] flex items-center justify-center shrink-0">
                  <LogOut className="w-[18px] h-[18px]" strokeWidth={1.9} />
                </span>
                <span className="min-w-0">
                  <span className="block text-sm font-semibold text-[#2D2218]">
                    App မှ ထွက်ရန်
                  </span>
                  <span className="block text-xs text-[#6B5A4A] mt-0.5 truncate">
                    DHAMMA AUDIO ကို ပိတ်၍ ထွက်ခွာမည်
                  </span>
                </span>
              </span>
              <ChevronRight className="w-4 h-4 text-[#8C7A68] shrink-0" strokeWidth={2} />
            </button>
          )}
        </div>
      </div>

      {/* Detailed About Modal */}
      {aboutOpen && (
        <div
          className="fixed inset-0 z-50 bg-[#241A11]/55 backdrop-blur-sm flex items-center justify-center p-3.5 sm:p-5"
          onClick={(e) => {
            if (e.target === e.currentTarget) setAboutOpen(false);
          }}
        >
          <div className="glass-elevated max-w-lg w-full max-h-[86dvh] overflow-y-auto rounded-3xl p-5 sm:p-6 space-y-5 text-[#2D2218]">
            {/* Modal Header */}
            <div className="flex items-center justify-between gap-3">
              <div className="flex items-center gap-3.5 min-w-0">
                <span className="w-12 h-12 rounded-2xl overflow-hidden bg-[#F6F1E4] ring-1 ring-[#9F742C]/35 shadow-sm shrink-0">
                  <img
                    src={APP_IMAGES.appIcon}
                    alt="DHAMMA AUDIO"
                    className="w-full h-full object-cover"
                  />
                </span>
                <div className="min-w-0">
                  <div className="flex items-center gap-2 flex-wrap">
                    <h2 className="text-base sm:text-lg font-bold text-[#2D2218] leading-tight">
                      DHAMMA AUDIO
                    </h2>
                    <span className="font-mono-tabular text-[10.5px] font-semibold px-2 py-0.5 rounded-md bg-[#EFE7D8] text-[#8B6220] border border-[#AD8037]/25">
                      v1.0.0
                    </span>
                  </div>
                  <p className="text-xs text-[#8C6423] mt-0.5">
                    မြန်မာဗုဒ္ဓဘာသာ တရားတော် အသံစုစည်းမှု
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setAboutOpen(false)}
                aria-label="ပိတ်ရန်"
                className="w-9 h-9 rounded-xl flex items-center justify-center text-[#6B5A4A] hover:bg-[#EFE7D8] shrink-0"
              >
                <SacredCloseIcon className="w-4 h-4" />
              </button>
            </div>

            {/* 1. ရည်ရွယ်ချက် */}
            <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 p-4 space-y-1.5">
              <h3 className="text-xs font-bold text-[#8C6423]">ရည်ရွယ်ချက်</h3>
              <p className="text-xs text-[#4E3F32] leading-[1.7]">
                <strong>DHAMMA AUDIO</strong> သည် ပြည်တွင်းပြည်ပရှိ ဗုဒ္ဓဘာသာဝင်များအနေဖြင့် မြန်မာဆရာတော်ကြီးများ ဟောကြားတော်မူခဲ့သော တရားတော်များ၊ ပရိတ်တော်များ၊ ပဋ္ဌာန်းတရားတော်များနှင့် ဝိပဿနာ ရှုမှတ်နည်းများကို အချိန်မရွေး၊ နေရာမရွေး အေးချမ်းတည်ငြိမ်စွာ နာယူနိုင်ရန် ဓမ္မဒါနအဖြစ် တည်ဆောက်ထားသော Audio Library Application ဖြစ်ပါသည်။
              </p>
            </div>

            {/* 2. အဓိက လုပ်ဆောင်ချက်များ */}
            <div className="space-y-2.5">
              <h3 className="text-xs font-bold text-[#8C6423] px-0.5">
                အဓိက လုပ်ဆောင်ချက်များ
              </h3>
              <div className="grid grid-cols-1 gap-2">
                {[
                  {
                    icon: Headphones,
                    title:
                      stats && stats.totalAudios > 0
                        ? `ဆရာတော် ${stats.totalSayadaws.toLocaleString('en-US')} ပါး · တရားတော် ${stats.totalAudios.toLocaleString('en-US')} ပုဒ် · ကဏ္ဍ ${categoryCount} ခု`
                        : `ကဏ္ဍ ${categoryCount} ခု နှင့် Offline တရားတော် ${downloadCount.toLocaleString('en-US')} ဖိုင်`,
                    desc: 'ဆရာတော်ကြီးများအလိုက်၊ ခေါင်းစဉ်အလိုက်နှင့် မြန်မာ / English နှစ်ဘာသာဖြင့် လွယ်ကူမြန်ဆန်စွာ ရှာဖွေနာယူနိုင်ပါသည်။',
                  },
                  {
                    icon: Download,
                    title: `Offline Download (သိမ်းဆည်းပြီး ${downloadCount.toLocaleString('en-US')} ဖိုင်)`,
                    desc: 'တရားတော်များကို တစ်ပုဒ်ချင်းဖြစ်စေ၊ အားလုံးဖြစ်စေ ဒေါင်းလုဒ်လုပ်၍ အင်တာနက်ပိတ်ထားချိန်တွင်ပင် ပြန်လည်နာယူနိုင်ပါသည်။',
                  },
                  {
                    icon: Moon,
                    title: 'Background Playback, Sleep Timer နှင့် Speed',
                    desc: 'ဖုန်းမျက်နှာပြင် ပိတ်ထားချိန်တွင် ဆက်လက်ဖွင့်နိုင်ပြီး Lock Screen မှ ထိန်းချုပ်ခြင်း၊ အိပ်ချိန်သတ်မှတ်ခြင်း (Sleep Timer)၊ အမြန်နှုန်း 0.5x–2x နှင့် Shuffle/Repeat တို့ ပါဝင်ပါသည်။',
                  },
                  {
                    icon: Heart,
                    title: 'အကြိုက်ဆုံးနှင့် ကိုယ်ပိုင် Playlist',
                    desc: 'နှစ်သက်ရာ ဆရာတော်များနှင့် တရားတော်များကို သိမ်းဆည်းခြင်း၊ ကိုယ်ပိုင် Playlist ဖန်တီးခြင်းနှင့် နားထောင်လက်စနေရာမှ ဆက်ဖွင့်ခြင်းများ လုပ်ဆောင်နိုင်ပါသည်။',
                  },
                ].map((item) => {
                  const Icon = item.icon;
                  return (
                    <div
                      key={item.title}
                      className="rounded-xl bg-[#FCF9F2] border border-[#6E553C]/10 p-3 flex items-start gap-3"
                    >
                      <span className="w-8 h-8 rounded-lg bg-[#EFE7D8] text-[#8B6220] flex items-center justify-center shrink-0 mt-0.5">
                        <Icon className="w-4 h-4" strokeWidth={1.9} />
                      </span>
                      <div className="min-w-0">
                        <p className="text-xs font-semibold text-[#2D2218] leading-snug">
                          {item.title}
                        </p>
                        <p className="text-[11.5px] text-[#6B5A4A] leading-[1.6] mt-0.5">
                          {item.desc}
                        </p>
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>

            {/* 3. Privacy & Offline Storage */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 p-3.5 space-y-1">
                <div className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#2D2218]">
                  <ShieldCheck className="w-4 h-4 text-[#8B6220]" strokeWidth={1.9} />
                  <span>ကိုယ်ရေးလုံခြုံမှု (Privacy)</span>
                </div>
                <p className="text-[11.5px] text-[#6B5A4A] leading-[1.6]">
                  Login / Register လုံးဝမလိုအပ်ပါ။ ကိုယ်ရေးအချက်အလက် စုဆောင်းခြင်းမရှိဘဲ အကြိုက်ဆုံးနှင့် Playlist အားလုံးကို သင့်စက်ထဲတွင်သာ သိမ်းဆည်းပါသည်။
                </p>
              </div>
              <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 p-3.5 space-y-1">
                <div className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#2D2218]">
                  <HardDrive className="w-4 h-4 text-[#8B6220]" strokeWidth={1.9} />
                  <span>Offline Storage မှတ်ချက်</span>
                </div>
                <p className="text-[11.5px] text-[#6B5A4A] leading-[1.6]">
                  Web/PWA တွင် IndexedDB Persistent Storage ဖြင့် သိမ်းဆည်းပြီး Android App ၏ သိုလှောင်မှုနှင့် သီးခြားစီဖြစ်ပါသည်။
                </p>
              </div>
            </div>

            {/* Metadata + Quick Contact Footer */}
            <div className="pt-2 border-t border-[#6E553C]/12 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2 text-[11px] text-[#7A6855] font-mono-tabular">
                <span>Version 1.0.0 · PWA / Standalone</span>
                <span>Myanmar Unicode</span>
              </div>
              <div className="flex items-center gap-2">
                <a
                  href={DEVELOPER_FACEBOOK_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                  draggable={false}
                  className="flex-1 h-10 px-4 rounded-xl bg-[#AD8037] text-[#FCF9F2] text-xs font-semibold hover:bg-[#996F2D] transition-colors inline-flex items-center justify-center gap-1.5"
                >
                  <MessageCircle className="w-3.5 h-3.5" strokeWidth={2} />
                  <span>Developer ကို ဆက်သွယ်ရန်</span>
                  <ExternalLink className="w-3 h-3 opacity-80" strokeWidth={2} />
                </a>
                <button
                  type="button"
                  onClick={() => setAboutOpen(false)}
                  className="h-10 px-4 rounded-xl bg-[#EFE7D8] text-[#2D2218] text-xs font-semibold hover:bg-[#E4D7BE] transition-colors shrink-0"
                >
                  ပိတ်ရန်
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
