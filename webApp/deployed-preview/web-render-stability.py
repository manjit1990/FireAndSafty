"""Reuse same canvas WebGL context; skip duplicate physical resizes; dispose map bridges."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
def swap(a,b):
 global s
 assert s.count(a)==1,(a[:100],s.count(a))
 s=s.replace(a,b,1)
# Same Skiko canvas: reuse existing context and replace only the size-dependent surface.
swap('function xp(r,n){r.x5l_1=n;var t=r;t.u5l_1=new Lp(n,r)}',
'''function xp(r,n){var old=r.u5l_1;if(r.x5l_1===n&&old!=null){var fsContext=GL.getContext(old.j5l_1);if(!fsContext||!fsContext.GLctx||fsContext.GLctx.isContextLost()){window.fsReportRenderFault?.("graphics-context-lost");return}if(old.k5l_1===n.width&&old.l5l_1===n.height)return;GL.makeContextCurrent(old.j5l_1);old.k5l_1=n.width;old.l5l_1=n.height;old.s5l();return}r.x5l_1=n;r.u5l_1=new Lp(n,r)}''')
# Skip zero and duplicate resize; do not assign canvas.width/height again at same size.
swap('var u=ot(s*n);this.hc6_1.width=a;this.hc6_1.height=u;',
'''var u=ot(s*n);if(a<=0||u<=0)return;if(this.__fsCanvasSize&&this.__fsCanvasSize[0]===a&&this.__fsCanvasSize[1]===u)return;this.hc6_1.width=a;this.hc6_1.height=u;''')
swap('this.tc6_1.i5m(this.hc6_1);this.uc6_1.vbn(h);this.tc6_1.t5l()',
'''this.tc6_1.i5m(this.hc6_1);this.uc6_1.vbn(h);this.__fsCanvasSize=[a,u];this.tc6_1.t5l()''')
# Exact graphics-initialization failure observed in desktop Chrome: context handle 0.
swap('this.p5l_1=null;GL.makeContextCurrent(this.j5l_1);this.m5l_1=Wa().g4z();',
'''this.p5l_1=null;if(!this.j5l_1||!GL.makeContextCurrent(this.j5l_1)){window.fsReportRenderFault?.("graphics-unavailable");throw Error("FireSafety graphics context unavailable")}this.m5l_1=Wa().g4z();''')
# Never attempt a render into an already lost WebGL context.
swap('function wp(r){return function(n){r.q5l_1=false;GL.makeContextCurrent(r.j5l_1);var t=r.p5l_1;',
'''function wp(r){return function(n){r.q5l_1=false;var fsContext=GL.getContext(r.j5l_1);if(!fsContext||!fsContext.GLctx||fsContext.GLctx.isContextLost()){window.fsReportRenderFault?.("graphics-context-lost");return f}GL.makeContextCurrent(r.j5l_1);var t=r.p5l_1;''')
# Map documents must be disposed before replacing/removing their iframe.
swap('if(t.__fireSafetyDocument!=r){t.__fireSafetyDocument=r;t.srcdoc=r}',
'''if(t.__fireSafetyDocument!=r){if(typeof t.__fsMapCleanup==="function")t.__fsMapCleanup();t.__fireSafetyDocument=r;t.srcdoc=r}''')
swap('Z(jlr).h1d=function(){var r=this.kuz_1;var n=r==null?null:r.parentNode;',
'''Z(jlr).h1d=function(){var r=this.kuz_1;if(r){r.style.pointerEvents="none";r.style.display="none";if(typeof r.__fsMapCleanup==="function")r.__fsMapCleanup();r.scrollHome=null;r.selectPin=null}var n=r==null?null:r.parentNode;''')
swap('window.enableTechnicianHomeScroll(map);\\n              window.addEventListener(\'resize\', () => map.invalidateSize());\\n              setTimeout(() => map.invalidateSize(), 0);',
'''window.enableTechnicianHomeScroll(map);\\n              const frame = window.frameElement; let resizeFrame=0, disposed=false;\\n              const resizeMap=()=>{if(!disposed&&!resizeFrame)resizeFrame=requestAnimationFrame(()=>{resizeFrame=0;if(!disposed)map.invalidateSize()})};\\n              const cleanupMap=()=>{if(disposed)return;disposed=true;if(resizeFrame)cancelAnimationFrame(resizeFrame);window.removeEventListener('resize',resizeMap);window.removeEventListener('pagehide',onPageHide);try{map.remove()}catch(e){console.warn('Map cleanup',e?.name)}if(frame&&frame.__fsMapCleanup===cleanupMap)delete frame.__fsMapCleanup};\\n              const onPageHide=e=>{if(!e.persisted)cleanupMap()}; if(frame)frame.__fsMapCleanup=cleanupMap;window.addEventListener('pagehide',onPageHide);window.addEventListener('resize',resizeMap);resizeMap();''')
swap('/technician-map-scroll.js?v=20261230-smooth','/technician-map-scroll.js?v=20261230-stability')
p.write_text(s)
