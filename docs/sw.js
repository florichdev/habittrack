const CACHE_PREFIX = 'habittrack-pwa-';
const CACHE_NAME = CACHE_PREFIX + 'v1.4.0-r1';
const CORE_ASSETS = [
  './',
  './index.html',
  './styles.css',
  './js/i18n.js',
  './js/domain.js',
  './js/storage.js',
  './js/modals.js',
  './js/views.js',
  './js/main.js',
  './manifest.json',
  './icon.png',
  './apple-touch-icon.png',
  './fonts/montserrat_regular.woff',
  './fonts/montserrat_medium.woff',
  './fonts/montserrat_semibold.woff',
  './fonts/montserrat_bold.woff',
  './fonts/montserrat_extrabold.woff'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(CORE_ASSETS))
  );
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => k.startsWith(CACHE_PREFIX) && k !== CACHE_NAME).map((k) => caches.delete(k)))
    ).then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET') return;
  const url = new URL(event.request.url);
  if (url.origin !== self.location.origin || !url.href.startsWith(self.registration.scope)) return;

  const isStaticAsset =
    url.pathname.includes('/fonts/') ||
    url.pathname.endsWith('.png') ||
    url.pathname.endsWith('.svg');

          if (isStaticAsset) {
            // Cache-first for immutable icons & self-hosted fonts
            event.respondWith(
              caches.open(CACHE_NAME).then(cache => cache.match(event.request)).then((cached) => {
                if (cached) return cached;
                return fetch(event.request).then((resp) => {
                  if (resp && resp.status === 200) {
                    const copy = resp.clone();
                    caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
                  }
                  return resp;
        });
    })
  );
  return;
}

  // Network-first for HTML/JS/CSS/manifest so updates stay consistent, falling back to cache offline
  event.respondWith(
  fetch(event.request)
    .then((resp) => {
      if (resp && resp.status === 200) {
        const copy = resp.clone();
        caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy));
      }
      return resp;
    })
    .catch(() => caches.open(CACHE_NAME).then(cache => cache.match(event.request)))
);
});
