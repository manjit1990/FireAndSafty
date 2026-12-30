/* PWA installation enhancement only; never blocks startup. */
if ('serviceWorker' in navigator && window.isSecureContext) {
  window.addEventListener('load', () => navigator.serviceWorker.register('/pwa-sw.js', {scope:'/',updateViaCache:'none'}).catch(() => {}), {once:true});
}
