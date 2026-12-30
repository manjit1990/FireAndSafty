const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const bundle=fs.readFileSync('dist/webApp.js','utf8'),script=fs.readFileSync('dist/technician-schedule-map.js','utf8');
const helper=bundle.slice(bundle.indexOf('var fsScheduleMapLists='),bundle.indexOf('function ylr(r,n,t,e,a,i){',bundle.indexOf('var fsScheduleMapLists=')));
assert.equal(bundle.split('fsRenderScheduleMap(ms,d,c,gs)').length,2);
assert(bundle.includes('if(_||Mi==null){gs.o30(-1571777057)'));
assert(bundle.includes('if (scheduleCarousel) selectScheduleCard=window.mountTechnicianScheduleMap'));
assert(bundle.includes('else if (upcoming.length) window.mountTechnicianUpNext'));
assert(bundle.includes('fsRenderHomeBrand(ln);'));
let seen,opened;
const context=vm.createContext({WeakMap,ir:undefined,ylr:(m,o,cb)=>seen={m,o,cb}});
vm.runInContext(helper,context);
const data=[{ps5_1:'a'},{ps5_1:'b'}];const orders={l(){let i=0;return {m:()=>i<data.length,n:()=>data[i++]}}};
context.fsRenderScheduleMap('mod',orders,value=>opened=value,'composer');assert.equal(seen.o.__fsScheduleCarousel,true);assert.equal(orders.__fsScheduleCarousel,undefined);const wrapped=seen.o;seen.cb('b');assert.equal(opened,data[1]);context.fsRenderScheduleMap('mod',orders,()=>{},'composer');assert.equal(seen.o,wrapped);
class Element {
 constructor(tag){this.tag=tag;this.children=[];this.attrs={};this.listeners={};this.scrollLeft=0;this.offsetLeft=0;this.textContent=''}
 append(...nodes){nodes.forEach(c=>{c.offsetLeft=this.children.length*300;this.children.push(c);c.parent=this})}
 setAttribute(k,v){this.attrs[k]=v}
 addEventListener(k,f){this.listeners[k]=f}
 scrollTo(o){this.scrollLeft=o.left}
 getBoundingClientRect(){return {height:150}}
 remove(){if(this.parent)this.parent.children=this.parent.children.filter(c=>c!==this)}
 click(){this.listeners.click?.({stopPropagation(){}})}
}
const document={createElement:t=>new Element(t),head:new Element('head'),body:new Element('body')};
let activePin,view,offset,detail,unload,frame;const group={clearLayers(){activePin=null},addLayer(p){activePin=p}},pins=new Map([['a',{id:'a'}],['b',{id:'b'}],['c',{id:'c'}]]);
const map={invalidateSize(){},stop(){},setView(v,z){view={v,z}},panBy(x){offset=x},getSize(){return {y:500}},on(k,f){if(k==='unload')unload=f}};
const window={frameElement:{selectPin:id=>detail=id}};
const ctx=vm.createContext({window,document,Map,Number,String,Math,encodeURIComponent,clearTimeout,setTimeout,requestAnimationFrame:f=>{frame=f;return 1},cancelAnimationFrame(){}});
vm.runInContext(script,ctx);
const pick=window.mountTechnicianScheduleMap(map,[{id:'b',start:'2026-12-30T11:00'},{id:'a',start:'2026-12-30T09:00'},{id:'c',start:'2026-12-30T13:00'},{id:'d',start:'2026-12-30T15:00'}],[{id:'a',lat:43.65,lng:-79.38},{id:'b',lat:43.76,lng:-79.41},{id:'c',lat:43.65,lng:-79.47}],group,pins);
const el=document.body.children[0],track=el.children[1],controls=el.children[0],next=controls.children[1].children[1];
assert.equal(activePin.id,'a');assert.equal(track.children[0].attrs['aria-current'],'true');assert.equal(view.z,16);assert.equal(offset[1],75);
next.click();assert.equal(activePin.id,'b');
track.scrollLeft=600;track.listeners.scroll();frame();assert.equal(activePin.id,'c');
track.children[2].children[3].children[1].click();assert.equal(detail,'c');
pick('d');assert.equal(activePin,null);assert.equal(track.children[3].attrs['aria-current'],'true');assert.equal(track.children[3].children[3].children[0].textContent,'No map pin');
unload();assert.equal(document.body.children.length,0);assert.equal(document.head.children.length,0);
console.log('PASS: schedule-only wrapper does not mutate original list; chronological cards, active marker only, swipe, detail callback, missing coordinates, and lifecycle cleanup.');
