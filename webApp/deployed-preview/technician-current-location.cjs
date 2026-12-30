const fs=require('fs'),vm=require('vm'),path=require('path'),assert=require('assert/strict');
const {JSDOM}=require('../../.firebase-preview-tools/test/node_modules/jsdom');
const bundle=fs.readFileSync(path.join(__dirname,'../dist/webApp.js'),'utf8');
const start=bundle.indexOf('function Clr(r){'),end=bundle.indexOf('function $lr(r)',start);
const ctx=vm.createContext({xt:()=>{const a=[];a.j=x=>a.push(x);return a},Pn:(a,s)=>a.join(s),tf:s=>s,$lr:s=>JSON.stringify(s),Oe:n=>n});vm.runInContext(bundle.slice(start,end),ctx);
for(const fixture of [[],[{ps5_1:'test',qs5_1:'Test Building',rs5_1:'Test address',ps6_1:43.65,qs6_1:-79.38}]]){
 const html=ctx.Clr({l(){let i=0;return {m:()=>i<fixture.length,n:()=>fixture[i++]}}});
 assert.match(html,/technician-current-location\.js/);assert.match(html,/window\.addTechnicianCurrentLocation\(map\)/);assert.match(html,/markers\.forEach/);
}
const dom=new JSDOM('<div id="map"></div>',{url:'https://isolated.invalid',runScripts:'outside-only'}),w=dom.window,d=w.document;
let requested=0,success,fail,points=[],center,zoom,unload;
Object.defineProperty(w.navigator,'geolocation',{value:{getCurrentPosition(s,f,o){requested++;success=s;fail=f;assert.equal(o.maximumAge,0)}}});
const map={setView(p,z){center=Array.from(p);zoom=z},getZoom(){return 12},on(name,cb){assert.equal(name,'unload');unload=cb}};
function layer(p){points.push(Array.from(p));return {addTo(){return this},bindTooltip(){return this},setLatLng(p){points.push(Array.from(p))},setRadius(){},remove(){}}}
w.L={control:()=>({addTo(){d.body.append(this.onAdd())}}),DomEvent:{disableClickPropagation(){},disableScrollPropagation(){}},circleMarker:layer,circle:layer};
w.eval(fs.readFileSync(path.join(__dirname,'../dist/technician-current-location.js'),'utf8'));w.addTechnicianCurrentLocation(map);
const button=d.querySelector('button');assert.equal(button.getAttribute('aria-label'),'Current location');assert.equal(requested,0);button.click();assert.equal(requested,1);assert(button.disabled);success({coords:{latitude:43.65,longitude:-79.38,accuracy:20}});assert.deepEqual(center,[43.65,-79.38]);assert.equal(zoom,15);assert.equal(points.length,2);assert(!button.disabled);button.click();fail({code:1});assert.match(d.querySelector('[role=status]').textContent,/permission denied/);button.click();success({coords:{latitude:NaN,longitude:-79,accuracy:2}});assert.match(d.querySelector('[role=status]').textContent,/valid location/);button.click();unload();success({coords:{latitude:12,longitude:13,accuracy:5}});assert.deepEqual(center,[43.65,-79.38]);dom.window.close();console.log('PASS map button present with and without work orders, manual permission only, center and accuracy, denied/invalid fixes, disposal');
