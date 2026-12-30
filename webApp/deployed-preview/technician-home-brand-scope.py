"""Fix Home crash: Kotlin compiler minified locals shadow painter/image/modifier functions."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
old='var fsBrandPainter=ci(xf(Bf),ln,0);var fsBrandMod=fi(Qa(Pa,Xa(40)),vi(Xa(9)));wi(fsBrandPainter,"TORBRAM Logo",fsBrandMod,null,null,0,null,ln,48,120);mi(Li(Pa,Xa(9)),ln,6);'
assert s.count(old)==1
start=s.index('function Frr(r,n,t,e,a,i,s,u,l,o,_)')
end=s.index('function Orr(',start)
func=s[start:end]
for name in ['ci','fi','wi','Li']:
 assert func.index('var '+name+'=')>func.index(old),name
s=s.replace(old,'fsRenderHomeBrand(ln);',1)
# Module scope helper resolves actual imported functions, outside Frr's hoisted locals.
helper='function fsRenderHomeBrand(composer){var painter=ci(xf(Bf),composer,0);var modifier=fi(Qa(Pa,Xa(40)),vi(Xa(9)));wi(painter,"TORBRAM Logo",modifier,null,null,0,null,composer,48,120);mi(Li(Pa,Xa(9)),composer,6);}';
s=s[:start]+helper+s[start:]
p.write_text(s)
