"""Web only: enhance inspection type and replace emoji-based quick action icons with vectors."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js'
s=p.read_text()
def swap(old,new):
 global s
 assert s.count(old)==1,(old[:90],s.count(old))
 s=s.replace(old,new,1)
swap('fsLine(e.ss5_1||"Work order",11,fsTone.vns_1,bi().s7d_1,Ma.qo6(qr,Aa()).ao6_1);',
'var fsInspection=(e.ss5_1||"Inspection type unavailable").replace(/_/g," ").trim();if(fsInspection===fsInspection.toUpperCase())fsInspection=fsInspection.toLowerCase().replace(/\\b[a-z]/g,function(c){return c.toUpperCase()});fsLine(fsInspection,13,fsTone.dns_1,bi().u7d_1,Ma.qo6(qr,Aa()).ao6_1);')
# Use actual existing Material vector icons through Compose's Icon and Row UI.
old='var i=Pa;var s=Xa(12);var u=Xa(6);var l=ki(i,s,u);var o=Ma.qo6(e,Aa()).ao6_1;var _=bi().s7d_1;var v=Ma.ans(e,Aa()).gns_1;var f=ji(new K(0,0));var h=ji(new K(0,0));var c=ji(new K(0,0));var d=Ci(0);$i(r,l,v,null,f,null,_,null,h,null,null,c,d,false,1,0,null,o,e,1572912,27648,106424);'
# Reuse generated composable Row structure from the dispatch code.
row='''var i=Pa;var s=Xa(12);var u=Xa(6);var l=ki(i,s,u);var fsGap=li().sce(Xa(5));var fsAlignment=Na().j81_1;var fsRow=e;wa(fsRow,844473419,"CC(Row)P(2,1,3)99@5125L58,100@5188L131:Row.kt#2w3rfo");var fsLayout=Is(fsGap,fsAlignment,fsRow,14&432>>3|112&432>>3);wa(fsRow,-1159599143,"CC(Layout)P(!1,2)80@3267L27,83@3433L360:Layout.kt#80mrfh");var fsHash=Oa(fsRow,0).hashCode();var fsLoc=fsRow.s31();var fsMod=Ba(fsRow,l);var fsCtor=Ga().p9n_1;wa(fsRow,-553112988,"CC(ReusableComposeNode)P(1,2)399@15590L9:Composables.kt#9igjgp");if(!kn(fsRow.i30(),Wa)){Ua()}fsRow.b31();if(fsRow.j30()){fsRow.c31(fsCtor)}else{fsRow.d31()}var fsNode=Va(fsRow);Ha(fsNode,fsLayout,Ga().u9n_1);Ha(fsNode,fsLoc,Ga().t9n_1);var fsUpdater=Ka(fsNode);if(fsUpdater.j30()||!gr(fsUpdater.i31(),fsHash)){fsUpdater.j31(fsHash);Ka(fsNode).h31(fsHash,Ga().x9n_1)}Ha(fsNode,fsMod,Ga().r9n_1);wa(fsRow,1456264949,"C101@5233L9:Row.kt#2w3rfo");var fsGlyph=r==="Call Me"?A.$_$.k:r==="Check In"||r==="On Site"?A.$_$.v:r==="Task Verified"||r==="Job Complete"?A.$_$.m:A.$_$.t;var v=Ma.ans(fsRow,Aa()).gns_1;js(fsGlyph(bs().qru_1),null,Qa(Pa,Xa(16)),v,fsRow,432,0);var o=Ma.qo6(fsRow,Aa()).ao6_1;var _=bi().s7d_1;var f=ji(new K(0,0));var h=ji(new K(0,0));var c=ji(new K(0,0));var d=Ci(0);$i(r,null,v,null,f,null,_,null,h,null,null,c,d,false,1,0,null,o,fsRow,1572912,27648,106426);pa(fsRow);fsRow.e31();pa(fsRow);pa(fsRow);pa(fsRow);'''
swap(old,row)
for oldlabel,newlabel in [('📍 Check In','Check In'),('✅ Task Verified','Task Verified'),('📍 On Site','On Site'),('✅ Job Complete','Job Complete'),('⚠️ Need Help','Need Help'),('📞 Call Me','Call Me')]:
 swap('_K("'+oldlabel+'"','_K("'+newlabel+'"')
# Decorative text-only UI labels must not show unsupported emoji boxes.
for oldlabel,newlabel in [
 ('📢 Public Broadcast • Visible to all staff','Public Broadcast • Visible to all staff'),
 ('🛡️ Private 1-on-1 Thread with Dispatch','Private 1-on-1 Thread with Dispatch'),
 ('🔒 Private 1-on-1 Channel with ','Private 1-on-1 Channel with '),
 ('Send Field Broadcast 📢','Send Field Broadcast'),('Check-In with Dispatch 👋','Check-In with Dispatch'),
 ('Send Message 👋','Send Message'),('📢 Team Broadcast','Team Broadcast'),
 ('📎 ','Attachments: '),('📷 Tap to view full photo','Tap to view full photo'),('▶ Tap to play video','Tap to play video')]:
 swap('"'+oldlabel+'"','"'+newlabel+'"')
swap('+" 👋":"Send Message"','+"" :"Send Message"')
p.write_text(s)
