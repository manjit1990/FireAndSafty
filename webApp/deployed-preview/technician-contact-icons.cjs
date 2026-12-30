const fs=require('fs'),vm=require('vm'),assert=require('assert/strict'),path=require('path');
const s=fs.readFileSync(path.join(__dirname,'../dist/webApp.js'),'utf8');
const icons=[],labels=[],noop=()=>{},row={q31:()=>true};
const ctx=vm.createContext({row,ha:noop,da:()=>false,Mo:()=>({name:'Filled.Call'}),bs:()=>({qru_1:1}),Ma:{ans:()=>({jns_1:'white'})},Aa:noop,Pa:{},Xa:n=>n,Qa:(_,n)=>n,js:(a,description,size)=>icons.push([a.name,description,size]),mi:noop,Li:noop,bi:()=>({s7d_1:1}),yi:n=>n,ji:noop,K:function(){},Ci:noop,$i:t=>labels.push(t),ir:null});
for(const [name,start,end] of [['R9','function R9(r,n,t){var e=n;ha(e,"C133','function N9(r)'],['F9','function F9(r,n,t){var e=n;ha(e,"C173','function O9(r)']]) {
 let a=s.indexOf(start),b=s.indexOf(end,a);
 vm.runInContext(s.slice(a,b),ctx);vm.runInContext(name+'(null,row,0)',ctx);
}
assert.deepEqual(icons,[['Filled.Call','Call',18],['Filled.Call','Call',18]]);
assert.deepEqual(labels,['Call','Call']);
assert(s.includes('kr="Assigned to >"'));assert(!s.includes('kr="Assigned to ▾"'));assert(s.includes('var m=q4(i)'));assert(s.includes('if(!n&&t){v.o30(-2113234609)'));
console.log('PASS actual assigned-team call buttons use Material Call vector; triangle replaced; contact tap retained');
