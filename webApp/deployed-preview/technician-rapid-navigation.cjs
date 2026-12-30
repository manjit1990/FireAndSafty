const fs=require('fs'),vm=require('vm'),path=require('path'),assert=require('assert/strict');
const s=fs.readFileSync(path.join(__dirname,'../dist/webApp.js'),'utf8');
const i=s.indexOf('var fsBottomNavGates=new WeakMap();function Mnr(r,viewState)'),j=s.indexOf('function Anr(r,n,viewState)',i);
let now=0,seq=0,queue=new Map(),selected=0,commit=[],scheduleResets=[];
const ctx=vm.createContext({window:{},WeakMap,Number,Math,Infinity,performance:{now:()=>now},document:{visibilityState:'visible'},setTimeout:(fn,ms)=>{queue.set(++seq,{fn,at:now+ms});return seq},clearTimeout:id=>queue.delete(id),unr:(state,n)=>scheduleResets.push([state,n]),ir:{}});
vm.runInContext(s.slice(i,j),ctx);
const vmState={ftf_1:{y:()=>selected},qup:tab=>{selected=tab;commit.push([tab,now])}};
const tap=ctx.Mnr(vmState,'view');
function advance(to){while(true){const due=[...queue].filter(([,x])=>x.at<=to).sort((a,b)=>a[1].at-b[1].at)[0];if(!due)break;queue.delete(due[0]);now=due[1].at;due[1].fn()}now=to}
tap(1);assert.equal(selected,1);assert.equal(commit.length,1);
for(let k=0;k<100;k++){advance(k+1);tap(k%2?1:0)}
assert.equal(commit.length,1);assert.equal(queue.size,0);assert.equal(selected,1);assert.equal(scheduleResets.length,1); // last tap is already selected
advance(110);tap(0);assert.equal(queue.size,1);advance(260);assert.equal(selected,0);assert.equal(commit.length,2);
for(let k=0;k<100;k++){advance(261+k*12);tap(k%2?1:0)}
advance(now+300);assert.equal(selected,1);assert(commit.length<=8,JSON.stringify(commit));
for(let k=1;k<commit.length;k++)assert(commit[k][1]-commit[k-1][1]>=260);
const count=commit.length;tap(1);assert.equal(commit.length,count);assert.equal(queue.size,0);
advance(now+300);tap(2);assert.equal(selected,2);tap(3);ctx.document.visibilityState='hidden';advance(now+300);assert.equal(selected,2);
console.log('PASS 200+ rapid taps coalesced to',commit.length,'real transitions; latest tab preserved, repeat selected tab ignored, hidden-page pending navigation cancelled');
