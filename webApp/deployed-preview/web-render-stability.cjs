const fs=require('fs'),vm=require('vm'),assert=require('assert/strict'),path=require('path'),{JSDOM}=require('../../.firebase-preview-tools/test/node_modules/jsdom');
const s=fs.readFileSync(path.join(__dirname,'../dist/webApp.js'),'utf8');
function section(src,start,end){const a=src.indexOf(start),b=src.indexOf(end,a+start.length);assert(a>=0&&b>a);return src.slice(a,b)}
const anchor='function xp(r,n){var old=r.u5l_1;',end='function Lp(r,n)';
const old='function xp(r,n){r.x5l_1=n;var t=r;t.u5l_1=new Lp(n,r)}';
function exerciseReal(src){let created=0,surfaces=0,lost=false,faults=[];
 const canvas={width:800,height:1000}, state={};
 const ctx=vm.createContext({window:{fsReportRenderFault:x=>faults.push(x)},GL:{getContext:()=>({GLctx:{isContextLost:()=>lost}}),makeContextCurrent:()=>true},Lp:function(n){created++;this.j5l_1=created;this.k5l_1=n.width;this.l5l_1=n.height;this.s5l=()=>surfaces++}});
 vm.runInContext(src===old?old:section(src,anchor,end),ctx);
 for(let i=0;i<100;i++){canvas.height=1000+i%2;ctx.xp(state,canvas)}
 for(let i=0;i<20;i++)ctx.xp(state,canvas);
 lost=true;ctx.xp(state,canvas);
 return {created,surfaces,faults};
}
const before=exerciseReal(old),after=exerciseReal(s);assert.equal(before.created,121);assert.equal(after.created,1);assert.equal(after.surfaces,99);assert.deepEqual(after.faults,['graphics-context-lost']);
assert(s.includes('if(this.__fsCanvasSize&&this.__fsCanvasSize[0]===a&&this.__fsCanvasSize[1]===u)return;'));
assert(s.includes('if(a<=0||u<=0)return;'));
const fakeCanvas={width:0,height:0,style:{}}, counts={resize:0,renderer:0,draw:0};
const fixture={hc6_1:fakeCanvas,nc6_1:{r5m:()=>2},oc6_1:{eau:()=>counts.resize++},tc6_1:{i5m:()=>counts.renderer++,t5l:()=>counts.draw++},uc6_1:{vbn:()=>{}}};
const c=vm.createContext({window:{},I5:{},m:x=>x,S:x=>x,L:x=>x,x:(r)=>r.w,q:(r)=>r.h,ot:Math.round,I:()=>0,T:()=>0,P:x=>x,A:()=>0,z:function(){}});
vm.runInContext(section(s,'m(I5).xan=function(r){','function M5(r)'),c);
for(let i=0;i<100;i++)c.I5.xan.call(fixture,{w:390,h:844});
assert.deepEqual(counts,{resize:1,renderer:1,draw:1});
c.I5.xan.call(fixture,{w:0,h:0});assert.equal(counts.resize,1);
c.I5.xan.call(fixture,{w:390,h:820});assert.equal(counts.resize,2);

assert(s.includes('if(!this.j5l_1||!GL.makeContextCurrent(this.j5l_1))'));
assert(s.includes('typeof t.__fsMapCleanup==="function"'));assert(s.includes('typeof r.__fsMapCleanup==="function"'));
const dom=new JSDOM('<div id="ComposeViewport"></div><div id="admin-portal" hidden></div>',{url:'https://isolated.invalid/',runScripts:'outside-only',pretendToBeVisual:true});
dom.window.eval(fs.readFileSync(path.join(__dirname,'../dist/web-render-recovery.js'),'utf8'));
assert(!dom.window.document.querySelector('[role=alert]'));dom.window.dispatchEvent(new dom.window.ErrorEvent('error',{message:'unrelated error'}));assert(!dom.window.document.querySelector('[role=alert]'));
dom.window.fsReportRenderFault('graphics-context-lost');assert(dom.window.document.querySelector('[role=alert]'));assert.equal(dom.window.document.querySelector('button').textContent,'Reload app');dom.window.fsReportRenderFault('graphics-context-lost');assert.equal(dom.window.document.querySelectorAll('[role=alert]').length,1);dom.window.close();
console.log('PASS old renderer creates',before.created,'contexts; updated renderer creates',after.created,'for same canvas; context-loss recovery and map cleanup verified');
