// Mounted only while an authorized viewer is on the Technicians page.
window.createShiftMap = function(store, nameOf) {
  const element=document.createElement("section");
  element.className="panel shift-map";
  element.innerHTML=`<div class="section-title"><h2>Live locations</h2>
    <button type="button" class="text" data-refresh>Refresh</button></div>
    <div class="shift-status" role="status">Checking for shared locations…</div>
    <div class="shift-layout" hidden>
      <div class="shift-canvas" aria-label="Technician locations"></div>
      <div class="shift-list"></div>
    </div>`;
  const layout=element.querySelector(".shift-layout"), canvas=element.querySelector(".shift-canvas");
  const refresh=element.querySelector("[data-refresh]"), status=element.querySelector(".shift-status");
  const list=element.querySelector(".shift-list");
  let map, markers, request, stopped=false, lastIds="", fixes=[], lastError=false, selected;
  function clear(){
    map?.remove();
    map=null; markers=null; lastIds=""; selected=null;
    list.replaceChildren();
    layout.hidden=true;
  }
  function render(){
    const now=Date.now();
    const visible=fixes.filter(p=>p.expires>now && nameOf(p.uid));
    if(!visible.length){
      clear();
      status.textContent=lastError?"Cannot refresh locations. Try again.":"No live locations. Clocked-in technicians can share from Timesheet on Android.";
      return;
    }
    status.textContent=visible.length+" sharing · Updates every 20 seconds";
    layout.hidden=false;
    if(!map){
      map=L.map(canvas,{scrollWheelZoom:false,attributionControl:true});
      L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png",{
        maxZoom:19,attribution:'© <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
      }).addTo(map);
      markers=L.layerGroup().addTo(map);
    }
    const ids=visible.map(p=>p.uid).join(",");
    if(ids!==lastIds){
      selected=null;
      map.fitBounds(visible.map(p=>[p.latitude,p.longitude]),{maxZoom:15,padding:[42,42]});
      lastIds=ids;
    }
    markers.clearLayers();
    list.replaceChildren();
    for(const p of visible){
      const name=nameOf(p.uid);
      const age=Math.max(0,Math.floor((now-p.seen)/1000));
      const detail=(age<5?"Just now":age+"s ago")+" · ±"+Math.round(p.accuracy)+" m";
      const pin=L.marker([p.latitude,p.longitude],{title:name,alt:name}).addTo(markers);
      const text=document.createElement("strong");
      text.textContent=name;
      const meta=document.createElement("small");
      meta.textContent=detail;
      const popup=document.createElement("div");
      popup.append(text,meta);
      pin.bindPopup(popup,{autoPan:false});
      const row=document.createElement("button");
      row.type="button";
      row.append(text.cloneNode(true),meta.cloneNode(true));
      row.onclick=()=>{
        map.setView(pin.getLatLng(),16);
        pin.openPopup();
        canvas.scrollIntoView({block:"nearest"});
      };
      pin.on("popupopen",()=>{selected=p.uid;row.classList.add("selected");});
      pin.on("popupclose",()=>{if(selected===p.uid)selected=null;row.classList.remove("selected");});
      list.append(row);
      if(selected===p.uid)pin.openPopup();
    }
  }
  async function load(){
    if(stopped||refresh.disabled)return;
    refresh.disabled=true;
    request=new AbortController();
    const start=Date.now();
    try{
      const result=await store.locations(AbortSignal.any([request.signal,AbortSignal.timeout(18000)]));
      if(stopped)return;
      fixes=result.points.map(p=>{
        const seen=start-Math.max(0,result.now-p.updatedAt);
        return {...p,seen,expires:seen+result.freshnessMs};
      });
      lastError=false;
    }catch{
      fixes=[];lastError=true;
    }finally{
      refresh.disabled=false;
      if(!stopped)render();
    }
  }
  refresh.onclick=load;
  const poll=setInterval(load,20000);
  const expire=setInterval(()=>{
    if(fixes.some(p=>p.expires<=Date.now())){
      fixes=fixes.filter(p=>p.expires>Date.now());
      render();
    }
  },1000);
  load();
  return {element,resize:()=>map?.invalidateSize(),destroy(){
    stopped=true;request?.abort();clearInterval(poll);clearInterval(expire);clear();fixes=[];
  }};
};
