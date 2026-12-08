/* DHAMMA AUDIO — PWA Service Worker (Shell + Font + Portrait Cache; bypasses audio streams) */
const SHELL_CACHE = 'dhamma-shell-v5';
const RUNTIME_CACHE = 'dhamma-runtime-v5';

const PRECACHE_URLS = [
  '/',
  '/manifest.webmanifest',
  '/favicon.ico',
  '/favicon-32x32.png',
  '/apple-touch-icon.png',
  '/icon-192.png',
  '/icon-512.png',
  '/icon-maskable-512.png',
  '/buddha-app-icon.jpg',
  '/dhamma-player-bg.jpg',
  '/fonts/PaOhMyanmarPyum.ttf',
];

self.addEventListener('install', (event) => {
  self.skipWaiting();
  event.waitUntil(
    caches
      .open(SHELL_CACHE)
      .then((cache) =>
        Promise.allSettled(
          PRECACHE_URLS.map((url) =>
            cache.add(new Request(url, { cache: 'reload' })).catch(() => undefined)
          )
        )
      )
      .catch(() => undefined)
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) =>
        Promise.all(
          keys
            .filter(
              (k) =>
                (k.startsWith('dhamma-shell-') && k !== SHELL_CACHE) ||
                (k.startsWith('dhamma-runtime-') && k !== RUNTIME_CACHE)
            )
            .map((k) => caches.delete(k))
        )
      )
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  const { request } = event;
  if (request.method !== 'GET') return;

  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return;

  // NEVER intercept audio streaming, offline downloads, Range requests, no-store fetches, or admin API mutations
  if (
    url.pathname.startsWith('/api/media/stream') ||
    url.searchParams.has('download') ||
    request.headers.has('range') ||
    request.cache === 'no-store' ||
    /\.(mp3|m4a|aac|ogg|wav|flac)(\?|$)/i.test(url.pathname) ||
    url.pathname.startsWith('/api/admin')
  ) {
    return;
  }

  // Navigation requests: network-first with offline app shell fallback
  if (request.mode === 'navigate') {
    event.respondWith(
      fetch(request)
        .then((response) => {
          if (response && response.ok && response.type === 'basic') {
            const copy = response.clone();
            caches.open(SHELL_CACHE).then((c) => c.put('/', copy)).catch(() => undefined);
          }
          return response;
        })
        .catch(() => caches.match('/') || caches.match(request))
    );
    return;
  }

  // Library JSON API: network-first with quick offline cache fallback
  if (url.pathname.startsWith('/api/library/')) {
    event.respondWith(
      fetch(request)
        .then((response) => {
          if (response && response.ok) {
            const copy = response.clone();
            caches.open(RUNTIME_CACHE).then((c) => c.put(request, copy)).catch(() => undefined);
          }
          return response;
        })
        .catch(() => caches.match(request))
    );
    return;
  }

  // Static bundled assets, icons, Myanmar font, and proxied Sayadaw portraits: stale-while-revalidate
  const isStaticAsset =
    url.pathname.startsWith('/assets/') ||
    url.pathname.startsWith('/fonts/') ||
    url.pathname.startsWith('/src/assets/') ||
    url.pathname.startsWith('/api/media/image') ||
    /\.(png|jpg|jpeg|webp|ico|svg|ttf|woff2?|css|js|webmanifest|json)$/i.test(url.pathname);

  if (isStaticAsset) {
    event.respondWith(
      caches.match(request).then((cached) => {
        const networkFetch = fetch(request)
          .then((response) => {
            if (response && response.ok) {
              const copy = response.clone();
              caches.open(RUNTIME_CACHE).then((c) => c.put(request, copy)).catch(() => undefined);
            }
            return response;
          })
          .catch(() => cached);
        return cached || networkFetch;
      })
    );
  }
});
