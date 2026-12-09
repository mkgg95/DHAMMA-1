/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { onAuthStateChanged, signInWithPopup, signOut, type User } from 'firebase/auth';
import {
  ArrowLeft,
  Loader2,
  ShieldCheck,
  WifiOff,
} from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import { APP_IMAGES } from './lib/mediaAssets';
import { AdminDashboard } from './components/AdminDashboard';
import { FullAudioPlayer } from './components/FullAudioPlayer';
import { HomeView } from './components/HomeView';
import { usePwaInstall } from './components/InstallAppModal';
import { LibraryView } from './components/LibraryView';
import {
  DharmaAudioIcon,
  LotusSettingsIcon,
  PagodaHomeIcon,
  SacredBookmarkIcon,
  SacredShareIcon,
  SanghaIcon,
} from './components/SacredIcons';
import { SavedView } from './components/SavedView';
import { SettingsView } from './components/SettingsView';
import {
  ShareSheet,
  buildAppShareUrl,
  tryNativeShare,
  type SharePayload,
} from './components/ShareSheet';
import { TeachersView } from './components/TeachersView';
import {
  auth,
  getFirebaseUpgradeUrl,
  googleProvider,
  isQuotaExceededError,
} from './lib/firebase';
import {
  clearAllOfflineAudio,
  estimateStorageUsage,
  isWifiConnectionOrUnknown,
  loadDownloadRecords,
  pauseAllActiveDownloads,
  pauseOrCancelDownload,
  removeOfflineAudio,
  saveDownloadRecords,
  startOfflineDownload,
  verifyPersistedDownloads,
} from './lib/offlineStorage';
import {
  checkIsCurrentUserAdmin,
  fetchAudios,
  fetchCategories,
  fetchTeachers,
  makeSafeDocId,
} from './services/firestoreService';
import { fetchLibraryOverview } from './services/libraryApi';
import {
  CANONICAL_CATEGORIES,
  DEFAULT_APP_SETTINGS,
  type AppTab,
  type DhammaAudio,
  type DhammaCategory,
  type DownloadRecord,
  type FavoriteItem,
  type LibraryOverview,
  type PlaybackProgress,
  type Playlist,
  type Teacher,
  type UserAppSettings,
} from './types/app';
import { loadSearchHistory, saveSearchHistory } from './utils/format';

const LOCAL_KEYS = {
  SETTINGS: 'dhamma_pro_settings_v2',
  FAVORITES: 'dhamma_pro_favorites_v2',
  PLAYLISTS: 'dhamma_pro_playlists_v2',
  PROGRESS: 'dhamma_pro_progress_v2',
  AUDIO_CACHE: 'dhamma_pro_known_audios_v1',
  TEACHER_CACHE: 'dhamma_pro_known_teachers_v1',
  VIEW_STATE: 'dhamma_view_state_v1',
  PLAYER_STATE: 'dhamma_player_state_v1',
};

interface SavedViewState {
  activeTab: AppTab;
  selectedCategoryId: string;
  selectedTeacher: Teacher | null;
  scrollY: number;
}

const VALID_TABS = new Set<AppTab>(['home', 'dhamma', 'teachers', 'saved', 'settings']);

function readSavedViewState(): SavedViewState {
  const raw = readLocal<Partial<SavedViewState> | null>(LOCAL_KEYS.VIEW_STATE, null);
  const activeTab = raw?.activeTab && VALID_TABS.has(raw.activeTab) ? raw.activeTab : 'home';
  return {
    activeTab,
    selectedCategoryId: typeof raw?.selectedCategoryId === 'string' ? raw.selectedCategoryId : 'all',
    selectedTeacher: raw?.selectedTeacher && typeof raw.selectedTeacher.id === 'string' ? raw.selectedTeacher : null,
    scrollY: typeof raw?.scrollY === 'number' && Number.isFinite(raw.scrollY) ? Math.max(0, raw.scrollY) : 0,
  };
}

function readLocal<T>(key: string, fallback: T): T {
  try {
    const raw = window.localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as T) : fallback;
  } catch {
    return fallback;
  }
}

function writeLocal<T>(key: string, val: T): void {
  try {
    window.localStorage.setItem(key, JSON.stringify(val));
  } catch {
    // ignore storage quota errors
  }
}

function isAdminPath(): boolean {
  if (typeof window === 'undefined') return false;
  const p = window.location.pathname.replace(/\/+$/, '');
  const h = window.location.hash.replace(/\/+$/, '');
  return p === '/admin' || h === '#/admin';
}

