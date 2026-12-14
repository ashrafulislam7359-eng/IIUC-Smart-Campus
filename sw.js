// IIUC Smart Campus service worker: offline cache + notification handling.
// Bump CACHE when you change the app files so phones pick up the new version.
const CACHE = 'iiuc-campus-v2';
const API = new URL(self.location.href).searchParams.get('api') || '';
const FILES = ['./', './index.html', './manifest.webmanifest', './icon-192.png', './icon-512.png', './apple-touch-icon.png'];

self.addEventListener('install', e => {
  e.waitUntil(caches.open(CACHE).then(c => c.addAll(FILES)).catch(() => {}));
  self.skipWaiting();
});
self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});
// Network first (so updates arrive), cache as the offline fallback.
self.addEventListener('fetch', e => {
  const r = e.request;
  if (r.method !== 'GET' || new URL(r.url).origin !== location.origin || new URL(r.url).pathname.includes('/api/')) return;
  e.respondWith(fetch(r).then(res => { const copy = res.clone(); caches.open(CACHE).then(c => c.put(r, copy)); return res; })
    .catch(() => caches.match(r).then(m => m || caches.match('./index.html'))));
});
// Tapping a notification opens or focuses the app.
self.addEventListener('notificationclick', e => {
  e.notification.close();
  const url = (e.notification.data && e.notification.data.url) || './index.html';
  e.waitUntil(clients.matchAll({ type: 'window', includeUncontrolled: true }).then(list => {
    for (const c of list) if ('focus' in c) return c.focus();
    return clients.openWindow(url);
  }));
});
// A push arrived from the server (works even when the app is closed). The push itself is empty,
// so ask the server what to show, then show it.
self.addEventListener('push', e => {
  e.waitUntil((async () => {
    let items = [];
    try {
      const sub = await self.registration.pushManager.getSubscription();
      if (sub) { const r = await fetch(API + '/api/pending?endpoint=' + encodeURIComponent(sub.endpoint), { cache: 'no-store' }); items = await r.json(); }
    } catch (_) {}
    if (!items.length && e.data) { try { items = [e.data.json()]; } catch (_) {} }
    if (!items.length) items = [{ title: 'IIUC Smart Campus', body: 'You have a new update. Open the app to see it.', tag: 'generic' }];
    await Promise.all(items.map(m => self.registration.showNotification(m.title || 'IIUC Smart Campus', {
      body: m.body || '', tag: m.tag, icon: 'icon-192.png', badge: 'icon-192.png', vibrate: [200, 100, 200], data: { url: './index.html' } })));
  })());
});
