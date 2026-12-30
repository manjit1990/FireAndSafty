/* Opt-in local-only counters; no record data, credentials, network telemetry, storage or remote uploads. */
(() => {
  const params=new URLSearchParams(location.search);
  if(params.get('fsdiag')!=='1')return;
  const mapDisabled=params.get('nomap')==='1';
  const stats={renderStart:0,renderEnd:0,resize:0,navRequest:0,navCommit:0,selected:0,mapMount:0,mapUnmount:0,input:0,longTasks:0};
  const names=['Home','Schedule','Timesheet','More'];
  let selected='?',last='?',ui='?',fault='none',tick=0,started=performance.now(),lastTick=started,maxGap=0;
  const panel=document.createElement('pre');
  panel.setAttribute('aria-hidden','true');panel.style.cssText='position:fixed;top:env(safe-area-inset-top,0px);left:0;right:0;max-width:390px;z-index:2147483646;pointer-events:none;margin:0;padding:4px 6px;border-radius:0 0 8px 0;background:rgba(15,23,42,.90);color:#e2e8f0;font:10px/1.35 ui-monospace,monospace;white-space:pre-wrap;overflow:hidden';
  document.body.append(panel);
  function note(kind,value){if(Object.hasOwn(stats,kind))stats[kind]++;if(kind==='selected')selected=names[value]||'?';if(kind==='navRequest')last=names[value]||'?';if(kind==='ui')ui=names[value]||'?'}
  window.fsDiag={mapDisabled,note};
  function classify(error){const message=String(error?.message||error||'');if(/WebGL|graphics context|getParameter|Cannot create surface/i.test(message))return 'GRAPHICS';if(/TypeError/i.test(message)||error instanceof TypeError)return 'TYPE';if(/RangeError/i.test(message)||error instanceof RangeError)return 'RANGE';if(/AbortError/i.test(message))return 'ABORT';return 'OTHER'}
  window.addEventListener('error',e=>{if(e.message)fault=classify(e.error||e.message)});
  window.addEventListener('unhandledrejection',e=>{fault=classify(e.reason)});
  window.addEventListener('pointerdown',()=>note('input'),{passive:true,capture:true});
  window.addEventListener('pointercancel',()=>{fault=fault==='none'?'POINTER CANCEL':fault},{passive:true,capture:true});
  if(typeof PerformanceObserver==='function'){try{new PerformanceObserver(entries=>{stats.longTasks+=entries.getEntries().length}).observe({type:'longtask',buffered:false})}catch(e){}}
  function draw(){const now=performance.now();maxGap=Math.max(maxGap,Math.round(now-lastTick));lastTick=now;tick++;const frames=document.querySelectorAll('iframe[title="Work order map"]').length;
    panel.textContent='FS-D2 | '+(mapDisabled?'MAP OFF':'MAP ON')+' | JS '+tick+' | '+Math.round((now-started)/1000)+'s\nINPUT '+stats.input+' | TAB '+last+' / '+selected+' | UI '+ui+' | NAV '+stats.navRequest+'/'+stats.navCommit+'\nDRAW '+stats.renderStart+'/'+stats.renderEnd+' | RESIZE '+stats.resize+' | MAP '+frames+' ('+stats.mapMount+'/'+stats.mapUnmount+')\nGAP '+maxGap+'ms | LONG '+stats.longTasks+' | FAULT '+fault}
  draw();const timer=setInterval(draw,350);
  window.addEventListener('pagehide',e=>{if(!e.persisted)clearInterval(timer)});
})();
