/* Technician map: on-demand positioning only; never uploads or tracks a location. */
window.addTechnicianCurrentLocation = function(map) {
  const button = document.createElement('button');
  button.type = 'button';
  button.title = 'Current location';
  button.setAttribute('aria-label','Current location');
  button.style.cssText = 'width:44px;height:44px;display:grid;place-items:center;background:white;color:#2563eb;border:2px solid rgba(0,0,0,.25);border-radius:8px;box-shadow:0 1px 5px #0003;cursor:pointer';
  button.innerHTML = '<svg viewBox="0 0 24 24" width="23" height="23" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><circle cx="12" cy="12" r="7"/><circle cx="12" cy="12" r="2.5" fill="currentColor"/><path d="M12 2v3m0 14v3M2 12h3m14 0h3"/></svg>';
  const control = L.control({position:'topright'});
  control.onAdd = () => { L.DomEvent.disableClickPropagation(button); L.DomEvent.disableScrollPropagation(button); return button; };
  control.addTo(map);
  const status = document.createElement('div');
  status.setAttribute('role','status');
  status.style.cssText='position:absolute;right:12px;top:64px;z-index:1000;max-width:75%;padding:8px 10px;border-radius:8px;background:#fff;color:#334155;font:13px sans-serif;box-shadow:0 1px 8px #0002;pointer-events:none';
  status.hidden=true; document.body.appendChild(status);
  let dot, accuracy, timer, disposed=false;
  function show(message, timeout=5000) { clearTimeout(timer); status.hidden=false; status.textContent=message; if(timeout) timer=setTimeout(()=>{status.hidden=true},timeout); }
  function finish(message) { if(disposed)return; button.disabled=false; button.removeAttribute('aria-busy'); show(message); }
  button.addEventListener('click', () => {
    let geo; try { geo=window.parent.navigator.geolocation; } catch { geo=navigator.geolocation; }
    if(!geo){show('Location is not available in this browser.');return;}
    button.disabled=true;button.setAttribute('aria-busy','true');show('Finding your location…',0);
    try { geo.getCurrentPosition(({coords}) => {
      if(disposed)return;
      const {latitude,longitude,accuracy:meters}=coords;
      if(!Number.isFinite(latitude)||!Number.isFinite(longitude)||Math.abs(latitude)>90||Math.abs(longitude)>180){finish('Could not find a valid location. Try again.');return;}
      const point=[latitude,longitude];
      if(dot) dot.setLatLng(point); else dot=L.circleMarker(point,{radius:8,color:'#fff',weight:3,fillColor:'#2563eb',fillOpacity:1}).addTo(map).bindTooltip('Your location');
      if(Number.isFinite(meters)&&meters>=0){if(accuracy){accuracy.setLatLng(point);accuracy.setRadius(meters);}else accuracy=L.circle(point,{radius:meters,color:'#2563eb',weight:1,fillOpacity:0.12,interactive:false}).addTo(map);}else if(accuracy){accuracy.remove();accuracy=null;}
      map.setView(point,Math.max(15,map.getZoom()));finish('Current location'+(Number.isFinite(meters)?' · ±'+Math.round(meters)+' m':''));
    }, error=>finish(error.code===1?'Location permission denied. Allow location in browser settings.':error.code===3?'Location timed out. Try again.':'Location unavailable. Check GPS and try again.'),{enableHighAccuracy:true,maximumAge:0,timeout:15000}); }
    catch { finish('Location unavailable. Check browser permissions.'); }
  });
  map.on('unload',()=>{disposed=true;clearTimeout(timer);status.remove();});
};
