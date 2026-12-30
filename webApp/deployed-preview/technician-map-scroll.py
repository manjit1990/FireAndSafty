"""Bridge vertical Home map iframe gestures into the existing Compose ScrollState."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
def swap(a,b):
 global s
 assert s.count(a)==1,(a,s.count(a))
 s=s.replace(a,b,1)
swap('her(n,r,s),Fr,54)','her(n,r,s,g),Fr,54)')
swap('function her(r,n,openOrder){','function her(r,n,openOrder,homeScroll){')
swap('n.buc_1.__fsUpcoming=n.auc_1;ylr','n.buc_1.__fsUpcoming=n.auc_1;n.buc_1.__fsHomeScroll=homeScroll;ylr')
swap('var W=zlr($,I,s);','var W=zlr($,I,s,n.__fsHomeScroll,m);')
swap('function zlr(r,n,t){return function(){r.nuz(n,t._v);return ir}}','function zlr(r,n,t,homeScroll,density){return function(){r.nuz(n,t._v);if(r.kuz_1){r.kuz_1.scrollHome=homeScroll?function(delta){if(Number.isFinite(delta))homeScroll.nej(delta*density.r5m())}:null}return ir}}')
# Load only the Home-specific script and call when the Home iframe has its bridge.
swap(r'          <script src="/technician-up-next.js?v=20261230-details"><\/script>\n',r'          <script src="/technician-up-next.js?v=20261230-details"><\/script>\n          <script src="/technician-map-scroll.js?v=20261230"><\/script>\n')
swap(r'              if (upcoming.length) window.mountTechnicianUpNext(map, upcoming, markers);\n',r'              if (upcoming.length) window.mountTechnicianUpNext(map, upcoming, markers);\n              window.enableTechnicianHomeScroll(map);\n')
p.write_text(s)
