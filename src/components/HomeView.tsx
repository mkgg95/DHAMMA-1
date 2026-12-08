import {
  Bell,
  BellOff,
  ChevronRight,
  Clock,
  Download,
  Headphones,
  Heart,
  Pause,
  Play,
  Search,
  Share2,
} from 'lucide-react';
import { APP_IMAGES, resolveCoverForCategory } from '../lib/mediaAssets';
import type {
  DhammaAudio,
  DhammaCategory,
  LibraryStats,
  PlaybackProgress,
  Teacher,
} from '../types/app';
import { formatTime } from '../utils/format';
import { CategorySacredIcon } from './SacredIcons';
import { TeacherAvatar } from './TeacherAvatar';

interface HomeViewProps {
  stats: LibraryStats | null;
  heroAudio: DhammaAudio | null;
  featuredSayadaws: Teacher[];
  popularSayadaws: Teacher[];
  categories: DhammaCategory[];
  latestAudios: DhammaAudio[];
  popularAudios: DhammaAudio[];
  recentItems: PlaybackProgress[];
  loading: boolean;
  continueItem: PlaybackProgress | null;
  currentAudioId: string | null;
  isPlaying: boolean;
  favoriteAudioIds: Set<string>;
  notificationsEnabled: boolean;
  onToggleNotifications: () => void;
  onOpenSearch: () => void;
  onSelectCategory: (categoryId: string) => void;
  onSelectTeacher: (teacher: Teacher) => void;
  onViewAllTeachers: () => void;
  onViewAllAudios: () => void;
  canInstallApp?: boolean;
  onInstallApp?: () => void;
  onPlayAudio: (audio: DhammaAudio, queueList: DhammaAudio[], resumeSec?: number) => void;
  onResumeProgress: (item: PlaybackProgress) => void;
  onToggleFavoriteAudio: (audio: DhammaAudio) => void;
  onShareAudio: (audio: DhammaAudio) => void;
}

