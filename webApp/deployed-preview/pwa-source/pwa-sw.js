/* Network-only navigation: do not cache client records, auth or app assets. */
self.addEventListener('install', event => event.waitUntil(self.skipWaiting()));
self.addEventListener('activate', event => event.waitUntil(self.clients.claim()));
self.addEventListener('fetch', event => {
  const request = event.request;
  if (request.method !== 'GET' || request.mode !== 'navigate' || new URL(request.url).origin !== self.location.origin) return;
  event.respondWith(fetch(request, {cache:'no-store'}).catch(() => new Response(
    '<!doctype html><html lang="en"><meta name="viewport" content="width=device-width, initial-scale=1"><title>FireSafety offline</title><style>body{font:17px system-ui;margin:0;min-height:100vh;display:grid;place-content:center;background:#0b1e36;color:white;padding:24px;box-sizing:border-box}a{color:#fff;display:inline-block;padding:12px;border:1px solid white;border-radius:8px}</style><h1>Connection unavailable</h1><p>FireSafety needs an internet connection to access your work orders securely.</p><a href="/">Try again</a></html>',
    {status:503,headers:{'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store'}})));
});
