"""Coalesce bursts of technician bottom navigation, preserving the latest selected tab."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
old='function Mnr(r,viewState){var n=function(n){if(n===1)unr(viewState,0);r.qup(n);return ir};n.callableName="updateSelectedTab";return n}'
new='''var fsBottomNavGates=new WeakMap();function Mnr(r,viewState){var n=function(target){if(!Number.isInteger(target)||target<0||target>3)return ir;var gate=fsBottomNavGates.get(r);if(!gate){gate={last:-Infinity,timer:null,pending:null,viewState:null};fsBottomNavGates.set(r,gate)}gate.viewState=viewState;var selected=r.ftf_1.y();if(target===selected){if(gate.timer!==null)clearTimeout(gate.timer);gate.timer=null;gate.pending=null;return ir}gate.pending=target;var flush=function(){gate.timer=null;var latest=gate.pending;gate.pending=null;if(latest===null||latest===r.ftf_1.y()||document.visibilityState==="hidden")return;if(latest===1)unr(gate.viewState,0);gate.last=performance.now();r.qup(latest)};var delay=260-(performance.now()-gate.last);if(delay<=0){if(gate.timer!==null)clearTimeout(gate.timer);flush()}else if(gate.timer===null){gate.timer=setTimeout(flush,Math.ceil(delay))}return ir};n.callableName="updateSelectedTab";return n}'''
assert s.count(old)==1
s=s.replace(old,new,1)
old_cta='function vtr(r,n,t,viewState){return function(){enr(t,0);unr(viewState,0);r._v.ftk(n);r._v.qup(1);return ir}}'
new_cta='function vtr(r,n,t,viewState){return function(){var gate=fsBottomNavGates.get(r._v);if(gate){if(gate.timer!==null)clearTimeout(gate.timer);gate.timer=null;gate.pending=null}enr(t,0);unr(viewState,0);r._v.ftk(n);r._v.qup(1);return ir}}'
assert s.count(old_cta)==1
s=s.replace(old_cta,new_cta,1)
p.write_text(s)
