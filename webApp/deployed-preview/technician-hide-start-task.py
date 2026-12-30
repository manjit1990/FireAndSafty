"""Remove the bulky Start Task CTA for scheduled visits; details remain accessible."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
start=s.index('function I4(r,n,t,e,a,i,s,u)');end=s.index('function A4(r,n,t,e,a,i,s,u,l,o)',start);part=s[start:end]
a='if(!n){v.o30(-2113234609);';assert part.count(a)==1
part=part.replace(a,'if(!n&&t){v.o30(-2113234609);',1)
p.write_text(s[:start]+part+s[end:])
