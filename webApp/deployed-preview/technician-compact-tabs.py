"""Compact only the Technician Schedule Day / List / Map segmented tabs."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
i=s.index('function Err(r,n,t,e){var a=t;a=a.u30(1991981724)');j=s.index('function Rrr(r,n,t,e,a,i,s)',i);a=s[i:j]
for old,new in [('var l=Xa(16);var o=Xa(4);var _=ki(u,l,o);var v=Xa(14);var f=ti(_,s.uns_1,vi(v));var h=Xa(3);','var l=Xa(16);var o=Xa(1);var _=ki(u,l,o);var v=Xa(9);var f=ti(_,s.uns_1,vi(v));var h=Xa(2);'),('var N=Xa(44);var F=qs(R,N);var O=Xa(11);','var N=Xa(26);var F=qs(R,N);var O=Xa(7);')]:
 assert a.count(old)==1
 a=a.replace(old,new,1)
p.write_text(s[:i]+a+s[j:])
