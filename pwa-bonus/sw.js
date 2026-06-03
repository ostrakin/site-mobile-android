/* Сервис-воркер. ВАЖНО: этот файл должен лежать в КОРНЕ сайта: /sw.js
   Тогда его область действия — весь сайт.
   Логика максимально безопасная: страницы берём из сети (свежие новости),
   а при отсутствии интернета показываем оффлайн-страницу. */

var CACHE = 'mariel-v1';
var OFFLINE_URL = '/local/templates/index/assets/pwa/offline.html';

self.addEventListener('install', function (event) {
  event.waitUntil(
    caches.open(CACHE).then(function (cache) {
      return cache.add(OFFLINE_URL);
    }).then(function () {
      return self.skipWaiting();
    })
  );
});

self.addEventListener('activate', function (event) {
  event.waitUntil(
    caches.keys().then(function (keys) {
      return Promise.all(keys.map(function (k) {
        if (k !== CACHE) { return caches.delete(k); }
      }));
    }).then(function () {
      return self.clients.claim();
    })
  );
});

self.addEventListener('fetch', function (event) {
  var req = event.request;
  if (req.method !== 'GET') { return; }
  // Только переходы по страницам: сеть, при сбое — оффлайн-страница.
  if (req.mode === 'navigate') {
    event.respondWith(
      fetch(req).catch(function () {
        return caches.match(OFFLINE_URL);
      })
    );
  }
});
