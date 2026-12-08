import { useCallback, useEffect, useRef, useState } from 'react';
import {
  AlertCircle,
  Bookmark,
  ChevronDown,
  ChevronUp,
  ExternalLink,
  Gauge,
  Loader2,
  Moon,
  Pause,
  Play,
  RotateCcw,
  RotateCw,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';
import { inspectAudioUrl } from '../services/dhammaApi';
import type { AudioInspectResult, AudioSearchResult } from '../types/dhamma';
import { formatBytes, formatTime, isSafeHttpUrl } from '../utils/format';

const ARTWORK_URL = '/src/assets/images/dhamma_lotus_emblem_1796640440618.jpg';
const PLAYBACK_SPEEDS = [0.75, 1, 1.25, 1.5, 2] as const;

type SleepMode = 'off' | '15' | '30' | '45' | '60' | 'end';

const SLEEP_OPTIONS: Array<{ value: SleepMode; label: string }> = [
  { value: 'off', label: 'ပိတ်ထားမည်' },
  { value: '15', label: '၁၅ မိနစ်' },
  { value: '30', label: '၃၀ မိနစ်' },
  { value: '45', label: '၄၅ မိနစ်' },
  { value: '60', label: '၆၀ မိနစ်' },
  { value: 'end', label: 'တရားပြီးဆုံးချိန်' },
];

interface AudioPlayerDockProps {
  track: AudioSearchResult | null;
  initialPositionSec: number;
  playTriggerId: number;
  isPlaying: boolean;
  isBookmarked: boolean;
  onPlayingChange: (playing: boolean) => void;
  onDurationResolved: (audioUrl: string, durationSec: number) => void;
  onProgressSave: (
    track: AudioSearchResult,
    positionSec: number,
    durationSec: number | null,
    completed: boolean
  ) => void;
  onToggleBookmark: (track: AudioSearchResult) => void;
  onClose: () => void;
}

export function AudioPlayerDock({
  track,
  initialPositionSec,
  playTriggerId,
  isPlaying,
  isBookmarked,
  onPlayingChange,
  onDurationResolved,
  onProgressSave,
  onToggleBookmark,
  onClose,
}: AudioPlayerDockProps) {
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const lastSavedAtRef = useRef<number>(0);
  const pendingSeekRef = useRef<number | null>(null);

  const [expanded, setExpanded] = useState(false);
  const [imgFailed, setImgFailed] = useState(false);
  const [buffering, setBuffering] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState<number | null>(null);
  const [bufferedEnd, setBufferedEnd] = useState(0);
  const [speed, setSpeed] = useState<number>(1);
  const [volume, setVolume] = useState<number>(1);
  const [muted, setMuted] = useState(false);
  const [sleepMode, setSleepMode] = useState<SleepMode>('off');
  const [sleepRemainingSec, setSleepRemainingSec] = useState<number | null>(null);
  const [showSleepMenu, setShowSleepMenu] = useState(false);
  const [showSpeedMenu, setShowSpeedMenu] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [inspectInfo, setInspectInfo] = useState<AudioInspectResult | null>(null);
  const [retryAttempt, setRetryAttempt] = useState(0);

  const sleepModeRef = useRef<SleepMode>(sleepMode);
  sleepModeRef.current = sleepMode;

  const trackRef = useRef<AudioSearchResult | null>(track);
  trackRef.current = track;

  const durationRef = useRef<number | null>(duration);
  durationRef.current = duration;

  // Load new track and start direct online streaming from origin server
  useEffect(() => {
    const audio = audioRef.current;
    if (!audio || !track) return;

    if (!isSafeHttpUrl(track.audioUrl)) {
      setErrorMessage('Audio URL ပုံစံ မမှန်ကန်ပါ။');
      onPlayingChange(false);
      return;
    }

    setErrorMessage(null);
    setInspectInfo(null);
    setBuffering(true);
    setCurrentTime(initialPositionSec > 2 ? initialPositionSec : 0);
    setDuration(track.duration ?? null);
    setBufferedEnd(0);
    pendingSeekRef.current = initialPositionSec > 2 ? initialPositionSec : null;

    if (!track.playableInBrowser) {
      setBuffering(false);
      setErrorMessage(
        `${track.format} ဖိုင်အမျိုးအစားကို Web Browser တွင် တိုက်ရိုက်မဖွင့်နိုင်ပါ။ မူရင်း Website သို့မဟုတ် Direct Audio Link ဖြင့် ဖွင့်ပါ။`
      );
      onPlayingChange(false);
      return;
    }

    // Stream directly from the origin HTTPS URL (never proxied/copied onto our server)
    audio.src = track.audioUrl;
    audio.playbackRate = speed;
    audio.volume = muted ? 0 : volume;
    audio.load();

    const playPromise = audio.play();
    if (playPromise) {
      playPromise
        .then(() => {
          onPlayingChange(true);
        })
        .catch((err: unknown) => {
          const e = err as { name?: string };
          if (e?.name === 'AbortError') return;
          setBuffering(false);
          onPlayingChange(false);
          if (e?.name === 'NotAllowedError') {
            setErrorMessage('အသံဖွင့်ရန် Play ခလုတ်ကို ထပ်မံနှိပ်ပေးပါ။');
          }
        });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [track?.audioUrl, playTriggerId, retryAttempt]);

  // Sync external play/pause toggle from row clicks
  const togglePlayPause = useCallback(() => {
    const audio = audioRef.current;
    if (!audio || !track) return;
    if (!track.playableInBrowser) return;

    if (audio.paused) {
      setErrorMessage(null);
      setBuffering(true);
      audio
        .play()
        .then(() => {
          onPlayingChange(true);
        })
        .catch(() => {
          setBuffering(false);
          onPlayingChange(false);
          setErrorMessage('Audio Stream ကို ဖွင့်၍ မရပါ။ ပြန်လည်ကြိုးစားပါ။');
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
    const maxTime = Number.isFinite(audio.duration) ? audio.duration : audio.currentTime + Math.max(0, deltaSec);
    const next = Math.min(Math.max(0, audio.currentTime + deltaSec), maxTime);
    audio.currentTime = next;
    setCurrentTime(next);
  }, []);

  const seekTo = useCallback((targetSec: number) => {
    const audio = audioRef.current;
    if (!audio) return;
    audio.currentTime = Math.max(0, targetSec);
    setCurrentTime(Math.max(0, targetSec));
  }, []);

  // Sync speed & volume
  useEffect(() => {
    if (audioRef.current) {
      audioRef.current.playbackRate = speed;
    }
  }, [speed]);

  useEffect(() => {
    if (audioRef.current) {
      audioRef.current.volume = muted ? 0 : volume;
    }
  }, [volume, muted]);

  // Sleep Timer countdown
  useEffect(() => {
    if (sleepMode === 'off' || sleepMode === 'end') {
      setSleepRemainingSec(null);
      return;
    }
    const totalSec = Number.parseInt(sleepMode, 10) * 60;
    setSleepRemainingSec(totalSec);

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
  }, [sleepMode, onPlayingChange, onProgressSave]);

  // Media Session API for Background Playback, Lock Screen Controls & OS Notification Controls
  useEffect(() => {
    if (!track || typeof navigator === 'undefined' || !('mediaSession' in navigator)) return;

    try {
      navigator.mediaSession.metadata = new MediaMetadata({
        title: track.title,
        artist: track.sayadaw,
        album: track.sourceName,
        artwork: [
          {
            src: ARTWORK_URL,
            sizes: '512x512',
            type: 'image/jpeg',
          },
        ],
      });

      navigator.mediaSession.setActionHandler('play', () => {
        audioRef.current?.play().then(() => onPlayingChange(true)).catch(() => {});
      });
      navigator.mediaSession.setActionHandler('pause', () => {
        audioRef.current?.pause();
        onPlayingChange(false);
      });
      navigator.mediaSession.setActionHandler('seekbackward', (details) => {
        seekBy(-(details.seekOffset || 15));
      });
      navigator.mediaSession.setActionHandler('seekforward', (details) => {
        seekBy(details.seekOffset || 30);
      });
      navigator.mediaSession.setActionHandler('seekto', (details) => {
        if (typeof details.seekTime === 'number') {
          seekTo(details.seekTime);
        }
      });
    } catch {
      // ignore unsupported mediaSession actions
    }
  }, [track, onPlayingChange, seekBy, seekTo]);

  useEffect(() => {
    if (typeof navigator === 'undefined' || !('mediaSession' in navigator)) return;
    try {
      navigator.mediaSession.playbackState = isPlaying ? 'playing' : 'paused';
    } catch {
      // ignore
    }
  }, [isPlaying]);

  // Escape key closes expanded full player
  useEffect(() => {
    if (!expanded) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setExpanded(false);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [expanded]);

  // Diagnose audio load error via lightweight HEAD endpoint (never downloads audio)
  const handleAudioError = async () => {
    setBuffering(false);
    onPlayingChange(false);
    const active = trackRef.current;
    if (!active) return;

    if (typeof navigator !== 'undefined' && navigator.onLine === false) {
      setErrorMessage('အင်တာနက် ချိတ်ဆက်မှု ပြတ်တောက်နေပါသည်။ ပြန်လည်ချိတ်ဆက်ပြီး ထပ်မံကြိုးစားပါ။');
      return;
    }

    setErrorMessage('မူရင်း Server မှ Audio Stream ကို ဖွင့်၍ မရနိုင်ပါ။ အခြေအနေ စစ်ဆေးနေပါသည်...');
    try {
      const info = await inspectAudioUrl(active.audioUrl);
      setInspectInfo(info);
      if (!info.reachable) {
        setErrorMessage(
          info.error || 'မူရင်း Website ရှိ Audio ဖိုင်ကို ယာယီ ချိတ်ဆက်၍ မရနိုင်ပါ။'
        );
      } else {
        setErrorMessage(
          `Audio ဖိုင် (HTTP ${info.status}, ${formatBytes(info.contentLength)}) ရှိသော်လည်း Browser မှ Stream ဖွင့်ရာတွင် အခက်အခဲရှိပါသည်။ Retry နှိပ်ပါ သို့မဟုတ် မူရင်း Link ဖြင့် ဖွင့်ပါ။`
        );
      }
    } catch {
      setErrorMessage('Audio URL ကို စစ်ဆေး၍ မရပါ။ ပြန်လည်ကြိုးစားပါ။');
    }
  };

  const handleRetry = () => {
    setErrorMessage(null);
    setInspectInfo(null);
    setRetryAttempt((n) => n + 1);
  };

  if (!track) return null;

  const progressPct =
    duration && duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;
  const bufferedPct =
    duration && duration > 0 ? Math.min(100, (bufferedEnd / duration) * 100) : 0;

  return (
    <>
      {/* Hidden native HTML5 audio streaming element (direct origin HTTPS stream) */}
      <audio
        ref={audioRef}
        preload="metadata"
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
          const audio = e.currentTarget;
          if (Number.isFinite(audio.duration) && audio.duration > 0) {
            setDuration(audio.duration);
            if (trackRef.current) {
              onDurationResolved(trackRef.current.audioUrl, audio.duration);
            }
          }
          if (pendingSeekRef.current !== null && pendingSeekRef.current > 0) {
            const safeSeek =
              Number.isFinite(audio.duration) && pendingSeekRef.current >= audio.duration - 4
                ? 0
                : pendingSeekRef.current;
            audio.currentTime = safeSeek;
            setCurrentTime(safeSeek);
            pendingSeekRef.current = null;
          }
        }}
        onTimeUpdate={(e) => {
          const audio = e.currentTarget;
          setCurrentTime(audio.currentTime);
          if (audio.buffered.length > 0) {
            setBufferedEnd(audio.buffered.end(audio.buffered.length - 1));
          }
          const now = Date.now();
          if (now - lastSavedAtRef.current >= 5000 && trackRef.current) {
            lastSavedAtRef.current = now;
            onProgressSave(
              trackRef.current,
              audio.currentTime,
              Number.isFinite(audio.duration) ? audio.duration : durationRef.current,
              false
            );
          }
          if (
            typeof navigator !== 'undefined' &&
            'mediaSession' in navigator &&
            typeof navigator.mediaSession.setPositionState === 'function' &&
            Number.isFinite(audio.duration) &&
            audio.duration > 0
          ) {
            try {
              navigator.mediaSession.setPositionState({
                duration: audio.duration,
                playbackRate: audio.playbackRate,
                position: Math.min(audio.currentTime, audio.duration),
              });
            } catch {
              // ignore
            }
          }
        }}
        onEnded={(e) => {
          setBuffering(false);
          onPlayingChange(false);
          if (trackRef.current) {
            onProgressSave(
              trackRef.current,
              0,
              Number.isFinite(e.currentTarget.duration) ? e.currentTarget.duration : durationRef.current,
              true
            );
          }
          if (sleepModeRef.current === 'end') {
            setSleepMode('off');
          }
        }}
        onError={handleAudioError}
      />

      {/* Compact Floating Liquid Glass Mini-Player Dock */}
      <div
        className="fixed left-2 right-2 bottom-[62px] md:bottom-4 md:left-1/2 md:-translate-x-1/2 md:w-[min(920px,calc(100%-2rem))] z-40 glass-elevated rounded-2xl overflow-hidden transition-transform duration-200"
        role="region"
        aria-label="Audio Player"
      >
        {/* Top micro progress rail */}
        <div className="h-[2.5px] w-full bg-slate-900/10 dark:bg-white/10 relative">
          <div
            className="absolute inset-y-0 left-0 bg-slate-900/15 dark:bg-white/20"
            style={{ width: `${bufferedPct}%` }}
          />
          <div
            className="absolute inset-y-0 left-0 bg-[#D9A14A] transition-[width] duration-150"
            style={{ width: `${progressPct}%` }}
          />
        </div>

        <div className="px-3 py-2 sm:px-4 sm:py-2.5 flex items-center gap-3">
          {/* Artwork thumbnail */}
          <button
            type="button"
            onClick={() => setExpanded(true)}
            className="shrink-0 w-10 h-10 sm:w-11 sm:h-11 rounded-xl overflow-hidden bg-gradient-to-br from-[#2B2214] to-[#11151C] border border-white/10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#D9A14A]"
            aria-label="Audio Player အပြည့်ဖွင့်ရန်"
          >
            {!imgFailed ? (
              <img
                src={ARTWORK_URL}
                alt="Dhamma Audio Pro emblem"
                referrerPolicy="no-referrer"
                onError={() => setImgFailed(true)}
                className="w-full h-full object-cover"
              />
            ) : (
              <div className="w-full h-full flex items-center justify-center text-[#D9A14A] text-xs font-semibold">
                DA
              </div>
            )}
          </button>

          {/* Title & Sayadaw */}
          <button
            type="button"
            onClick={() => setExpanded(true)}
            className="min-w-0 flex-1 text-left focus-visible:outline-none"
          >
            <p className="text-[13.5px] sm:text-sm font-semibold text-slate-900 dark:text-[#F2EFE9] truncate">
              {track.title}
            </p>
            <div className="flex items-center gap-1.5 text-[11.5px] text-slate-500 dark:text-[#9E9A90] truncate">
              <span className="truncate">{track.sayadaw}</span>
              <span aria-hidden="true">·</span>
              <span className="font-mono-tabular shrink-0">
                {formatTime(currentTime)} / {formatTime(duration)}
              </span>
              {sleepRemainingSec !== null && (
                <>
                  <span aria-hidden="true">·</span>
                  <span className="font-mono-tabular text-[#A06D1F] dark:text-[#E5B363] shrink-0">
                    Sleep {formatTime(sleepRemainingSec)}
                  </span>
                </>
              )}
              {errorMessage && (
                <>
                  <span aria-hidden="true">·</span>
                  <span className="text-red-600 dark:text-red-400 shrink-0">Stream Error</span>
                </>
              )}
            </div>
          </button>

          {/* Transport Controls */}
          <div className="flex items-center gap-0.5 sm:gap-1 shrink-0">
            <button
              type="button"
              onClick={() => seekBy(-15)}
              aria-label="၁၅ စက္ကန့် နောက်ပြန်ရွှေ့ရန်"
              className="hidden sm:flex w-10 h-10 rounded-xl items-center justify-center text-slate-600 dark:text-[#CFCAC0] hover:bg-slate-900/[0.06] dark:hover:bg-white/[0.08] transition-colors"
            >
              <RotateCcw className="w-4 h-4" />
            </button>

            {errorMessage ? (
              <button
                type="button"
                onClick={handleRetry}
                className="px-3 h-10 rounded-full bg-red-600 text-white text-xs font-medium hover:bg-red-500 transition-colors whitespace-nowrap"
              >
                Retry
              </button>
            ) : (
              <button
                type="button"
                onClick={togglePlayPause}
                aria-label={isPlaying ? 'ခေတ္တရပ်ရန်' : 'ဖွင့်ရန်'}
                className="w-10 h-10 sm:w-11 sm:h-11 rounded-full bg-[#D9A14A] text-[#0B0E12] flex items-center justify-center shadow-md shadow-[#D9A14A]/25 hover:bg-[#E5B363] active:scale-95 transition-all"
              >
                {buffering ? (
                  <Loader2 className="w-4 h-4 animate-spin" />
                ) : isPlaying ? (
                  <Pause className="w-4 h-4 fill-current" />
                ) : (
                  <Play className="w-4 h-4 fill-current translate-x-[1px]" />
                )}
              </button>
            )}

            <button
              type="button"
              onClick={() => seekBy(30)}
              aria-label="၃၀ စက္ကန့် ရှေ့တိုးရန်"
              className="hidden sm:flex w-10 h-10 rounded-xl items-center justify-center text-slate-600 dark:text-[#CFCAC0] hover:bg-slate-900/[0.06] dark:hover:bg-white/[0.08] transition-colors"
            >
              <RotateCw className="w-4 h-4" />
            </button>

            <button
              type="button"
              onClick={() => setExpanded(true)}
              aria-label="Player အကျယ်ဖွင့်ရန်"
              className="w-10 h-10 rounded-xl flex items-center justify-center text-slate-500 dark:text-[#9E9A90] hover:text-slate-900 dark:hover:text-white transition-colors"
            >
              <ChevronUp className="w-4 h-4" />
            </button>

            <button
              type="button"
              onClick={() => {
                audioRef.current?.pause();
                onPlayingChange(false);
                onClose();
              }}
              aria-label="Player ပိတ်ရန်"
              className="w-10 h-10 rounded-xl flex items-center justify-center text-slate-500 dark:text-[#9E9A90] hover:text-slate-900 dark:hover:text-white transition-colors"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>
      </div>

      {/* Expanded Full Audio Player Sheet */}
      {expanded && (
        <div
          className="fixed inset-0 z-50 bg-black/60 backdrop-blur-md flex items-end sm:items-center justify-center p-0 sm:p-6"
          onClick={(e) => {
            if (e.target === e.currentTarget) setExpanded(false);
          }}
        >
          <div className="glass-elevated w-full sm:max-w-lg rounded-t-3xl sm:rounded-3xl max-h-[92dvh] overflow-y-auto p-5 sm:p-7">
            {/* Header row */}
            <div className="flex items-center justify-between gap-4 mb-5">
              <button
                type="button"
                onClick={() => setExpanded(false)}
                aria-label="Player ချုံ့ရန်"
                className="w-10 h-10 rounded-xl flex items-center justify-center text-slate-600 dark:text-[#CFCAC0] hover:bg-slate-900/[0.06] dark:hover:bg-white/[0.08]"
              >
                <ChevronDown className="w-5 h-5" />
              </button>
              <div className="text-center min-w-0">
                <p className="text-xs font-medium text-slate-500 dark:text-[#9E9A90] truncate">
                  {track.sourceName}
                </p>
                <p className="text-[11px] font-mono-tabular text-slate-400 dark:text-[#7E7A72]">
                  Direct Online Stream · {track.format}
                </p>
              </div>
              <button
                type="button"
                onClick={() => onToggleBookmark(track)}
                aria-label={isBookmarked ? 'သိမ်းဆည်းမှု ဖြုတ်ရန်' : 'သိမ်းဆည်းရန်'}
                className={`w-10 h-10 rounded-xl flex items-center justify-center transition-colors ${
                  isBookmarked
                    ? 'text-[#D9A14A]'
                    : 'text-slate-500 dark:text-[#9E9A90] hover:text-slate-900 dark:hover:text-white'
                }`}
              >
                <Bookmark className={`w-5 h-5 ${isBookmarked ? 'fill-current' : ''}`} />
              </button>
            </div>

            {/* Artwork emblem */}
            <div className="mx-auto w-48 h-48 sm:w-56 sm:h-56 rounded-2xl overflow-hidden bg-gradient-to-br from-[#2B2214] to-[#11151C] border border-white/10 shadow-2xl mb-6">
              {!imgFailed ? (
                <img
                  src={ARTWORK_URL}
                  alt="Dhamma Audio Pro lotus artwork"
                  referrerPolicy="no-referrer"
                  onError={() => setImgFailed(true)}
                  className="w-full h-full object-cover"
                />
              ) : (
                <div className="w-full h-full flex flex-col items-center justify-center text-[#D9A14A]">
                  <span className="text-2xl font-semibold">Dhamma Audio Pro</span>
                </div>
              )}
            </div>

            {/* Track title & Sayadaw */}
            <div className="text-center mb-6">
              <h2 className="text-lg sm:text-xl font-semibold text-slate-900 dark:text-[#F2EFE9] leading-relaxed">
                {track.title}
              </h2>
              <p className="mt-1.5 text-sm text-slate-600 dark:text-[#B9B4AA]">
                {track.sayadaw}
              </p>
              {track.section && track.section !== track.sayadaw && (
                <p className="mt-0.5 text-xs text-slate-500 dark:text-[#8E8980]">
                  {track.section}
                </p>
              )}
            </div>

            {/* Error panel if stream fails */}
            {errorMessage && (
              <div className="mb-5 rounded-xl bg-red-500/10 border border-red-500/25 p-3.5 text-xs text-red-700 dark:text-red-300 space-y-2.5">
                <div className="flex items-start gap-2.5">
                  <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
                  <p className="leading-relaxed">{errorMessage}</p>
                </div>
                <div className="flex flex-wrap items-center gap-2 pl-6">
                  {track.playableInBrowser && (
                    <button
                      type="button"
                      onClick={handleRetry}
                      className="px-3.5 py-1.5 rounded-lg bg-red-600 text-white font-medium hover:bg-red-500 transition-colors"
                    >
                      ပြန်လည်ဖွင့်ရန် (Retry)
                    </button>
                  )}
                  <a
                    href={isSafeHttpUrl(track.audioUrl) ? track.audioUrl : '#'}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="px-3.5 py-1.5 rounded-lg border border-red-500/30 hover:bg-red-500/10 transition-colors inline-flex items-center gap-1.5"
                  >
                    Direct Audio ဖွင့်ရန်
                    <ExternalLink className="w-3.5 h-3.5" />
                  </a>
                </div>
                {inspectInfo && (
                  <p className="pl-6 font-mono-tabular text-[11px] opacity-80">
                    HTTP: {inspectInfo.status ?? 'N/A'} · Type: {inspectInfo.contentType ?? 'unknown'} · Size:{' '}
                    {formatBytes(inspectInfo.contentLength)}
                  </p>
                )}
              </div>
            )}

            {/* Scrubber */}
            <div className="mb-5">
              <input
                type="range"
                min={0}
                max={duration && duration > 0 ? duration : 100}
                step={1}
                value={duration && duration > 0 ? Math.min(currentTime, duration) : 0}
                disabled={!duration || duration <= 0}
                onChange={(e) => seekTo(Number(e.target.value))}
                aria-label="Audio Seek Bar"
                className="dhamma-range w-full"
                style={{
                  background: `linear-gradient(to right, #D9A14A 0%, #D9A14A ${progressPct}%, rgba(148,163,184,0.35) ${progressPct}%, rgba(148,163,184,0.35) ${bufferedPct}%, rgba(148,163,184,0.18) ${bufferedPct}%, rgba(148,163,184,0.18) 100%)`,
                  height: '5px',
                  borderRadius: '9999px',
                }}
              />
              <div className="mt-2 flex items-center justify-between font-mono-tabular text-xs text-slate-500 dark:text-[#9E9A90]">
                <span>{formatTime(currentTime)}</span>
                <span>{duration ? formatTime(duration) : 'ကြာချိန် တွက်ချက်နေသည်...'}</span>
              </div>
            </div>

            {/* Main transport buttons */}
            <div className="flex items-center justify-center gap-5 mb-6">
              <button
                type="button"
                onClick={() => seekBy(-15)}
                className="w-12 h-12 rounded-2xl flex flex-col items-center justify-center text-slate-700 dark:text-[#E2DDD4] hover:bg-slate-900/[0.06] dark:hover:bg-white/[0.08] transition-colors"
                aria-label="၁၅ စက္ကန့် နောက်ပြန်ရွှေ့ရန်"
              >
                <RotateCcw className="w-5 h-5" />
                <span className="font-mono-tabular text-[10px] mt-0.5">-15s</span>
              </button>

              <button
                type="button"
                onClick={togglePlayPause}
                aria-label={isPlaying ? 'ခေတ္တရပ်ရန်' : 'ဖွင့်ရန်'}
                className="w-16 h-16 rounded-full bg-[#D9A14A] text-[#0B0E12] flex items-center justify-center shadow-xl shadow-[#D9A14A]/30 hover:bg-[#E5B363] active:scale-95 transition-all"
              >
                {buffering ? (
                  <Loader2 className="w-7 h-7 animate-spin" />
                ) : isPlaying ? (
                  <Pause className="w-7 h-7 fill-current" />
                ) : (
                  <Play className="w-7 h-7 fill-current translate-x-[2px]" />
                )}
              </button>

              <button
                type="button"
                onClick={() => seekBy(30)}
                className="w-12 h-12 rounded-2xl flex flex-col items-center justify-center text-slate-700 dark:text-[#E2DDD4] hover:bg-slate-900/[0.06] dark:hover:bg-white/[0.08] transition-colors"
                aria-label="၃၀ စက္ကန့် ရှေ့တိုးရန်"
              >
                <RotateCw className="w-5 h-5" />
                <span className="font-mono-tabular text-[10px] mt-0.5">+30s</span>
              </button>
            </div>

            {/* Secondary controls: Speed, Sleep Timer, Volume */}
            <div className="grid grid-cols-2 gap-2.5 mb-5 relative">
              {/* Speed selector */}
              <div className="relative">
                <button
                  type="button"
                  onClick={() => {
                    setShowSpeedMenu((s) => !s);
                    setShowSleepMenu(false);
                  }}
                  className="w-full h-11 px-3.5 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.06] hover:bg-slate-900/[0.09] dark:hover:bg-white/[0.1] flex items-center justify-between text-xs font-medium text-slate-800 dark:text-[#E2DDD4] transition-colors"
                >
                  <span className="inline-flex items-center gap-2">
                    <Gauge className="w-4 h-4 text-[#D9A14A]" />
                    အမြန်နှုန်း
                  </span>
                  <span className="font-mono-tabular">{speed}x</span>
                </button>
                {showSpeedMenu && (
                  <div className="absolute bottom-13 left-0 right-0 glass-elevated rounded-xl p-1.5 z-10 grid grid-cols-5 gap-1">
                    {PLAYBACK_SPEEDS.map((s) => (
                      <button
                        key={s}
                        type="button"
                        onClick={() => {
                          setSpeed(s);
                          setShowSpeedMenu(false);
                        }}
                        className={`h-9 rounded-lg font-mono-tabular text-xs font-medium transition-colors ${
                          speed === s
                            ? 'bg-[#D9A14A] text-[#0B0E12]'
                            : 'text-slate-700 dark:text-[#CFCAC0] hover:bg-slate-900/[0.06] dark:hover:bg-white/[0.08]'
                        }`}
                      >
                        {s}x
                      </button>
                    ))}
                  </div>
                )}
              </div>

              {/* Sleep timer selector */}
              <div className="relative">
                <button
                  type="button"
                  onClick={() => {
                    setShowSleepMenu((s) => !s);
                    setShowSpeedMenu(false);
                  }}
                  className="w-full h-11 px-3.5 rounded-xl bg-slate-900/[0.05] dark:bg-white/[0.06] hover:bg-slate-900/[0.09] dark:hover:bg-white/[0.1] flex items-center justify-between text-xs font-medium text-slate-800 dark:text-[#E2DDD4] transition-colors"
                >
                  <span className="inline-flex items-center gap-2">
                    <Moon className="w-4 h-4 text-[#D9A14A]" />
                    Sleep Timer
                  </span>
                  <span className="font-mono-tabular">
                    {sleepMode === 'off'
                      ? 'Off'
                      : sleepMode === 'end'
                        ? 'End'
                        : sleepRemainingSec !== null
                          ? formatTime(sleepRemainingSec)
                          : `${sleepMode}m`}
                  </span>
                </button>
                {showSleepMenu && (
                  <div className="absolute bottom-13 left-0 right-0 glass-elevated rounded-xl p-1.5 z-10 space-y-0.5">
                    {SLEEP_OPTIONS.map((opt) => (
                      <button
                        key={opt.value}
                        type="button"
                        onClick={() => {
                          setSleepMode(opt.value);
                          setShowSleepMenu(false);
                        }}
                        className={`w-full text-left px-3 py-2 rounded-lg text-xs transition-colors ${
                          sleepMode === opt.value
                            ? 'bg-[#D9A14A] text-[#0B0E12] font-semibold'
                            : 'text-slate-700 dark:text-[#CFCAC0] hover:bg-slate-900/[0.06] dark:hover:bg-white/[0.08]'
                        }`}
                      >
                        {opt.label}
                      </button>
                    ))}
                  </div>
                )}
              </div>
            </div>

            {/* Volume bar */}
            <div className="flex items-center gap-3 mb-5 px-1">
              <button
                type="button"
                onClick={() => setMuted((m) => !m)}
                aria-label={muted ? 'အသံပြန်ဖွင့်ရန်' : 'အသံပိတ်ရန်'}
                className="text-slate-500 dark:text-[#9E9A90] hover:text-slate-900 dark:hover:text-white"
              >
                {muted || volume === 0 ? (
                  <VolumeX className="w-4 h-4" />
                ) : (
                  <Volume2 className="w-4 h-4" />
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
                  background: `linear-gradient(to right, #D9A14A 0%, #D9A14A ${(muted ? 0 : volume) * 100}%, rgba(148,163,184,0.25) ${(muted ? 0 : volume) * 100}%, rgba(148,163,184,0.25) 100%)`,
                  height: '4px',
                  borderRadius: '9999px',
                }}
              />
            </div>

            {/* Origin source transparency footer */}
            <div className="pt-4 border-t border-slate-900/[0.08] dark:border-white/[0.09] flex flex-wrap items-center justify-between gap-3 text-xs text-slate-500 dark:text-[#8E8980]">
              <span>မူရင်း Server မှ တိုက်ရိုက် Stream ဖွင့်နေပါသည်</span>
              <a
                href={isSafeHttpUrl(track.sourceUrl) ? track.sourceUrl : '#'}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1.5 text-[#A06D1F] dark:text-[#E5B363] font-medium hover:underline"
              >
                မူရင်း Website ဖွင့်ရန်
                <ExternalLink className="w-3.5 h-3.5" />
              </a>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
