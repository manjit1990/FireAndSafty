"""Restyle Track Time; preserve all existing callbacks, session state and persistence."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
a=s.index('function a0(r,n,t,e,a,i,s,u,l,o,_,v,f,h,c){',7490000);b=s.index('function ',a+20);f=s[a:b]
start=f.index('var N=Pa;var F=Xa(32);')
stop=f.index('var pr=Pa;var kr=Xa(24);',start)
summary=f[start:stop]
# Timer group lifted verbatim from the real composable. Keep its status, times and formatter.
summary=summary.replace('var F=Xa(32);','var F=Xa(16);',1).replace('var B=Xa(24);mi(gi(O,B),R,6);','var B=Xa(14);mi(gi(O,B),R,6);js(xl(bs().qru_1),"Clock",Qa(Pa,Xa(30)),Ma.ans(R,Aa()).dns_1,R,384,0);mi(gi(Pa,Xa(6)),R,6);fsTrackSessionLabel(R);',1).replace('var er=Xa(24);','var er=Xa(12);',1).replace('var or=Xa(16);','var or=Xa(12);',1)
summary+='mi(gi(Pa,Xa(16)),R,6);'
# Reuse the existing Card content Column scaffolding, not a new DOM overlay.
d=s.index('function D3(r,n){',7500000);e=s.index('function E3(',d);template=s[d:e]
pre=template[:template.index('var S=Ma.qo6($,Aa()).ao6_1;')]
post=template[template.index('pa($);pa(C);p.e31();'):]
pre=pre.replace('function D3(r,n){','function fsTrackSummaryContent(state){',1).replace('var u=Xa(20);','var u=Xa(16);',1).replace('Na().l81_1','Na().m81_1',1)
content=pre+'fsTrackSummaryBody(state.r,state.n,state.t,state.e,state.l,$,state.w);'+post
helper='function fsTrackSessionLabel(c){var d=Ma.ans(c,Aa()).vns_1;var q=ji(new K(0,0));var p=Ci(0);$i("Current session",null,d,null,q,null,bi().q7d_1,null,q,null,null,q,p,false,0,0,null,Ma.qo6(c,Aa()).wo5_1,c,1572864,0,131002);}'
helper+='function fsTrackSummaryBody(r,n,t,e,l,R,w){'+summary+'}'+content
# Group using the same existing Compose Card renderer as active-session card.
replacement='var fsSummary=Ui(1765022119,true,fsTrackSummaryContent({r:r,n:n,t:t,e:e,l:l,w:w}),R,54);var fsSummaryCallback=E3(fsSummary);ps(zi(Pa),vi(Xa(20)),Ma.ans(R,Aa()).sns_1,ws(ds(new K(0,0))),Xa(0),Xa(0),ks(Xa(1),Ma.ans(R,Aa()).ent_1),fsSummaryCallback,R,12582918,56);'
f=f[:start]+replacement+f[stop:]
f=f.replace('var p=si(m,ii(0,d,0,1));var k=Xa(24);','var p=si(ui(m,Xa(16)),ii(0,d,0,1));var k=Xa(10);',1)
f=f.replace('var pr=Pa;var kr=Xa(24);','var pr=Pa;var kr=Xa(16);',1)
# Move original clock-in / clock-out action below existing work-type/active session cards.
bs=f.index('var zr=!s;');be=f.index('if(!r){R.o30(1442843639)',bs)
button=f[bs:be];button=button[:button.index('var ln=Pa;var on=Xa(36);')].replace('var Rr=Ma.ans(R,Aa()).ins_1;','var Rr=Ma.ans(R,Aa()).dns_1;',1)
f=f[:bs]+f[be:]
anchor='var kt=Pa;var bt=Xa(16);'
assert f.count(anchor)==1
f=f.replace(anchor,'mi(gi(Pa,Xa(18)),R,6);'+button+anchor,1)
f=f.replace('"Select time to track"','"Select work type"',1).replace('var Nn=Xa(150);','var Nn=Xa(150);',1)
# Keep original selection cards, slightly reduce excess height and strengthen readability.
s=s[:a]+helper+f+s[b:]
a=s.index('function _0(r,n,t,e,a,i,s,u,l,o){',7500000);b=s.index('function ',a+17);f=s[a:b];assert 'var c=Xa(130);' in f
f=f.replace('var c=Xa(130);','var c=Xa(112);',1);s=s[:a]+f+s[b:]
# Limit the dynamic timer font so it fits cleanly in the card at phone widths.
a=s.index('function $3(r){',7500000);b=s.index('function S3(',a);f=s[a:b];assert 'hu(v)/5.4' in f
f=f.replace('hu(v)/5.4','hu(v)/6.2',1);s=s[:a]+f+s[b:]
p.write_text(s)
