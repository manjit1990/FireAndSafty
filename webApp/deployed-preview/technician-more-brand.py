"""Web-only small TORBRAM brand row for More. Reuses scoped Home image helper."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
a=s.index('function V4(r,n){',7600000);b=s.index('function Q4(',a)
# Use the same existing generated Row shape as Directions; it owns its local scope.
row=s[a:b];end=row.index('function ',len('function V4(r,n){')) if 'function ' in row[len('function V4(r,n){'):] else len(row)
row=row[:end]
assert 'Directions' in row
start=row.index('var C=dv(bs().qru_1);');end=row.index('pa(j);pa(y);',start)
row=row[:start]+'fsRenderHomeBrand(j);var P=Ma.ans(j,Aa()).tns_1;var T=bi().s7d_1;var I=yi(15);var M=ji(new K(0,0));var A=ji(new K(0,0));var D=Ci(0);$i("TORBRAM",null,P,null,I,null,T,null,M,null,null,A,D,false,0,0,null,null,j,1597446,0,262058);'+row[end:]
row=row.replace('function V4(r,n){','function fsMoreBrandRow(r,n){',1).replace('var a=Xa(14);var i=Xa(10);','var a=Xa(0);var i=Xa(0);',1)
row=row.replace('C190@10496L581:WorkOrderDetailsScreen.kt#a3jak','MoreBrandRow',1)
# Existing More company caption is replaced; title and menu callbacks stay unchanged.
old='$i("Fire Safty",null,ei,null,ui,null,ai,null,_i,null,null,fi,hi,false,0,0,null,ni,za,1572870,0,131002);'
assert s.count(old)==1
s=s.replace(old,'fsMoreBrandRow(za,0);',1)
# Header gap is shortened slightly so logo doesn't push menu down.
needle='var Za=Pa;var ri=Xa(24);mi(gi(Za,ri),za,6);var ni=Ma.qo6(za,Aa()).vo5_1;'
if s.count(needle)==1:s=s.replace(needle,'var Za=Pa;var ri=Xa(10);mi(gi(Za,ri),za,6);var ni=Ma.qo6(za,Aa()).vo5_1;',1)
anchor='function HQ(r,n,t,e,a,i,s){';assert s.count(anchor)==1
s=s.replace(anchor,row+anchor,1);p.write_text(s)
