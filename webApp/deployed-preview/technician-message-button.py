"""Visual-only polish of the existing Technician Home dispatch chat button."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
def swap(a,b):
 global s
 assert s.count(a)==1,(a,s.count(a))
 s=s.replace(a,b,1)
swap('var yt=Pa;var jt=Xa(44);var Ct=ti(Qa(yt,jt),Ma.ans(dt,Aa()).sns_1,ni());var $t=Xa(1);var St=pi(Ct,$t,Ma.ans(dt,Aa()).ent_1,ni());vu(bt,St,false,null,null,null,Arr().luo_1,dt,1572864,60);','var yt=Pa;var jt=Xa(48);var chatShape=vi(Xa(15));var Ct=ti(Qa(yt,jt),Ma.ans(dt,Aa()).dns_1,chatShape);var $t=Xa(1);var St=pi(Ct,$t,Ma.ans(dt,Aa()).dns_1,chatShape);vu(bt,St,false,null,null,null,Arr().luo_1,dt,1572864,60);')
swap('var e=Pv(bs().qru_1);var a=Ma.ans(t,Aa()).dns_1;var i=Pa;var s=Xa(20);var u=Qa(i,s);js(e,"Dispatch Chat",u,a,t,432,0);','var e=Pv(bs().qru_1);var a=Ma.ans(t,Aa()).sns_1;var i=Pa;var s=Xa(24);var u=Qa(i,s);js(e,"Dispatch Chat",u,a,t,432,0);')
p.write_text(s)
