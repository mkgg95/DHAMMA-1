import { useCallback, useEffect, useState } from 'react';

interface BeforeInstallPromptEvent extends Event {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed'; platform: string }>;
}

declare global {
  interface Window {
    __dhammaDeferredInstallPrompt?: BeforeInstallPromptEvent | null;
    DhammaAndroidBridge?: unknown;
  }
}

/**
 * Detects whether the page is running inside a packaged Android APK
 * (Trusted Web Activity, Android WebView, or native JS bridge).
 * Inside an Android APK, Website/PWA install UI must NEVER appear.
 */
export function detectNativeAndroidApk(): boolean {
  if (typeof window === 'undefined') return false;
  if (typeof window.DhammaAndroidBridge !== 'undefined') return true;
  const referrerIsAndroidApp =
    typeof document !== 'undefined' && document.referrer.startsWith('android-app://');
  if (referrerIsAndroidApp) return true;
  const ua = window.navigator?.userAgent || '';
  if (/DhammaAudioPro\//i.test(ua)) return true;
  // Android System WebView includes "; wv)" in the UA string
  if (/\bAndroid\b/i.test(ua) && /;\s*wv\)/i.test(ua)) return true;
  return false;
}

/**
 * Detects in-app browsers (Messenger, Facebook, Instagram, Line, Viber, TikTok)
 * that do not support real PWA installation (`beforeinstallprompt`).
 * We never fake an install button or open a Chrome redirect popup in these browsers.
 */
export function detectUnsupportedInAppBrowser(): boolean {
  if (typeof window === 'undefined') return false;
  const ua = window.navigator?.userAgent || '';
  return /\b(FBAN|FBAV|FB_IAB|FBIOS|Messenger|Instagram|Line\/|Viber|BytedanceWebview|Musical_ly)\b/i.test(
    ua
  );
}

/**
 * Strictly checks whether the app is genuinely running in an installed standalone
 * PWA context (never guesses or falsely reports "installed" inside a normal browser).
 */
function detectConfirmedStandalone(): boolean {
  if (typeof window === 'undefined') return false;
  const standaloneMq = window.matchMedia?.('(display-mode: standalone)')?.matches;
  const fullscreenMq = window.matchMedia?.('(display-mode: fullscreen)')?.matches;
  const iosStandalone = Boolean((window.navigator as { standalone?: boolean }).standalone);
  return Boolean(standaloneMq || fullscreenMq || iosStandalone || detectNativeAndroidApk());
}

/**
 * Real browser PWA installation hook (`beforeinstallprompt` + `appinstalled`).
 * - Inside Android Native APK: completely disabled (never shows Install button or badge).
 * - Inside Messenger / unsupported in-app browsers: never shows a fake button or Chrome popup.
 * - On supported Website browsers (Android Chrome / Desktop Chrome / Edge): uses real browser prompt.
 */
export function usePwaInstall() {
  const isNativeApk = detectNativeAndroidApk();
  const isUnsupportedBrowser = detectUnsupportedInAppBrowser();

  const [deferredPrompt, setDeferredPrompt] = useState<BeforeInstallPromptEvent | null>(() => {
    if (typeof window === 'undefined' || isNativeApk || isUnsupportedBrowser) return null;
    return window.__dhammaDeferredInstallPrompt ?? null;
  });
  const [isInstalled, setIsInstalled] = useState<boolean>(() => detectConfirmedStandalone());

  useEffect(() => {
    if (isNativeApk || isUnsupportedBrowser) return;

    if (window.__dhammaDeferredInstallPrompt && !deferredPrompt) {
      setDeferredPrompt(window.__dhammaDeferredInstallPrompt);
    }

    const onBeforeInstall = (e: Event) => {
      e.preventDefault();
      const promptEvent = e as BeforeInstallPromptEvent;
      window.__dhammaDeferredInstallPrompt = promptEvent;
      setDeferredPrompt(promptEvent);
    };

    const onInstalled = () => {
      window.__dhammaDeferredInstallPrompt = null;
      setDeferredPrompt(null);
      setIsInstalled(true);
    };

    window.addEventListener('beforeinstallprompt', onBeforeInstall);
    window.addEventListener('appinstalled', onInstalled);

    const mq = window.matchMedia?.('(display-mode: standalone)');
    const onMqChange = () => setIsInstalled(detectConfirmedStandalone());
    mq?.addEventListener?.('change', onMqChange);

    return () => {
      window.removeEventListener('beforeinstallprompt', onBeforeInstall);
      window.removeEventListener('appinstalled', onInstalled);
      mq?.removeEventListener?.('change', onMqChange);
    };
  }, [deferredPrompt, isNativeApk, isUnsupportedBrowser]);

  const triggerInstall = useCallback(async (): Promise<'accepted' | 'dismissed' | 'unavailable'> => {
    if (isNativeApk || isUnsupportedBrowser) return 'unavailable';
    const activePrompt = deferredPrompt ?? window.__dhammaDeferredInstallPrompt ?? null;
    if (!activePrompt) return 'unavailable';
    try {
      await activePrompt.prompt();
      const choice = await activePrompt.userChoice;
      if (choice.outcome === 'accepted') {
        window.__dhammaDeferredInstallPrompt = null;
        setDeferredPrompt(null);
        setIsInstalled(true);
        return 'accepted';
      }
      return 'dismissed';
    } catch {
      return 'unavailable';
    }
  }, [deferredPrompt, isNativeApk, isUnsupportedBrowser]);

  return {
    isNativeApk,
    isUnsupportedBrowser,
    canPromptDirectly: !isNativeApk && !isUnsupportedBrowser && Boolean(deferredPrompt),
    isInstalled: !isNativeApk && isInstalled,
    triggerInstall,
  };
}
