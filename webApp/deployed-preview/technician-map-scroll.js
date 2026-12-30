/* Smooth page scrolling across the Technician Home map iframe. */
window.enableTechnicianHomeScroll = function(map) {
  const mapElement=document.getElementById('map'), frame=window.frameElement;
  if(!mapElement||typeof frame?.scrollHome!=='function')return;
  const host=window.parent, raf=host.requestAnimationFrame.bind(host), caf=host.cancelAnimationFrame.bind(host);
  const now=()=>host.performance.now();
  const scroll=dy=>{
    if(disposed||!frame.isConnected||typeof frame.scrollHome!=='function'||!Number.isFinite(dy)||dy===0)return 0;
    try {const used=frame.scrollHome(dy);return Number.isFinite(used)?used:0}
    catch(error){stop();console.warn('Home scroll interrupted',error?.name);return 0}
  };
  const prevent=e=>{if(e.cancelable)e.preventDefault()};
  const reduced=()=>host.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
  let gesture=null,pending=0,animation=0,velocity=0,lastFrame=0,inertia=false,disposed=false;
  function stop(){if(animation)caf(animation);animation=0;pending=0;velocity=0;inertia=false;lastFrame=0;}
  function schedule(){if(!animation&&!disposed&&frame.isConnected)animation=raf(tick)}
  function tick(timestamp){
    animation=0;if(disposed||!frame.isConnected||typeof frame.scrollHome!=='function'){stop();return;}
    let delta=pending;pending=0;
    if(inertia){const elapsed=lastFrame?Math.min(32,Math.max(1,timestamp-lastFrame)):16;velocity*=Math.exp(-elapsed/180);delta+=velocity*elapsed;}
    lastFrame=timestamp;
    const consumed=scroll(delta);
    if(inertia&&(Math.abs(velocity)<0.035||(Number.isFinite(consumed)&&Math.abs(consumed)<Math.abs(delta)*0.15))){inertia=false;velocity=0}
    if(pending||inertia)schedule();
  }
  function flush(){if(pending){const delta=pending;pending=0;scroll(delta)}}
  const interactive=el=>el?.closest?.('button,a,input,select,textarea,.leaflet-control');
  const inTrack=el=>el?.closest?.('.fs-next-track');
  function touchStart(e){
    stop();gesture=null;
    if(e.touches.length!==1)return;
    const touch=e.touches[0],onMap=mapElement.contains(e.target);
    if(onMap)map.dragging?.disable();
    if(interactive(e.target))return;
    gesture={x:touch.screenX,y:touch.screenY,lastY:touch.screenY,id:touch.identifier,axis:null,lastTime:now(),velocity:0};
  }
  function touchMove(e){
    if(e.touches.length!==1){gesture=null;stop();return}
    if(!gesture)return;
    const t=e.touches[0];if(t.identifier!==gesture.id){gesture=null;stop();return}
    const dx=t.screenX-gesture.x,dy=t.screenY-gesture.y;
    if(!gesture.axis){if(Math.max(Math.abs(dx),Math.abs(dy))<6)return;gesture.axis=Math.abs(dy)>=Math.abs(dx)?'y':'x'}
    if(gesture.axis==='y'){
      prevent(e);const time=now(),delta=gesture.lastY-t.screenY,dt=Math.max(1,time-gesture.lastTime);
      const sample=Math.max(-2.5,Math.min(2.5,delta/dt));
      gesture.velocity=gesture.velocity*0.35+sample*0.65;gesture.lastTime=time;gesture.lastY=t.screenY;
      pending+=delta;schedule();
    }
  }
  function touchEnd(e){
    const g=gesture;gesture=null;
    if(e.touches?.length){stop();return}
    if(!g||g.axis!=='y'){stop();return}
    if(now()-g.lastTime<90&&!reduced()&&Math.abs(g.velocity)>0.08){velocity=g.velocity;inertia=true;lastFrame=0;schedule()}
    else {inertia=false;velocity=0;if(pending)schedule()}
  }
  function touchCancel(){gesture=null;stop()}
  // Mouse drag still pans; touch pinch zoom uses the independent Leaflet touchZoom handler.
  const pointerDown=e=>{stop();if(e.pointerType==='mouse')map.dragging?.enable();else if(e.pointerType==='touch')map.dragging?.disable()};
  function wheel(e){
    if(e.ctrlKey||e.metaKey)return;
    if(inTrack(e.target)&&Math.abs(e.deltaX)>Math.abs(e.deltaY))return;
    if(Math.abs(e.deltaY)>=Math.abs(e.deltaX)){prevent(e);inertia=false;velocity=0;const factor=e.deltaMode===1?16:e.deltaMode===2?mapElement.clientHeight:1;pending+=e.deltaY*factor;schedule()}
  }
  function hostInteraction(){gesture=null;stop()}
  map.scrollWheelZoom?.disable();
  const events=[['touchstart',touchStart,{passive:true,capture:true}],['touchmove',touchMove,{passive:false,capture:true}],['touchend',touchEnd,{capture:true}],['touchcancel',touchCancel,{capture:true}],['pointerdown',pointerDown,{capture:true}],['wheel',wheel,{passive:false,capture:true}]];
  for(const [name,fn,opts] of events)document.addEventListener(name,fn,opts);
  for(const name of ['pointerdown','touchstart','wheel'])host.document.addEventListener(name,hostInteraction,{capture:true,passive:true});
  host.document.addEventListener('visibilitychange',hostInteraction);
  host.addEventListener('pagehide',hostInteraction);
  host.addEventListener('blur',hostInteraction);
  map.on('unload',()=>{disposed=true;for(const [name,fn,opts] of events)document.removeEventListener(name,fn,opts);for(const name of ['pointerdown','touchstart','wheel'])host.document.removeEventListener(name,hostInteraction,true);host.document.removeEventListener('visibilitychange',hostInteraction);host.removeEventListener('pagehide',hostInteraction);host.removeEventListener('blur',hostInteraction);stop();gesture=null});
};
