/* TORBRAM PWA install UX; no forced installation or background auth/data access. */
(() => {
  'use strict';
  let deferredPrompt = null, installed = false;
  const media = () => window.matchMedia && window.matchMedia('(display-mode: standalone)').matches;
  const platform = () => {
    const ua = navigator.userAgent || '';
    if (/iPhone|iPad|iPod/i.test(ua) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1)) return 'ios';
    if (/Android/i.test(ua)) return 'android';
    return 'other';
  };
  const isInstalled = () => installed || navigator.standalone === true || media();
  window.fsShouldShowTorbramInstall = () => !isInstalled() && platform() !== 'other';
  window.addEventListener('beforeinstallprompt', event => {
    if (platform() === 'android' && !isInstalled()) {
      event.preventDefault();
      deferredPrompt = event;
    }
  });
  window.addEventListener('appinstalled', () => { installed = true; deferredPrompt = null; document.getElementById('fs-install-sheet')?.remove(); });
  const icons = {
    share:'<path d="M12 15V2m-4 4 4-4 4 4M7 9H4v12h16V9h-3"/>',
    home:'<rect x="4" y="4" width="16" height="16" rx="3"/><path d="M12 8v8m-4-4h8"/>',
    check:'<path d="m5 12 5 5L19 7"/>',
    menu:'<circle cx="12" cy="5" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="12" cy="19" r="1"/>',
    download:'<path d="M12 3v12m-5-5 5 5 5-5M4 16v4h16v-4"/>'
  };
  const svg = kind => '<svg aria-hidden="true" viewBox="0 0 24 24" width="23" height="23" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">'+icons[kind]+'</svg>';
  function showGuide(kind) {
    if (isInstalled() || document.getElementById('fs-install-sheet')) return;
    const ios = kind === 'ios';
    const steps = ios ? [
      ['share','Open Share','In Safari, tap the Share button (in the page menu if needed).'],
      ['home','Add to Home Screen','Scroll down and select Add to Home Screen.'],
      ['check','Tap Add','Enable Open as Web App if shown, then tap Add.']
    ] : [
      ['menu','Open the Chrome menu','Tap the three dots beside the address bar.'],
      ['download','Install app','Choose Install app or Install and create shortcut.'],
      ['check','Confirm Install','Tap Install, then open TORBRAM from your apps.']
    ];
    const root = document.createElement('section');
    root.id = 'fs-install-sheet';root.setAttribute('role','dialog');root.setAttribute('aria-modal','true');root.setAttribute('aria-labelledby','fs-install-title');
    root.style.cssText='position:fixed;inset:0;z-index:2147483000;background:#14253f78;display:flex;align-items:flex-end;justify-content:center;color:#13233b;font:15px/1.4 system-ui,-apple-system,BlinkMacSystemFont,Segoe UI,sans-serif';
    root.innerHTML='<style>#fs-install-sheet *{box-sizing:border-box}#fs-install-sheet button{font:inherit;cursor:pointer}#fs-install-sheet button:focus-visible{outline:3px solid #76c8e9;outline-offset:3px}@media(min-width:650px){#fs-install-sheet .fs-sheet{margin-bottom:20px;border-radius:24px!important}}</style><div class="fs-sheet" style="background:white;border-radius:24px 24px 0 0;width:100%;max-width:520px;max-height:92vh;max-height:92dvh;overflow-y:auto;overscroll-behavior:contain;padding:12px 22px calc(28px + env(safe-area-inset-bottom,0px));box-shadow:0 -12px 32px #14253f25"><div style="margin:0 auto 19px;width:42px;height:4px;border-radius:4px;background:#c9d2dc"></div><header style="display:flex;align-items:center;gap:12px;margin-bottom:17px"><img src="/apple-touch-icon.png" alt="TORBRAM logo" style="width:50px;height:50px;border-radius:11px"><div><h2 id="fs-install-title" style="font-size:21px;margin:0;letter-spacing:-.4px">Install TORBRAM</h2><span style="font-size:12px;color:#5e7185">Fire Protection Services</span></div><button id="fs-install-close" aria-label="Close installation guide" type="button" style="margin-left:auto;width:34px;height:34px;border:0;background:#edf2f6;border-radius:50%;font-size:20px;color:#42556d">×</button></header><span style="display:inline-flex;font-weight:700;color:#006b94;background:#edf6fa;border-radius:30px;font-size:12px;padding:4px 9px;margin-bottom:12px">'+(ios?'iPhone · Safari':'Android · Chrome')+'</span><p style="margin:0 0 17px;color:#52657a;font-size:14px">'+(ios?'Add TORBRAM directly to your Home Screen in three quick steps.':'If the automatic install prompt is unavailable, follow these steps.')+'</p><div style="display:grid;gap:11px">'+steps.map(([i,t,b])=>'<div style="display:flex;gap:13px;align-items:center;padding:11px;border:1px solid #dce6ed;border-radius:13px;background:#f7fafc"><div style="width:43px;height:43px;flex:none;border-radius:12px;background:#e3f2f9;display:grid;place-items:center;color:#006b94">'+svg(i)+'</div><div><b style="font-size:14px;display:block">'+t+'</b><small style="font-size:12px;color:#617286;display:block;margin-top:2px">'+b+'</small></div></div>').join('')+'</div><button id="fs-install-done" type="button" style="background:#006b94;border:none;border-radius:12px;color:white;width:100%;padding:14px;margin-top:18px;font-size:15px;font-weight:700">Got it</button></div>';
    const previous = document.activeElement;
    function close(){root.remove();document.removeEventListener('keydown',key);window.removeEventListener('appinstalled',close);if(previous?.isConnected)previous.focus?.();}
    function key(e){if(e.key==='Escape'){e.preventDefault();close();}else if(e.key==='Tab'){const a=root.querySelector('#fs-install-close'),b=root.querySelector('#fs-install-done');if(e.shiftKey&&document.activeElement===a){e.preventDefault();b.focus()}else if(!e.shiftKey&&document.activeElement===b){e.preventDefault();a.focus()}}}
    root.querySelector('#fs-install-close').addEventListener('click',close);
    root.querySelector('#fs-install-done').addEventListener('click',close);
    root.addEventListener('click',e=>{if(e.target===root)close()});
    document.body.appendChild(root);document.addEventListener('keydown',key);window.addEventListener('appinstalled',close);root.querySelector('#fs-install-close').focus({preventScroll:true});
  }
  window.fsInstallTorbram = async () => {
    if (isInstalled()) return;
    const kind=platform();
    if (kind==='android' && deferredPrompt) {
      const prompt=deferredPrompt;deferredPrompt=null;
      try {await prompt.prompt();await prompt.userChoice;return;} catch (_) { /* browser prompt unavailable */ }
    }
    if(kind==='ios'||kind==='android')showGuide(kind);
  };
})();
