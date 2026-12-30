const fs=require('fs'),vm=require('vm'),assert=require('assert/strict'),path=require('path');
const {JSDOM}=require('../../.firebase-preview-tools/test/node_modules/jsdom');
const s=fs.readFileSync(path.join(__dirname,'../dist/webApp.js'),'utf8');
const i=s.indexOf('function zlr(r,n,t,homeScroll,density){'),j=s.indexOf('function qlr(',i);assert(i>0&&j>i);
let received=[],callback;const ctx=vm.createContext({ir:{}});vm.runInContext(s.slice(i,j),ctx);
const overlay={kuz_1:{},nuz(html,select){assert.equal(html,'fixture');assert.equal(select,'callback')}},state={nej:dy=>{received.push(dy);return dy}};
ctx.zlr(overlay,'fixture',{_v:'callback'},state,{r5m:()=>2.5})();callback=overlay.kuz_1.scrollHome;assert.equal(callback(10),10);assert.deepEqual(received,[25]);ctx.zlr(overlay,'fixture',{_v:'callback'},null,{r5m:()=>2.5})();assert.equal(overlay.kuz_1.scrollHome,null);
const dom=new JSDOM('<iframe></iframe><div id="outside"></div>',{url:'https://isolated.invalid',runScripts:'outside-only'}),host=dom.window,frame=host.document.querySelector('iframe'),w=frame.contentWindow,d=w.document;
d.body.innerHTML='<div id="map"><div id="tile"></div><button id="control">+</button></div><div class="fs-next-track"><article id="card">Card</article></div>';
let deltas=[],disabled=0,enabled=0,unload,zoomDisabled=0,clock=0,seq=0,queue=new Map(),reduce=false,bound=false;
Object.defineProperty(host.performance,'now',{value:()=>clock});host.requestAnimationFrame=fn=>{queue.set(++seq,fn);return seq};host.cancelAnimationFrame=id=>queue.delete(id);host.matchMedia=()=>({matches:reduce});
function step(ms=16){clock+=ms;const callbacks=[...queue.values()];queue.clear();callbacks.forEach(fn=>fn(clock))}
frame.scrollHome=delta=>{deltas.push(delta);return bound?0:delta};
const map={dragging:{disable(){disabled++},enable(){enabled++}},scrollWheelZoom:{disable(){zoomDisabled++}},on(type,fn){unload=fn}};
w.eval(fs.readFileSync(path.join(__dirname,'../dist/technician-map-scroll.js'),'utf8'));w.enableTechnicianHomeScroll(map);assert.equal(zoomDisabled,1);
const tile=d.querySelector('#tile'),card=d.querySelector('#card'),control=d.querySelector('#control');
function touch(el,type,points,ms=8){clock+=ms;const e=new w.Event(type,{bubbles:true,cancelable:true});Object.defineProperty(e,'touches',{value:points.map((p,i)=>({screenX:p[0],screenY:p[1],identifier:i}))});el.dispatchEvent(e);return e;}
touch(tile,'touchstart',[[10,100]]);assert(disabled>0);assert(touch(tile,'touchmove',[[10,80]]).defaultPrevented);touch(tile,'touchmove',[[10,65]]);assert.equal(deltas.length,0);step();assert.deepEqual(deltas,[35]);touch(tile,'touchend',[]);step();assert(deltas[1]>0);const v=deltas[1];step();assert(deltas[2]<v);host.document.querySelector('#outside').dispatchEvent(new host.Event('pointerdown',{bubbles:true}));assert.equal(queue.size,0);
touch(card,'touchstart',[[50,100]]);assert(!touch(card,'touchmove',[[10,101]]).defaultPrevented);touch(card,'touchend',[]);assert.equal(deltas.length,3);
reduce=true;touch(card,'touchstart',[[10,100]]);assert(touch(card,'touchmove',[[10,60]]).defaultPrevented);touch(card,'touchend',[]);step();assert.equal(deltas.at(-1),40);assert.equal(queue.size,0);reduce=false;
touch(tile,'touchstart',[[20,20],[40,40]]);assert(!touch(tile,'touchmove',[[20,10],[40,50]]).defaultPrevented);assert.equal(deltas.length,4);
touch(control,'touchstart',[[10,10]]);touch(control,'touchmove',[[10,30]]);assert.equal(deltas.length,4);
const wheel=new w.WheelEvent('wheel',{bubbles:true,cancelable:true,deltaY:60});tile.dispatchEvent(wheel);step();assert.equal(deltas.at(-1),60);assert(wheel.defaultPrevented);
touch(tile,'touchstart',[[10,100]]);touch(tile,'touchmove',[[10,50]]);step();touch(tile,'touchend',[]);bound=true;step();assert.equal(queue.size,0);bound=false;
unload();const count=deltas.length;touch(tile,'touchstart',[[10,100]]);touch(tile,'touchmove',[[10,50]]);step();assert.equal(deltas.length,count);dom.window.close();
console.log('PASS frame-coalesced scroll, decaying momentum, interruption, bounds, reduced motion, horizontal swipe and multi-touch preserved');