export function HomeView({
  stats,
  heroAudio,
  featuredSayadaws,
  popularSayadaws,
  categories,
  latestAudios,
  popularAudios,
  recentItems,
  loading,
  continueItem,
  currentAudioId,
  isPlaying,
  favoriteAudioIds,
  notificationsEnabled,
  onToggleNotifications,
  onOpenSearch,
  onSelectCategory,
  onSelectTeacher,
  onViewAllTeachers,
  onViewAllAudios,
  canInstallApp = false,
  onInstallApp,
  onPlayAudio,
  onResumeProgress,
  onToggleFavoriteAudio,
  onShareAudio,
}: HomeViewProps) {
  const greeting = (() => {
    const h = new Date().getHours();
    if (h < 12) return 'မင်္ဂလာနံနက်ခင်းပါ';
    if (h < 17) return 'မင်္ဂလာနေ့လယ်ခင်းပါ';
    return 'မင်္ဂလာညနေခင်းပါ';
  })();

  const formattedAudioCount = stats ? stats.totalAudios.toLocaleString('en-US') : '0';
  const formattedSayadawCount = stats ? stats.totalSayadaws.toLocaleString('en-US') : '0';

  return (
    <div className="space-y-10">
      {/* Greeting Header */}
      <div className="flex items-center justify-between gap-4">
        <div>
          <p className="text-xs font-medium text-[#A06D1F] dark:text-[#E5B363]">{greeting}</p>
          <h1 className="text-2xl sm:text-3xl font-semibold tracking-tight text-slate-900 dark:text-[#F2EFE9] mt-0.5 text-balance">
            တရားတော်များ ငြိမ်းချမ်းစွာ နာယူပါ
          </h1>
          {stats && stats.totalAudios > 0 && (
            <p className="mt-1 text-xs text-slate-500 dark:text-[#9E9A90] font-mono-tabular">
              ဆရာတော် {formattedSayadawCount} ပါး · အသင့်နာယူနိုင်သော တရားတော် {formattedAudioCount} ပုဒ်
              {stats.indexedSayadaws < stats.totalSayadaws
                ? ` · ${stats.indexedSayadaws}/${stats.totalSayadaws} ပါး စာရင်းသွင်းပြီး`
                : ''}
            </p>
          )}
        </div>

        <div className="flex items-center gap-2 shrink-0">
          <button
            type="button"
            onClick={onOpenSearch}
            aria-label="တရားတော် ရှာဖွေရန်"
            className="w-11 h-11 rounded-xl glass-panel flex items-center justify-center text-slate-700 dark:text-[#E2DDD4] hover:border-[#D9A14A]/50 transition-colors"
          >
            <Search className="w-4 h-4" />
          </button>
          <button
            type="button"
            onClick={onToggleNotifications}
            aria-label={notificationsEnabled ? 'အသိပေးချက် ပိတ်ရန်' : 'အသိပေးချက် ဖွင့်ရန်'}
            title={notificationsEnabled ? 'အသိပေးချက် ဖွင့်ထားသည်' : 'အသိပေးချက် ပိတ်ထားသည်'}
            className="w-11 h-11 rounded-xl glass-panel flex items-center justify-center text-slate-700 dark:text-[#E2DDD4] hover:border-[#D9A14A]/50 transition-colors"
          >
            {notificationsEnabled ? (
              <Bell className="w-4 h-4 text-[#D9A14A]" />
            ) : (
              <BellOff className="w-4 h-4" />
            )}
          </button>
        </div>
      </div>

      {/* Hero Featured Banner — Serene living warmth */}
      <section className="relative rounded-3xl overflow-hidden min-h-[268px] sm:min-h-[340px] flex items-end border border-[#5C442A]/15 shadow-[0_22px_50px_-24px_rgba(45,34,24,0.38)] group">
        <img
          src={APP_IMAGES.featuredBanner}
          alt="Myanmar monastery meditation hall at dawn"
          referrerPolicy="no-referrer"
          className="absolute inset-0 w-full h-full object-cover transition-transform duration-[1400ms] ease-out group-hover:scale-[1.03]"
        />
        <div
          aria-hidden="true"
          className="lotus-glow absolute -bottom-16 -right-12 w-72 h-72 rounded-full bg-[#D9A14A]/25 blur-3xl pointer-events-none"
        />
        <div className="absolute inset-0 bg-gradient-to-t from-[#241A11]/92 via-[#241A11]/52 to-[#241A11]/12" />

        <div className="relative z-10 w-full p-6 sm:p-9 flex flex-col sm:flex-row sm:items-end justify-between gap-5">
          <div className="max-w-2xl space-y-2">
            <p className="text-xs font-medium text-[#ECC278] tracking-wide">
              {heroAudio
                ? `အထူးရွေးချယ်ထားသော တရားတော် · ${heroAudio.categoryName}`
                : 'DHAMMA AUDIO'}
            </p>
            <h2 className="text-2xl sm:text-4xl font-semibold text-[#FCF9F3] leading-[1.32] text-balance">
              {heroAudio
                ? heroAudio.title
                : 'မြန်မာဗုဒ္ဓဘာသာ တရားတော် အသံစုစည်းမှု'}
            </h2>
            <p className="text-sm text-[#E8DFD1]">
              {heroAudio
                ? `${heroAudio.teacherName}${heroAudio.durationSec > 0 ? ` · ${formatTime(heroAudio.durationSec)}` : ''} · ${heroAudio.format}`
                : 'ဆရာတော်ကြီးများ၏ တရားတော်အသံဖိုင်များကို App အတွင်း၌သာ တိုက်ရိုက်နာယူနိုင်ပါသည်။'}
            </p>
          </div>

          {heroAudio ? (
            <div className="self-start sm:self-auto flex items-center gap-2.5 shrink-0">
              <button
                type="button"
                onClick={() => onPlayAudio(heroAudio, latestAudios.length > 0 ? latestAudios : [heroAudio])}
                className="inline-flex items-center gap-2.5 px-6 h-12 rounded-2xl bg-[#AD8037] text-[#FCF9F3] text-sm font-semibold hover:bg-[#996F2C] active:scale-[0.98] transition-all whitespace-nowrap shadow-lg shadow-black/30"
              >
                {currentAudioId === heroAudio.id && isPlaying ? (
                  <>
                    <Pause className="w-4 h-4 fill-current" />
                    ခေတ္တရပ်ရန်
                  </>
                ) : (
                  <>
                    <Play className="w-4 h-4 fill-current" />
                    နားထောင်ရန်
                  </>
                )}
              </button>
              <button
                type="button"
                onClick={() => onShareAudio(heroAudio)}
                aria-label="တရားတော် မျှဝေရန်"
                title="မျှဝေရန်"
                className="w-12 h-12 rounded-2xl bg-[#FCF9F3]/18 hover:bg-[#FCF9F3]/28 backdrop-blur-md border border-[#FCF9F3]/25 text-[#FCF9F3] flex items-center justify-center active:scale-95 transition-all"
              >
                <Share2 className="w-4 h-4" strokeWidth={1.85} />
              </button>
            </div>
          ) : (
            <button
              type="button"
              onClick={onViewAllAudios}
              className="self-start sm:self-auto inline-flex items-center gap-2 px-5 h-12 rounded-2xl bg-[#AD8037] text-[#FCF9F3] text-sm font-semibold hover:bg-[#996F2C] transition-colors whitespace-nowrap shrink-0"
            >
              <Headphones className="w-4 h-4" />
              တရားတော်များ ကြည့်ရန်
            </button>
          )}
        </div>
      </section>

      {/* Single prominent Website-only PWA Install Card (hidden in Android APK, installed mode, and unsupported browsers) */}
      {canInstallApp && onInstallApp && (
        <div className="glass-panel rounded-2xl p-4 sm:p-5 border border-[#9F742C]/30 flex flex-col sm:flex-row sm:items-center justify-between gap-3.5 shadow-sm">
          <div className="flex items-center gap-3.5 min-w-0">
            <img
              src={APP_IMAGES.appIcon}
              alt="DHAMMA AUDIO"
              referrerPolicy="no-referrer"
              className="w-12 h-12 rounded-xl object-cover border border-[#9F742C]/30 shrink-0"
            />
            <div className="min-w-0">
              <p className="text-sm sm:text-base font-semibold text-[#241C14]">
                DHAMMA AUDIO ကို App အဖြစ် ထည့်သွင်းရန်
              </p>
              <p className="text-xs text-[#5E4E3E] mt-0.5 leading-relaxed">
                ဖုန်း Home Screen မှ တိုက်ရိုက်ဖွင့်ပြီး တရားတော်များကို အလွယ်တကူ နာယူနိုင်ပါသည်။
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onInstallApp}
            aria-label="App ထည့်သွင်းရန်"
            className="inline-flex items-center justify-center gap-2 h-11 px-5 rounded-xl bg-[#9F742C] text-[#FCFBF7] hover:bg-[#876021] active:scale-[0.98] transition-all text-xs sm:text-sm font-semibold shadow-sm whitespace-nowrap shrink-0 w-full sm:w-auto"
          >
            <Download className="w-4 h-4 shrink-0" strokeWidth={2.2} />
            <span>App ထည့်သွင်းရန်</span>
          </button>
        </div>
      )}

      {/* Section 7: ဆက်လက်နားထောင်ရန် (Continue Listening) */}
      {continueItem && !continueItem.completed && continueItem.positionSec > 5 && (
        <section className="space-y-3">
          <h2 className="text-lg font-semibold text-slate-900 dark:text-[#F2EFE9]">
            ဆက်လက်နားထောင်ရန်
          </h2>
          <div className="glass-panel rounded-2xl p-4 sm:p-5 flex items-center gap-4">
            <img
              src={resolveCoverForCategory('general', continueItem.coverUrl)}
              alt={continueItem.title}
              referrerPolicy="no-referrer"
              className="w-14 h-14 rounded-xl object-cover shrink-0 border border-white/10"
            />
            <div className="min-w-0 flex-1">
              <p className="text-[15px] font-semibold text-slate-900 dark:text-[#F2EFE9] truncate">
                {continueItem.title}
              </p>
              <p className="text-xs text-slate-500 dark:text-[#9E9A90] truncate mt-0.5">
                {continueItem.teacherName}
              </p>
              <div className="mt-2.5 flex items-center gap-3 max-w-md">
                <div className="h-1.5 flex-1 rounded-full bg-slate-900/10 dark:bg-white/10 overflow-hidden">
                  <div
                    className="h-full bg-[#D9A14A] rounded-full"
                    style={{
                      width: `${
                        continueItem.durationSec > 0
                          ? Math.min(
                              100,
                              Math.max(
                                4,
                                Math.round(
                                  (continueItem.positionSec / continueItem.durationSec) * 100
                                )
                              )
                            )
                          : 14
                      }%`,
                    }}
                  />
                </div>
                <span className="font-mono-tabular text-[11px] text-[#A06D1F] dark:text-[#E5B363] shrink-0">
                  {formatTime(continueItem.positionSec)}
                  {continueItem.durationSec > 0
                    ? ` / ${formatTime(continueItem.durationSec)}`
                    : ''}
                </span>
              </div>
            </div>
            <button
              type="button"
              onClick={() => onResumeProgress(continueItem)}
              aria-label="ဆက်လက်နားထောင်ရန်"
              className="w-11 h-11 rounded-full bg-[#D9A14A] text-[#0B0E12] flex items-center justify-center shrink-0 hover:bg-[#E5B363] active:scale-95 transition-all"
            >
              {currentAudioId === continueItem.audioId && isPlaying ? (
                <Pause className="w-4 h-4 fill-current" />
              ) : (
                <Play className="w-4 h-4 fill-current translate-x-[1px]" />
              )}
            </button>
          </div>
        </section>
      )}

      {/* Section 1: Featured Sayadaws */}
      <section className="space-y-4">
        <div className="flex items-baseline justify-between gap-4">
          <h2 className="text-lg sm:text-xl font-semibold text-[#2D2218]">
            အထူးရွေးချယ် ဆရာတော်ကြီးများ
          </h2>
          <button
            type="button"
            onClick={onViewAllTeachers}
            className="inline-flex items-center gap-1 text-xs font-medium text-[#A06D1F] dark:text-[#E5B363] hover:underline whitespace-nowrap"
          >
            အားလုံးကြည့်ရန်
            <ChevronRight className="w-3.5 h-3.5" />
          </button>
        </div>

        {loading && featuredSayadaws.length === 0 ? (
          <div className="flex gap-4 overflow-hidden">
            {[1, 2, 3, 4, 5, 6].map((n) => (
              <div
                key={n}
                className="w-32 sm:w-36 shrink-0 h-44 rounded-2xl bg-slate-900/[0.05] dark:bg-white/[0.04] animate-pulse"
              />
            ))}
          </div>
        ) : featuredSayadaws.length === 0 ? (
          <div className="glass-panel rounded-2xl p-7 text-center text-sm text-slate-500 dark:text-[#8E8980]">
            ဆရာတော်ကြီးများ၏ စာရင်းကို ချိတ်ဆက်ရယူနေပါသည်...
          </div>
        ) : (
          <div className="flex gap-4 overflow-x-auto pb-2 -mx-1 px-1 snap-x">
            {featuredSayadaws.map((teacher) => (
              <button
                key={teacher.id}
                type="button"
                onClick={() => onSelectTeacher(teacher)}
                className="snap-start w-34 sm:w-38 shrink-0 glass-panel card-lift rounded-2xl p-3.5 flex flex-col items-center text-center gap-2.5 group"
              >
                <TeacherAvatar
                  name={teacher.name}
                  photoUrl={teacher.photoUrl}
                  size="md"
                  shape="circle"
                />
                <div className="min-w-0 w-full">
                  <p className="text-[13px] font-semibold text-slate-900 dark:text-[#F2EFE9] line-clamp-2 leading-snug group-hover:text-[#A06D1F] dark:group-hover:text-[#ECC278]">
                    {teacher.name}
                  </p>
                  <p className="text-[11px] font-mono-tabular text-slate-500 dark:text-[#8E8980] mt-1">
                    {teacher.audioCount.toLocaleString('en-US')} ပုဒ်
                  </p>
                </div>
              </button>
            ))}
          </div>
        )}
      </section>

      {/* Section 2: လူကြိုက်များသော ဆရာတော်များ */}
      {popularSayadaws.length > 0 && (
        <section className="space-y-4">
          <div className="flex items-baseline justify-between gap-4">
            <h2 className="text-lg sm:text-xl font-semibold text-slate-900 dark:text-[#F2EFE9]">
              လူကြိုက်များသော ဆရာတော်များ
            </h2>
            <button
              type="button"
              onClick={onViewAllTeachers}
              className="inline-flex items-center gap-1 text-xs font-medium text-[#A06D1F] dark:text-[#E5B363] hover:underline whitespace-nowrap"
            >
              {stats ? `${stats.totalSayadaws} ပါး` : 'အားလုံး'}
              <ChevronRight className="w-3.5 h-3.5" />
            </button>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
            {popularSayadaws.slice(0, 8).map((teacher) => (
              <button
                key={teacher.id}
                type="button"
                onClick={() => onSelectTeacher(teacher)}
                className="glass-panel card-lift rounded-2xl p-3.5 flex items-center gap-3 text-left group"
              >
                <TeacherAvatar
                  name={teacher.name}
                  photoUrl={teacher.photoUrl}
                  size="sm"
                  shape="circle"
                />
                <div className="min-w-0 flex-1">
                  <p className="text-[13px] font-semibold text-slate-900 dark:text-[#F2EFE9] truncate group-hover:text-[#A06D1F] dark:group-hover:text-[#ECC278]">
                    {teacher.name}
                  </p>
                  <p className="text-[11px] text-slate-500 dark:text-[#8E8980] font-mono-tabular mt-0.5">
                    တရား {teacher.audioCount.toLocaleString('en-US')} ပုဒ်
                  </p>
                </div>
                <ChevronRight className="w-4 h-4 text-slate-400 shrink-0 opacity-60 group-hover:translate-x-0.5 transition-transform" />
              </button>
            ))}
          </div>
        </section>
      )}

      {/* Section 5: တရားတော်အမျိုးအစားများ */}
      <section className="space-y-4">
        <h2 className="text-lg sm:text-xl font-semibold text-slate-900 dark:text-[#F2EFE9]">
          တရားတော်အမျိုးအစားများ
        </h2>
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
          {[
            { id: 'cat-paritta', slug: 'paritta', name: 'ပရိတ်ကြီး ၁၁ သုတ်', subtitle: '၁၁ သုတ်' },
            { id: 'cat-mangala', slug: 'mangala', name: 'မင်္ဂလာသုတ်', subtitle: 'သုတ္တန်တရား' },
            { id: 'cat-ratana', slug: 'ratana', name: 'ရတနသုတ်', subtitle: 'သုတ္တန်တရား' },
            { id: 'cat-metta', slug: 'metta', name: 'မေတ္တသုတ်', subtitle: 'သုတ္တန်တရား' },
            { id: 'cat-dhammacakka', slug: 'dhammacakka', name: 'ဓမ္မစကြာသုတ်', subtitle: 'သုတ္တန်တရား' },
          ].map((sutta) => (
            <button
              key={sutta.id}
              type="button"
              onClick={() => onSelectCategory(sutta.id)}
              className="glass-panel card-lift rounded-2xl p-4 text-left flex flex-col justify-between min-h-[118px] group"
            >
              <div className="flex items-start justify-between gap-2">
                <span className="sacred-icon-badge w-10 h-10 rounded-xl flex items-center justify-center shrink-0 transition-transform duration-200 group-hover:scale-105">
                  <CategorySacredIcon categoryKey={`${sutta.id} ${sutta.slug} ${sutta.name}`} className="w-5 h-5" />
                </span>
                <ChevronRight className="w-3.5 h-3.5 text-[#8A7866] opacity-60 group-hover:translate-x-0.5 group-hover:text-[#8C6423] transition-all mt-1 shrink-0" />
              </div>
              <div className="mt-3">
                <p className="text-[14px] font-semibold text-slate-900 dark:text-[#F2EFE9] leading-snug group-hover:text-[#A06D1F] dark:group-hover:text-[#ECC278]">
                  {sutta.name}
                </p>
                <span className="font-mono-tabular text-[11px] text-slate-500 dark:text-[#8E8980] mt-1 block">
                  {sutta.subtitle}
                </span>
              </div>
            </button>
          ))}
          {categories.map((cat) => {
            const count = cat.audioCount ?? 0;
            return (
              <button
                key={cat.id}
                type="button"
                onClick={() => onSelectCategory(cat.id)}
                className="glass-panel card-lift rounded-2xl p-4 text-left flex flex-col justify-between min-h-[118px] group"
              >
                <div className="flex items-start justify-between gap-2">
                  <span className="sacred-icon-badge w-10 h-10 rounded-xl flex items-center justify-center shrink-0 transition-transform duration-200 group-hover:scale-105">
                    <CategorySacredIcon categoryKey={`${cat.id} ${cat.slug} ${cat.name}`} className="w-5 h-5" />
                  </span>
                  <ChevronRight className="w-3.5 h-3.5 text-[#8A7866] opacity-60 group-hover:translate-x-0.5 group-hover:text-[#8C6423] transition-all mt-1 shrink-0" />
                </div>
                <div className="mt-3">
                  <p className="text-[14px] font-semibold text-slate-900 dark:text-[#F2EFE9] leading-snug group-hover:text-[#A06D1F] dark:group-hover:text-[#ECC278]">
                    {cat.name}
                  </p>
                  <span className="font-mono-tabular text-[11px] text-slate-500 dark:text-[#8E8980] mt-1 block">
                    {count.toLocaleString('en-US')} ပုဒ်
                  </span>
                </div>
              </button>
            );
          })}
        </div>
      </section>

      {/* Sections 3 & 4: Latest & Popular Dhamma Talks */}
      {(latestAudios.length > 0 || popularAudios.length > 0) && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-8">
          <section className="space-y-3.5">
            <div className="flex items-baseline justify-between gap-2">
              <h2 className="text-lg font-semibold text-slate-900 dark:text-[#F2EFE9]">
                နောက်ဆုံးထည့်သွင်းထားသော တရားတော်များ
              </h2>
              <button
                type="button"
                onClick={onViewAllAudios}
                className="text-xs font-medium text-[#A06D1F] dark:text-[#E5B363] hover:underline whitespace-nowrap"
              >
                အားလုံး
              </button>
            </div>
            <div className="glass-panel rounded-2xl divide-y divide-slate-900/[0.06] dark:divide-white/[0.07]">
              {latestAudios.slice(0, 8).map((audio) => {
                const active = currentAudioId === audio.id;
                const fav = favoriteAudioIds.has(audio.id);
                return (
                  <div key={audio.id} className="p-3.5 flex items-center gap-3">
                    <button
                      type="button"
                      onClick={() => onPlayAudio(audio, latestAudios)}
                      className="relative w-12 h-12 rounded-xl overflow-hidden shrink-0 group bg-[#171C24]"
                      aria-label={`ဖွင့်ရန်: ${audio.title}`}
                    >
                      <img
                        src={resolveCoverForCategory(audio.categoryId, audio.coverUrl)}
                        alt={audio.teacherName}
                        referrerPolicy="no-referrer"
                        loading="lazy"
                        className="w-full h-full object-cover"
                      />
                      <span
                        className={`absolute inset-0 flex items-center justify-center transition-colors ${
                          active ? 'bg-black/55' : 'bg-black/30 group-hover:bg-black/50'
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
                      onClick={() => onPlayAudio(audio, latestAudios)}
                      className="min-w-0 flex-1 text-left"
                    >
                      <div className="flex items-center gap-2 min-w-0">
                        <p
                          className={`text-sm font-semibold truncate ${
                            active
                              ? 'text-[#A06D1F] dark:text-[#ECC278]'
                              : 'text-slate-900 dark:text-[#F2EFE9]'
                          }`}
                        >
                          {audio.title}
                        </p>
                        {active && isPlaying && (
                          <span className="eq-bars shrink-0" aria-hidden="true">
                            <span />
                            <span />
                            <span />
                          </span>
                        )}
                      </div>
                      <p className="text-xs text-slate-500 dark:text-[#8E8980] truncate mt-0.5">
                        {audio.teacherName} · {audio.categoryName}
                        {audio.durationSec > 0 ? ` · ${formatTime(audio.durationSec)}` : ''}
                      </p>
                    </button>
                    <button
                      type="button"
                      onClick={() => onToggleFavoriteAudio(audio)}
                      aria-label="အကြိုက်ဆုံး"
                      className={`w-10 h-10 rounded-xl flex items-center justify-center shrink-0 ${
                        fav ? 'text-[#D9A14A]' : 'text-slate-400 dark:text-[#7E7A72]'
                      }`}
                    >
                      <Heart className={`w-4 h-4 ${fav ? 'fill-current' : ''}`} />
                    </button>
                  </div>
                );
              })}
            </div>
          </section>

          <section className="space-y-3.5">
            <div className="flex items-baseline justify-between gap-2">
              <h2 className="text-lg font-semibold text-slate-900 dark:text-[#F2EFE9]">
                လူကြိုက်များသော တရားတော်များ
              </h2>
              <button
                type="button"
                onClick={onViewAllAudios}
                className="text-xs font-medium text-[#A06D1F] dark:text-[#E5B363] hover:underline whitespace-nowrap"
              >
                အားလုံး
              </button>
            </div>
            <div className="glass-panel rounded-2xl divide-y divide-slate-900/[0.06] dark:divide-white/[0.07]">
              {popularAudios.slice(0, 8).map((audio, i) => {
                const active = currentAudioId === audio.id;
                const fav = favoriteAudioIds.has(audio.id);
                return (
                  <div key={audio.id} className="p-3.5 flex items-center gap-3">
                    <span className="font-mono-tabular text-xs text-slate-400 dark:text-[#7E7A72] w-5 text-center shrink-0">
                      {String(i + 1).padStart(2, '0')}
                    </span>
                    <button
                      type="button"
                      onClick={() => onPlayAudio(audio, popularAudios)}
                      className="min-w-0 flex-1 text-left"
                    >
                      <div className="flex items-center gap-2 min-w-0">
                        <p
                          className={`text-sm font-semibold truncate ${
                            active
                              ? 'text-[#A06D1F] dark:text-[#ECC278]'
                              : 'text-slate-900 dark:text-[#F2EFE9]'
                          }`}
                        >
                          {audio.title}
                        </p>
                        {active && isPlaying && (
                          <span className="eq-bars shrink-0" aria-hidden="true">
                            <span />
                            <span />
                            <span />
                          </span>
                        )}
                      </div>
                      <p className="text-xs text-slate-500 dark:text-[#8E8980] truncate mt-0.5">
                        {audio.teacherName} · {audio.categoryName}
                        {audio.durationSec > 0 ? ` · ${formatTime(audio.durationSec)}` : ''}
                      </p>
                    </button>
                    <button
                      type="button"
                      onClick={() => onToggleFavoriteAudio(audio)}
                      aria-label="အကြိုက်ဆုံး"
                      className={`w-10 h-10 rounded-xl flex items-center justify-center shrink-0 ${
                        fav ? 'text-[#D9A14A]' : 'text-slate-400 dark:text-[#7E7A72]'
                      }`}
                    >
                      <Heart className={`w-4 h-4 ${fav ? 'fill-current' : ''}`} />
                    </button>
                  </div>
                );
              })}
            </div>
          </section>
        </div>
      )}

      {/* Section 6: ဆရာတော်အလိုက် တရားတော်စာရင်း */}
      {popularSayadaws.length > 0 && (
        <section className="space-y-3.5">
          <div className="flex items-baseline justify-between gap-4">
            <h2 className="text-lg sm:text-xl font-semibold text-slate-900 dark:text-[#F2EFE9]">
              ဆရာတော်အလိုက် တရားတော်စာရင်း
            </h2>
            <button
              type="button"
              onClick={onViewAllTeachers}
              className="inline-flex items-center gap-1 text-xs font-medium text-[#A06D1F] dark:text-[#E5B363] hover:underline whitespace-nowrap"
            >
              ဆရာတော်အားလုံး
              <ChevronRight className="w-3.5 h-3.5" />
            </button>
          </div>
          <div className="glass-panel rounded-2xl divide-y divide-slate-900/[0.06] dark:divide-white/[0.07]">
            {popularSayadaws.slice(0, 12).map((teacher) => (
              <button
                key={teacher.id}
                type="button"
                onClick={() => onSelectTeacher(teacher)}
                className="w-full p-3.5 sm:px-5 flex items-center gap-3.5 text-left hover:bg-slate-900/[0.025] dark:hover:bg-white/[0.03] transition-colors group"
              >
                <TeacherAvatar
                  name={teacher.name}
                  photoUrl={teacher.photoUrl}
                  size="sm"
                  shape="circle"
                />
                <div className="min-w-0 flex-1">
                  <p className="text-sm font-semibold text-slate-900 dark:text-[#F2EFE9] truncate group-hover:text-[#A06D1F] dark:group-hover:text-[#ECC278]">
                    {teacher.name}
                  </p>
                  <p className="text-xs text-slate-500 dark:text-[#8E8980] mt-0.5 font-mono-tabular">
                    {teacher.audioCount.toLocaleString('en-US')} ပုဒ်
                    {teacher.sourceName ? ` · ${teacher.sourceName}` : ''}
                  </p>
                </div>
                <span className="text-xs text-[#A06D1F] dark:text-[#E5B363] font-medium shrink-0 hidden sm:inline">
                  ဖွင့်ကြည့်ရန်
                </span>
                <ChevronRight className="w-4 h-4 text-slate-400 shrink-0" />
              </button>
            ))}
          </div>
        </section>
      )}

      {/* Section 8: မကြာသေးမီက နားထောင်ထားသော တရားတော်များ */}
      {recentItems.length > 0 && (
        <section className="space-y-3.5">
          <div className="flex items-center gap-2">
            <Clock className="w-4 h-4 text-[#D9A14A]" />
            <h2 className="text-lg font-semibold text-slate-900 dark:text-[#F2EFE9]">
              မကြာသေးမီက နားထောင်ထားသော တရားတော်များ
            </h2>
          </div>
          <div className="glass-panel rounded-2xl divide-y divide-slate-900/[0.06] dark:divide-white/[0.07]">
            {recentItems.slice(0, 6).map((item) => (
              <button
                key={item.audioId}
                type="button"
                onClick={() => onResumeProgress(item)}
                className="w-full p-3.5 flex items-center gap-3 text-left hover:bg-slate-900/[0.025] dark:hover:bg-white/[0.03] transition-colors"
              >
                <img
                  src={resolveCoverForCategory('general', item.coverUrl)}
                  alt={item.title}
                  referrerPolicy="no-referrer"
                  className="w-11 h-11 rounded-xl object-cover shrink-0"
                />
                <div className="min-w-0 flex-1">
                  <p className="text-sm font-semibold text-slate-900 dark:text-[#F2EFE9] truncate">
                    {item.title}
                  </p>
                  <p className="text-xs text-slate-500 dark:text-[#8E8980] truncate mt-0.5 font-mono-tabular">
                    {item.teacherName}
                    {item.completed
                      ? ' · နားထောင်ပြီး'
                      : item.positionSec > 0
                        ? ` · ${formatTime(item.positionSec)}`
                        : ''}
                  </p>
                </div>
                <Play className="w-4 h-4 text-[#D9A14A] fill-current shrink-0" />
              </button>
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
