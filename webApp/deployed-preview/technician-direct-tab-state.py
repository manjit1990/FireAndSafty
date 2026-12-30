"""Web: make selected tab directly observable by Compose, retaining ViewModel StateFlow."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
def swap(a,b):
 global s
 assert s.count(a)==1,(a[:100],s.count(a))
 s=s.replace(a,b,1)
swap('function trr(r,n,t,e,a,i,s,u){var l={_v:t};',
'''var fsTabUiStates=new WeakMap();function fsTabUiState(model){var state=fsTabUiStates.get(model);if(!state){state=ga(model.ftf_1.y());fsTabUiStates.set(model,state)}return state}function fsSyncTab(model,tab){var state=fsTabUiStates.get(model);if(state&&state.y()!==tab)state.o23(tab);model.ftf_1.o23(tab)}function trr(r,n,t,e,a,i,s,u){var l={_v:t};''')
swap('var or=l._v.gtf_1;var _r=Oi(or,null,v,0,1);','var _r=fsTabUiState(l._v);')
swap('Z(uar).qup=function(r){window.fsDiag?.note("selected",r);this.ftf_1.o23(r)}','Z(uar).qup=function(r){window.fsDiag?.note("selected",r);fsSyncTab(this,r)}')
swap('function Qrr(r){Ii("selectedTabIndex",Mi,false);return r.y()}','function Qrr(r){Ii("selectedTabIndex",Mi,false);var value=r.y();window.fsDiag?.note("ui",value);return value}')
p.write_text(s)
