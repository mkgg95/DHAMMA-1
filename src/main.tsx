import { createRoot } from 'react-dom/client';
import App from './App.tsx';
import './index.css';

// Prevent accidental pinch-zoom, double-tap zoom, and long-press copy menus on UI chrome
// while preserving normal scrolling, button taps, audio controls, and text input editing.
if (typeof window !== 'undefined') {
  const isEditable = (target: EventTarget | null): boolean => {
    if (!(target instanceof HTMLElement)) return false;
    const tag = target.tagName;
    return tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT' || target.isContentEditable;
  };

  document.addEventListener('contextmenu', (e) => {
    if (!isEditable(e.target)) {
      e.preventDefault();
    }
  });

  document.addEventListener('copy', (e) => {
    if (!isEditable(e.target)) {
      e.preventDefault();
    }
  });

  window.addEventListener(
    'wheel',
    (e) => {
      if (e.ctrlKey || e.metaKey) {
        e.preventDefault();
      }
    },
    { passive: false }
  );

  document.addEventListener('gesturestart', (e) => {
    e.preventDefault();
  });

  window.addEventListener('keydown', (e) => {
    if ((e.ctrlKey || e.metaKey) && (e.key === '+' || e.key === '-' || e.key === '=' || e.key === '0')) {
      e.preventDefault();
    }
  });
  if ('serviceWorker' in navigator && window.isSecureContext) {
    window.addEventListener('load', () => {
      navigator.serviceWorker.register('/service-worker.js', { scope: '/' }).catch(() => {
        // ignore inside restricted preview contexts
      });
    });
  }
}

createRoot(document.getElementById('root')!).render(<App />);
