"""Apply the Home-only Up Next carousel to the exact deployed web bundle."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js'; s=p.read_text()
def swap(a,b):
 global s
 assert s.count(a)==1, (a[:90],s.count(a))
 s=s.replace(a,b,1)
# Home only: pass existing sorted upcoming list into map HTML, not other map screens.
swap('ylr(u,n.buc_1,null,i,6,4);','n.buc_1.__fsUpcoming=n.auc_1;ylr(u,n.buc_1,null,i,6,4);')
# Reserve the same map height plus the height of the new carousel.
swap('var pe=gi(zi(Pa),t);var ke=Xa(24);','var pe=gi(zi(Pa),n&&!r.auc_1.s()?Xa(t+166):t);var ke=Xa(24);')
# The former one-card composable remains fallback if map is not enabled.
swap('var sa=_l(r.auc_1);if(!(sa==null)){','var sa=_l(r.auc_1);if(n&&sa!=null){Fr.o30(602000508);Fr.p30()}else if(!(sa==null)){')
# Safely serialize original scheduled fields using Kotlin's script-safe JSON escaping.
swap('var f=Pn(n,",");return tf(\'\\n        <!doctype html>','var f=Pn(n,",");var fsOrders=[];if(r.__fsUpcoming){var fsIt=r.__fsUpcoming.l();while(fsIt.m()){var fsOrder=fsIt.n();fsOrders.push("{id:"+$lr(fsOrder.ps5_1)+",title:"+$lr(fsOrder.qs5_1)+",address:"+$lr(fsOrder.rs5_1)+",type:"+$lr(fsOrder.ss5_1)+",start:"+$lr(fsOrder.vs5_1||"")+",end:"+$lr(fsOrder.ws5_1||"")+"}")}}var fsUpcoming=fsOrders.join(",");return tf(\'\\n        <!doctype html>')
swap(r'          <script src="/technician-current-location.js?v=20261230"><\/script>\n',r'          <script src="/technician-current-location.js?v=20261230"><\/script>\n          <script src="/technician-up-next.js?v=20261230"><\/script>\n')
swap(r'''const markers = ['+f+"];\n''',r'''const markers = ['+f+"];\n            const upcoming = ["+fsUpcoming+"];\n''')
swap(r'              window.addTechnicianCurrentLocation(map);\n',r'              window.addTechnicianCurrentLocation(map);\n              if (upcoming.length) window.mountTechnicianUpNext(map, upcoming, markers);\n')
p.write_text(s)
