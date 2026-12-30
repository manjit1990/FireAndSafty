"""Web-only default schedule List and all-status display, no filter chips."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
def swap(a,b):
 global s
 assert s.count(a)==1,(a,s.count(a))
 s=s.replace(a,b,1)
# Only scheduleViewType's remembered state, not unrelated task state.
swap('var Mn=ga(0);Pn.j31(Mn);In=Mn','var Mn=ga(1);Pn.j31(Mn);In=Mn')
# Reset List whenever tapping the Schedule nav button.
swap('Anr(l,_r),v,54)','Anr(l,_r,En),v,54)')
swap('function Anr(r,n){return function(t,e){var a=t;ha(a,"C239@10495L11,237@10396L494:WorkOrderListScreen.kt#a3jak")','function Anr(r,n,viewState){return function(t,e){var a=t;ha(a,"C239@10495L11,237@10396L494:WorkOrderListScreen.kt#a3jak")')
swap('var T=Mnr(L);S.j31(T);P=T','var T=Mnr(L,viewState);S.j31(T);P=T')
swap('function Mnr(r){var n=function(n){r.qup(n);return ir};n.callableName="updateSelectedTab";return n}','function Mnr(r,viewState){var n=function(n){if(n===1)unr(viewState,1);r.qup(n);return ir};n.callableName="updateSelectedTab";return n}')
# The Home 'View today’s schedule' route resets to List too.
swap('var Je=vtr(n,t,y);','var Je=vtr(n,t,y,p);')
swap('function vtr(r,n,t){return function(){enr(t,0);r._v.ftk(n);r._v.qup(1);return ir}}','function vtr(r,n,t,viewState){return function(){enr(t,0);unr(viewState,1);r._v.ftk(n);r._v.qup(1);return ir}}')
# Always supply all orders for selected date; keep unchanged per-order status.
swap('var Ve;switch(tnr(pn)){case 1:Ve=qe.yub_1;break;case 2:Ve=qe.auc_1;break;case 3:Ve=We;break;default:Ve=qe.xub_1;break}','var Ve=qe.xub_1;')
# The schedule filter row only; keep Day/List/Map toggle and date controls.
start=s.index('if(!(snr(p)===2)){Sr.o30(1443479385);')
end=s.index('else{Sr.o30(1423516563);Sr.p30()}',start)+len('else{Sr.o30(1423516563);Sr.p30()}')
assert all(x in s[start:end] for x in ['Nrr("All Tasks"','Nrr("Live"','Nrr("Upcoming"','Nrr("Completed"'])
s=s[:start]+'Sr.o30(1423516563);Sr.p30();'+s[end:]
p.write_text(s)
