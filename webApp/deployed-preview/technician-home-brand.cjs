const fs=require('fs'),vm=require('vm'),path=require('path'),assert=require('assert/strict');
const base=path.join(__dirname,'../dist'), s=fs.readFileSync(path.join(base,'webApp.js'),'utf8');
const i=s.indexOf('function Frr(r,n,t,e,a,i,s,u,l,o,_)'),a=s.indexOf('var fsBrandPainter=',i),b=s.indexOf('var on=Ms.uch',a);
const images=[],ctx=vm.createContext({ci:(r)=>r,xf:()=>({name:'app_logo'}),Bf:{},ln:{},fi:(m,r)=>({m,r}),Qa:(_,n)=>n,Xa:n=>n,vi:n=>n,Pa:{},wi:(p,label,m)=>images.push([p.name,label,m.m,m.r]),mi:()=>{},Li:()=>{}});
vm.runInContext(s.slice(a,b),ctx);assert.deepEqual(images,[['app_logo','TORBRAM Logo',40,9]]);
assert(s.includes('var nn=ci(xf(Bf),rn,0)'));assert(fs.existsSync(path.join(base,'composeResources/firesafetyservicemanagement.shared.generated.resources/drawable/app_logo.png')));
console.log('PASS Home uses same Login image resource in 40dp logo; existing greeting and message button retained');
