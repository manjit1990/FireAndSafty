"""Web-only compact Schedule List card; reuse existing task and contact actions."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
def swap(a,b):
 global s
 assert s.count(a)==1,(a[:90],s.count(a))
 s=s.replace(a,b,1)
# User's latest preference: Day default, List is still selectable.
swap('var Mn=ga(1);Pn.j31(Mn);In=Mn','var Mn=ga(0);Pn.j31(Mn);In=Mn')
swap('if(n===1)unr(viewState,1);r.qup(n)','if(n===1)unr(viewState,0);r.qup(n)')
swap('enr(t,0);unr(viewState,1);r._v.ftk(n)','enr(t,0);unr(viewState,0);r._v.ftk(n)')
# Reduce outer margins, corner radius and elevation; only Schedule's WorkOrderScheduleItem.
swap('var Or=zi(Pa);var Br=Xa(16);var Gr=Xa(8);var Ur=lu(ki(Or,Br,Gr),ar,ar,ar,ar,a);var Wr=Xa(20);','var Or=zi(Pa);var Br=Xa(8);var Gr=Xa(3);var Ur=lu(ki(Or,Br,Gr),ar,ar,ar,ar,a);var Wr=Xa(12);')
swap('var Zr=$u;var rn=Xa(2);var nn=Xa(0);','var Zr=$u;var rn=Xa(0);var nn=Xa(0);')
# Card accent narrower and content inset/spacings smaller.
swap('var J=Pa;var Z=Xa(6);var rr=qi(Li(J,Z));','var J=Pa;var Z=Xa(3);var rr=qi(Li(J,Z));')
swap('var ar=zi(Pa);var sr=Xa(6);var ur=Fs(ar,sr);var lr=Xa(16);var or=ui(ur,lr);var _r=li();var vr=Xa(10);','var ar=zi(Pa);var sr=Xa(3);var ur=Fs(ar,sr);var lr=Xa(7);var or=ui(ur,lr);var _r=li();var vr=Xa(1);')
# Replace tall decorative status/time sections with concise one-line content.
start=s.index('var Pr=zi(Pa);var Tr=li();var Ir=Xa(8);var Mr=Tr.sce(Ir);var Ar=li();var Dr=Xa(6);')
end=s.index('var Hn=zi(Pa);var Kn=li();var Yn=Xa(8);var Xn=Kn.sce(Yn);',start)
old=s[start:end]
assert 'k4(n,r,t,e)' in old and 'L4(r,n,e,a)' in old and 'Ml(null,Xa(0)' in old
new='''var fsFmt=function(v){return v&&v.indexOf("T")>=0?v.split("T")[1].slice(0,5):""};var fsStart=fsFmt(e.vs5_1),fsEnd=fsFmt(e.ws5_1);var fsTime=fsStart?(fsStart+(fsEnd?" – "+fsEnd:"")):"Unscheduled";var fsStatus=e.ts5_1.p2_1.replace(/_/g," ");var fsPriority=e.us5_1||"";var fsTone=Ma.ans(qr,Aa());var fsLine=function(text,size,color,weight,style){$i(text,null,color,null,yi(size),null,weight,null,ji(new K(0,0)),null,null,ji(new K(0,0)),k_().m77_1,false,1,0,null,style,qr,1597440,24960,110522)};fsLine(fsTime+" • "+fsStatus+(fsPriority?" • "+fsPriority:""),11,fsTone.dns_1,bi().s7d_1,Ma.qo6(qr,Aa()).ao6_1);fsLine(e.qs5_1||"Work order",15,fsTone.tns_1,bi().u7d_1,Ma.qo6(qr,Aa()).vo5_1);fsLine(e.rs5_1||"Address unavailable",12,fsTone.vns_1,bi().s7d_1,Ma.qo6(qr,Aa()).xo5_1);fsLine(e.ss5_1||"Work order",11,fsTone.vns_1,bi().s7d_1,Ma.qo6(qr,Aa()).ao6_1);'''
s=s[:start]+new+s[end:]
# Existing I4 actions retained: team/contact dialog, task button, enablement and onClick.
# Keep at least 44dp target on both controls, smaller visual avatar and padding.
i=s.index('function I4(r,n,t,e,a,i,s,u)');j=s.index('function A4(r,n,t,e,a,i,s,u,l,o)',i);section=s[i:j]
for a,b in [('var c=Xa(48);var d=qs(h,c)','var c=Xa(44);var d=qs(h,c)'),('var U=Xa(36);var W=Qa(G,U)','var U=Xa(26);var W=Qa(G,U)'),('var Hr=yi(14);','var Hr=yi(12);'),('var nn=yi(11);','var nn=yi(10);'),('var un=Xa(48);var ln=qs(sn,un)','var un=Xa(44);var ln=qs(sn,un)'),('var on=Xa(12);var _n=vi(on)','var on=Xa(9);var _n=vi(on)'),('var jn=Xa(14);var Cn=Xa(10);var $n=Us(jn,Cn)','var jn=Xa(10);var Cn=Xa(4);var $n=Us(jn,Cn)')]:
 assert section.count(a)==1,a
 section=section.replace(a,b,1)
s=s[:i]+section+s[j:]
p.write_text(s)
