/* Schedule Map only: scroll-snap task cards layered over full map tiles. */
window.mountTechnicianScheduleMap = function(map, orders, markers, group, pins) {
  if(!Array.isArray(orders)||!orders.length)return null;
  const section=document.createElement('section');
  section.className='fs-schedule-overlay';
  section.setAttribute('aria-label','Scheduled tasks on map');
  const style=document.createElement('style');
  style.textContent=`
    .fs-schedule-overlay{position:absolute;z-index:1250;left:10px;right:10px;bottom:24px;max-width:560px;margin:auto;color:#17233b;font:13px system-ui,sans-serif;pointer-events:auto}
    .fs-schedule-controls{display:flex;align-items:center;justify-content:space-between;margin:0 0 5px;padding:0 3px}
    .fs-schedule-count{background:#fff;border-radius:999px;padding:5px 12px;font-weight:700;box-shadow:0 1px 6px #152d4933}
    .fs-schedule-nav{display:flex;gap:5px}
    .fs-schedule-nav button{height:34px;width:40px;border:1px solid #dbe4ed;border-radius:12px;background:#fff;color:#076b91;font-size:20px;font-weight:700;box-shadow:0 1px 6px #152d4933;cursor:pointer}
    .fs-schedule-nav button:disabled{opacity:.45}
    .fs-schedule-nav button::before{content:"";display:inline-block;width:8px;height:8px;border:solid currentColor;border-width:0 2px 2px 0;transform:rotate(-45deg);margin:0 2px}
    .fs-schedule-nav .fs-schedule-prev::before{transform:rotate(135deg)}
    .fs-schedule-track{display:flex;gap:9px;overflow-x:auto;overflow-y:hidden;scroll-snap-type:x mandatory;scrollbar-width:none;overscroll-behavior-x:contain;-webkit-overflow-scrolling:touch;touch-action:pan-x;padding-bottom:3px}
    .fs-schedule-track::-webkit-scrollbar{display:none}
    .fs-schedule-card{box-sizing:border-box;flex:0 0 calc(100% - 18px);min-width:0;scroll-snap-align:start;background:#fff;border:1px solid #b8c8d8;border-radius:15px;padding:9px 12px;box-shadow:0 3px 9px #14284922;cursor:pointer}
    .fs-schedule-card:last-child{flex-basis:100%}
    .fs-schedule-card[aria-current=true]{border:2px solid #08769b;padding:8px 11px}
    .fs-schedule-top{display:flex;align-items:center;justify-content:space-between;gap:6px}
    .fs-schedule-time{font-weight:700;color:#08729a;font-size:12px;white-space:nowrap}
    .fs-schedule-type{font-weight:600;font-size:11px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
    .fs-schedule-card strong,.fs-schedule-address{display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
    .fs-schedule-card strong{font-size:15px;margin:4px 0 1px}
    .fs-schedule-address{font-size:12px;color:#526176;margin-bottom:6px}
    .fs-schedule-actions{display:flex;justify-content:space-between;align-items:center;gap:8px}
    .fs-schedule-detail{color:#fff;background:#08729a;border:0;border-radius:8px;padding:7px 12px;font-weight:650;cursor:pointer;min-height:34px}
    .fs-schedule-actions a{color:#08729a;text-decoration:underline;font-size:12px;font-weight:650}
    .fs-schedule-missing{color:#9a3412;font-size:11px}
  `;
  document.head.append(style);
  const controls=document.createElement('div');controls.className='fs-schedule-controls';
  const count=document.createElement('span');count.className='fs-schedule-count';count.setAttribute('aria-live','polite');
  const nav=document.createElement('div');nav.className='fs-schedule-nav';
  const prev=document.createElement('button'),next=document.createElement('button');
  prev.type=next.type='button';prev.className='fs-schedule-prev';next.className='fs-schedule-next';prev.setAttribute('aria-label','Previous task');next.setAttribute('aria-label','Next task');
  nav.append(prev,next);controls.append(count,nav);section.append(controls);
  const track=document.createElement('div');track.className='fs-schedule-track';track.setAttribute('aria-label','Swipe scheduled tasks');section.append(track);
  const sorted=orders.slice().sort((a,b)=>String(a.start||'').localeCompare(String(b.start||'')));
  const byId=new Map(markers.map(m=>[String(m.id),m]));
  const cards=[];let active=-1,timer=0,frame=0,disposed=false;
  const time=v=>String(v||'').match(/T(\d{2}:\d{2})/)?.[1]||'';
  function focus(index,scroll=false){
    if(disposed||index<0||index>=sorted.length)return;
    if(scroll)track.scrollTo({left:cards[index].offsetLeft-cards[0].offsetLeft,behavior:'smooth'});
    if(active===index)return;
    active=index;cards.forEach((card,i)=>card.setAttribute('aria-current',String(i===index)));
    count.textContent=(index+1)+' / '+sorted.length+' tasks';prev.disabled=index===0;next.disabled=index===sorted.length-1;
    const id=String(sorted[index].id),target=byId.get(id);group.clearLayers();
    if(target&&Number.isFinite(target.lat)&&Number.isFinite(target.lng)&&pins.has(id)){
      group.addLayer(pins.get(id));map.stop();map.setView([target.lat,target.lng],16,{animate:false});
      const overlayHeight=section.getBoundingClientRect().height;
      map.panBy([0,Math.min(overlayHeight/2,map.getSize().y/4)],{animate:false});
    }
  }
  sorted.forEach((order,index)=>{
    const card=document.createElement('article');card.className='fs-schedule-card';card.tabIndex=0;
    const top=document.createElement('div');top.className='fs-schedule-top';
    const times=document.createElement('span');times.className='fs-schedule-time';times.textContent=[time(order.start),time(order.end)].filter(Boolean).join(' \u2013 ')||'Scheduled';
    const type=document.createElement('span');type.className='fs-schedule-type';type.textContent=order.type||'Work order';
    top.append(times,type);
    const name=document.createElement('strong');name.textContent=order.title||'Work order';
    const address=document.createElement('div');address.className='fs-schedule-address';address.textContent=order.address||'Address unavailable';address.title=address.textContent;
    const actions=document.createElement('div');actions.className='fs-schedule-actions';
    if(byId.has(String(order.id))){
      const directions=document.createElement('a');directions.textContent='Directions';directions.href='https://www.google.com/maps/search/?api=1&query='+encodeURIComponent(order.address||order.title||'');directions.target='_blank';directions.rel='noopener noreferrer';directions.addEventListener('click',e=>e.stopPropagation());actions.append(directions);
    }else{const missing=document.createElement('span');missing.className='fs-schedule-missing';missing.textContent='No map pin';actions.append(missing);}
    const detail=document.createElement('button');detail.type='button';detail.className='fs-schedule-detail';detail.textContent='View Details';detail.addEventListener('click',e=>{e.stopPropagation();if(typeof window.frameElement?.selectPin==='function')window.frameElement.selectPin(order.id);});actions.append(detail);
    card.append(top,name,address,actions);card.addEventListener('click',()=>focus(index,true));
    card.addEventListener('keydown',e=>{if(e.target!==card)return;if(e.key==='ArrowLeft'||e.key==='ArrowRight'){e.preventDefault();focus(index+(e.key==='ArrowRight'?1:-1),true)}else if(e.key==='Enter'||e.key===' '){e.preventDefault();focus(index,true)}});
    cards.push(card);track.append(card);
  });
  function nearest(){
    if(disposed)return;let i=0,best=Infinity;const first=cards[0].offsetLeft;
    cards.forEach((c,n)=>{const d=Math.abs(c.offsetLeft-first-track.scrollLeft);if(d<best){best=d;i=n}});
    focus(i);
  }
  track.addEventListener('scroll',()=>{if(!frame)frame=requestAnimationFrame(()=>{frame=0;nearest()});clearTimeout(timer);timer=setTimeout(nearest,120)},{passive:true});
  prev.addEventListener('click',()=>focus(active-1,true));next.addEventListener('click',()=>focus(active+1,true));
  document.body.append(section);map.invalidateSize();focus(0);
  map.on('unload',()=>{disposed=true;clearTimeout(timer);if(frame)cancelAnimationFrame(frame);section.remove();style.remove()});
  return id=>{const index=sorted.findIndex(o=>String(o.id)===String(id));if(index>=0)focus(index,true)};
};
