/* Page-scroll bridge for the Home map iframe. No location or record data changes. */
window.enableTechnicianHomeScroll = function(map) {
  const mapElement=document.getElementById('map');
  const frame=window.frameElement;
  if(!mapElement||typeof frame?.scrollHome!=='function')return;
  const scroll=dy=>{if(Number.isFinite(dy)&&dy!==0)frame.scrollHome(dy)};
  const prevent=e=>{if(e.cancelable)e.preventDefault()};
  let gesture=null;
  const interactive=el=>el?.closest?.('button,a,input,select,textarea,.leaflet-control');
  const inTrack=el=>el?.closest?.('.fs-next-track');
  function touchStart(e){
    if(e.touches.length!==1){gesture=null;return}
    const touch=e.touches[0],onMap=mapElement.contains(e.target),onTrack=!!inTrack(e.target);
    if(onMap)map.dragging?.disable();
    if(interactive(e.target))return;
    gesture={x:touch.screenX,y:touch.screenY,lastY:touch.screenY,id:touch.identifier,onTrack,axis:null};
  }
  function touchMove(e){
    if(e.touches.length!==1){gesture=null;return}
    if(!gesture)return;
    const t=e.touches[0];if(t.identifier!==gesture.id){gesture=null;return}
    const dx=t.screenX-gesture.x,dy=t.screenY-gesture.y;
    if(!gesture.axis){
      if(Math.max(Math.abs(dx),Math.abs(dy))<6)return;
      gesture.axis=Math.abs(dy)>=Math.abs(dx)?'y':'x';
    }
    if(gesture.axis==='y'){
      prevent(e);scroll(gesture.lastY-t.screenY);gesture.lastY=t.screenY;
    }
  }
  const touchEnd=()=>{gesture=null};
  // Mouse dragging still pans the map; touch pinch zoom uses Leaflet's separate touchZoom handler.
  const pointerDown=e=>{if(e.pointerType==='mouse')map.dragging?.enable();else if(e.pointerType==='touch')map.dragging?.disable()};
  function wheel(e){
    if(e.ctrlKey||e.metaKey)return;
    if(inTrack(e.target)&&Math.abs(e.deltaX)>Math.abs(e.deltaY))return;
    if(Math.abs(e.deltaY)>=Math.abs(e.deltaX)){prevent(e);const factor=e.deltaMode===1?16:e.deltaMode===2?mapElement.clientHeight:1;scroll(e.deltaY*factor)}
  }
  map.scrollWheelZoom?.disable();
  const events=[['touchstart',touchStart,{passive:true,capture:true}],['touchmove',touchMove,{passive:false,capture:true}],['touchend',touchEnd,{capture:true}],['touchcancel',touchEnd,{capture:true}],['pointerdown',pointerDown,{capture:true}],['wheel',wheel,{passive:false,capture:true}]];
  for(const [name,fn,opts] of events)document.addEventListener(name,fn,opts);
  map.on('unload',()=>{for(const [name,fn,opts] of events)document.removeEventListener(name,fn,opts);gesture=null});
};
