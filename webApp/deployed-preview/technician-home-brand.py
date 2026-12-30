"""Display the same existing Login logo in Technician Home's greeting header."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
i=s.index('function Frr(r,n,t,e,a,i,s,u,l,o,_)');j=s.index('var on=Ms.uch(Pa,1);var _n=null;var vn=null;var fn=ln;',i)
anchor='var on=Ms.uch(Pa,1);var _n=null;var vn=null;var fn=ln;'
assert 'C1130@55173L1114,1155@56321L2013:WorkOrderListScreen.kt' in s[j-300:j]
# Exact Compose image painter from LoginScreen, within the existing Home header Row.
new='var fsBrandPainter=ci(xf(Bf),ln,0);var fsBrandMod=fi(Qa(Pa,Xa(40)),vi(Xa(9)));wi(fsBrandPainter,"TORBRAM Logo",fsBrandMod,null,null,0,null,ln,48,120);mi(Li(Pa,Xa(9)),ln,6);'+anchor
s=s[:j]+s[j:].replace(anchor,new,1)
p.write_text(s)
