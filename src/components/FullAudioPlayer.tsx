import { useCallback, useEffect, useRef, useState } from 'react';
import {
  AlertCircle,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Download,
  Gauge,
  Heart,
  ListMusic,
  Loader2,
  Moon,
  Repeat,
  Repeat1,
  RotateCcw,
  RotateCw,
  Share2,
  Shuffle,
  Volume1,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';
import { APP_IMAGES, resolveCoverForCategory } from '../lib/mediaAssets';
import { getOfflinePlaybackBlobUrl } from '../lib/offlineStorage';
import type { DhammaAudio, DownloadRecord, RepeatMode } from '../types/app';
import { formatTime } from '../utils/format';

/** Solid-filled rounded native music-player transport icons */
function SolidPlayIcon({ className = 'w-6 h-6' }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true" className={className}>
      <path d="M7.8 4.65c0-1.18 1.28-1.91 2.3-1.31l10.25 6.01c1 .59 1 2.03 0 2.62L10.1 17.98c-1.02.6-2.3-.13-2.3-1.31V4.65z" transform="translate(0 1.34)" />
    </svg>
  );
}

function SolidPauseIcon({ className = 'w-6 h-6' }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true" className={className}>
      <rect x="6" y="4.5" width="4.4" height="15" rx="2.1" />
      <rect x="13.6" y="4.5" width="4.4" height="15" rx="2.1" />
    </svg>
  );
}

function SolidPrevIcon({ className = 'w-5 h-5' }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true" className={className}>
      <rect x="4.5" y="5" width="2.8" height="14" rx="1.4" />
      <path d="M18.6 5.65c0-1.06-1.15-1.72-2.06-1.18l-8.1 4.82a1.37 1.37 0 0 0 0 2.36l8.1 4.82c.91.54 2.06-.12 2.06-1.18V5.65z" transform="translate(0 1.53)" />
    </svg>
  );
}

function SolidNextIcon({ className = 'w-5 h-5' }: { className?: string }) {
  return (
    <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true" className={className}>
      <rect x="16.7" y="5" width="2.8" height="14" rx="1.4" />
      <path d="M5.4 5.65c0-1.06 1.15-1.72 2.06-1.18l8.1 4.82a1.37 1.37 0 0 1 0 2.36l-8.1 4.82c-.91.54-2.06-.12-2.06-1.18V5.65z" transform="translate(0 1.53)" />
    </svg>
  );
}

const SPEEDS = [0.5, 0.75, 1, 1.25, 1.5, 1.75, 2] as const;

type SleepMode = 'off' | '15' | '30' | '45' | '60' | 'custom' | 'end';

interface FullAudioPlayerProps {
  queue: DhammaAudio[];
  currentIndex: number;
  initialPositionSec: number;
  playTriggerId: number;
  isPlaying: boolean;
  defaultSpeed: number;
  isFavorite: boolean;
  downloadRecord?: DownloadRecord;
  onPlayingChange: (playing: boolean) => void;
  onSelectIndex: (index: number) => void;
  onRemoveFromQueue: (index: number) => void;
  onToggleFavorite: (audio: DhammaAudio) => void;
  onDownload: (audio: DhammaAudio) => void;
  onCancelDownload: (audioId: string) => void;
  onDurationResolved: (audioId: string, durationSec: number) => void;
  onProgressSave: (
    audio: DhammaAudio,
    positionSec: number,
    durationSec: number,
    completed: boolean
  ) => void;
  onShare?: (audio: DhammaAudio) => void;
  onClose: () => void;
}

