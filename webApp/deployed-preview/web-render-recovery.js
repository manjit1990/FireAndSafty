/* Web renderer recovery: only show on confirmed graphics faults. Never auto-reload or clear data. */
(() => {
  let panel, canvas, observed=0;
  const root=document.getElementById('ComposeViewport');
  function report(reason) {
    if(panel||document.getElementById('admin-portal')?.hidden===false)return;
    console.warn('FireSafety graphics recovery:',reason);
    panel=document.createElement('section');panel.setAttribute('role','alert');
    panel.style.cssText='position:fixed;inset:0;z-index:2147483647;display:grid;place-items:center;background:#f8f9fb;color:#17233b;padding:24px;font:16px system-ui';
    const box=document.createElement('div');box.style.cssText='max-width:350px;text-align:center';
    const heading=document.createElement('h2');heading.textContent='The app needs to reconnect';
    const message=document.createElement('p');message.textContent='The browser graphics connection was interrupted. Your saved work is safe. Reloading may discard unsaved changes.';
    const reload=document.createElement('button');reload.type='button';reload.textContent='Reload app';reload.style.cssText='border:0;background:#1763b8;color:white;border-radius:10px;min-height:44px;padding:0 20px;font:600 16px system-ui';
    reload.addEventListener('click',()=>window.location.reload(),{once:true});
    box.append(heading,message,reload);panel.append(box);document.body.append(panel);
  }
  window.fsReportRenderFault=report;
  window.addEventListener('error',e=>{
    const message=String(e.message||'');
    if(/FireSafety graphics context unavailable|Cannot read properties of undefined \(reading 'getParameter'\)|Cannot create surface|WebGL context lost/i.test(message))report('graphics-error');
  });
  window.addEventListener('unhandledrejection',e=>{
    if(/FireSafety graphics context unavailable|Cannot read properties of undefined \(reading 'getParameter'\)|Cannot create surface|WebGL context lost/i.test(String(e.reason?.message||e.reason||'')))report('graphics-error');
  });
  function bind(){
    const found=root?.shadowRoot?.querySelector('canvas')||root?.querySelector('canvas');
    if(found&&found!==canvas){canvas=found;found.addEventListener('webglcontextlost',e=>{e.preventDefault();report('graphics-context-lost')})}
    if(!found&&observed++<100)requestAnimationFrame(bind)
  }
  requestAnimationFrame(bind);
})();
