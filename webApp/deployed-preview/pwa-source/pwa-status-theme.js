/* Match PWA chrome to the active light/dark web surface. iOS uses its default status bar style. */
(() => {
  const meta=document.querySelector('meta[name="theme-color"]');
  const root=document.documentElement, admin=document.getElementById('admin-portal');
  const system=window.matchMedia?.('(prefers-color-scheme: dark)');
  function apply(){
    const activeAdmin=admin&&!admin.hidden;
    const mode=activeAdmin?admin.dataset.theme:'system';
    const dark=mode==='dark'||(mode!=='light'&&!!system?.matches);
    const color=activeAdmin?(dark?'#0b1320':'#f4f6fa'):(dark?'#0a0f1d':'#f8f9fb');
    if(meta&&meta.content!==color)meta.content=color;
    root.style.backgroundColor=color;
    root.style.colorScheme=dark?'dark':'light';
  }
  apply();
  if(system?.addEventListener)system.addEventListener('change',apply);
  else if(system?.addListener)system.addListener(apply);
  if(admin)new MutationObserver(apply).observe(admin,{attributes:true,attributeFilter:['hidden','data-theme']});
  window.addEventListener('pageshow',apply);
})();
