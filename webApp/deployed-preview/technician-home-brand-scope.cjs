const fs=require('fs'),vm=require('vm'),assert=require('assert/strict'),path=require('path');
const base=path.join(__dirname,'../dist'),s=fs.readFileSync(path.join(base,'webApp.js'),'utf8');
const a=s.indexOf('function fsRenderHomeBrand(composer)'),b=s.indexOf('function Frr(r,n,t,e,a,i,s,u,l,o,_)',a),end=s.indexOf('function Orr(',b);
const body=s.slice(b,end),helper=s.slice(a,b);assert(body.includes('fsRenderHomeBrand(ln);'));
const injected='var fsBrandPainter=ci(xf(Bf),ln,0);var fsBrandMod=fi(Qa(Pa,Xa(40)),vi(Xa(9)));wi(fsBrandPainter,"TORBRAM Logo",fsBrandMod,null,null,0,null,ln,48,120);mi(Li(Pa,Xa(9)),ln,6);';
const names=['ci','fi','wi','Li'];for(const name of names)assert(body.indexOf('var '+name+'=')>body.indexOf('fsRenderHomeBrand(ln);'),name);
const images=[],ctx=vm.createContext({ci:r=>r,xf:()=>({name:'app_logo'}),Bf:{},ln:{},fi:(m,r)=>({m,r}),Qa:(_,n)=>n,Xa:n=>n,vi:n=>n,Pa:{},wi:(p,label,m)=>images.push([p.name,label,m.m,m.r]),mi:()=>{},Li:()=>{}});
const localDecl=names.map(n=>'var '+n+'=123;').join('');
// Reproduce the actual JS function-scope hoisting failure, which the old isolated snippet test omitted.
assert.throws(()=>vm.runInContext('(function(){'+injected+localDecl+'})()',ctx),/ci is not a function/);
vm.runInContext(helper+';(function(ln){fsRenderHomeBrand(ln);'+localDecl+'})(ln)',ctx);assert.deepEqual(images,[['app_logo','TORBRAM Logo',40,9]]);
assert(s.includes('var nn=ci(xf(Bf),rn,0)'));assert(fs.existsSync(path.join(base,'composeResources/firesafetyservicemanagement.shared.generated.resources/drawable/app_logo.png')));
console.log('PASS reproduced old function-scope TypeError; standalone helper resolves actual module aliases before local declarations; same existing logo retained');
