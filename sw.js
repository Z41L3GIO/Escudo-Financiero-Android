// Service Worker - Escudo Financiero Pro (PWA 100% Offline Support)
const CACHE_NAME = 'escudo-pro-v15-studio';
const ASSETS = [
  './',
  './index.html',
  './terminos.html',
  './deslinde.html',
  './privacidad.html',
  './assets/css/fonts.css',
  './assets/css/tailwind.built.css',
  './assets/css/a11y.css',
  './assets/fontawesome/css/all.min.css',
  './assets/fontawesome/webfonts/fa-brands-400.ttf',
  './assets/fontawesome/webfonts/fa-brands-400.woff2',
  './assets/fontawesome/webfonts/fa-regular-400.ttf',
  './assets/fontawesome/webfonts/fa-regular-400.woff2',
  './assets/fontawesome/webfonts/fa-solid-900.ttf',
  './assets/fontawesome/webfonts/fa-solid-900.woff2',
  './assets/fontawesome/webfonts/fa-v4compatibility.ttf',
  './assets/fontawesome/webfonts/fa-v4compatibility.woff2',
  './assets/fonts/gf_00.woff2',
  './assets/fonts/gf_01.woff2',
  './assets/fonts/gf_02.woff2',
  './assets/fonts/gf_03.woff2',
  './assets/fonts/gf_04.woff2',
  './assets/fonts/gf_05.woff2',
  './assets/fonts/gf_06.woff2',
  './assets/fonts/gf_07.woff2',
  './assets/fonts/gf_08.woff2',
  './assets/fonts/gf_09.woff2',
  './assets/fonts/gf_10.woff2',
  './assets/fonts/gf_11.woff2',
  './assets/fonts/gf_12.woff2',
  './assets/fonts/gf_13.woff2',
  './assets/fonts/gf_14.woff2',
  './assets/fonts/gf_15.woff2',
  './assets/fonts/gf_16.woff2',
  './assets/fonts/gf_17.woff2',
  './assets/fonts/gf_18.woff2',
  './assets/icons/icon.svg',
  './assets/icons/icon-192.png',
  './assets/icons/icon-512.png',
  './assets/js/escudo_curp_renapo.js',
  './assets/js/escudo_finance_scjn.js',
  './assets/js/escudo_credito_calc.js',
  './assets/js/escudo_calendario_cnbv.js',
  './assets/js/escudo_vault.js',
  './assets/js/escudobot_engine_v3.js',
  './pdf-lib.min.js',
  './pdf_engine.js',
  './sipres_db.js',
  './apps_prestamo_db.js',
  './manifest.json'
];

self.addEventListener('install', (e) => {
  e.waitUntil(
    caches.open(CACHE_NAME).then(async (cache) => {
      const results = await Promise.allSettled(
        ASSETS.map((asset) => cache.add(asset))
      );
      const failed = results
        .map((r, i) => (r.status === 'rejected' ? ASSETS[i] : null))
        .filter(Boolean);
      if (failed.length) {
        console.warn('[SW] Activos que no pudieron precachearse:', failed);
      }
    })
  );
  self.skipWaiting();
});

self.addEventListener('activate', (e) => {
  e.waitUntil(
    caches.keys().then((keys) => {
      return Promise.all(
        keys.map((k) => {
          if (k !== CACHE_NAME) return caches.delete(k);
        })
      );
    })
  );
  self.clients.claim();
});

self.addEventListener('message', (e) => {
  if (e.data && e.data.type === 'SKIP_WAITING') {
    self.skipWaiting();
  }
});

self.addEventListener('fetch', (e) => {
  if (e.request.method !== 'GET') return;

  const url = new URL(e.request.url);
  if (url.origin !== self.location.origin) return;

  // Navegación HTML, CSS y JS locales: Network-First para reflejar actualizaciones de inmediato y servir caché sin conexión
  if (e.request.mode === 'navigate' || /\.(?:html|css|js)$/i.test(url.pathname)) {
    e.respondWith(
      fetch(e.request)
        .then((networkResponse) => {
          if (networkResponse && networkResponse.status === 200) {
            const copy = networkResponse.clone();
            caches.open(CACHE_NAME).then((c) => c.put(e.request, copy));
          }
          return networkResponse;
        })
        .catch(() => caches.match(e.request).then((r) => r || (e.request.mode === 'navigate' ? (caches.match('./preview.html') || caches.match('./index.html')) : undefined)))
    );
    return;
  }

  // Fuentes, iconos y binarios estáticos: Cache-First con actualización en segundo plano
  e.respondWith(
    caches.match(e.request).then((cachedResponse) => {
      const fetchPromise = fetch(e.request)
        .then((networkResponse) => {
          if (networkResponse && networkResponse.status === 200) {
            const copy = networkResponse.clone();
            caches.open(CACHE_NAME).then((c) => c.put(e.request, copy));
          }
          return networkResponse;
        })
        .catch(() => cachedResponse);

      return cachedResponse || fetchPromise;
    })
  );
});
