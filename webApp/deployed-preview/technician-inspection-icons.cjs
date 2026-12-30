const fs=require('fs'),vm=require('vm'),assert=require('assert/strict'),path=require('path');
const s=fs.readFileSync(path.join(__dirname,'../dist/webApp.js'),'utf8');
const start=s.indexOf('function XX(r){return function(n,t){var e=n;ha(e,"C1047'),end=s.indexOf('function QX(r)',start);
const icons=[],labels=[];const noop=()=>{};const row={q31:()=>true,s31:()=>null,i30:()=>null,b31:noop,j30:()=>false,d31:noop,e31:noop};
const ctx=vm.createContext({A:{},ha:noop,da:()=>false,Pa:{},Xa:x=>x,ki:noop,li:()=>({sce:noop}),Na:()=>({j81_1:1}),wa:noop,Is:noop,Oa:()=>({hashCode:()=>1}),Ba:noop,Ga:()=>({}),kn:()=>true,Wa:null,Va:()=>row,Ha:noop,Ka:()=>({j30:()=>false,i31:()=>1}),gr:()=>true,bs:()=>({qru_1:1}),Ma:{ans:()=>({gns_1:'blue'}),qo6:()=>({ao6_1:1})},Aa:noop,js:(vector)=>icons.push(vector),Qa:noop,bi:()=>({s7d_1:1}),ji:noop,K:function(){},Ci:noop,$i:(label)=>labels.push(label),pa:noop,ir:null});
ctx.A={$_$:{k:()=> 'phone',v:()=> 'pin',m:()=> 'check',t:()=> 'help'}};
vm.runInContext(s.slice(start,end),ctx);
for(const label of ['Call Me','Check In','On Site','Task Verified','Job Complete','Need Help']){ctx.label=label;ctx.row=row;vm.runInContext('XX(label)(row,0)',ctx)}
assert.deepEqual(icons,['phone','pin','pin','check','check','help']);
assert.deepEqual(labels,['Call Me','Check In','On Site','Task Verified','Job Complete','Need Help']);
for(const label of labels)assert(s.includes('_K("'+label+'",'));
assert(s.includes('if(!n&&t){v.o30(-2113234609)'));console.log('PASS vector quick action labels and preserved no-start-task behavior');