export default function App() {
  const [adminRoute, setAdminRoute] = useState<boolean>(() => isAdminPath());
  const [activeTab, setActiveTab] = useState<AppTab>(() => readSavedViewState().activeTab);
  const [selectedTeacher, setSelectedTeacher] = useState<Teacher | null>(
    () => readSavedViewState().selectedTeacher
  );
  const [selectedCategoryId, setSelectedCategoryId] = useState<string>(
    () => readSavedViewState().selectedCategoryId
  );
  const [isOnline, setIsOnline] = useState<boolean>(() =>
    typeof navigator !== 'undefined' ? navigator.onLine : true
  );

  // Isolated Admin-only Auth state (NEVER subscribed or shown on regular user screens)
  const [adminUser, setAdminUser] = useState<User | null>(null);
  const [isAdminVerified, setIsAdminVerified] = useState(false);
  const [adminAuthChecking, setAdminAuthChecking] = useState(false);
  const [adminAuthError, setAdminAuthError] = useState<string | null>(null);

  // Pre-loaded Sayadaw Library Overview (from real Source Adapters)
  const [overview, setOverview] = useState<LibraryOverview | null>(null);
  const [libraryLoading, setLibraryLoading] = useState(true);
  const [libraryError, setLibraryError] = useState<string | null>(null);

  // Public-Read Firestore Curated Catalog (Admin-managed custom Sayadaws/Audios)
  const [firestoreTeachers, setFirestoreTeachers] = useState<Teacher[]>([]);
  const [firestoreCategories, setFirestoreCategories] = useState<DhammaCategory[]>([]);
  const [firestoreAudios, setFirestoreAudios] = useState<DhammaAudio[]>([]);
  const [quotaError, setQuotaError] = useState(false);

  // 100% Local Listener Personal Data (NO login / NO cloud sync for regular users)
  const [settings, setSettings] = useState<UserAppSettings>(() =>
    readLocal<UserAppSettings>(LOCAL_KEYS.SETTINGS, DEFAULT_APP_SETTINGS)
  );
  const [favorites, setFavorites] = useState<FavoriteItem[]>(() =>
    readLocal<FavoriteItem[]>(LOCAL_KEYS.FAVORITES, [])
  );
  const [playlists, setPlaylists] = useState<Playlist[]>(() =>
    readLocal<Playlist[]>(LOCAL_KEYS.PLAYLISTS, [])
  );
  const [searchHistory, setSearchHistory] = useState<string[]>(() => loadSearchHistory());
  const [progressMap, setProgressMap] = useState<Record<string, PlaybackProgress>>(() =>
    readLocal<Record<string, PlaybackProgress>>(LOCAL_KEYS.PROGRESS, {})
  );
  // Small local lookup map of saved/favorited/playlisted items so SavedView works offline & across 50k+ paginated talks
  const [knownAudiosMap, setKnownAudiosMap] = useState<Record<string, DhammaAudio>>(() =>
    readLocal<Record<string, DhammaAudio>>(LOCAL_KEYS.AUDIO_CACHE, {})
  );
  const [knownTeachersMap, setKnownTeachersMap] = useState<Record<string, Teacher>>(() =>
    readLocal<Record<string, Teacher>>(LOCAL_KEYS.TEACHER_CACHE, {})
  );
  const [downloads, setDownloads] = useState<DownloadRecord[]>(() => loadDownloadRecords());
  const [storageInfo, setStorageInfo] = useState<{
    usageBytes: number | null;
    quotaBytes: number | null;
    lowStorage: boolean;
  }>({ usageBytes: null, quotaBytes: null, lowStorage: false });

  // Player Queue State (restored across background tab reload without forcing autoplay)
  const [queue, setQueue] = useState<DhammaAudio[]>(() => {
    const saved = readLocal<{ queue?: DhammaAudio[]; currentIndex?: number } | null>(
      LOCAL_KEYS.PLAYER_STATE,
      null
    );
    return Array.isArray(saved?.queue) ? saved.queue.slice(0, 30) : [];
  });
  const [currentIndex, setCurrentIndex] = useState<number>(() => {
    const saved = readLocal<{ queue?: DhammaAudio[]; currentIndex?: number } | null>(
      LOCAL_KEYS.PLAYER_STATE,
      null
    );
    if (!Array.isArray(saved?.queue) || saved.queue.length === 0) return -1;
    const idx = typeof saved.currentIndex === 'number' ? saved.currentIndex : -1;
    return idx >= 0 && idx < saved.queue.length ? idx : -1;
  });
  const [initialResumeSec, setInitialResumeSec] = useState<number>(() => {
    const saved = readLocal<{ queue?: DhammaAudio[]; currentIndex?: number } | null>(
      LOCAL_KEYS.PLAYER_STATE,
      null
    );
    const active =
      Array.isArray(saved?.queue) &&
      typeof saved?.currentIndex === 'number' &&
      saved.currentIndex >= 0
        ? saved.queue[saved.currentIndex]
        : null;
    if (!active) return 0;
    const prog = readLocal<Record<string, PlaybackProgress>>(LOCAL_KEYS.PROGRESS, {})[active.id];
    return prog && !prog.completed && prog.positionSec > 2 ? prog.positionSec : 0;
  });
  const [playTriggerId, setPlayTriggerId] = useState(0);
  const [isPlaying, setIsPlaying] = useState(false);

  // Persist active queue so Playback State never vanishes after switching apps
  useEffect(() => {
    if (queue.length === 0 || currentIndex < 0) {
      writeLocal(LOCAL_KEYS.PLAYER_STATE, null);
      return;
    }
    const start = Math.max(0, currentIndex - 10);
    const slice = queue.slice(start, start + 30);
    writeLocal(LOCAL_KEYS.PLAYER_STATE, {
      queue: slice,
      currentIndex: currentIndex - start,
    });
  }, [queue, currentIndex]);

  // Real PWA installation controller (`beforeinstallprompt` + standalone detection)
  const pwaInstall = usePwaInstall();
  const [sharePayload, setSharePayload] = useState<SharePayload | null>(null);

  // In-app Back Navigation stack & Exit Confirmation state (prevents accidental PWA exit)
  const [exitDialogOpen, setExitDialogOpen] = useState(false);
  const navStackRef = useRef<Array<typeof activeTab>>(['home']);
  const allowExitRef = useRef(false);
  const lastTrackedTabRef = useRef<typeof activeTab>(activeTab);

  // Track tab transitions in an internal back stack (never resets audio playback)
  useEffect(() => {
    const prev = lastTrackedTabRef.current;
    if (prev === activeTab) return;
    lastTrackedTabRef.current = activeTab;
    allowExitRef.current = false;
    const stack = navStackRef.current;
    if (activeTab === 'home') {
      navStackRef.current = ['home'];
    } else if (stack[stack.length - 1] !== activeTab) {
      navStackRef.current = [...stack.filter((t) => t !== activeTab), activeTab];
    }
    try {
      const st = window.history.state as { dhammaGuard?: boolean } | null;
      if (!st?.dhammaGuard) {
        window.history.pushState({ dhammaGuard: true }, '', window.location.href);
      }
    } catch {
      // ignore
    }
  }, [activeTab]);

  const ensureBackHistoryGuard = useCallback(() => {
    if (typeof window === 'undefined' || adminRoute || isAdminPath()) return;
    try {
      const st = window.history.state as { dhammaGuard?: boolean } | null;
      if (!st?.dhammaGuard) {
        window.history.pushState({ dhammaGuard: true }, '', window.location.href);
      }
    } catch {
      // ignore inside restricted preview frames
    }
  }, [adminRoute]);

  // Seed one browser history guard entry and re-arm whenever the user returns from exit / bfcache / background
  useEffect(() => {
    if (typeof window === 'undefined' || adminRoute) return;
    allowExitRef.current = false;
    ensureBackHistoryGuard();

    const onPageShow = () => {
      allowExitRef.current = false;
      setExitDialogOpen(false);
      ensureBackHistoryGuard();
    };
    const onVisibilityChange = () => {
      if (document.visibilityState === 'visible') {
        allowExitRef.current = false;
        ensureBackHistoryGuard();
      }
    };
    window.addEventListener('pageshow', onPageShow);
    document.addEventListener('visibilitychange', onVisibilityChange);
    return () => {
      window.removeEventListener('pageshow', onPageShow);
      document.removeEventListener('visibilitychange', onVisibilityChange);
    };
  }, [adminRoute, ensureBackHistoryGuard]);

  const handleDismissExit = useCallback(() => {
    setExitDialogOpen(false);
    allowExitRef.current = false;
    ensureBackHistoryGuard();
  }, [ensureBackHistoryGuard]);

  const handleBackNavigation = useCallback((): boolean => {
    // Returns true if the Exit Confirmation dialog was just opened on root Home
    // (so popstate does NOT re-push a duplicate guard entry while awaiting exit confirmation).

    // 1. Let active sub-dialogs/sheets (Settings About, Delete Confirm, Expanded Player) intercept first
    const interceptEvent = new CustomEvent('dhamma:back-intercept', { cancelable: true });
    window.dispatchEvent(interceptEvent);
    if (interceptEvent.defaultPrevented) return false;

    // 2. Close exit confirmation dialog if already open
    if (exitDialogOpen) {
      setExitDialogOpen(false);
      return false;
    }

    // 3. Close Share sheet if open
    if (sharePayload) {
      setSharePayload(null);
      return false;
    }

    // 5. Return from Sayadaw detail page to Sayadaw directory
    if (activeTab === 'teachers' && selectedTeacher !== null) {
      setSelectedTeacher(null);
      return false;
    }

    // 6. Settings -> Back always returns directly to Home
    if (activeTab === 'settings') {
      navStackRef.current = ['home'];
      lastTrackedTabRef.current = 'home';
      setActiveTab('home');
      return false;
    }

    // 7. Pop previous tab (e.g. Home -> Library -> Back -> Home) without reloading or stopping audio
    if (activeTab !== 'home') {
      const stack = navStackRef.current;
      if (stack.length > 1) {
        const nextStack = stack.slice(0, -1);
        const target = nextStack[nextStack.length - 1] || 'home';
        navStackRef.current = nextStack;
        lastTrackedTabRef.current = target;
        setActiveTab(target);
      } else {
        navStackRef.current = ['home'];
        lastTrackedTabRef.current = 'home';
        setActiveTab('home');
      }
      return false;
    }

    // 8. On Home page: show Exit Confirmation dialog at true root entry
    setExitDialogOpen(true);
    return true;
  }, [activeTab, exitDialogOpen, selectedTeacher, sharePayload]);

  // Intercept browser / Android system Back button via popstate
  useEffect(() => {
    if (typeof window === 'undefined' || adminRoute) return;
    const onPopState = () => {
      if (allowExitRef.current) return;
      if (isAdminPath()) return;
      const openedExitDialog = handleBackNavigation();
      // Only re-arm guard immediately when staying inside in-app navigation.
      // When the Exit dialog opens on Home, stay at the true root history entry
      // so tapping "App မှ ထွက်မည်" (or hardware Back) genuinely exits immediately.
      if (!openedExitDialog) {
        ensureBackHistoryGuard();
      }
    };
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, [adminRoute, ensureBackHistoryGuard, handleBackNavigation]);

  const handleConfirmExit = useCallback(() => {
    setExitDialogOpen(false);
    allowExitRef.current = true;

    // 1. Native Android wrapper bridge if present
    const bridge = (window as { DhammaAndroidBridge?: { exitApp?: () => void } }).DhammaAndroidBridge;
    if (typeof bridge?.exitApp === 'function') {
      try {
        bridge.exitApp();
        return;
      } catch {
        // continue with web exit fallback
      }
    }

    // 2. Try closing standalone PWA window directly
    try {
      window.close();
    } catch {
      // ignore
    }

    // 3. Step back past root entry (exits Android standalone PWA & browser history directly)
    try {
      const st = window.history.state as { dhammaGuard?: boolean } | null;
      if (st?.dhammaGuard) {
        window.history.go(-2);
      } else {
        window.history.back();
      }
    } catch {
      try {
        window.history.back();
      } catch {
        // ignore
      }
    }

    // 4. Honest fallback if desktop/mobile Chrome tab security policy blocks script-initiated close
    // Leave allowExitRef = true & guard unarmed so ONE hardware Back press exits immediately.
    window.setTimeout(() => {
      if (document.visibilityState === 'visible' && allowExitRef.current) {
        setToastMsg('ထွက်ရန် ဖုန်း Back ခလုတ်ကို တစ်ချက်ထပ်နှိပ်ပါ သို့မဟုတ် Tab ကို ပိတ်ပါ။');
      }
    }, 350);
  }, []);

  const rememberAudio = useCallback((audio: DhammaAudio) => {
    setKnownAudiosMap((prev) => {
      if (prev[audio.id] && prev[audio.id].audioUrl === audio.audioUrl) return prev;
      const entries = Object.entries(prev);
      const trimmed =
        entries.length > 300 ? Object.fromEntries(entries.slice(entries.length - 250)) : prev;
      const next = { ...trimmed, [audio.id]: audio };
      writeLocal(LOCAL_KEYS.AUDIO_CACHE, next);
      return next;
    });
  }, []);

  const rememberTeacher = useCallback((teacher: Teacher) => {
    setKnownTeachersMap((prev) => {
      const next = { ...prev, [teacher.id]: teacher };
      writeLocal(LOCAL_KEYS.TEACHER_CACHE, next);
      return next;
    });
  }, []);

  // Listen to browser navigation for isolated /admin or #/admin route
  useEffect(() => {
    const syncRoute = () => setAdminRoute(isAdminPath());
    window.addEventListener('popstate', syncRoute);
    window.addEventListener('hashchange', syncRoute);
    return () => {
      window.removeEventListener('popstate', syncRoute);
      window.removeEventListener('hashchange', syncRoute);
    };
  }, []);

  const exitAdminRoute = useCallback(() => {
    setAdminRoute(false);
    setAdminAuthError(null);
    if (window.location.pathname.replace(/\/+$/, '') === '/admin') {
      window.history.pushState({}, '', '/');
    } else if (window.location.hash.startsWith('#/admin')) {
      window.history.pushState({}, '', window.location.pathname || '/');
    }
    setActiveTab('home');
  }, []);

  // Enforce peaceful Warm Ivory theme on <html> (no unnecessary dark/light toggle menu)
  useEffect(() => {
    document.documentElement.classList.remove('dark');
  }, []);

  // Persist current view & scroll position so switching apps / returning resumes right where left off
  useEffect(() => {
    if (adminRoute) return;
    writeLocal<SavedViewState>(LOCAL_KEYS.VIEW_STATE, {
      activeTab,
      selectedCategoryId,
      selectedTeacher,
      scrollY: typeof window !== 'undefined' ? Math.round(window.scrollY) : 0,
    });
  }, [adminRoute, activeTab, selectedCategoryId, selectedTeacher]);

  useEffect(() => {
    if (adminRoute) return;
    let scrollTimer: number | null = null;
    const persistScroll = () => {
      writeLocal<SavedViewState>(LOCAL_KEYS.VIEW_STATE, {
        activeTab,
        selectedCategoryId,
        selectedTeacher,
        scrollY: Math.round(window.scrollY),
      });
    };
    const onScroll = () => {
      if (scrollTimer !== null) window.clearTimeout(scrollTimer);
      scrollTimer = window.setTimeout(persistScroll, 250);
    };
    const onVisibility = () => {
      if (document.visibilityState === 'hidden') persistScroll();
    };
    window.addEventListener('scroll', onScroll, { passive: true });
    window.addEventListener('pagehide', persistScroll);
    document.addEventListener('visibilitychange', onVisibility);
    return () => {
      if (scrollTimer !== null) window.clearTimeout(scrollTimer);
      window.removeEventListener('scroll', onScroll);
      window.removeEventListener('pagehide', persistScroll);
      document.removeEventListener('visibilitychange', onVisibility);
    };
  }, [adminRoute, activeTab, selectedCategoryId, selectedTeacher]);

  // Restore last saved scroll position once on return after tab reload
  useEffect(() => {
    if (adminRoute) return;
    const targetY = readSavedViewState().scrollY;
    if (targetY <= 0) return;
    const id = window.setTimeout(() => {
      window.scrollTo({ top: targetY, behavior: 'auto' });
    }, 120);
    return () => window.clearTimeout(id);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // Network online/offline listener
  useEffect(() => {
    const onOnline = () => setIsOnline(true);
    const onOffline = () => setIsOnline(false);
    window.addEventListener('online', onOnline);
    window.addEventListener('offline', onOffline);
    return () => {
      window.removeEventListener('online', onOnline);
      window.removeEventListener('offline', onOffline);
    };
  }, []);

  // Measure device offline storage estimate
  const refreshStorage = useCallback(async () => {
    const est = await estimateStorageUsage();
    setStorageInfo(est);
  }, []);

  useEffect(() => {
    void refreshStorage();
  }, [refreshStorage, downloads.length]);

  // Verify on startup that every "completed" record actually exists in IndexedDB / Cache storage
  useEffect(() => {
    let active = true;
    const current = loadDownloadRecords();
    if (current.some((r) => r.status === 'completed')) {
      void verifyPersistedDownloads(current).then(({ records, changed }) => {
        if (!active || !changed) return;
        setDownloads(records);
        saveDownloadRecords(records);
      });
    }
    return () => {
      active = false;
    };
  }, []);

  // Load pre-indexed Sayadaw Library Overview immediately on mount (NO auth required)
  const loadLibraryOverview = useCallback(async () => {
    setLibraryLoading(true);
    setLibraryError(null);
    try {
      const data = await fetchLibraryOverview();
      setOverview(data);
    } catch {
      setLibraryError('တရားတော် Library ချိတ်ဆက်ရယူရာတွင် အခက်အခဲရှိပါသည်။');
    } finally {
      setLibraryLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadLibraryOverview();
  }, [loadLibraryOverview]);

  // Load public-read Firestore curated catalog immediately on mount (NO auth required)
  const loadFirestoreCatalog = useCallback(async (includeDrafts = false) => {
    try {
      const [tList, cList, aList] = await Promise.all([
        fetchTeachers(),
        fetchCategories(),
        fetchAudios(includeDrafts),
      ]);
      setFirestoreTeachers(tList);
      setFirestoreCategories(cList);
      setFirestoreAudios(aList);
    } catch (err) {
      if (isQuotaExceededError(err)) {
        setQuotaError(true);
      }
      // Otherwise fail silently — primary indexed archive still works cleanly
    }
  }, []);

  useEffect(() => {
    void loadFirestoreCatalog(adminRoute && isAdminVerified);
  }, [adminRoute, isAdminVerified, loadFirestoreCatalog]);

  // Isolated Firebase Auth observer ONLY when on /admin route
  useEffect(() => {
    if (!adminRoute) return;
    setAdminAuthChecking(true);
    const unsub = onAuthStateChanged(auth, async (nextUser) => {
      if (!nextUser) {
        setAdminUser(null);
        setIsAdminVerified(false);
        setAdminAuthChecking(false);
        return;
      }
      try {
        const ok = await checkIsCurrentUserAdmin();
        if (ok) {
          setAdminUser(nextUser);
          setIsAdminVerified(true);
          setAdminAuthError(null);
        } else {
          await signOut(auth);
          setAdminUser(null);
          setIsAdminVerified(false);
          setAdminAuthError(
            'Admin ခွင့်ပြုချက် မရှိပါ — Admin အကောင့်ကို Client App မှ ကိုယ်တိုင်ဖန်တီး၍ မရပါ။'
          );
        }
      } catch {
        await signOut(auth).catch(() => {});
        setAdminUser(null);
        setIsAdminVerified(false);
        setAdminAuthError('Admin ခွင့်ပြုချက် စစ်ဆေးမှု မအောင်မြင်ပါ။');
      } finally {
        setAdminAuthChecking(false);
      }
    });
    return unsub;
  }, [adminRoute]);

  const handleAdminSignIn = async () => {
    setAdminAuthChecking(true);
    setAdminAuthError(null);
    try {
      await signInWithPopup(auth, googleProvider);
    } catch (err: unknown) {
      const e = err as { code?: string };
      if (e?.code !== 'auth/popup-closed-by-user') {
        setAdminAuthError('Admin အကောင့်ဖြင့် ဝင်ရောက်မှု မအောင်မြင်ပါ။');
      }
      setAdminAuthChecking(false);
    }
  };

  const handleAdminSignOut = async () => {
    await signOut(auth);
    setAdminUser(null);
    setIsAdminVerified(false);
  };

  // Published Admin-curated Firestore audios
  const publishedCustomAudios = useMemo(
    () => firestoreAudios.filter((a) => a.published),
    [firestoreAudios]
  );

  // Merged 8 categories with live real audio counts
  const mergedCategories = useMemo<DhammaCategory[]>(() => {
    const base =
      overview?.categories && overview.categories.length > 0
        ? overview.categories
        : CANONICAL_CATEGORIES.map((c) => ({
            ...c,
            audioCount: 0,
            createdAt: 0,
            updatedAt: 0,
          }));
    if (publishedCustomAudios.length === 0) return base;
    return base.map((c) => ({
      ...c,
      audioCount:
        (c.audioCount ?? 0) +
        publishedCustomAudios.filter((a) => a.categoryId === c.id).length,
    }));
  }, [overview?.categories, publishedCustomAudios]);

  // Combined lookup pool for SavedView (favorites, playlists, downloads)
  const savedAudioPool = useMemo(() => {
    const map = new Map<string, DhammaAudio>();
    for (const a of Object.values(knownAudiosMap)) map.set(a.id, a);
    for (const a of publishedCustomAudios) map.set(a.id, a);
    for (const a of overview?.latestAudios || []) map.set(a.id, a);
    for (const a of overview?.popularAudios || []) map.set(a.id, a);
    for (const d of downloads) {
      if (!map.has(d.audioId)) {
        map.set(d.audioId, {
          id: d.audioId,
          title: d.title,
          teacherId: 'offline',
          teacherName: d.teacherName,
          categoryId: 'cat-discourse',
          categoryName: 'Offline',
          audioUrl: d.audioUrl,
          coverUrl: d.coverUrl,
          durationSec: d.durationSec,
          format: d.format,
          description: '',
          playCount: 0,
          featured: false,
          published: true,
          downloadable: true,
          createdAt: d.downloadedAt,
          updatedAt: d.downloadedAt,
          updatedBy: 'local',
        });
      }
    }
    return Array.from(map.values());
  }, [knownAudiosMap, publishedCustomAudios, overview, downloads]);

  const savedTeacherPool = useMemo(() => {
    const map = new Map<string, Teacher>();
    for (const t of Object.values(knownTeachersMap)) map.set(t.id, t);
    for (const t of firestoreTeachers) map.set(t.id, t);
    for (const t of overview?.featuredSayadaws || []) map.set(t.id, t);
    for (const t of overview?.popularSayadaws || []) map.set(t.id, t);
    return Array.from(map.values());
  }, [knownTeachersMap, firestoreTeachers, overview]);

  const favoriteAudioIds = useMemo(
    () => new Set(favorites.filter((f) => f.itemType === 'audio').map((f) => f.itemId)),
    [favorites]
  );
  const favoriteTeacherIds = useMemo(
    () => new Set(favorites.filter((f) => f.itemType === 'teacher').map((f) => f.itemId)),
    [favorites]
  );
  const downloadsById = useMemo(
    () => new Map(downloads.map((d) => [d.audioId, d])),
    [downloads]
  );

  const recentProgressItems = useMemo(() => {
    return Object.values(progressMap)
      .filter((p) => Boolean(p.audioUrl || knownAudiosMap[p.audioId]))
      .sort((a, b) => b.updatedAt - a.updatedAt)
      .slice(0, 10);
  }, [progressMap, knownAudiosMap]);

  const continueItem = useMemo(() => {
    return (
      recentProgressItems.find((p) => !p.completed && p.positionSec > 5) || null
    );
  }, [recentProgressItems]);

  const currentTrack =
    currentIndex >= 0 && currentIndex < queue.length ? queue[currentIndex] : null;

  // Local-only Settings updates
  const handleUpdateSettings = (patch: Partial<UserAppSettings>) => {
    setSettings((prev) => {
      const next: UserAppSettings = { ...prev, ...patch, updatedAt: Date.now() };
      writeLocal(LOCAL_KEYS.SETTINGS, next);
      return next;
    });
  };

  // Local-only Favorites toggles
  const handleToggleFavoriteAudio = (audio: DhammaAudio) => {
    rememberAudio(audio);
    setFavorites((prev) => {
      const existing = prev.find((f) => f.itemType === 'audio' && f.itemId === audio.id);
      const next = existing
        ? prev.filter((f) => f.id !== existing.id)
        : [
            {
              id: `audio-${audio.id}`,
              ownerId: 'local',
              itemType: 'audio' as const,
              itemId: audio.id,
              title: audio.title,
              subtitle: audio.teacherName,
              createdAt: Date.now(),
            },
            ...prev,
          ];
      writeLocal(LOCAL_KEYS.FAVORITES, next);
      return next;
    });
  };

  const handleToggleFavoriteTeacher = (teacher: Teacher) => {
    rememberTeacher(teacher);
    setFavorites((prev) => {
      const existing = prev.find((f) => f.itemType === 'teacher' && f.itemId === teacher.id);
      const next = existing
        ? prev.filter((f) => f.id !== existing.id)
        : [
            {
              id: `teacher-${teacher.id}`,
              ownerId: 'local',
              itemType: 'teacher' as const,
              itemId: teacher.id,
              title: teacher.name,
              subtitle: teacher.monastery || teacher.titleHonorific || teacher.sourceName || '',
              createdAt: Date.now(),
            },
            ...prev,
          ];
      writeLocal(LOCAL_KEYS.FAVORITES, next);
      return next;
    });
  };

  // Local-only Playlists CRUD
  const handleCreatePlaylist = (
    name: string,
    description: string,
    initialAudioIds: string[] = []
  ) => {
    const now = Date.now();
    const pl: Playlist = {
      id: makeSafeDocId('pl'),
      ownerId: 'local',
      name,
      description,
      audioIds: initialAudioIds,
      createdAt: now,
      updatedAt: now,
    };
    setPlaylists((prev) => {
      const next = [pl, ...prev];
      writeLocal(LOCAL_KEYS.PLAYLISTS, next);
      return next;
    });
  };

  const handleAddToPlaylist = (playlistId: string, audioId: string) => {
    setPlaylists((prev) => {
      const next = prev.map((pl) => {
        if (pl.id !== playlistId || pl.audioIds.includes(audioId)) return pl;
        return { ...pl, audioIds: [...pl.audioIds, audioId], updatedAt: Date.now() };
      });
      writeLocal(LOCAL_KEYS.PLAYLISTS, next);
      return next;
    });
  };

  const handleRemoveFromPlaylist = (playlistId: string, audioId: string) => {
    setPlaylists((prev) => {
      const next = prev.map((pl) => {
        if (pl.id !== playlistId) return pl;
        return {
          ...pl,
          audioIds: pl.audioIds.filter((id) => id !== audioId),
          updatedAt: Date.now(),
        };
      });
      writeLocal(LOCAL_KEYS.PLAYLISTS, next);
      return next;
    });
  };

  const handleDeletePlaylist = (playlistId: string) => {
    setPlaylists((prev) => {
      const next = prev.filter((pl) => pl.id !== playlistId);
      writeLocal(LOCAL_KEYS.PLAYLISTS, next);
      return next;
    });
  };

  // Offline Download Controls (Single & Per-Sayadaw batch)
  const updateDownloadRecord = useCallback((audioId: string, patch: Partial<DownloadRecord>) => {
    setDownloads((prev) => {
      const next = prev.map((r) => (r.audioId === audioId ? { ...r, ...patch } : r));
      saveDownloadRecords(next);
      return next;
    });
  }, []);

  const handleStartDownload = useCallback(
    async (audio: DhammaAudio): Promise<'completed' | 'paused' | 'failed'> => {
      rememberAudio(audio);
      if (settings.wifiOnlyDownload && !isWifiConnectionOrUnknown()) {
        const failedRec: DownloadRecord = {
          audioId: audio.id,
          title: audio.title,
          teacherName: audio.teacherName,
          coverUrl: audio.coverUrl,
          audioUrl: audio.audioUrl,
          format: audio.format,
          durationSec: audio.durationSec,
          status: 'paused',
          progress: 0,
          bytesDownloaded: 0,
          totalBytes: null,
          errorMessage: 'Wi-Fi Only Download ဖွင့်ထားပါသည်။ Wi-Fi ချိတ်ဆက်ပြီး ထပ်မံကြိုးစားပါ။',
          downloadedAt: Date.now(),
        };
        setDownloads((prev) => {
          const next = [failedRec, ...prev.filter((d) => d.audioId !== audio.id)];
          saveDownloadRecords(next);
          return next;
        });
        return 'paused';
      }

      setDownloads((prev) => {
        const existing = prev.find((d) => d.audioId === audio.id);
        const keepPartial = existing && existing.status !== 'completed' && existing.bytesDownloaded > 0;
        const initial: DownloadRecord = {
          audioId: audio.id,
          title: audio.title,
          teacherName: audio.teacherName,
          coverUrl: audio.coverUrl,
          audioUrl: audio.audioUrl,
          format: audio.format,
          durationSec: audio.durationSec,
          status: 'downloading',
          progress: keepPartial ? existing.progress : 0,
          bytesDownloaded: keepPartial ? existing.bytesDownloaded : 0,
          totalBytes: keepPartial ? existing.totalBytes : null,
          errorMessage: null,
          downloadedAt: Date.now(),
        };
        const next = [initial, ...prev.filter((d) => d.audioId !== audio.id)];
        saveDownloadRecords(next);
        return next;
      });

      const outcome = await startOfflineDownload(audio, {
        onProgress: (patch) => updateDownloadRecord(audio.id, patch),
        onComplete: (bytes) => {
          updateDownloadRecord(audio.id, {
            status: 'completed',
            progress: 100,
            bytesDownloaded: bytes,
            totalBytes: bytes,
            errorMessage: null,
            downloadedAt: Date.now(),
          });
          void refreshStorage();
        },
        onError: (msg, paused) => {
          updateDownloadRecord(audio.id, {
            status: paused ? 'paused' : 'failed',
            errorMessage: msg,
          });
        },
      });
      return outcome;
    },
    [refreshStorage, rememberAudio, settings.wifiOnlyDownload, updateDownloadRecord]
  );

  const batchTokenRef = useRef(0);

  const handleBatchDownload = useCallback(
    (batch: DhammaAudio[]) => {
      if (batch.length === 0) return;
      const myToken = ++batchTokenRef.current;
      const uniqueBatch = Array.from(new Map(batch.map((a) => [a.id, a])).values());
      const CONCURRENCY = 2;
      let cursor = 0;
      let completedCount = 0;
      let failedCount = 0;
      let pausedCount = 0;

      // Pre-register remaining items as paused/queued so user sees exact queue in Saved -> Offline
      setDownloads((prev) => {
        const existingIds = new Set(prev.map((d) => d.audioId));
        const additions: DownloadRecord[] = uniqueBatch
          .filter((a) => !existingIds.has(a.id))
          .map((a) => ({
            audioId: a.id,
            title: a.title,
            teacherName: a.teacherName,
            coverUrl: a.coverUrl,
            audioUrl: a.audioUrl,
            format: a.format,
            durationSec: a.durationSec,
            status: 'paused',
            progress: 0,
            bytesDownloaded: 0,
            totalBytes: null,
            errorMessage: 'Download စောင့်ဆိုင်းနေသည်...',
            downloadedAt: Date.now(),
          }));
        if (additions.length === 0) return prev;
        const next = [...additions, ...prev];
        saveDownloadRecords(next);
        return next;
      });

      const runWorker = async () => {
        while (cursor < uniqueBatch.length && batchTokenRef.current === myToken) {
          const item = uniqueBatch[cursor];
          cursor += 1;
          const result = await handleStartDownload(item);
          if (batchTokenRef.current !== myToken) break;
          if (result === 'completed') completedCount += 1;
          else if (result === 'paused') pausedCount += 1;
          else failedCount += 1;
        }
      };

      const workerCount = Math.min(CONCURRENCY, uniqueBatch.length);
      void Promise.all(Array.from({ length: workerCount }, () => runWorker())).then(() => {
        if (batchTokenRef.current !== myToken) return;
        if (failedCount === 0 && pausedCount === 0) {
          setToastMsg(
            `Download All ပြီးစီးပါပြီ (${completedCount}/${uniqueBatch.length} ပုဒ်လုံး Offline သိမ်းဆည်းပြီး)`
          );
        } else {
          setToastMsg(
            `ပြီးစီး ${completedCount} · မအောင်မြင် ${failedCount}${pausedCount > 0 ? ` · ရပ်ထား ${pausedCount}` : ''} — သိမ်းဆည်းထားသည် → Offline တွင် စစ်ဆေးပါ`
          );
        }
      });
    },
    [handleStartDownload]
  );

  const handleDeleteDownload = async (rec: DownloadRecord) => {
    pauseOrCancelDownload(rec.audioId);
    await removeOfflineAudio(rec.audioUrl);
    setDownloads((prev) => {
      const next = prev.filter((d) => d.audioId !== rec.audioId);
      saveDownloadRecords(next);
      return next;
    });
    void refreshStorage();
  };

  const handlePauseAllDownloads = () => {
    batchTokenRef.current += 1;
    pauseAllActiveDownloads();
    setDownloads((prev) => {
      const next = prev.map((d) =>
        d.status === 'downloading' ||
        (d.status === 'paused' && d.errorMessage === 'Download စောင့်ဆိုင်းနေသည်...')
          ? { ...d, status: 'paused' as const, bytesPerSec: null, errorMessage: 'Download ခေတ္တရပ်ထားပါသည်' }
          : d
      );
      saveDownloadRecords(next);
      return next;
    });
    setToastMsg('Download အားလုံး ခေတ္တရပ်ထားပါပြီ။');
  };

  const handleDeleteAllDownloads = async () => {
    batchTokenRef.current += 1;
    pauseAllActiveDownloads();
    await clearAllOfflineAudio();
    setDownloads([]);
    saveDownloadRecords([]);
    void refreshStorage();
    setToastMsg('Offline Download ဖိုင်အားလုံး ဖျက်ပြီးပါပြီ။');
  };

  const handleClearCache = async () => {
    batchTokenRef.current += 1;
    pauseAllActiveDownloads();
    await clearAllOfflineAudio();
    setDownloads([]);
    saveDownloadRecords([]);
    setSearchHistory([]);
    saveSearchHistory([]);
    await refreshStorage();
  };

  // Playback handlers
  const handlePlayAudio = useCallback(
    (audio: DhammaAudio, queueList: DhammaAudio[], explicitResumeSec?: number) => {
      rememberAudio(audio);
      if (currentTrack?.id === audio.id) {
        const el = document.querySelector('audio');
        if (el) {
          if (el.paused) el.play().then(() => setIsPlaying(true)).catch(() => {});
          else {
            el.pause();
            setIsPlaying(false);
          }
          return;
        }
      }

      const nextQueue = queueList.length > 0 ? queueList : [audio];
      const idx = Math.max(0, nextQueue.findIndex((a) => a.id === audio.id));
      const saved = progressMap[audio.id];
      const resume =
        explicitResumeSec !== undefined
          ? explicitResumeSec
          : saved && !saved.completed && saved.positionSec > 5
            ? saved.positionSec
            : 0;

      setQueue(nextQueue);
      setCurrentIndex(idx);
      setInitialResumeSec(resume);
      setPlayTriggerId((n) => n + 1);
    },
    [currentTrack?.id, progressMap, rememberAudio]
  );

  const handleResumeProgress = useCallback(
    (item: PlaybackProgress) => {
      const cached = knownAudiosMap[item.audioId];
      if (cached) {
        handlePlayAudio(cached, [cached], item.completed ? 0 : item.positionSec);
        return;
      }
      if (!item.audioUrl) return;
      const reconstructed: DhammaAudio = {
        id: item.audioId,
        title: item.title,
        teacherId: item.teacherId || 'local',
        teacherName: item.teacherName,
        categoryId: item.categoryId || 'cat-discourse',
        categoryName: item.categoryName || 'တရားပွဲအသံဖိုင်များ',
        audioUrl: item.audioUrl,
        coverUrl: item.coverUrl,
        durationSec: item.durationSec,
        format: item.format || 'MP3',
        description: '',
        playCount: 0,
        featured: false,
        published: true,
        downloadable: true,
        createdAt: item.updatedAt,
        updatedAt: item.updatedAt,
        updatedBy: 'local',
      };
      handlePlayAudio(reconstructed, [reconstructed], item.completed ? 0 : item.positionSec);
    },
    [knownAudiosMap, handlePlayAudio]
  );

  const handleProgressSave = useCallback(
    (audio: DhammaAudio, positionSec: number, durationSec: number, completed: boolean) => {
      setProgressMap((prev) => {
        const next: Record<string, PlaybackProgress> = {
          ...prev,
          [audio.id]: {
            audioId: audio.id,
            title: audio.title,
            teacherId: audio.teacherId,
            teacherName: audio.teacherName,
            categoryId: audio.categoryId,
            categoryName: audio.categoryName,
            audioUrl: audio.audioUrl,
            format: audio.format,
            coverUrl: audio.coverUrl,
            positionSec: completed ? 0 : Math.floor(positionSec),
            durationSec: durationSec > 0 ? Math.round(durationSec) : audio.durationSec,
            completed,
            updatedAt: Date.now(),
          },
        };
        writeLocal(LOCAL_KEYS.PROGRESS, next);
        return next;
      });
    },
    []
  );

  const handleDurationResolved = useCallback((audioId: string, durationSec: number) => {
    setQueue((prev) =>
      prev.map((a) => (a.id === audioId && a.durationSec === 0 ? { ...a, durationSec } : a))
    );
  }, []);

  // Share state & real working Share handlers (never expose external source URLs)
  const [toastMsg, setToastMsg] = useState<string | null>(null);

  useEffect(() => {
    if (!toastMsg) return;
    const id = window.setTimeout(() => setToastMsg(null), 2600);
    return () => window.clearTimeout(id);
  }, [toastMsg]);

  const showToast = useCallback((msg: string) => {
    setToastMsg(msg);
  }, []);

  const triggerShare = useCallback(
    async (payload: SharePayload) => {
      const result = await tryNativeShare(payload);
      if (result === 'shared') {
        showToast('မျှဝေပြီးပါပြီ။');
      } else if (result === 'fallback') {
        setSharePayload(payload);
      }
    },
    [showToast]
  );

  const handleShareApp = useCallback(() => {
    void triggerShare({
      title: 'DHAMMA AUDIO',
      subtitle: 'မြန်မာဗုဒ္ဓဘာသာ တရားတော် အသံစုစည်းမှု',
      text: 'DHAMMA AUDIO — မြန်မာဆရာတော်ကြီးများ၏ တရားတော်အသံဖိုင်များကို အေးချမ်းစွာ နာယူနိုင်သော App',
      url: buildAppShareUrl(),
    });
  }, [triggerShare]);

  const handleShareAudio = useCallback(
    (audio: DhammaAudio) => {
      void triggerShare({
        title: audio.title,
        subtitle: audio.teacherName,
        text: `${audio.title} — ${audio.teacherName} (DHAMMA AUDIO)`,
        url: buildAppShareUrl({ audioId: audio.id }),
      });
    },
    [triggerShare]
  );

  const handleShareTeacher = useCallback(
    (teacher: Teacher) => {
      void triggerShare({
        title: teacher.name,
        subtitle: 'ဆရာတော်ကြီး၏ တရားတော်စုစည်းမှု',
        text: `${teacher.name} ၏ တရားတော်များကို DHAMMA AUDIO တွင် နာယူပါ`,
        url: buildAppShareUrl({ sayadawId: teacher.id }),
      });
    },
    [triggerShare]
  );

  // Merge Featured & Popular Sayadaws with any custom Firestore teachers
  const featuredSayadaws = useMemo(() => {
    const base = overview?.featuredSayadaws || [];
    if (firestoreTeachers.length === 0) return base;
    const seen = new Set(base.map((t) => t.id));
    return [...firestoreTeachers.filter((t) => t.featured && !seen.has(t.id)), ...base];
  }, [overview?.featuredSayadaws, firestoreTeachers]);

  const popularSayadaws = useMemo(() => {
    const base = overview?.popularSayadaws || [];
    if (firestoreTeachers.length === 0) return base;
    const seen = new Set(base.map((t) => t.id));
    return [...firestoreTeachers.filter((t) => !seen.has(t.id)), ...base];
  }, [overview?.popularSayadaws, firestoreTeachers]);

  const latestAudios = useMemo(() => {
    const base = overview?.latestAudios || [];
    if (publishedCustomAudios.length === 0) return base;
    const seen = new Set(base.map((a) => a.id));
    return [...publishedCustomAudios.filter((a) => !seen.has(a.id)), ...base];
  }, [overview?.latestAudios, publishedCustomAudios]);

  const heroAudio = useMemo(() => {
    return (
      publishedCustomAudios.find((a) => a.featured) ||
      overview?.heroTalk ||
      latestAudios[0] ||
      null
    );
  }, [publishedCustomAudios, overview?.heroTalk, latestAudios]);

  // ---------------------------------------------------------------------------
  // Isolated Admin Route (/admin or #/admin) — Completely hidden from normal users
  // ---------------------------------------------------------------------------
  if (adminRoute) {
    return (
      <div className="min-h-[100dvh] canvas-obsidian text-slate-900 dark:text-[#F2EFE9] transition-colors duration-200">
        <header className="sticky top-0 z-30 h-14 md:h-16 border-b border-slate-900/[0.07] dark:border-white/[0.08] bg-[#F6F4EF]/85 dark:bg-[#0B0E12]/82 backdrop-blur-xl">
          <div className="max-w-6xl mx-auto h-full px-4 sm:px-6 flex items-center justify-between gap-4">
            <button
              type="button"
              onClick={exitAdminRoute}
              className="text-base font-bold tracking-tight whitespace-nowrap"
            >
              DHAMMA AUDIO · ADMIN
            </button>
            <button
              type="button"
              onClick={exitAdminRoute}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-medium bg-slate-900/[0.06] dark:bg-white/[0.08]"
            >
              <ArrowLeft className="w-3.5 h-3.5" />
              App သို့ ပြန်သွားရန်
            </button>
          </div>
        </header>

        <main className="max-w-6xl mx-auto px-4 sm:px-6 py-8">
          {adminAuthChecking ? (
            <div className="max-w-md mx-auto glass-panel rounded-3xl p-8 text-center space-y-3 mt-12">
              <Loader2 className="w-6 h-6 animate-spin text-[#D9A14A] mx-auto" />
              <p className="text-sm font-medium">Admin ခွင့်ပြုချက် စစ်ဆေးနေပါသည်...</p>
            </div>
          ) : isAdminVerified && adminUser ? (
            <AdminDashboard
              teachers={firestoreTeachers}
              categories={
                firestoreCategories.length > 0
                  ? firestoreCategories
                  : CANONICAL_CATEGORIES.map((c) => ({ ...c, createdAt: 0, updatedAt: 0 }))
              }
              audios={firestoreAudios}
              adminEmail={adminUser.email}
              onRefreshCatalog={() => loadFirestoreCatalog(true)}
              onRefreshLibrary={() => void loadLibraryOverview()}
              onSignOut={handleAdminSignOut}
              onBack={exitAdminRoute}
            />
          ) : (
            <div className="max-w-md mx-auto glass-panel rounded-3xl p-7 sm:p-8 space-y-5 mt-12">
              <div className="w-12 h-12 rounded-2xl bg-[#D9A14A]/15 border border-[#D9A14A]/35 flex items-center justify-center text-[#D9A14A]">
                <ShieldCheck className="w-6 h-6" />
              </div>
              <div className="space-y-1.5">
                <h1 className="text-xl font-semibold">Admin Content Management</h1>
                <p className="text-xs text-slate-500 dark:text-[#9E9A90] leading-relaxed">
                  ဤစာမျက်နှာသည် ခွင့်ပြုပြီးသား Admin အတွက်သာ ဖြစ်ပါသည်။ Client App မှ Admin အကောင့် အသစ်ဖန်တီး၍ မရပါ။
                </p>
              </div>
              {adminAuthError && (
                <div className="rounded-xl bg-red-500/12 border border-red-500/30 px-3.5 py-2.5 text-xs text-red-600 dark:text-red-300">
                  {adminAuthError}
                </div>
              )}
              <button
                type="button"
                onClick={() => void handleAdminSignIn()}
                className="w-full h-11 rounded-xl bg-[#D9A14A] text-[#0B0E12] text-sm font-semibold hover:bg-[#E5B363] transition-colors"
              >
                Verified Admin ဖြင့် ဝင်ရောက်ရန်
              </button>
              <button
                type="button"
                onClick={exitAdminRoute}
                className="w-full h-10 rounded-xl bg-slate-900/[0.06] dark:bg-white/[0.07] text-xs font-medium"
              >
                ပုံမှန် တရားနာ App သို့ ပြန်သွားရန်
              </button>
            </div>
          )}
        </main>
      </div>
    );
  }

  const hasMiniPlayer = Boolean(currentTrack);

  // ---------------------------------------------------------------------------
  // Regular Listener App — ZERO Login / Register / Google Sign-In UI
  // ---------------------------------------------------------------------------
  return (
    <div className="min-h-[100dvh] canvas-obsidian text-[#2D2218]">
      {/* Desktop & Mobile Top Header — Serene Warm Ivory */}
      <header className="sticky top-0 z-30 h-14 md:h-16 border-b border-[#5C442A]/10 bg-[#FAF6EE]/90 backdrop-blur-xl">
        <div className="max-w-6xl mx-auto h-full px-4 sm:px-6 flex items-center justify-between gap-6">
          <button
            type="button"
            onClick={() => {
              setSelectedTeacher(null);
              setActiveTab('home');
            }}
            className="inline-flex items-center gap-2.5 text-left whitespace-nowrap shrink-0"
          >
            <span className="relative w-9 h-9 rounded-xl overflow-hidden bg-[#F6F1E4] ring-1 ring-[#9F742C]/35 shadow-sm shrink-0">
              <img
                src={APP_IMAGES.appIcon}
                alt="DHAMMA AUDIO"
                className="w-full h-full object-cover"
              />
            </span>
            <span className="text-[15px] sm:text-base font-bold tracking-tight text-[#2D2218]">
              DHAMMA AUDIO
            </span>
          </button>

          <nav
            aria-label="အဓိက မီနူး"
            className="hidden md:flex items-center gap-5 text-sm font-medium"
          >
            {(
              [
                { id: 'home', label: 'ပင်မ', Icon: PagodaHomeIcon },
                { id: 'dhamma', label: 'တရားတော်များ', Icon: DharmaAudioIcon },
                { id: 'teachers', label: 'ဆရာတော်များ', Icon: SanghaIcon },
                { id: 'saved', label: 'သိမ်းဆည်းထားသည်', Icon: SacredBookmarkIcon },
                { id: 'settings', label: 'ဆက်တင်', Icon: LotusSettingsIcon },
              ] as const
            ).map(({ id, label, Icon }) => {
              const active = activeTab === id;
              return (
                <button
                  key={id}
                  type="button"
                  onClick={() => {
                    if (id !== 'teachers') setSelectedTeacher(null);
                    setActiveTab(id);
                  }}
                  className={`inline-flex items-center gap-1.5 py-1.5 whitespace-nowrap shrink-0 transition-colors border-b-2 ${
                    active
                      ? 'text-[#8C6423] border-[#AD8037] font-semibold'
                      : 'text-[#6B5A4A] border-transparent hover:text-[#2D2218]'
                  }`}
                >
                  <Icon active={active} className="w-[17px] h-[17px] shrink-0" />
                  <span>{label}</span>
                </button>
              );
            })}
          </nav>

          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={handleShareApp}
              aria-label="DHAMMA AUDIO ကို မျှဝေရန်"
              className="inline-flex items-center gap-1.5 h-9 px-3 rounded-xl sacred-icon-badge hover:brightness-[0.97] active:scale-[0.98] transition-all text-xs font-semibold whitespace-nowrap shrink-0"
            >
              <SacredShareIcon className="w-3.5 h-3.5" />
              <span className="hidden sm:inline">မျှဝေရန်</span>
            </button>
          </div>
        </div>
      </header>

      {/* Offline Banner */}
      {!isOnline && (
        <div
          role="alert"
          className="bg-amber-600 text-white text-xs py-2 px-4 text-center flex items-center justify-center gap-2"
        >
          <WifiOff className="w-4 h-4 shrink-0" />
          <span>
            အင်တာနက် ပြတ်တောက်နေပါသည်။ သိမ်းဆည်းထားသည် → Offline မှ တရားတော်များကို ဆက်လက်နားထောင်နိုင်ပါသည်။
          </span>
        </div>
      )}

      {/* Firestore Daily Free Quota Banner */}
      {quotaError && (
        <div className="bg-red-600/95 text-white text-xs py-2.5 px-4 text-center">
          Firestore free tier daily quota ပြည့်သွားပါသည်။ —{' '}
          <a
            href={getFirebaseUpgradeUrl()}
            target="_blank"
            rel="noopener noreferrer"
            className="underline font-semibold"
          >
            Console
          </a>
        </div>
      )}

      {/* Main Content */}
      <main
        className={`max-w-6xl mx-auto px-4 sm:px-6 pt-6 sm:pt-9 ${
          hasMiniPlayer ? 'pb-40 md:pb-28' : 'pb-24 md:pb-14'
        }`}
      >
        {libraryError && (
          <div className="mb-5 rounded-xl bg-amber-500/10 border border-amber-500/25 px-4 py-3 text-xs text-amber-800 dark:text-amber-300 flex items-center justify-between gap-3">
            <span>{libraryError}</span>
            <button
              type="button"
              onClick={() => void loadLibraryOverview()}
              className="px-3 py-1 rounded-lg bg-[#D9A14A] text-[#0B0E12] font-semibold shrink-0"
            >
              ပြန်ကြိုးစားရန်
            </button>
          </div>
        )}

        <AnimatePresence mode="wait">
          <motion.div
            key={activeTab}
            initial={{ opacity: 0, y: 8 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -4 }}
            transition={{ duration: 0.22, ease: 'easeOut' }}
          >
            {activeTab === 'home' ? (
              <HomeView
                stats={overview?.stats ?? null}
                heroAudio={heroAudio}
                featuredSayadaws={featuredSayadaws}
                popularSayadaws={popularSayadaws}
                categories={mergedCategories}
                latestAudios={latestAudios}
                popularAudios={overview?.popularAudios || []}
                recentItems={recentProgressItems}
                loading={libraryLoading}
                continueItem={continueItem}
                currentAudioId={currentTrack?.id ?? null}
                isPlaying={isPlaying}
                favoriteAudioIds={favoriteAudioIds}
                notificationsEnabled={settings.notificationsEnabled}
                onToggleNotifications={() =>
                  handleUpdateSettings({ notificationsEnabled: !settings.notificationsEnabled })
                }
                onOpenSearch={() => setActiveTab('dhamma')}
                onSelectCategory={(catId) => {
                  setSelectedCategoryId(catId);
                  setActiveTab('dhamma');
                }}
                onSelectTeacher={(teacher) => {
                  rememberTeacher(teacher);
                  setSelectedTeacher(teacher);
                  setActiveTab('teachers');
                }}
                onViewAllTeachers={() => {
                  setSelectedTeacher(null);
                  setActiveTab('teachers');
                }}
                onViewAllAudios={() => {
                  setSelectedCategoryId('all');
                  setActiveTab('dhamma');
                }}
                canInstallApp={
                  !pwaInstall.isNativeApk &&
                  !pwaInstall.isInstalled &&
                  pwaInstall.canPromptDirectly
                }
                onInstallApp={() => {
                  void pwaInstall.triggerInstall().then((res) => {
                    if (res === 'accepted') showToast('DHAMMA AUDIO ကို ထည့်သွင်းပြီးပါပြီ။');
                  });
                }}
                onPlayAudio={handlePlayAudio}
                onResumeProgress={handleResumeProgress}
                onToggleFavoriteAudio={handleToggleFavoriteAudio}
                onShareAudio={handleShareAudio}
              />
            ) : activeTab === 'dhamma' ? (
              <LibraryView
                customAudios={publishedCustomAudios}
                categories={mergedCategories}
                initialCategoryId={selectedCategoryId}
                searchHistory={searchHistory}
                favoriteAudioIds={favoriteAudioIds}
                downloadsById={downloadsById}
                playlists={playlists}
                currentAudioId={currentTrack?.id ?? null}
                isPlaying={isPlaying}
                onAddSearchHistory={(term) => {
                  setSearchHistory((prev) => {
                    const next = [term, ...prev.filter((i) => i !== term)].slice(0, 15);
                    saveSearchHistory(next);
                    return next;
                  });
                }}
                onClearSearchHistory={() => {
                  setSearchHistory([]);
                  saveSearchHistory([]);
                }}
                onCategoryChange={setSelectedCategoryId}
                onPlayAudio={handlePlayAudio}
                onToggleFavorite={handleToggleFavoriteAudio}
                onDownload={handleStartDownload}
                onCancelDownload={pauseOrCancelDownload}
                onAddToPlaylist={handleAddToPlaylist}
                onCreatePlaylistWithAudio={(name, audioId) =>
                  handleCreatePlaylist(name, '', [audioId])
                }
              />
            ) : activeTab === 'teachers' ? (
              <TeachersView
                customTeachers={firestoreTeachers}
                customAudios={publishedCustomAudios}
                categories={mergedCategories}
                selectedTeacher={selectedTeacher}
                favoriteTeacherIds={favoriteTeacherIds}
                favoriteAudioIds={favoriteAudioIds}
                downloadsById={downloadsById}
                currentAudioId={currentTrack?.id ?? null}
                isPlaying={isPlaying}
                onSelectTeacher={(t) => {
                  if (t) rememberTeacher(t);
                  setSelectedTeacher(t);
                }}
                onToggleFavoriteTeacher={handleToggleFavoriteTeacher}
                onToggleFavoriteAudio={handleToggleFavoriteAudio}
                onPlayAudio={handlePlayAudio}
                onDownload={handleStartDownload}
                onBatchDownload={handleBatchDownload}
                onShareTeacher={handleShareTeacher}
              />
            ) : activeTab === 'saved' ? (
              <SavedView
                audios={savedAudioPool}
                teachers={savedTeacherPool}
                favoriteAudioIds={favoriteAudioIds}
                favoriteTeacherIds={favoriteTeacherIds}
                playlists={playlists}
                downloads={downloads}
                storageInfo={storageInfo}
                currentAudioId={currentTrack?.id ?? null}
                isPlaying={isPlaying}
                onPlayAudio={handlePlayAudio}
                onSelectTeacher={(teacher) => {
                  setSelectedTeacher(teacher);
                  setActiveTab('teachers');
                }}
                onToggleFavoriteAudio={handleToggleFavoriteAudio}
                onToggleFavoriteTeacher={handleToggleFavoriteTeacher}
                onCreatePlaylist={(name, desc) => handleCreatePlaylist(name, desc)}
                onDeletePlaylist={handleDeletePlaylist}
                onRemoveFromPlaylist={handleRemoveFromPlaylist}
                onRetryDownload={handleStartDownload}
                onPauseDownload={pauseOrCancelDownload}
                onPauseAllDownloads={handlePauseAllDownloads}
                onDeleteDownload={(rec) => void handleDeleteDownload(rec)}
                onDeleteAllDownloads={() => void handleDeleteAllDownloads()}
              />
            ) : (
              <SettingsView
                settings={settings}
                storageInfo={storageInfo}
                downloadCount={downloads.filter((d) => d.status === 'completed').length}
                searchHistoryCount={searchHistory.length}
                stats={overview?.stats ?? null}
                categoryCount={mergedCategories.length}
                onUpdateSettings={handleUpdateSettings}
                onClearCache={handleClearCache}
                onShareApp={handleShareApp}
                onBack={handleBackNavigation}
                onRequestExit={() => setExitDialogOpen(true)}
              />
            )}
          </motion.div>
        </AnimatePresence>
      </main>

      {/* Persistent Mini Player & Expandable Full Audio Player */}
      <FullAudioPlayer
        queue={queue}
        currentIndex={currentIndex}
        initialPositionSec={initialResumeSec}
        playTriggerId={playTriggerId}
        isPlaying={isPlaying}
        defaultSpeed={settings.defaultSpeed}
        isFavorite={currentTrack ? favoriteAudioIds.has(currentTrack.id) : false}
        downloadRecord={currentTrack ? downloadsById.get(currentTrack.id) : undefined}
        onPlayingChange={setIsPlaying}
        onSelectIndex={(idx) => {
          setCurrentIndex(idx);
          setInitialResumeSec(0);
          setPlayTriggerId((n) => n + 1);
        }}
        onRemoveFromQueue={(idx) => {
          setQueue((prev) => {
            const next = prev.filter((_, i) => i !== idx);
            if (idx < currentIndex) setCurrentIndex((c) => Math.max(0, c - 1));
            else if (idx === currentIndex && next.length > 0) {
              setCurrentIndex(Math.min(idx, next.length - 1));
              setPlayTriggerId((n) => n + 1);
            }
            return next;
          });
        }}
        onToggleFavorite={handleToggleFavoriteAudio}
        onShare={handleShareAudio}
        onDownload={handleStartDownload}
        onCancelDownload={pauseOrCancelDownload}
        onDurationResolved={handleDurationResolved}
        onProgressSave={handleProgressSave}
        onClose={() => {
          setQueue([]);
          setCurrentIndex(-1);
          setIsPlaying(false);
        }}
      />

      {/* Interactive Share Sheet Modal (fallback when native share is unavailable) */}
      <ShareSheet
        payload={sharePayload}
        onClose={() => setSharePayload(null)}
        onCopied={showToast}
      />

      {/* App Exit Confirmation Dialog (triggered only when pressing Back on Home page) */}
      <AnimatePresence>
        {exitDialogOpen && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.16 }}
            role="dialog"
            aria-modal="true"
            aria-labelledby="exit-confirm-title"
            className="fixed inset-0 z-[80] bg-[#241C14]/60 flex items-center justify-center p-4"
            onClick={(e) => {
              if (e.target === e.currentTarget) handleDismissExit();
            }}
          >
            <motion.div
              initial={{ opacity: 0, scale: 0.96, y: 8 }}
              animate={{ opacity: 1, scale: 1, y: 0 }}
              exit={{ opacity: 0, scale: 0.96, y: 6 }}
              transition={{ duration: 0.18, ease: 'easeOut' }}
              className="bg-[#FCFAF4] border border-[#9F742C]/25 shadow-xl w-full max-w-sm rounded-3xl p-6 space-y-4 text-[#241C14]"
            >
              <div className="space-y-1.5">
                <h2 id="exit-confirm-title" className="text-base font-bold text-[#241C14]">
                  DHAMMA AUDIO မှ ထွက်ခွာတော့မှာလား?
                </h2>
                <p className="text-xs text-[#5E4E3E] leading-relaxed">
                  နောက်ခံတွင် Audio ဖွင့်နေပါက ဆက်လက်နားထောင်လိုလျှင် ဆက်လက်အသုံးပြုမည်ကို ရွေးချယ်နိုင်ပါသည်။
                </p>
              </div>
              <div className="flex items-center justify-end gap-2 pt-1">
                <button
                  type="button"
                  onClick={handleDismissExit}
                  className="h-10 px-3.5 rounded-xl bg-[#EDE6D8] text-[#241C14] text-xs font-semibold hover:bg-[#E3DAC8] transition-colors whitespace-nowrap"
                >
                  ဆက်လက်အသုံးပြုမည်
                </button>
                <button
                  type="button"
                  onClick={handleConfirmExit}
                  className="h-10 px-4 rounded-xl bg-[#9F742C] text-[#FCFBF7] text-xs font-semibold shadow-sm hover:bg-[#876021] transition-colors whitespace-nowrap"
                >
                  App မှ ထွက်မည်
                </button>
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Subtle Floating Toast */}
      <AnimatePresence>
        {toastMsg && (
          <motion.div
            initial={{ opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: 8 }}
            transition={{ duration: 0.18 }}
            role="status"
            aria-live="polite"
            className="fixed bottom-20 md:bottom-8 left-1/2 -translate-x-1/2 z-[70] px-4 py-2.5 rounded-xl bg-[#2D2218] text-[#FAF6EE] border border-[#AD8037]/40 shadow-lg text-xs font-medium whitespace-nowrap pointer-events-none"
          >
            {toastMsg}
          </motion.div>
        )}
      </AnimatePresence>

      {/* 5-Tab Mobile Bottom Navigation Bar (Warm Ivory & Sacred Gold Icons) */}
      <nav
        aria-label="အောက်ခြေ မီနူး"
        className="md:hidden fixed bottom-0 left-0 right-0 z-40 h-[68px] border-t border-[#AD8037]/18 bg-[#FAF6EE]/96 backdrop-blur-xl grid grid-cols-5 items-center pb-[env(safe-area-inset-bottom)] shadow-[0_-6px_24px_-16px_rgba(45,34,24,0.22)]"
      >
        {(
          [
            { id: 'home', label: 'ပင်မ', Icon: PagodaHomeIcon },
            { id: 'dhamma', label: 'တရားတော်', Icon: DharmaAudioIcon },
            { id: 'teachers', label: 'ဆရာတော်', Icon: SanghaIcon },
            { id: 'saved', label: 'သိမ်းထား', Icon: SacredBookmarkIcon },
            { id: 'settings', label: 'ဆက်တင်', Icon: LotusSettingsIcon },
          ] as const
        ).map(({ id, label, Icon }) => {
          const active = activeTab === id;
          return (
            <button
              key={id}
              type="button"
              onClick={() => {
                if (id !== 'teachers') setSelectedTeacher(null);
                setActiveTab(id);
              }}
              className={`min-h-[48px] flex flex-col items-center justify-center gap-1 transition-all ${
                active ? 'text-[#8C6423] font-semibold' : 'text-[#7C6B5B]'
              }`}
            >
              <span
                className={`flex items-center justify-center w-10 h-7 rounded-xl transition-all ${
                  active
                    ? 'bg-[#AD8037]/16 ring-1 ring-[#AD8037]/30 text-[#8C6423]'
                    : 'bg-transparent'
                }`}
              >
                <Icon active={active} className="w-[19px] h-[19px]" />
              </span>
              <span className="text-[10px] leading-none truncate max-w-[66px]">{label}</span>
            </button>
          );
        })}
      </nav>
    </div>
  );
}
