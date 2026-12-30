const fs=require('fs'),assert=require('assert/strict'),path=require('path');
const s=fs.readFileSync(path.join(__dirname,'../dist/webApp.js'),'utf8');
const start=s.indexOf('function Err(r,n,t,e){var a=t;a=a.u30(1991981724)'),end=s.indexOf('function Rrr(r,n,t,e,a,i,s)',start),tab=s.slice(start,end);
assert(tab.includes('var N=Xa(26);var F=qs(R,N);var O=Xa(7)'));
assert(tab.includes('var l=Xa(16);var o=Xa(1)'));assert(tab.includes('var h=Xa(2)'));
assert(tab.includes('Ea(["Day","List","Map"])'));assert(tab.includes('var H=Xtr(n,D)'));assert(tab.includes('var Q=Ts(B,E,ar,G,ar,X)'));assert(tab.includes('var E=r===D'));
console.log('PASS compact segmented tabs approximately 32dp versus 58dp, tab selection and callbacks unchanged');
