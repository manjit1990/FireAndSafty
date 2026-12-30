"""Add a login-only Compose control calling the web-specific install guide."""
from pathlib import Path
import sys
d=Path(sys.argv[1]);p=d/'webApp.js';s=p.read_text()
a=s.index('function xB(r,n,t,e,a,i){var s={_v:t};');b=s.index('function ',a+15);f=s[a:b]
anchor='Os(ut,lt,false,null,null,null,null,null,null,VB().fu2_1,rn,805306422,508);'
assert f.count(anchor)==1
# Scope the helper outside LoginScreen to avoid imported-symbol shadowing.
helper='''function fsLoginInstallLabel(t,e){var a=t;ha(a,"InstallTorbramLabel");var c=Ma.ans(a,Aa()).dns_1;var q=ji(new K(0,0));var m=Ci(0);$i("Install TORBRAM App",null,c,null,q,null,bi().s7d_1,null,q,null,null,q,m,false,0,0,null,Ma.qo6(a,Aa()).to5_1,a,1572864,0,131002);return ir}
function fsLoginInstallHint(c){var q=ji(new K(0,0));var m=Ci(0);$i("Add the app to your phone for quick access.",null,Ma.ans(c,Aa()).vns_1,null,q,null,bi().q7d_1,null,q,null,null,q,m,false,0,0,null,Ma.qo6(c,Aa()).wo5_1,c,1572864,0,131002);return ir}
function fsLoginInstallButton(c){if(typeof window==="undefined"||typeof window.fsShouldShowTorbramInstall!=="function"||!window.fsShouldShowTorbramInstall())return ir;var color=Ma.ans(c,Aa()).dns_1;var shape=vi(Xa(13));var m=gi(zi(Ss(Pa,ar,Xa(420)),.9),Xa(48));var callback=function(){if(typeof window.fsInstallTorbram==="function")window.fsInstallTorbram();return ir};var content=Ui(1903661237,true,fsLoginInstallLabel,c,54);var wrapped=E3(content);var mod=lu(m,true,ar,ar,ar,callback);ps(mod,shape,Ma.ans(c,Aa()).sns_1,ws(ds(new K(0,0))),Xa(0),Xa(0),ks(Xa(1),Ma.ans(c,Aa()).ent_1),wrapped,c,12582918,56);mi(gi(Pa,Xa(8)),c,6);fsLoginInstallHint(c);return ir}
'''
# Card content needs centered box: use existing Directions Row scaffolding and replace its inner content.
x=s.index('function fsMoreBrandRow(r,n){');y=s.index('function HQ(r,n,t,e,a,i,s){',x);row=s[x:y]
# keep real Row layout and put label in center with full-width modifier
row=row.replace('function fsMoreBrandRow(r,n){','function fsLoginInstallRow(r,n){',1)
row=row.replace('var e=Pa;var a=Xa(0);var i=Xa(0);var s=ki(e,a,i);var u=li().ece_1;','var e=zi(Pa);var a=Xa(0);var i=Xa(0);var s=ki(e,a,i);var u=li().ece_1;',1)
start=row.index('fsRenderHomeBrand(j);');end=row.index('pa(j);pa(y);',start);row=row[:start]+'fsLoginInstallLabel(j,0);'+row[end:]
helper=helper.replace('true,fsLoginInstallLabel,c,54','true,fsLoginInstallRow,c,54')
f=f.replace(anchor,anchor+'rn.o30(1903661238);fsLoginInstallButton(rn);rn.p30();',1)
s=s[:a]+helper+row+f+s[b:];p.write_text(s)
p=d/'index.html';s=p.read_text();at='    <script type="application/javascript" src="webApp.js?v=20261230-track-time-redesign"></script>'
assert s.count(at)==1
s=s.replace(at,'    <script src="/pwa-install.js?v=20261230-torbram"></script>\n'+at.replace('20261230-track-time-redesign','20261230-torbram-install'))
p.write_text(s)
