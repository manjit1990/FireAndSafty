"""Technician web Visit Details compact redesign on verified deployed JS only."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
def replace_once(text,a,b):
 assert text.count(a)==1,(a[:100],text.count(a))
 return text.replace(a,b,1)
def section(start,end,transform):
 global s
 a=s.index(start,7600000);b=s.index(end,a+len(start));original=s[a:b];s=s[:a]+transform(original)+s[b:]
# Extract the existing dynamic Start/Complete button block from the scrollable body.
a=s.index('function g5(r,n,t,e,a,i,s,u,l,o){',7600000);b=s.index('function m5(r){',a);body=s[a:b]
begin=body.index('if(!r.ts5_1.equals(sj())){A.o30(2071623047)')
end=body.index('var Ln=zi(Pa);',begin)
action=body[begin:end]
assert 'X6(pr)' in action and 'Mu(e,bn' in action and 'STARTED' in action
action=replace_once(action,'var Mr=zi(Pa);var Ar=Xa(20);var Dr=Xa(10);','var Mr=fsVisitFooterBackground(zi(Pa),A);var Ar=Xa(14);var Dr=Xa(10);')
action=replace_once(action,'var _n=Xa(56);var vn=qs(on,_n);','var _n=Xa(48);var vn=gi(on,_n);')
action=replace_once(action,'var pn=Xa(56);var bn=qs(mn,pn);','var pn=Xa(48);var bn=gi(mn,pn);')
action=replace_once(action,'var fn=Xa(16);','var fn=Xa(12);')
action=replace_once(action,'var yn=Xa(16);','var yn=Xa(12);')
footer='function fsVisitFooterBackground(modifier,composer){return ti(modifier,Ma.ans(composer,Aa()).sns_1,vi(Xa(0)))}function fsVisitFooterContent(r,e,pr){return function(A,flags){ha(A,"VisitDetailsFixedFooter");if(A.q31(!((flags&3)===2),flags&1)){'+action+'}else{A.z30()}return ir}}'
body=body[:begin]+body[end:]
# The confirmation retains its original O8 dialog, now using the same remembered state as footer.
mstart=body.index('wa(A,1313729398,"CC(remember):WorkOrderDetailsScreen.kt#9igjgp");')
mend=body.index('if(n6(pr))',mstart)
body=body[:mstart]+'var pr=fsVisitDialog;'+body[mend:]
body=replace_once(body,'function g5(r,n,t,e,a,i,s,u,l,o){','function g5(r,n,t,e,a,i,s,u,l,o,fsVisitDialog){')
# Compact card, tabs and content spacing, without changing the tab listeners.
body=replace_once(body,'var D=zi(Pa);var E=Xa(20);var R=Xa(18);','var D=zi(Pa);var E=Xa(14);var R=Xa(12);')
body=replace_once(body,'var F=Xa(22);var O=vi(F);','var F=Xa(16);var O=vi(F);')
body=replace_once(body,'var Ln=zi(Pa);var zn=Xa(20);','var Ln=zi(Pa);var zn=Xa(14);')
body=replace_once(body,'var Yn=Es(zi(Pa),Ds());','var Yn=fsVisitTabsBackground(Es(zi(Pa),Ds()),Kn);')
body=replace_once(body,'var Tt=Xa(48);var It=qs(Pt,Tt);','var Tt=Xa(34);var It=gi(fsVisitSelectedTab(Pt,jt,dt),Tt);')
body=replace_once(body,'var ue=Xa(7);','var ue=Xa(5);')
body=replace_once(body,'var ge=Xa(2);var me=gi(we,ge);','var ge=Xa(0);var me=gi(we,ge);')
body=replace_once(body,'var je=Pa;var Ce=Xa(20);var $e=Xa(12);','var je=Pa;var Ce=Xa(14);var $e=Xa(10);')
body=replace_once(body,'var We=li();var Ve=Xa(20);','var We=li();var Ve=Xa(12);')
body=replace_once(body,'$i("Instructions",',' $i("Site instructions",')
body=replace_once(body,'$i("Standard Operating Proc.",',' $i("Before you begin",')
body=replace_once(body,'var Ti=Xa(20);var Ii=vi(Ti);','var Ti=Xa(12);var Ii=vi(Ti);')
body=replace_once(body,'var xi=ri(Ma.ans(_a,Aa()).uns_1,.4);','var xi=Ma.ans(_a,Aa()).sns_1;')
headingStart=body.index('var va=zi(Pa);var fa=li().gce_1;var ka=Na().j81_1;var ba=_a;')
headingEnd=body.index('var xi=Ma.ans(_a,Aa()).sns_1;',headingStart)
heading=body[headingStart:headingEnd]
heading=heading.replace('"Site instructions"','"Checklists"').replace('"Before you begin"','String(completed)+" of 2 complete"').replace('fi,Ya,1572870,0,131002','fi,Ya,1572864,0,131002')
footer+='function fsChecklistHeading(completed,_a){'+heading+'}'
body=replace_once(body,'$i("Checklists",null,iu,null,su,null,au,null,uu,null,null,ou,_u,false,0,0,null,eu,tu,1572870,0,131002);','fsChecklistHeading((Yi?1:0)+(Ki?(ys?1:0):(os?1:0)),tu);')
# Combine two adjacent service section labels, using existing line item contents.
body=replace_once(body,'$i("Product / Service",null,tl,null,el,null,nl,null,al,null,null,il,sl,false,0,0,null,rl,Zu,1572870,0,131002);','')
body=replace_once(body,'$i("Line items",',' $i("Service / line items",')
s=s[:a]+body+s[b:]
# R4 host: a shared remember state, original top bar, existing scroll body, new Scaffold bottom bar.
def host(text):
 text=replace_once(text,'var y=b;var j=Ea(["Visit","Details","Notes"]);','var y=b;wa(_,-1595426701,"VisitDetailsConfirmationState");var fsDialogStore=_.i31();if(fsDialogStore===ma().h30_1){fsDialogStore=ga(false);_.j31(fsDialogStore)}pa(_);var fsVisitDialog=fsDialogStore;var j=Ea(["Visit","Details","Notes"]);')
 text=replace_once(text,'g5(r,i,t,e,j,s,a,d,y,u)','g5(r,i,t,e,j,s,a,d,y,u,fsVisitDialog)')
 text=replace_once(text,'gs(C,I,null,null,null,M,A,D,null,U,_,805306416,444);','var fsFooter=Ui(1910284467,true,fsVisitFooterContent(r,e,fsVisitDialog),_,54);wa(_,1910284468,"VisitDetailsFooterRemember");var fsFooterChanged=_.k31(fsFooter);var fsFooterWrapped=_.i31();if(fsFooterChanged||fsFooterWrapped===ma().h30_1){fsFooterWrapped=M6(fsFooter);_.j31(fsFooterWrapped)}pa(_);gs(C,I,fsFooterWrapped,null,null,M,A,D,null,U,_,805306800,440);')
 return text
section('function R4(r,n,t,e,a,i,s,u,l,o){','function N4(r){',host)
# Header status uses the genuine order state instead of static Assigned.
a=s.index('function U4(r,n){',7600000);b=s.index('function ',a+15)
badge=s[a:b]
assert '$i("Assigned",' in badge
badge=badge.replace('function U4(r,n){','function fsVisitStatusContent(label){return function(r,n){',1).replace('$i("Assigned",','$i(label,',1)+'}'
helpers=footer+badge+'function fsVisitStatus(order){var status=String(order.ts5_1.p2_1||"");return status==="STARTED"||status==="LIVE"||status==="IN_PROGRESS"?"In progress":status==="COMPLETED"?"Completed":status==="ASSIGNED"?"Assigned":status.toLowerCase().replace(/_/g," ").replace(/^./,function(c){return c.toUpperCase()})||"Scheduled"}function fsVisitTabsBackground(modifier,composer){return ui(ti(modifier,Ma.ans(composer,Aa()).uns_1,vi(Xa(11))),Xa(3))}function fsVisitSelectedTab(modifier,selected,composer){return selected?ti(modifier,Ma.ans(composer,Aa()).sns_1,vi(Xa(8))):modifier}'
s=replace_once(s,'function R4(r,n,t,e,a,i,s,u,l,o){',helpers+'function R4(r,n,t,e,a,i,s,u,l,o){')
def header(t):
 t=replace_once(t,'var l=Xa(18);var o=ui(u,l);','var l=Xa(14);var o=ui(u,l);')
 t=replace_once(t,'ps(null,Q,Y,J,Z,rr,null,N8().qum_1,H,12582912,121);','var fsStatusLambda=Ui(1910284469,true,fsVisitStatusContent(fsVisitStatus(r)),H,54);var fsStatusRender=M6(fsStatusLambda);')
 t=replace_once(t,'ps(null,fr,_r,hr,cr,dr,null,Cr,H,12582912,121);','ps(null,fr,_r,hr,cr,dr,null,Cr,H,12582912,121);ps(null,Q,Y,J,Z,rr,null,fsStatusRender,H,12582912,121);')
 t=replace_once(t,'A6(or),H,54)','A6(or.toUpperCase()),H,54)')
 t=replace_once(t,'var Sr=Xa(18);','var Sr=Xa(8);')
 t=replace_once(t,'var xr="Visit for "+r.qs5_1;','var xr=r.qs5_1;')
 t=replace_once(t,'var jn=Xa(16);','var jn=Xa(11);')
 t=replace_once(t,'var Sn=Xa(16);','var Sn=Xa(10);')
 t=replace_once(t,'var Tn=Xa(16);','var Tn=Xa(10);')
 t=replace_once(t,'var Hn=Xa(18);','var Hn=Xa(10);')
 return t
section('function V6(r,n){','function H6(r){',header)
section('function E6(r){','function R6(r){',lambda t:replace_once(t,'var u=Xa(13);','var u=Xa(9);'))
def contacts(t):
 t=t.replace('Xa(48)','Xa(40)').replace('Xa(15)','Xa(10)')
 t=replace_once(t,'var u=Pa;var l=Xa(40);var o=qs(u,l);','var u=t.uch(Pa,1);var l=Xa(40);var o=gi(u,l);')
 t=replace_once(t,'var J=Pa;var Z=Xa(40);var rr=Qa(J,Z);','var J=t.uch(Pa,1);var Z=Xa(40);var rr=gi(J,Z);')
 t=replace_once(t,'var S=Pa;var x=Xa(40);var L=qs(S,x);','var S=t.uch(Pa,1);var x=Xa(40);var L=gi(S,x);')
 t=replace_once(t,'Mu(hr,rr,false,tr,er,cr,dr,ur,sr,null,N8().sum_1,i,12582960,6,612)','var fsCallContent=Ui(1910284470,true,O6({dst_1:r.zs5_1?"Call Contact":"No contact"}),i,54);Mu(hr,rr,false,tr,er,cr,dr,ur,sr,null,M6(fsCallContent),i,12582960,6,612)')
 return t
section('function U6(r,n){','function W6(r){',contacts)
# Contact vector icon and label; preserve emergency contact names and actual callbacks.
section('function O6(r){','function B6(r){',lambda t:replace_once(t,'var S=Au(bs().qru_1);','var S=Mo(bs().qru_1);'))
section('function K4(r,n){','function Y4(r){',lambda t:replace_once(t,'var b=Tl(bs().qru_1);','var b=Mo(bs().qru_1);'))
# Compact instructions and checklist row padding, preserve all text, keybox and checklist callbacks.
section('function r5(r){','function n5(r){',lambda t:replace_once(t,'var z=Xa(16);var q=ui(L,z);','var z=Xa(12);var q=ui(L,z);'))
# Visit Details uses consistent 24-hour times (date formatting and timezone interpretation unchanged).
section('function i6(r){','function s6(r){',lambda t:'function i6(r){return String(r.pms()).padStart(2,"0")+":"+String(r.jms()).padStart(2,"0")}')
section('function L5(r,n,t){','function z5(r){',lambda t:replace_once(t,'var L=Ms.uch(Pa,1);','fsChecklistRowIcon(x);var L=Ms.uch(Pa,1);'))
s=replace_once(s,'function fsVisitFooterBackground(modifier,composer){','function fsChecklistRowIcon(composer){var modifier=ui(ti(Qa(Pa,Xa(32)),Ma.ans(composer,Aa()).uns_1,vi(Xa(8))),Xa(7));js(D.$_$.g(bs().qru_1),null,modifier,Ma.ans(composer,Aa()).dns_1,composer,432,0);mi(Li(Pa,Xa(9)),composer,6)}function fsVisitFooterBackground(modifier,composer){')
p.write_text(s)
