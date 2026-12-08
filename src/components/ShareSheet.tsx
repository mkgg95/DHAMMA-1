import { useEffect, useState } from 'react';
import { Check, Copy, ExternalLink, MessageCircle, Send, Share2, X } from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';

export interface SharePayload {
  title: string;
  subtitle?: string;
  text: string;
  url: string;
}

export function buildAppShareUrl(params?: { sayadawId?: string; audioId?: string }): string {
  if (typeof window === 'undefined') return '';
  const base = `${window.location.origin}${window.location.pathname}`;
  if (!params?.sayadawId && !params?.audioId) return base;
  const qs = new URLSearchParams();
  if (params.sayadawId) qs.set('sayadaw', params.sayadawId);
  if (params.audioId) qs.set('talk', params.audioId);
  return `${base}?${qs.toString()}`;
}

export async function copyTextSafely(value: string): Promise<boolean> {
  if (typeof navigator !== 'undefined' && navigator.clipboard?.writeText) {
    try {
      await navigator.clipboard.writeText(value);
      return true;
    } catch {
      // fall through to textarea fallback (common inside embedded iframes)
    }
  }
  try {
    const ta = document.createElement('textarea');
    ta.value = value;
    ta.setAttribute('readonly', '');
    ta.style.position = 'fixed';
    ta.style.top = '-9999px';
    ta.style.opacity = '0';
    document.body.appendChild(ta);
    ta.focus();
    ta.select();
    const ok = document.execCommand('copy');
    document.body.removeChild(ta);
    return ok;
  } catch {
    return false;
  }
}

/**
 * Attempts native Web Share first (Android/iOS/supported desktop browsers).
 * Returns 'shared' if native share succeeded, 'canceled' if user closed sheet,
 * or 'fallback' when caller should open the in-app ShareSheet modal.
 */
export async function tryNativeShare(
  payload: SharePayload
): Promise<'shared' | 'canceled' | 'fallback'> {
  if (typeof navigator === 'undefined' || typeof navigator.share !== 'function') {
    return 'fallback';
  }
  try {
    await navigator.share({
      title: payload.title,
      text: payload.text,
      url: payload.url,
    });
    return 'shared';
  } catch (err: unknown) {
    const name = (err as { name?: string })?.name;
    if (name === 'AbortError') return 'canceled';
    return 'fallback';
  }
}

interface ShareSheetProps {
  payload: SharePayload | null;
  onClose: () => void;
  onCopied?: (msg: string) => void;
}