export function FullAudioPlayer({
  queue,
  currentIndex,
  initialPositionSec,
  playTriggerId,
  isPlaying,
  defaultSpeed,
  isFavorite,
  downloadRecord,
  onPlayingChange,
  onSelectIndex,
  onRemoveFromQueue,
  onToggleFavorite,
  onDownload,
  onCancelDownload,
  onDurationResolved,
  onProgressSave,
  onShare,
  onClose,
}: FullAudioPlayerProps) {
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const blobUrlRef = useRef<string | null>(null);
  const pendingSeekRef = useRef<number | null>(null);
  const lastSavedRef = useRef<number>(0);

  const track = currentIndex >= 0 && currentIndex < queue.length ? queue[currentIndex] : null;
  const trackRef = useRef<DhammaAudio | null>(track);
  trackRef.current = track;

  const [expanded, setExpanded] = useState(false);
  const [showQueue, setShowQueue] = useState(false);
  const [showSpeedMenu, setShowSpeedMenu] = useState(false);
  const [showSleepMenu, setShowSleepMenu] = useState(false);
  const [customSleepMin, setCustomSleepMin] = useState('20');
  const [buffering, setBuffering] = useState(false);
  const [isOfflineSource, setIsOfflineSource] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState<number>(0);
  const [bufferedEnd, setBufferedEnd] = useState(0);
  const [speed, setSpeed] = useState<number>(defaultSpeed || 1);
  const [repeatMode, setRepeatMode] = useState<RepeatMode>('off');
  const [shuffle, setShuffle] = useState(false);
  const [volume, setVolume] = useState(1);
  const [muted, setMuted] = useState(false);
  const [sleepMode, setSleepMode] = useState<SleepMode>('off');
  const [sleepRemainingSec, setSleepRemainingSec] = useState<number | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [retryCount, setRetryCount] = useState(0);
  const [shareCopied, setShareCopied] = useState(false);
  const [imgFailed, setImgFailed] = useState(false);

  // Isolated Bottom-Sheet Drag & Scroll Lock State
  const sheetRef = useRef<HTMLDivElement | null>(null);
  const miniDragRef = useRef<{ startX: number; startY: number; active: boolean } | null>(null);
  const sheetDragRef = useRef<{
    startX: number;
    startY: number;
    startTime: number;
    dragging: boolean;
  } | null>(null);
  const [sheetDragY, setSheetDragY] = useState(0);
  const [isSheetDragging, setIsSheetDragging] = useState(false);

  // Lock background page scroll cleanly while Full Audio Player is open
  useEffect(() => {
    if (!expanded || typeof document === 'undefined' || typeof window === 'undefined') return;
    const savedY = window.scrollY;
    const html = document.documentElement;
    const body = document.body;
    const prevHtmlOverflow = html.style.overflow;
    const prevBodyOverflow = body.style.overflow;
    const prevBodyPosition = body.style.position;
    const prevBodyTop = body.style.top;
    const prevBodyWidth = body.style.width;
    const prevBodyOverscroll = body.style.overscrollBehavior;

    html.style.overflow = 'hidden';
    body.style.overflow = 'hidden';
    body.style.position = 'fixed';
    body.style.top = `-${savedY}px`;
    body.style.width = '100%';
    body.style.overscrollBehavior = 'none';

    return () => {
      html.style.overflow = prevHtmlOverflow;
      body.style.overflow = prevBodyOverflow;
      body.style.position = prevBodyPosition;
      body.style.top = prevBodyTop;
      body.style.width = prevBodyWidth;
      body.style.overscrollBehavior = prevBodyOverscroll;
      window.scrollTo(0, savedY);
      setSheetDragY(0);
      setIsSheetDragging(false);
    };
  }, [expanded]);

  const isInteractiveTouchTarget = (target: EventTarget | null, allowHeaderButton = false): boolean => {
    if (!(target instanceof HTMLElement)) return false;
    const interactive = target.closest('input, select, textarea, a, button[data-no-drag="true"]');
    if (interactive) return true;
    if (!allowHeaderButton && target.closest('button')) return true;
    return false;
  };

  const handleMiniTouchStart = (e: React.TouchEvent<HTMLDivElement>) => {
    if (e.touches.length !== 1) return;
    const t = e.touches[0];
    // Preserve Android edge back gesture
    if (t.clientX < 24 || t.clientX > window.innerWidth - 24) return;
    if (isInteractiveTouchTarget(e.target, true)) return;
    miniDragRef.current = { startX: t.clientX, startY: t.clientY, active: true };
  };

  const handleMiniTouchMove = (e: React.TouchEvent<HTMLDivElement>) => {
    const state = miniDragRef.current;
    if (!state || !state.active || e.touches.length !== 1) return;
    const t = e.touches[0];
    const dx = t.clientX - state.startX;
    const dy = t.clientY - state.startY;
    // Cancel if horizontal gesture
    if (Math.abs(dx) > Math.abs(dy) && Math.abs(dx) > 12) {
      state.active = false;
      return;
    }
    // Block background page scroll while vertically pulling the mini player
    if (Math.abs(dy) > 8) {
      e.stopPropagation();
    }
  };

  const handleMiniTouchEnd = (e: React.TouchEvent<HTMLDivElement>) => {
    const state = miniDragRef.current;
    miniDragRef.current = null;
    if (!state || !state.active || e.changedTouches.length === 0) return;
    const t = e.changedTouches[0];
    const dy = t.clientY - state.startY;
    const dx = Math.abs(t.clientX - state.startX);
    if (dy <= -36 && Math.abs(dy) > dx * 1.2) {
      setExpanded(true);
    }
  };

  const handleSheetTouchStart = (e: React.TouchEvent<HTMLDivElement>) => {
    if (e.touches.length !== 1) return;
    const t = e.touches[0];
    // Preserve Android system edge Back gesture
    if (t.clientX < 24 || t.clientX > window.innerWidth - 24) return;
    // Ignore buttons, range scrubbers, and selects so clicks never trigger drags
    if (isInteractiveTouchTarget(e.target, false)) return;
    const el = sheetRef.current;
    if (el && el.scrollTop > 2) return;
    sheetDragRef.current = {
      startX: t.clientX,
      startY: t.clientY,
      startTime: Date.now(),
      dragging: false,
    };
  };

  const handleSheetTouchMove = (e: React.TouchEvent<HTMLDivElement>) => {
    const state = sheetDragRef.current;
    if (!state || e.touches.length !== 1) return;
    const el = sheetRef.current;
    const t = e.touches[0];
    const dx = t.clientX - state.startX;
    const dy = t.clientY - state.startY;

    if (!state.dragging) {
      // Allow horizontal gestures or upward internal scrolling
      if (Math.abs(dx) > Math.abs(dy) * 0.85 || dy < 0) {
        sheetDragRef.current = null;
        return;
      }
      // Only start dragging sheet downward when scrolled to the very top
      if (dy > 10 && (!el || el.scrollTop <= 2)) {
        state.dragging = true;
        setIsSheetDragging(true);
      } else {
        return;
      }
    }

    if (state.dragging) {
      e.stopPropagation();
      const clamped = Math.max(0, dy);
      setSheetDragY(clamped);
    }
  };

  const handleSheetTouchEnd = () => {
    const state = sheetDragRef.current;
    sheetDragRef.current = null;
    if (!state || !state.dragging) {
      setIsSheetDragging(false);
      setSheetDragY(0);
      return;
    }
    const elapsed = Math.max(1, Date.now() - state.startTime);
    const velocity = sheetDragY / elapsed;
    setIsSheetDragging(false);
    if (sheetDragY > 96 || velocity > 0.45) {
      setSheetDragY(0);
      setExpanded(false);
    } else {
      setSheetDragY(0);
    }
  };

  const repeatRef = useRef(repeatMode);
  repeatRef.current = repeatMode;
  const shuffleRef = useRef(shuffle);
  shuffleRef.current = shuffle;
  const sleepRef = useRef(sleepMode);
  sleepRef.current = sleepMode;
  const durationRef = useRef(duration);
  durationRef.current = duration;

  useEffect(() => {
    setSpeed(defaultSpeed || 1);
  }, [defaultSpeed]);

  useEffect(() => {
    setImgFailed(false);
  }, [track?.id]);

  // Cleanup any blob URL on unmount
  useEffect(() => {
    return () => {
      if (blobUrlRef.current) {
        URL.revokeObjectURL(blobUrlRef.current);
        blobUrlRef.current = null;
      }
    };
  }, []);

  // Load track — preferring local offline cache when downloaded
  useEffect(() => {
    const audio = audioRef.current;
    if (!audio || !track) return;

    let cancelled = false;
    setErrorMessage(null);
    setBuffering(true);
    setCurrentTime(initialPositionSec > 2 ? initialPositionSec : 0);
    setDuration(track.durationSec > 0 ? track.durationSec : 0);
    setBufferedEnd(0);
    pendingSeekRef.current = initialPositionSec > 2 ? initialPositionSec : null;

    (async () => {
      if (blobUrlRef.current) {
        URL.revokeObjectURL(blobUrlRef.current);
        blobUrlRef.current = null;
      }

      const offlineUrl = await getOfflinePlaybackBlobUrl(track.audioUrl);
      if (cancelled) {
        if (offlineUrl) URL.revokeObjectURL(offlineUrl);
        return;
      }

      if (offlineUrl) {
        blobUrlRef.current = offlineUrl;
        setIsOfflineSource(true);
        audio.src = offlineUrl;
      } else {
        setIsOfflineSource(false);
        if (typeof navigator !== 'undefined' && navigator.onLine === false) {
          setBuffering(false);
          onPlayingChange(false);
          setErrorMessage(
            'အင်တာနက် ချိတ်ဆက်မှု မရှိပါ။ Offline Download လုပ်ထားသော တရားတော်များကိုသာ ဖွင့်နိုင်ပါသည်။'
          );
          return;
        }
        audio.src = track.audioUrl;
      }

      audio.playbackRate = speed;
      audio.volume = muted ? 0 : volume;
      audio.load();

      // When restored cleanly after background tab reload (playTriggerId === 0), stay paused ready to resume
      if (playTriggerId === 0) {
        if (!cancelled) {
          setBuffering(false);
          onPlayingChange(false);
        }
        return;
      }

      try {
        await audio.play();
        if (!cancelled) onPlayingChange(true);
      } catch (err: unknown) {
        const e = err as { name?: string };
        if (cancelled || e?.name === 'AbortError') return;
        setBuffering(false);
        onPlayingChange(false);
        if (e?.name === 'NotAllowedError') {
          setErrorMessage('အသံစတင်ဖွင့်ရန် Play ခလုတ်ကို နှိပ်ပေးပါ။');
        }
      }
    })();

    return () => {
      cancelled = true;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [track?.id, playTriggerId, retryCount]);

  useEffect(() => {
    if (audioRef.current) audioRef.current.playbackRate = speed;
  }, [speed]);

  useEffect(() => {
    if (audioRef.current) audioRef.current.volume = muted ? 0 : volume;
  }, [volume, muted]);

  const togglePlayPause = useCallback(() => {
    const audio = audioRef.current;
    if (!audio || !track) return;
    if (audio.paused) {
      setErrorMessage(null);
      setBuffering(true);
      audio
        .play()
        .then(() => onPlayingChange(true))
        .catch(() => {
          setBuffering(false);
          onPlayingChange(false);
          setErrorMessage('အသံဖွင့်၍ မရနိုင်ပါ။ ပြန်လည်ကြိုးစားပါ။');
        });
    } else {
      audio.pause();
      onPlayingChange(false);
      onProgressSave(track, audio.currentTime, durationRef.current, false);
    }
  }, [onPlayingChange, onProgressSave, track]);

  const seekBy = useCallback((deltaSec: number) => {
    const audio = audioRef.current;
    if (!audio || !Number.isFinite(audio.currentTime)) return;
    const max = Number.isFinite(audio.duration) ? audio.duration : audio.currentTime + Math.max(0, deltaSec);
    const next = Math.min(Math.max(0, audio.currentTime + deltaSec), max);
    audio.currentTime = next;
    setCurrentTime(next);
  }, []);

  const seekTo = useCallback((sec: number) => {
    const audio = audioRef.current;
    if (!audio) return;
    const next = Math.max(0, sec);
    audio.currentTime = next;
    setCurrentTime(next);
  }, []);

  const playPrevious = useCallback(() => {
    if (audioRef.current && audioRef.current.currentTime > 5) {
      seekTo(0);
      return;
    }
    if (currentIndex > 0) {
      onSelectIndex(currentIndex - 1);
    } else if (repeatRef.current === 'all' && queue.length > 1) {
      onSelectIndex(queue.length - 1);
    }
  }, [currentIndex, onSelectIndex, queue.length, seekTo]);

  const pickShuffledIndex = useCallback((): number => {
    if (queue.length <= 1) return currentIndex;
    let next = currentIndex;
    for (let i = 0; i < 6 && next === currentIndex; i += 1) {
      next = Math.floor(Math.random() * queue.length);
    }
    if (next === currentIndex) next = (currentIndex + 1) % queue.length;
    return next;
  }, [currentIndex, queue.length]);

  const playNext = useCallback(() => {
    if (shuffleRef.current && queue.length > 1) {
      onSelectIndex(pickShuffledIndex());
      return;
    }
    if (currentIndex < queue.length - 1) {
      onSelectIndex(currentIndex + 1);
    } else if (repeatRef.current === 'all' && queue.length > 0) {
      onSelectIndex(0);
    }
  }, [currentIndex, onSelectIndex, pickShuffledIndex, queue.length]);

  const cycleRepeat = () => {
    setRepeatMode((prev) => (prev === 'off' ? 'all' : prev === 'all' ? 'one' : 'off'));
  };

  // Sleep Timer countdown
  const startSleepMinutes = (minutes: number, mode: SleepMode) => {
    const clamped = Math.max(1, Math.min(480, Math.round(minutes)));
    setSleepMode(mode);
    setSleepRemainingSec(clamped * 60);
    setShowSleepMenu(false);
  };

  useEffect(() => {
    if (sleepMode === 'off' || sleepMode === 'end' || sleepRemainingSec === null) return;
    const timer = window.setInterval(() => {
      setSleepRemainingSec((prev) => {
        if (prev === null) return null;
        if (prev <= 1) {
          window.clearInterval(timer);
          if (audioRef.current && !audioRef.current.paused) {
            audioRef.current.pause();
            onPlayingChange(false);
            if (trackRef.current) {
              onProgressSave(
                trackRef.current,
                audioRef.current.currentTime,
                durationRef.current,
                false
              );
            }
          }
          setSleepMode('off');
          return null;
        }
        return prev - 1;
      });
    }, 1000);
    return () => window.clearInterval(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [sleepMode]);

  // Media Session API: Lock Screen, Notification & Bluetooth Headset Controls
  useEffect(() => {
    if (!track || typeof navigator === 'undefined' || !('mediaSession' in navigator)) return;
    const cover = resolveCoverForCategory(track.categoryId, track.coverUrl) || APP_IMAGES.appIcon;
    let artworkSrc = cover;
    let fallbackIcon192 = '/icon-192.png';
    let fallbackIcon512 = '/icon-512.png';
    try {
      artworkSrc = new URL(cover, window.location.origin).href;
      fallbackIcon192 = new URL('/icon-192.png', window.location.origin).href;
      fallbackIcon512 = new URL('/icon-512.png', window.location.origin).href;
    } catch {
      // keep relative URL
    }
    try {
      navigator.mediaSession.metadata = new MediaMetadata({
        title: track.title,
        artist: track.teacherName,
        album: track.categoryName || 'DHAMMA AUDIO',
        artwork: [
          { src: artworkSrc, sizes: '512x512', type: 'image/jpeg' },
          { src: fallbackIcon192, sizes: '192x192', type: 'image/png' },
          { src: fallbackIcon512, sizes: '512x512', type: 'image/png' },
        ],
      });
      navigator.mediaSession.setActionHandler('play', () => {
        audioRef.current?.play().then(() => onPlayingChange(true)).catch(() => {});
      });
      navigator.mediaSession.setActionHandler('pause', () => {
        audioRef.current?.pause();
        onPlayingChange(false);
      });
      navigator.mediaSession.setActionHandler('stop', () => {
        if (audioRef.current) {
          audioRef.current.pause();
          onPlayingChange(false);
        }
      });
      navigator.mediaSession.setActionHandler('previoustrack', playPrevious);
      navigator.mediaSession.setActionHandler('nexttrack', playNext);
      navigator.mediaSession.setActionHandler('seekbackward', (d) =>
        seekBy(-(d.seekOffset || 10))
      );
      navigator.mediaSession.setActionHandler('seekforward', (d) =>
        seekBy(d.seekOffset || 10)
      );
      navigator.mediaSession.setActionHandler('seekto', (d) => {
        if (typeof d.seekTime === 'number') seekTo(d.seekTime);
      });
    } catch {
      // ignore unsupported actions
    }
  }, [track, onPlayingChange, playPrevious, playNext, seekBy, seekTo]);

  useEffect(() => {
    if (typeof navigator === 'undefined' || !('mediaSession' in navigator)) return;
    try {
      navigator.mediaSession.playbackState = isPlaying ? 'playing' : 'paused';
    } catch {
      // ignore
    }
  }, [isPlaying]);

  useEffect(() => {
    if (!expanded) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setExpanded(false);
    };
    const onBackIntercept = (e: Event) => {
      e.preventDefault();
      setExpanded(false);
    };
    window.addEventListener('keydown', onKey);
    window.addEventListener('dhamma:back-intercept', onBackIntercept);
    return () => {
      window.removeEventListener('keydown', onKey);
      window.removeEventListener('dhamma:back-intercept', onBackIntercept);
    };
  }, [expanded]);

  const handleShare = async () => {
    if (!track) return;
    if (onShare) {
      onShare(track);
      setShareCopied(true);
      window.setTimeout(() => setShareCopied(false), 1600);
      return;
    }
    const text = `${track.title} — ${track.teacherName} (DHAMMA AUDIO)`;
    try {
      if (navigator.share) {
        await navigator.share({ title: track.title, text });
        return;
      }
      await navigator.clipboard.writeText(text);
      setShareCopied(true);
      window.setTimeout(() => setShareCopied(false), 1800);
    } catch {
      // ignore canceled share
    }
  };

  if (!track) return null;

  const coverSrc = resolveCoverForCategory(track.categoryId, track.coverUrl);
  const progressPct = duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;
  const bufferedPct = duration > 0 ? Math.min(100, (bufferedEnd / duration) * 100) : 0;
  const canPrev = currentIndex > 0 || repeatMode === 'all' || currentTime > 5;
  const canNext = currentIndex < queue.length - 1 || (repeatMode === 'all' && queue.length > 1);

  return (
    <>
      <audio
        ref={audioRef}
        preload="metadata"
        playsInline
        onLoadStart={() => setBuffering(true)}
        onWaiting={() => setBuffering(true)}
        onCanPlay={() => setBuffering(false)}
        onPlaying={() => {
          setBuffering(false);
          setErrorMessage(null);
          onPlayingChange(true);
        }}
        onPause={() => {
          onPlayingChange(false);
          if (audioRef.current && trackRef.current) {
            onProgressSave(
              trackRef.current,
              audioRef.current.currentTime,
              durationRef.current,
              false
            );
          }
        }}
        onLoadedMetadata={(e) => {
          const el = e.currentTarget;
          if (Number.isFinite(el.duration) && el.duration > 0) {
            setDuration(el.duration);
            if (trackRef.current) {
              onDurationResolved(trackRef.current.id, Math.round(el.duration));
            }
          }
          if (pendingSeekRef.current && pendingSeekRef.current > 0) {
            const safe =
              Number.isFinite(el.duration) && pendingSeekRef.current >= el.duration - 3
                ? 0
                : pendingSeekRef.current;
            el.currentTime = safe;
            setCurrentTime(safe);
            pendingSeekRef.current = null;
          }
        }}
        onTimeUpdate={(e) => {
          const el = e.currentTarget;
          setCurrentTime(el.currentTime);
          if (el.buffered.length > 0) {
            setBufferedEnd(el.buffered.end(el.buffered.length - 1));
          }
          const now = Date.now();
          if (now - lastSavedRef.current >= 4000 && trackRef.current) {
            lastSavedRef.current = now;
            const dur = Number.isFinite(el.duration) && el.duration > 0 ? el.duration : durationRef.current;
            onProgressSave(trackRef.current, el.currentTime, dur, false);
          }
          if (
            typeof navigator !== 'undefined' &&
            'mediaSession' in navigator &&
            typeof navigator.mediaSession.setPositionState === 'function' &&
            Number.isFinite(el.duration) &&
            el.duration > 0
          ) {
            try {
              navigator.mediaSession.setPositionState({
                duration: el.duration,
                playbackRate: el.playbackRate,
                position: Math.min(el.currentTime, el.duration),
              });
            } catch {
              // ignore
            }
          }
        }}
        onEnded={(e) => {
          const el = e.currentTarget;
          if (trackRef.current) {
            onProgressSave(
              trackRef.current,
              0,
              Number.isFinite(el.duration) ? el.duration : durationRef.current,
              true
            );
          }
          if (sleepRef.current === 'end') {
            setSleepMode('off');
            onPlayingChange(false);
            return;
          }
          if (repeatRef.current === 'one') {
            el.currentTime = 0;
            el.play().then(() => onPlayingChange(true)).catch(() => onPlayingChange(false));
            return;
          }
          if (currentIndex < queue.length - 1) {
            if (shuffleRef.current && queue.length > 1) {
              onSelectIndex(pickShuffledIndex());
            } else {
              onSelectIndex(currentIndex + 1);
            }
          } else if (shuffleRef.current && queue.length > 1) {
            onSelectIndex(pickShuffledIndex());
          } else if (repeatRef.current === 'all' && queue.length > 0) {
            onSelectIndex(0);
          } else {
            onPlayingChange(false);
          }
        }}
        onError={() => {
          setBuffering(false);
          onPlayingChange(false);
          setErrorMessage(
            typeof navigator !== 'undefined' && navigator.onLine === false
              ? 'အင်တာနက် ချိတ်ဆက်မှု ပြတ်တောက်နေပါသည်။'
              : 'တရားတော်အသံဖိုင်ကို ယာယီ ဖွင့်၍ မရနိုင်ပါ။ ပြန်လည်ကြိုးစားပါ။'
          );
        }}
      />

      {/* Mini Player Dock — Serene Ivory & Antique Bronze (swipe up to expand) */}
      <div
        role="region"
        aria-label="Mini Audio Player"
        onTouchStart={handleMiniTouchStart}
        onTouchMove={handleMiniTouchMove}
        onTouchEnd={handleMiniTouchEnd}
        className="fixed left-2.5 right-2.5 bottom-[74px] md:bottom-4 md:left-1/2 md:-translate-x-1/2 md:w-[min(920px,calc(100%-2rem))] z-[55] isolate bg-[#FCFAF4] bg-[url('/dhamma-player-bg.jpg')] bg-cover bg-bottom opacity-100 border border-[#9F742C]/25 shadow-[0_18px_44px_-18px_rgba(36,28,20,0.24)] rounded-2xl overflow-hidden touch-none overscroll-contain"
      >
        {/* Top Antique Bronze Progress Ribbon */}
        <div className="h-[3px] w-full bg-[#EAE2D3] relative z-10">
          <div
            className="absolute inset-y-0 left-0 bg-[#DBC6A2] transition-all duration-300"
            style={{ width: `${bufferedPct}%` }}
          />
          <div
            className="absolute inset-y-0 left-0 bg-[#9F742C]"
            style={{ width: `${progressPct}%` }}
          />
        </div>

        <div className="relative z-10 bg-[#FCFAF4]/60 px-3 py-2.5 sm:px-4 flex items-center gap-3">
          <button
            type="button"
            onClick={() => setExpanded(true)}
            aria-label="Audio Player အပြည့်ဖွင့်ရန်"
            className="shrink-0 w-11 h-11 aspect-square rounded-xl overflow-hidden bg-[#EDE6D8] border border-[#9F742C]/25"
          >
            {!imgFailed ? (
              <img
                src={coverSrc}
                alt={track.title}
                referrerPolicy="no-referrer"
                onError={() => setImgFailed(true)}
                className="w-full h-full object-cover object-top"
              />
            ) : (
              <div className="w-full h-full flex items-center justify-center text-[#805B1E] text-sm font-semibold">
                ဓ
              </div>
            )}
          </button>

          <button
            type="button"
            onClick={() => setExpanded(true)}
            className="min-w-0 flex-1 text-left focus-visible:outline-none"
          >
            <div className="flex items-center gap-2 min-w-0">
              <p className="text-[13.5px] sm:text-sm font-semibold text-[#241C14] truncate">
                {track.title}
              </p>
              {isPlaying && !buffering && (
                <span className="eq-bars shrink-0" aria-hidden="true">
                  <span />
                  <span />
                  <span />
                </span>
              )}
            </div>
            <div className="flex items-center gap-1.5 text-[11.5px] text-[#5E4E3E] truncate mt-0.5">
              <span className="truncate">{track.teacherName}</span>
              <span aria-hidden="true" className="text-[#9F742C]/60">·</span>
              <span className="font-mono-tabular shrink-0 text-[#7E6E5C]">
                {formatTime(currentTime)} / {duration > 0 ? formatTime(duration) : '--:--'}
              </span>
              {isOfflineSource && (
                <>
                  <span aria-hidden="true" className="text-[#9F742C]/60">·</span>
                  <span className="text-emerald-800 font-medium shrink-0">Offline</span>
                </>
              )}
              {sleepRemainingSec !== null && (
                <>
                  <span aria-hidden="true" className="text-[#9F742C]/60">·</span>
                  <span className="font-mono-tabular text-[#805B1E] font-medium shrink-0">
                    {formatTime(sleepRemainingSec)}
                  </span>
                </>
              )}
            </div>
          </button>

          <div className="flex items-center gap-0.5 sm:gap-1 shrink-0">
            <button
              type="button"
              data-no-drag="true"
              onClick={playPrevious}
              disabled={!canPrev}
              aria-label="ယခင်တရားတော်"
              className="w-8 h-8 sm:w-9 sm:h-9 aspect-square shrink-0 rounded-full flex items-center justify-center text-[#241C14] hover:bg-[#EDE6D8] active:scale-95 transition-all disabled:opacity-25"
            >
              <SolidPrevIcon className="w-[17px] h-[17px] sm:w-[18px] sm:h-[18px]" />
            </button>

            <button
              type="button"
              data-no-drag="true"
              onClick={errorMessage ? () => setRetryCount((n) => n + 1) : togglePlayPause}
              aria-label={isPlaying ? 'ခေတ္တရပ်ရန်' : 'ဖွင့်ရန်'}
              className="w-10 h-10 sm:w-11 sm:h-11 aspect-square shrink-0 rounded-full bg-[#9F742C] text-[#FCFBF7] flex items-center justify-center shadow-sm hover:bg-[#876021] active:scale-95 transition-all"
            >
              {buffering ? (
                <Loader2 className="w-[18px] h-[18px] animate-spin" strokeWidth={2.2} />
              ) : isPlaying ? (
                <SolidPauseIcon className="w-[19px] h-[19px]" />
              ) : (
                <SolidPlayIcon className="w-[19px] h-[19px] translate-x-[0.5px]" />
              )}
            </button>

            <button
              type="button"
              data-no-drag="true"
              onClick={playNext}
              disabled={!canNext && !(shuffle && queue.length > 1)}
              aria-label="နောက်တရားတော်"
              className="w-8 h-8 sm:w-9 sm:h-9 aspect-square shrink-0 rounded-full flex items-center justify-center text-[#241C14] hover:bg-[#EDE6D8] active:scale-95 transition-all disabled:opacity-25"
            >
              <SolidNextIcon className="w-[17px] h-[17px] sm:w-[18px] sm:h-[18px]" />
            </button>

            <button
              type="button"
              data-no-drag="true"
              onClick={() => setExpanded(true)}
              aria-label="Full Player ဖွင့်ရန်"
              className="hidden sm:flex w-8 h-8 aspect-square shrink-0 rounded-full items-center justify-center text-[#5E4E3E] hover:bg-[#EDE6D8] hover:text-[#241C14] transition-colors"
            >
              <ChevronUp className="w-[18px] h-[18px]" strokeWidth={2} />
            </button>

            <button
              type="button"
              data-no-drag="true"
              onClick={() => {
                audioRef.current?.pause();
                onPlayingChange(false);
                onClose();
              }}
              aria-label="Player ပိတ်ရန်"
              className="w-8 h-8 aspect-square shrink-0 rounded-full flex items-center justify-center text-[#7E6E5C] hover:bg-[#EDE6D8] hover:text-[#241C14] transition-colors"
            >
              <X className="w-4 h-4" strokeWidth={2} />
            </button>
          </div>
        </div>
      </div>

      {/* Expanded Full Audio Player Bottom Sheet — Isolated Drag & Scroll Lock */}
      {expanded && (
        <div
          className="fixed inset-0 z-[65] isolate bg-[#241C14] opacity-100 overscroll-contain touch-none flex items-end sm:items-center justify-center p-0 sm:p-5 overflow-hidden"
          onClick={(e) => {
            if (e.target === e.currentTarget) setExpanded(false);
          }}
        >
          {/* Soft serene Dhamma artwork texture over solid opaque backdrop */}
          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 bg-[url('/dhamma-player-bg.jpg')] bg-cover bg-center opacity-15"
          />
          <div
            ref={sheetRef}
            onTouchStart={handleSheetTouchStart}
            onTouchMove={handleSheetTouchMove}
            onTouchEnd={handleSheetTouchEnd}
            onTouchCancel={handleSheetTouchEnd}
            style={{
              transform: sheetDragY > 0 ? `translateY(${sheetDragY}px)` : undefined,
              transition: isSheetDragging ? 'none' : 'transform 220ms cubic-bezier(0.22, 1, 0.36, 1)',
            }}
            className="relative z-10 isolate w-full sm:max-w-[456px] rounded-t-[28px] sm:rounded-[28px] max-h-[95dvh] overflow-y-auto overscroll-contain touch-pan-y bg-[#FAF7F0] bg-[url('/dhamma-player-bg.jpg')] bg-cover bg-bottom opacity-100 border border-[#9F742C]/28 shadow-[0_24px_56px_-18px_rgba(36,28,20,0.42)] p-5 sm:p-7 text-[#241C14]"
          >
            {/* Tactile mobile drag handle */}
            <div className="sm:hidden w-full pt-0.5 pb-3.5 flex items-center justify-center" aria-hidden="true">
              <span className="w-11 h-1 rounded-full bg-[#6A543E]/28" />
            </div>

            {/* Sheet Top Header */}
            <div className="flex items-center justify-between gap-3 mb-5">
              <button
                type="button"
                onClick={() => setExpanded(false)}
                aria-label="ချုံ့ရန်"
                className="w-10 h-10 rounded-xl bg-[#FCF9F2] border border-[#6E553C]/12 flex items-center justify-center text-[#3D2E20] hover:bg-[#EFE6D5] transition-colors shrink-0"
              >
                <ChevronDown className="w-5 h-5" strokeWidth={1.85} />
              </button>

              <div className="text-center min-w-0 px-1">
                <p className="text-xs font-semibold text-[#4E3C2B] truncate leading-normal">
                  {track.categoryName}
                </p>
                <p className="text-[11px] font-mono-tabular text-[#8B6220] mt-0.5 inline-flex items-center gap-1 justify-center">
                  {isOfflineSource && <CheckCircle2 className="w-3 h-3 text-emerald-700 shrink-0" strokeWidth={2} />}
                  <span>{isOfflineSource ? 'Offline' : 'Audio Stream'} · {track.format}</span>
                </p>
              </div>

              <button
                type="button"
                onClick={() => setShowQueue((q) => !q)}
                aria-label="Playlist / Queue ကြည့်ရန်"
                className={`w-10 h-10 rounded-xl border flex items-center justify-center transition-colors shrink-0 ${
                  showQueue
                    ? 'bg-[#AD8037] border-[#AD8037] text-[#FCF9F2]'
                    : 'bg-[#FCF9F2] border-[#6E553C]/12 text-[#3D2E20] hover:bg-[#EFE6D5]'
                }`}
              >
                <ListMusic className="w-[19px] h-[19px]" strokeWidth={1.85} />
              </button>
            </div>

            {showQueue ? (
              <div className="space-y-3 min-h-[380px]">
                <div className="flex items-center justify-between px-1">
                  <h3 className="text-sm font-semibold text-[#2D2218]">
                    ဖွင့်မည့်အစီအစဉ် ({queue.length})
                  </h3>
                  <button
                    type="button"
                    onClick={() => setShowQueue(false)}
                    className="text-xs font-medium text-[#8B6220] hover:underline"
                  >
                    Player သို့ပြန်သွားရန်
                  </button>
                </div>
                <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 divide-y divide-[#6E553C]/10 max-h-[55dvh] overflow-y-auto px-3.5">
                  {queue.map((item, idx) => {
                    const active = idx === currentIndex;
                    return (
                      <div key={`${item.id}-${idx}`} className="py-3 flex items-center gap-3">
                        <button
                          type="button"
                          onClick={() => {
                            onSelectIndex(idx);
                            setShowQueue(false);
                          }}
                          className="min-w-0 flex-1 text-left"
                        >
                          <div className="flex items-center gap-2 min-w-0">
                            <p
                              className={`text-sm font-medium truncate leading-relaxed ${
                                active ? 'text-[#8B6220] font-semibold' : 'text-[#2D2218]'
                              }`}
                            >
                              {idx + 1}. {item.title}
                            </p>
                            {active && isPlaying && (
                              <span className="eq-bars shrink-0" aria-hidden="true">
                                <span />
                                <span />
                                <span />
                              </span>
                            )}
                          </div>
                          <p className="text-xs text-[#6E553C] truncate mt-0.5">
                            {item.teacherName}
                          </p>
                        </button>
                        {queue.length > 1 && (
                          <button
                            type="button"
                            onClick={() => onRemoveFromQueue(idx)}
                            aria-label="Queue မှ ဖယ်ရှားရန်"
                            className="w-8 h-8 rounded-lg flex items-center justify-center text-[#82705D] hover:bg-[#EFE6D5] hover:text-red-700 transition-colors shrink-0"
                          >
                            <X className="w-4 h-4" strokeWidth={1.85} />
                          </button>
                        )}
                      </div>
                    );
                  })}
                </div>
              </div>
            ) : (
              <>
                {/* Crisp Framed Cover / Sayadaw Portrait Artwork */}
                <div className="mx-auto w-56 h-56 sm:w-64 sm:h-64 mb-6 rounded-2xl overflow-hidden bg-[#E7DAC3] border border-[#6E553C]/16 shadow-[0_14px_32px_-16px_rgba(36,26,17,0.3)]">
                  {!imgFailed ? (
                    <img
                      src={coverSrc}
                      alt={track.title}
                      referrerPolicy="no-referrer"
                      onError={() => setImgFailed(true)}
                      className="w-full h-full object-cover object-top"
                    />
                  ) : (
                    <div className="w-full h-full flex items-center justify-center text-[#8B6220] text-3xl font-semibold">
                      ဓမ္မ
                    </div>
                  )}
                </div>

                {/* Title & Sayadaw Name (generous Myanmar diacritic line-height) */}
                <div className="text-center mb-5 px-2">
                  <h2 className="text-[16.5px] sm:text-lg font-semibold text-[#2D2218] leading-[1.65] line-clamp-2 break-words">
                    {track.title}
                  </h2>
                  <p className="mt-1 text-[13.5px] font-medium text-[#7A561E] truncate leading-normal">
                    {track.teacherName}
                  </p>
                </div>

                {/* Error panel */}
                {errorMessage && (
                  <div className="mb-4 rounded-2xl bg-red-50 border border-red-200 p-3.5 text-xs text-red-800 flex items-start justify-between gap-3">
                    <div className="flex items-start gap-2 min-w-0">
                      <AlertCircle className="w-4 h-4 shrink-0 mt-0.5 text-red-600" strokeWidth={1.85} />
                      <p className="leading-relaxed break-words">{errorMessage}</p>
                    </div>
                    <button
                      type="button"
                      onClick={() => setRetryCount((n) => n + 1)}
                      className="px-3 py-1.5 rounded-lg bg-red-700 text-white font-medium hover:bg-red-600 shrink-0"
                    >
                      ပြန်ဖွင့်
                    </button>
                  </div>
                )}

                {/* Sleek Audio Progress Bar */}
                <div className="mb-6 px-1">
                  <input
                    type="range"
                    min={0}
                    max={duration > 0 ? duration : 100}
                    step={1}
                    value={duration > 0 ? Math.min(currentTime, duration) : 0}
                    disabled={duration <= 0}
                    onChange={(e) => seekTo(Number(e.target.value))}
                    aria-label="Audio Progress Bar"
                    className="dhamma-range w-full"
                    style={{
                      background: `linear-gradient(to right, #9A6E26 0%, #B88A3C ${progressPct}%, rgba(110,85,60,0.24) ${progressPct}%, rgba(110,85,60,0.24) ${bufferedPct}%, rgba(110,85,60,0.12) ${bufferedPct}%, rgba(110,85,60,0.12) 100%)`,
                      height: '4px',
                      borderRadius: '9999px',
                    }}
                  />
                  <div className="mt-2 flex items-center justify-between font-mono-tabular text-[11.5px] font-medium text-[#6E553C]">
                    <span>{formatTime(currentTime)}</span>
                    <span>{duration > 0 ? formatTime(duration) : '--:--'}</span>
                  </div>
                </div>

                {/* Primary Transport Controls — Equal Proportions & Strict Aspect-Square Circles */}
                <div className="flex items-center justify-center gap-3.5 sm:gap-4 mx-auto mb-6">
                  <button
                    type="button"
                    onClick={playPrevious}
                    disabled={!canPrev}
                    aria-label="ယခင်တရားတော်"
                    className="w-12 h-12 aspect-square shrink-0 rounded-full bg-[#EDE6D8] border border-[#4A3928]/10 flex items-center justify-center text-[#241C14] hover:bg-[#E3DAC8] active:scale-95 transition-all disabled:opacity-30 disabled:hover:bg-[#EDE6D8]"
                  >
                    <SolidPrevIcon className="w-[21px] h-[21px]" />
                  </button>

                  <button
                    type="button"
                    onClick={() => seekBy(-10)}
                    aria-label="၁၀ စက္ကန့် နောက်ပြန်"
                    className="relative w-12 h-12 aspect-square shrink-0 rounded-full bg-[#EDE6D8] border border-[#4A3928]/10 flex items-center justify-center text-[#241C14] hover:bg-[#E3DAC8] active:scale-95 transition-all"
                  >
                    <RotateCcw className="w-[22px] h-[22px]" strokeWidth={1.9} />
                    <span className="absolute font-mono-tabular text-[8.5px] font-bold leading-none mt-[2px] text-[#241C14] select-none">
                      10
                    </span>
                  </button>

                  <button
                    type="button"
                    onClick={togglePlayPause}
                    aria-label={isPlaying ? 'ခေတ္တရပ်ရန်' : 'ဖွင့်ရန်'}
                    className="w-[68px] h-[68px] aspect-square shrink-0 rounded-full bg-[#9F742C] text-[#FCFBF7] flex items-center justify-center shadow-[0_8px_20px_-8px_rgba(36,28,20,0.45)] hover:bg-[#876021] active:scale-95 transition-all"
                  >
                    {buffering ? (
                      <Loader2 className="w-7 h-7 animate-spin" strokeWidth={2.2} />
                    ) : isPlaying ? (
                      <SolidPauseIcon className="w-8 h-8" />
                    ) : (
                      <SolidPlayIcon className="w-8 h-8 translate-x-[1px]" />
                    )}
                  </button>

                  <button
                    type="button"
                    onClick={() => seekBy(10)}
                    aria-label="၁၀ စက္ကန့် ရှေ့တိုး"
                    className="relative w-12 h-12 aspect-square shrink-0 rounded-full bg-[#EDE6D8] border border-[#4A3928]/10 flex items-center justify-center text-[#241C14] hover:bg-[#E3DAC8] active:scale-95 transition-all"
                  >
                    <RotateCw className="w-[22px] h-[22px]" strokeWidth={1.9} />
                    <span className="absolute font-mono-tabular text-[8.5px] font-bold leading-none mt-[2px] text-[#241C14] select-none">
                      10
                    </span>
                  </button>

                  <button
                    type="button"
                    onClick={playNext}
                    disabled={!canNext && !(shuffle && queue.length > 1)}
                    aria-label="နောက်တရားတော်"
                    className="w-12 h-12 aspect-square shrink-0 rounded-full bg-[#EDE6D8] border border-[#4A3928]/10 flex items-center justify-center text-[#241C14] hover:bg-[#E3DAC8] active:scale-95 transition-all disabled:opacity-30 disabled:hover:bg-[#EDE6D8]"
                  >
                    <SolidNextIcon className="w-[21px] h-[21px]" />
                  </button>
                </div>

                {/* Unified Secondary Action Strip: Circular Tonal Badges */}
                <div className="grid grid-cols-5 gap-1.5 mb-5 px-0.5">
                  <button
                    type="button"
                    onClick={() => setShuffle((s) => !s)}
                    aria-label={shuffle ? 'Shuffle ပိတ်ရန်' : 'Shuffle ဖွင့်ရန်'}
                    aria-pressed={shuffle}
                    className="py-1.5 px-1 flex flex-col items-center justify-center gap-1.5 group active:scale-95 transition-transform"
                  >
                    <span
                      className={`w-10 h-10 rounded-full flex items-center justify-center transition-colors ${
                        shuffle
                          ? 'bg-[#AD8037] text-[#FCF9F2] shadow-xs'
                          : 'bg-[#FCF9F2] border border-[#6E553C]/12 text-[#4E3C2B] group-hover:bg-[#EFE7D8]'
                      }`}
                    >
                      <Shuffle className="w-[17px] h-[17px]" strokeWidth={1.9} />
                    </span>
                    <span
                      className={`text-[10px] font-medium leading-none truncate max-w-full ${
                        shuffle ? 'text-[#8B6220] font-semibold' : 'text-[#5C4A38]'
                      }`}
                    >
                      Shuffle
                    </span>
                  </button>

                  <button
                    type="button"
                    onClick={() => onToggleFavorite(track)}
                    aria-label="အကြိုက်ဆုံး"
                    aria-pressed={isFavorite}
                    className="py-1.5 px-1 flex flex-col items-center justify-center gap-1.5 group active:scale-95 transition-transform"
                  >
                    <span
                      className={`w-10 h-10 rounded-full flex items-center justify-center transition-colors ${
                        isFavorite
                          ? 'bg-[#AD8037] text-[#FCF9F2] shadow-xs'
                          : 'bg-[#FCF9F2] border border-[#6E553C]/12 text-[#4E3C2B] group-hover:bg-[#EFE7D8]'
                      }`}
                    >
                      <Heart
                        className={`w-[17px] h-[17px] ${isFavorite ? 'fill-current' : ''}`}
                        strokeWidth={1.9}
                      />
                    </span>
                    <span
                      className={`text-[10px] font-medium leading-none truncate max-w-full ${
                        isFavorite ? 'text-[#8B6220] font-semibold' : 'text-[#5C4A38]'
                      }`}
                    >
                      နှစ်သက်
                    </span>
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      if (downloadRecord?.status === 'downloading') {
                        onCancelDownload(track.id);
                      } else if (downloadRecord?.status !== 'completed') {
                        onDownload(track);
                      }
                    }}
                    disabled={!track.downloadable && downloadRecord?.status !== 'completed'}
                    aria-label="Offline Download"
                    className="py-1.5 px-1 flex flex-col items-center justify-center gap-1.5 group active:scale-95 transition-transform disabled:opacity-35"
                  >
                    <span
                      className={`w-10 h-10 rounded-full flex items-center justify-center transition-colors ${
                        downloadRecord?.status === 'completed'
                          ? 'bg-[#AD8037] text-[#FCF9F2] shadow-xs'
                          : downloadRecord?.status === 'downloading'
                            ? 'bg-[#AD8037]/16 border border-[#AD8037]/40 text-[#8B6220]'
                            : 'bg-[#FCF9F2] border border-[#6E553C]/12 text-[#4E3C2B] group-hover:bg-[#EFE7D8]'
                      }`}
                    >
                      {downloadRecord?.status === 'downloading' ? (
                        <span className="font-mono-tabular text-[10px] font-bold leading-none">
                          {downloadRecord.progress}%
                        </span>
                      ) : downloadRecord?.status === 'completed' ? (
                        <CheckCircle2 className="w-[18px] h-[18px]" strokeWidth={2} />
                      ) : (
                        <Download className="w-[17px] h-[17px]" strokeWidth={1.9} />
                      )}
                    </span>
                    <span
                      className={`text-[10px] font-medium leading-none truncate max-w-full ${
                        downloadRecord?.status === 'completed' || downloadRecord?.status === 'downloading'
                          ? 'text-[#8B6220] font-semibold'
                          : 'text-[#5C4A38]'
                      }`}
                    >
                      {downloadRecord?.status === 'completed' ? 'သိမ်းပြီး' : 'သိမ်းရန်'}
                    </span>
                  </button>

                  <button
                    type="button"
                    onClick={handleShare}
                    aria-label="မျှဝေရန်"
                    className="py-1.5 px-1 flex flex-col items-center justify-center gap-1.5 group active:scale-95 transition-transform"
                  >
                    <span
                      className={`w-10 h-10 rounded-full flex items-center justify-center transition-colors ${
                        shareCopied
                          ? 'bg-[#AD8037] text-[#FCF9F2] shadow-xs'
                          : 'bg-[#FCF9F2] border border-[#6E553C]/12 text-[#4E3C2B] group-hover:bg-[#EFE7D8]'
                      }`}
                    >
                      {shareCopied ? (
                        <Check className="w-[17px] h-[17px]" strokeWidth={2.2} />
                      ) : (
                        <Share2 className="w-[17px] h-[17px]" strokeWidth={1.9} />
                      )}
                    </span>
                    <span
                      className={`text-[10px] font-medium leading-none truncate max-w-full ${
                        shareCopied ? 'text-[#8B6220] font-semibold' : 'text-[#5C4A38]'
                      }`}
                    >
                      {shareCopied ? 'ကူးပြီး' : 'မျှဝေ'}
                    </span>
                  </button>

                  <button
                    type="button"
                    onClick={cycleRepeat}
                    aria-label={`Repeat: ${repeatMode}`}
                    aria-pressed={repeatMode !== 'off'}
                    className="py-1.5 px-1 flex flex-col items-center justify-center gap-1.5 group active:scale-95 transition-transform"
                  >
                    <span
                      className={`w-10 h-10 rounded-full flex items-center justify-center transition-colors ${
                        repeatMode !== 'off'
                          ? 'bg-[#AD8037] text-[#FCF9F2] shadow-xs'
                          : 'bg-[#FCF9F2] border border-[#6E553C]/12 text-[#4E3C2B] group-hover:bg-[#EFE7D8]'
                      }`}
                    >
                      {repeatMode === 'one' ? (
                        <Repeat1 className="w-[17px] h-[17px]" strokeWidth={1.9} />
                      ) : (
                        <Repeat className="w-[17px] h-[17px]" strokeWidth={1.9} />
                      )}
                    </span>
                    <span
                      className={`text-[10px] font-medium leading-none truncate max-w-full ${
                        repeatMode !== 'off' ? 'text-[#8B6220] font-semibold' : 'text-[#5C4A38]'
                      }`}
                    >
                      {repeatMode === 'one' ? '၁ ပုဒ်' : repeatMode === 'all' ? 'အားလုံး' : 'ပြန်ဖွင့်'}
                    </span>
                  </button>
                </div>

                {/* Playback Speed & Sleep Timer Control Cards */}
                <div className="grid grid-cols-2 gap-2.5 mb-3 relative">
                  <div className="relative">
                    <button
                      type="button"
                      onClick={() => {
                        setShowSpeedMenu((s) => !s);
                        setShowSleepMenu(false);
                      }}
                      className={`w-full px-3.5 py-2.5 rounded-2xl bg-[#FCF9F2] border flex items-center gap-2.5 text-left transition-colors ${
                        speed !== 1
                          ? 'border-[#AD8037]/40'
                          : 'border-[#6E553C]/12 hover:border-[#AD8037]/30'
                      }`}
                    >
                      <span className="w-8 h-8 rounded-xl bg-[#F3EBDC] text-[#5C4A38] flex items-center justify-center shrink-0">
                        <Gauge className="w-[17px] h-[17px]" strokeWidth={1.75} />
                      </span>
                      <span className="min-w-0 flex-1">
                        <span className="block text-[10.5px] text-[#7A6855] leading-tight truncate">
                          အမြန်နှုန်း
                        </span>
                        <span className="block font-mono-tabular text-xs font-semibold text-[#2D2218] mt-0.5">
                          {speed}x
                        </span>
                      </span>
                    </button>
                    {showSpeedMenu && (
                      <div className="absolute bottom-[58px] left-0 right-0 bg-[#FCFAF4] bg-[url('/dhamma-player-bg.jpg')] bg-cover bg-bottom opacity-100 border border-[#9F742C]/28 shadow-lg rounded-2xl p-2 z-30 isolate grid grid-cols-4 gap-1">
                        {SPEEDS.map((s) => (
                          <button
                            key={s}
                            type="button"
                            onClick={() => {
                              setSpeed(s);
                              setShowSpeedMenu(false);
                            }}
                            className={`h-8 rounded-lg font-mono-tabular text-xs font-semibold transition-colors ${
                              speed === s
                                ? 'bg-[#AD8037] text-[#FCF9F2]'
                                : 'text-[#4E3C2B] hover:bg-[#EDE4D3]'
                            }`}
                          >
                            {s}x
                          </button>
                        ))}
                      </div>
                    )}
                  </div>

                  <div className="relative">
                    <button
                      type="button"
                      onClick={() => {
                        setShowSleepMenu((s) => !s);
                        setShowSpeedMenu(false);
                      }}
                      className={`w-full px-3.5 py-2.5 rounded-2xl bg-[#FCF9F2] border flex items-center gap-2.5 text-left transition-colors ${
                        sleepMode !== 'off'
                          ? 'border-[#AD8037]/40'
                          : 'border-[#6E553C]/12 hover:border-[#AD8037]/30'
                      }`}
                    >
                      <span
                        className={`w-8 h-8 rounded-xl flex items-center justify-center shrink-0 ${
                          sleepMode !== 'off'
                            ? 'bg-[#AD8037]/16 text-[#8B6220]'
                            : 'bg-[#F3EBDC] text-[#5C4A38]'
                        }`}
                      >
                        <Moon className="w-[16px] h-[16px]" strokeWidth={1.75} />
                      </span>
                      <span className="min-w-0 flex-1">
                        <span className="block text-[10.5px] text-[#7A6855] leading-tight truncate">
                          Sleep Timer
                        </span>
                        <span className="block font-mono-tabular text-xs font-semibold text-[#2D2218] mt-0.5 truncate">
                          {sleepMode === 'off'
                            ? 'ပိတ်'
                            : sleepMode === 'end'
                              ? 'တရားပြီး'
                              : sleepRemainingSec !== null
                                ? formatTime(sleepRemainingSec)
                                : `${sleepMode}m`}
                        </span>
                      </span>
                    </button>
                    {showSleepMenu && (
                      <div className="absolute bottom-[58px] left-0 right-0 bg-[#FCFAF4] bg-[url('/dhamma-player-bg.jpg')] bg-cover bg-bottom opacity-100 border border-[#9F742C]/28 shadow-lg rounded-2xl p-2 z-30 isolate space-y-1 text-[#2D2218]">
                        <button
                          type="button"
                          onClick={() => {
                            setSleepMode('off');
                            setSleepRemainingSec(null);
                            setShowSleepMenu(false);
                          }}
                          className="w-full text-left px-2.5 py-1.5 rounded-lg text-xs hover:bg-[#EDE4D3]"
                        >
                          ပိတ်ထားမည်
                        </button>
                        {[15, 30, 45, 60].map((m) => (
                          <button
                            key={m}
                            type="button"
                            onClick={() => startSleepMinutes(m, String(m) as SleepMode)}
                            className={`w-full text-left px-2.5 py-1.5 rounded-lg text-xs ${
                              sleepMode === String(m)
                                ? 'bg-[#AD8037] text-[#FCF9F2] font-semibold'
                                : 'hover:bg-[#EDE4D3]'
                            }`}
                          >
                            {m} မိနစ်
                          </button>
                        ))}
                        <button
                          type="button"
                          onClick={() => {
                            setSleepMode('end');
                            setSleepRemainingSec(null);
                            setShowSleepMenu(false);
                          }}
                          className={`w-full text-left px-2.5 py-1.5 rounded-lg text-xs ${
                            sleepMode === 'end'
                              ? 'bg-[#AD8037] text-[#FCF9F2] font-semibold'
                              : 'hover:bg-[#EDE4D3]'
                          }`}
                        >
                          တရားပြီးဆုံးချိန်
                        </button>
                        <div className="pt-1.5 border-t border-[#6E553C]/12 flex items-center gap-1.5">
                          <input
                            type="number"
                            min={1}
                            max={480}
                            value={customSleepMin}
                            onChange={(e) => setCustomSleepMin(e.target.value)}
                            className="w-16 h-8 px-2 rounded-lg bg-[#EDE4D3] text-[#2D2218] font-mono-tabular text-xs focus:outline-none focus:ring-1 focus:ring-[#AD8037]"
                            aria-label="Custom minutes"
                          />
                          <button
                            type="button"
                            onClick={() => {
                              const parsed = Number.parseInt(customSleepMin, 10);
                              if (Number.isFinite(parsed) && parsed > 0) {
                                startSleepMinutes(parsed, 'custom');
                              }
                            }}
                            className="flex-1 h-8 rounded-lg bg-[#AD8037] text-[#FCF9F2] text-[11px] font-semibold"
                          >
                            သတ်မှတ်
                          </button>
                        </div>
                      </div>
                    )}
                  </div>
                </div>

                {/* Clean Volume Control Row */}
                <div className="rounded-2xl bg-[#FCF9F2] border border-[#6E553C]/12 px-3.5 py-2.5 flex items-center gap-3">
                  <button
                    type="button"
                    onClick={() => setMuted((m) => !m)}
                    aria-label={muted ? 'အသံပြန်ဖွင့်ရန်' : 'အသံပိတ်ရန်'}
                    className="w-8 h-8 rounded-lg flex items-center justify-center text-[#5C4A38] hover:bg-[#EDE4D3] hover:text-[#2D2218] transition-colors shrink-0"
                  >
                    {muted || volume === 0 ? (
                      <VolumeX className="w-[18px] h-[18px]" strokeWidth={1.75} />
                    ) : volume < 0.5 ? (
                      <Volume1 className="w-[18px] h-[18px]" strokeWidth={1.75} />
                    ) : (
                      <Volume2 className="w-[18px] h-[18px]" strokeWidth={1.75} />
                    )}
                  </button>
                  <input
                    type="range"
                    min={0}
                    max={1}
                    step={0.05}
                    value={muted ? 0 : volume}
                    onChange={(e) => {
                      const v = Number(e.target.value);
                      setVolume(v);
                      if (v > 0 && muted) setMuted(false);
                    }}
                    aria-label="Volume"
                    className="dhamma-range flex-1"
                    style={{
                      background: `linear-gradient(to right, #9A6E26 0%, #B88A3C ${(muted ? 0 : volume) * 100}%, rgba(110,85,60,0.14) ${(muted ? 0 : volume) * 100}%, rgba(110,85,60,0.14) 100%)`,
                      height: '4px',
                      borderRadius: '9999px',
                    }}
                  />
                  <span className="font-mono-tabular text-[11px] font-medium text-[#6E553C] w-9 text-right shrink-0">
                    {Math.round((muted ? 0 : volume) * 100)}%
                  </span>
                </div>
              </>
            )}
          </div>
        </div>
      )}
    </>
  );
}
