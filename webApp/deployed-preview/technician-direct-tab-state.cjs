const fs=require('fs'),vm=require('vm'),assert=require('assert/strict'),path=require('path');
const s=fs.readFileSync(path.join(__dirname,'../dist/webApp.js'),'utf8');const i=s.indexOf('var fsTabUiStates=new WeakMap();'),j=s.indexOf('function trr(r,n,t,e,a,i,s,u)',i);
let updates=0,flowWrites=0,uiWrites=0;
const ctx=vm.createContext({WeakMap,ga:value=>({y:()=>value,o23:v=>{value=v;uiWrites++;updates++}})});
vm.runInContext(s.slice(i,j),ctx);
function model(initial){let value=initial;return {ftf_1:{y:()=>value,o23:n=>{value=n;flowWrites++}}}}
const m=model(1),ui=ctx.fsTabUiState(m);assert.equal(ui.y(),1);
for(let k=0;k<100;k++){let target=k%4;ctx.fsSyncTab(m,target);assert.equal(ui.y(),target);assert.equal(m.ftf_1.y(),target)}
assert.equal(updates,100);assert.equal(flowWrites,100);assert.equal(ctx.fsTabUiState(m),ui);ctx.fsSyncTab(m,m.ftf_1.y());assert.equal(uiWrites,100);
const other=model(1);assert.notEqual(ctx.fsTabUiState(other),ui);
assert(s.includes('var _r=fsTabUiState(l._v);'));assert(s.includes('var si=ii;var li=Ui(1720060476,true,Anr(l,_r,En)'));assert(s.includes('Z(uar).qup=function(r){window.fsDiag?.note("selected",r);fsSyncTab(this,r)}'));
assert(s.includes('window.fsDiag?.note("ui",value)'));
console.log('PASS direct Compose state synchronizes all 100 tab changes with viewmodel; duplicate UI updates ignored');