export function ShareSheet({ payload, onClose, onCopied }: ShareSheetProps) {
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    setCopied(false);
  }, [payload]);

  useEffect(() => {
    if (!payload) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [payload, onClose]);

  const fullMessage = payload ? `${payload.text}\n${payload.url}` : '';
  const facebookUrl = payload
    ? `https://www.facebook.com/sharer/sharer.php?u=${encodeURIComponent(payload.url)}&quote=${encodeURIComponent(payload.text)}`
    : '#';
  const telegramUrl = payload
    ? `https://t.me/share/url?url=${encodeURIComponent(payload.url)}&text=${encodeURIComponent(payload.text)}`
    : '#';
  const viberUrl = payload
    ? `viber://forward?text=${encodeURIComponent(fullMessage)}`
    : '#';

  const handleCopy = async () => {
    if (!payload) return;
    const ok = await copyTextSafely(fullMessage);
    if (ok) {
      setCopied(true);
      onCopied?.('မျှဝေရန် စာသားနှင့် လင့်ခ်ကို ကူးယူပြီးပါပြီ။');
      window.setTimeout(() => setCopied(false), 2200);
    }
  };

  return (
    <AnimatePresence>
      {payload && (
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          transition={{ duration: 0.18 }}
          className="fixed inset-0 z-50 bg-[#2D2218]/45 backdrop-blur-sm flex items-end sm:items-center justify-center p-3 sm:p-4"
          onClick={(e) => {
            if (e.target === e.currentTarget) onClose();
          }}
        >
          <motion.div
            initial={{ opacity: 0, y: 24, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 18, scale: 0.98 }}
            transition={{ duration: 0.24, ease: [0.22, 1, 0.36, 1] }}
            className="glass-elevated max-w-md w-full rounded-3xl p-6 space-y-5"
          >
            <div className="flex items-start justify-between gap-3">
              <div className="flex items-center gap-3 min-w-0">
                <span className="w-10 h-10 rounded-2xl bg-[#AD8037]/15 border border-[#AD8037]/30 flex items-center justify-center text-[#8C6423] shrink-0">
                  <Share2 className="w-4 h-4" strokeWidth={1.85} />
                </span>
                <div className="min-w-0">
                  <h2 className="text-base font-semibold text-[#2D2218] truncate">
                    တရားဓမ္မ မျှဝေရန်
                  </h2>
                  <p className="text-xs text-[#6B5A4A] truncate">{payload.title}</p>
                </div>
              </div>
              <button
                type="button"
                onClick={onClose}
                aria-label="ပိတ်ရန်"
                className="w-8 h-8 rounded-xl flex items-center justify-center text-[#6B5A4A] hover:bg-[#EFE7D8] shrink-0"
              >
                <X className="w-4 h-4" strokeWidth={1.8} />
              </button>
            </div>

            <div className="rounded-2xl bg-[#EFE7D8]/75 border border-[#5C442A]/10 p-3.5 text-xs text-[#3C2F23] leading-relaxed">
              <p className="font-medium">{payload.text}</p>
              {payload.subtitle && (
                <p className="text-[11px] text-[#7C6B5B] mt-1">{payload.subtitle}</p>
              )}
            </div>

            <div className="grid grid-cols-3 gap-2.5">
              <a
                href={facebookUrl}
                target="_blank"
                rel="noopener noreferrer"
                onClick={onClose}
                className="rounded-2xl bg-[#FCF9F3] border border-[#5C442A]/12 py-3 px-2 flex flex-col items-center justify-center gap-1.5 text-xs font-medium text-[#2D2218] hover:border-[#AD8037]/50 hover:bg-[#FAF3E6] transition-all"
              >
                <ExternalLink className="w-4 h-4 text-[#8C6423]" strokeWidth={1.8} />
                <span>Facebook</span>
              </a>
              <a
                href={telegramUrl}
                target="_blank"
                rel="noopener noreferrer"
                onClick={onClose}
                className="rounded-2xl bg-[#FCF9F3] border border-[#5C442A]/12 py-3 px-2 flex flex-col items-center justify-center gap-1.5 text-xs font-medium text-[#2D2218] hover:border-[#AD8037]/50 hover:bg-[#FAF3E6] transition-all"
              >
                <Send className="w-4 h-4 text-[#8C6423]" strokeWidth={1.8} />
                <span>Telegram</span>
              </a>
              <a
                href={viberUrl}
                onClick={onClose}
                className="rounded-2xl bg-[#FCF9F3] border border-[#5C442A]/12 py-3 px-2 flex flex-col items-center justify-center gap-1.5 text-xs font-medium text-[#2D2218] hover:border-[#AD8037]/50 hover:bg-[#FAF3E6] transition-all"
              >
                <MessageCircle className="w-4 h-4 text-[#8C6423]" strokeWidth={1.8} />
                <span>Viber</span>
              </a>
            </div>

            <button
              type="button"
              onClick={() => void handleCopy()}
              className="w-full h-11 rounded-2xl bg-[#AD8037] text-[#FCF9F3] text-sm font-semibold hover:bg-[#996F2C] active:scale-[0.99] transition-all flex items-center justify-center gap-2 shadow-sm"
            >
              {copied ? (
                <>
                  <Check className="w-4 h-4" strokeWidth={2.2} />
                  <span>ကူးယူပြီးပါပြီ</span>
                </>
              ) : (
                <>
                  <Copy className="w-4 h-4" strokeWidth={1.85} />
                  <span>မျှဝေရန် ကူးယူမည်</span>
                </>
              )}
            </button>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
