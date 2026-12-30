"""Web-only Visit Details Directions: open Google Maps route, never geo/search fallback."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
a=s.index('function N6(r,n){',7600000);b=s.index('function ',a+15)
old=s[a:b]
assert 'geo:0,0?q=' in old and 'google.com/maps/dir/' in old
new='function fsVisitDirectionsUrl(order){var lat=order.ps6_1,lng=order.qs6_1;var valid=Number.isFinite(lat)&&Number.isFinite(lng)&&Math.abs(lat)<=90&&Math.abs(lng)<=180&&(lat!==0||lng!==0);var address=String(order.rs5_1||"").replace(/\\s+/g," ").trim();var destination=valid?String(lat)+","+String(lng):address;return destination?"https://www.google.com/maps/dir/?api=1&destination="+encodeURIComponent(destination)+"&travelmode=driving":null}function N6(r,n){return function(){var url=fsVisitDirectionsUrl(r);if(url){try{n.b5j(url)}catch(error){window.open(url,"_blank","noopener,noreferrer")}}return ir}}'
s=s[:a]+new+s[b:]
p.write_text(s)
