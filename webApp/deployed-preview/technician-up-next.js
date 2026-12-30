/* Home map's scroll-snap schedule carousel; coordinates stay in the browser. */
window.mountTechnicianUpNext = function(map, orders, markers) {
  if(!Array.isArray(orders)||!orders.length)return;
  const section=document.createElement('section');
  section.className='fs-up-next';
  section.setAttribute('aria-label','Up next today');
  const style=document.createElement('style');
  style.textContent=`
    body.fs-home-with-upnext{display:flex;flex-direction:column;gap:12px;background:#f7f9fc}
    body.fs-home-with-upnext #map{flex:1;min-height:0;height:auto;border-radius:20px;isolation:isolate;overflow:hidden}
    .fs-up-next{box-sizing:border-box;flex:0 0 200px;padding:8px 12px 9px;background:#fff;border:1px solid #dbe2ec;border-radius:20px;color:#17233b;overflow:hidden;font:14px system-ui,sans-serif}
    .fs-next-header{display:flex;align-items:center;justify-content:space-between;height:32px;font-weight:700;letter-spacing:.04em}
    .fs-next-nav{display:flex;align-items:center;gap:6px;font-size:12px;color:#475569}
    .fs-next-nav button{height:32px;width:34px;border:1px solid #dbe2ec;border-radius:8px;background:#fff;color:#1763b8;font-size:18px;cursor:pointer}
    .fs-next-nav button:disabled{opacity:.4}
    .fs-next-track{display:flex;gap:10px;overflow-x:auto;overflow-y:hidden;scroll-snap-type:x mandatory;scrollbar-width:none;overscroll-behavior-x:contain;-webkit-overflow-scrolling:touch;padding:3px 0 6px}
    .fs-next-track::-webkit-scrollbar{display:none;width:0;height:0}
    .fs-next-card{box-sizing:border-box;flex:0 0 calc(100% - 18px);min-width:0;scroll-snap-align:start;background:#fff;border:1px solid #d7dee9;border-radius:13px;padding:10px 12px;min-height:140px;overflow:hidden;cursor:pointer}
    .fs-next-card:only-child{flex-basis:100%}
    .fs-next-card[aria-current=true]{border:2px solid #2473cf;padding:9px 11px;background:#f7fbff}
    .fs-next-card strong,.fs-next-card small,.fs-next-address{display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
    .fs-next-card strong{font-size:15px;margin-bottom:3px}
    .fs-next-time{color:#1763b8;font-weight:650;font-size:13px}
    .fs-next-address{font-size:12px;color:#475569;margin:3px 0}
    .fs-next-bottom{display:flex;align-items:center;gap:8px;justify-content:space-between}
    .fs-next-bottom small{font-size:11px;color:#556276}
    .fs-next-bottom a{font-size:12px;color:#1763b8;text-decoration:underline;white-space:nowrap}
    .fs-next-detail{margin-top:6px;min-height:34px;width:100%;border:0;border-radius:8px;background:#1763b8;color:white;font-size:13px;font-weight:650;cursor:pointer}
    .fs-next-missing{font-size:11px;color:#9a3412}
  `;
  document.head.append(style);document.body.classList.add('fs-home-with-upnext');
  const header=document.createElement('div');header.className='fs-next-header';const label=document.createElement('span');label.textContent='UP NEXT';header.append(label);
  const nav=document.createElement('div');nav.className='fs-next-nav';
  const prev=document.createElement('button'),next=document.createElement('button'),count=document.createElement('span');
  prev.type=next.type='button';prev.textContent='‹';next.textContent='›';prev.setAttribute('aria-label','Previous schedule');next.setAttribute('aria-label','Next schedule');count.setAttribute('aria-live','polite');
  nav.append(prev,count,next);header.append(nav);section.append(header);
  const track=document.createElement('div');track.className='fs-next-track';track.setAttribute('aria-label','Today’s upcoming schedules');section.append(track);
  const byId=new Map(markers.map(m=>[String(m.id),m]));
  const cards=[];let active=-1,scrollTimer;
  const time=v=>{const m=String(v||'').match(/T(\d{2}:\d{2})/);return m?m[1]:''};
  function choose(index,scroll=false){
    if(index<0||index>=orders.length)return;
    if(scroll)track.scrollTo({left:cards[index].offsetLeft-cards[0].offsetLeft,behavior:'smooth'});
    if(active===index)return;active=index;
    cards.forEach((c,i)=>c.setAttribute('aria-current',String(i===index)));
    count.textContent=(index+1)+' / '+orders.length;prev.disabled=index===0;next.disabled=index===orders.length-1;
    const target=byId.get(String(orders[index].id));
    if(target&&Number.isFinite(target.lat)&&Number.isFinite(target.lng))map.setView([target.lat,target.lng],16);
  }
  for(const [index,order] of orders.entries()){
    const card=document.createElement('article');card.className='fs-next-card';card.tabIndex=0;
    const name=document.createElement('strong');name.textContent=order.title||'Work order';
    const times=document.createElement('div');times.className='fs-next-time';times.textContent=[time(order.start),time(order.end)].filter(Boolean).join(' – ')||'Scheduled';
    const address=document.createElement('div');address.className='fs-next-address';address.textContent=order.address||'Address unavailable';address.title=address.textContent;
    const bottom=document.createElement('div');bottom.className='fs-next-bottom';const type=document.createElement('small');type.textContent=order.type||'Work order';bottom.append(type);
    if(byId.has(String(order.id))){const directions=document.createElement('a');directions.textContent='Directions';directions.href='https://www.google.com/maps/search/?api=1&query='+encodeURIComponent(order.address||order.title||'');directions.target='_blank';directions.rel='noopener noreferrer';directions.addEventListener('click',e=>e.stopPropagation());bottom.append(directions);}
    else{const missing=document.createElement('span');missing.className='fs-next-missing';missing.textContent='No map pin';bottom.append(missing);}
    const detail=document.createElement('button');detail.type='button';detail.className='fs-next-detail';detail.textContent='View Details / Start Visit';detail.setAttribute('aria-label','Open work order details to start visit');detail.addEventListener('click',e=>{e.stopPropagation();if(typeof window.frameElement?.selectPin==='function')window.frameElement.selectPin(order.id);});
    card.append(name,times,address,bottom,detail);card.addEventListener('click',()=>choose(index,true));card.addEventListener('keydown',e=>{if(e.target!==card)return;if(e.key==='Enter'||e.key===' '){e.preventDefault();choose(index,true)}else if(e.key==='ArrowRight'||e.key==='ArrowLeft'){e.preventDefault();choose(index+(e.key==='ArrowRight'?1:-1),true)}});
    cards.push(card);track.append(card);
  }
  prev.addEventListener('click',()=>choose(active-1,true));next.addEventListener('click',()=>choose(active+1,true));
  function nearest(){const first=cards[0].offsetLeft;let i=0,best=Infinity;for(let n=0;n<cards.length;n++){const distance=Math.abs(cards[n].offsetLeft-first-track.scrollLeft);if(distance<best){best=distance;i=n}}choose(i);}
  track.addEventListener('scroll',()=>{clearTimeout(scrollTimer);scrollTimer=setTimeout(nearest,120)},{passive:true});
  document.body.append(section);map.invalidateSize();choose(0);
  map.on('unload',()=>{clearTimeout(scrollTimer);section.remove();style.remove();document.body.classList.remove('fs-home-with-upnext')});
};
