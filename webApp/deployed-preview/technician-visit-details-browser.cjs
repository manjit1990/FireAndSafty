const {chromium}=require('playwright'),assert=require('node:assert/strict'),fs=require('fs');
(async()=>{
 const ch=(await import('../fire-map-work/tools-cache/chromium/node_modules/@sparticuz/chromium/build/index.js')).default;
 const b=await chromium.launch({executablePath:await ch.executablePath(),args:ch.args.filter(x=>!x.startsWith('--disable-webgl')).concat(['--no-sandbox','--enable-unsafe-swiftshader','--use-gl=angle','--use-angle=swiftshader'])});
 async function render(query){const p=await b.newPage({viewport:{width:390,height:844},deviceScaleFactor:1,isMobile:true,hasTouch:true});const errors=[];p.on('pageerror',e=>{errors.push(String(e));console.log('PAGEERROR',String(e))});await p.goto('http://127.0.0.1:8768/?fixtureVisit=1'+query,{waitUntil:'domcontentloaded'});await p.waitForTimeout(6500);return {p,errors}}
 const {p,errors}=await render('');
 await p.touchscreen.tap(195,319);await p.waitForTimeout(400);await p.screenshot({path:'fixture-details-tab.png'});
 await p.touchscreen.tap(72,319);await p.waitForTimeout(400);
 await p.touchscreen.tap(190,598);await p.waitForTimeout(250);assert.equal(await p.evaluate(()=>window.fsFixtureChecklist),'annual');
 await p.touchscreen.tap(195,810);await p.waitForTimeout(500);assert.equal(await p.evaluate(()=>!!window.fsFixtureStarted),false);
 await p.touchscreen.tap(195,623);await p.waitForTimeout(500);assert.equal(await p.evaluate(()=>!!window.fsFixtureStarted),false);
 await p.touchscreen.tap(195,810);await p.waitForTimeout(500);await p.touchscreen.tap(195,562);await p.waitForTimeout(500);assert.equal(await p.evaluate(()=>!!window.fsFixtureStarted),true);
 assert.deepEqual(errors,[]);await p.close();console.log('PASS assigned: Details tab, checklist, Cancel, confirmation and Start callback');
 const live=await render('&started=1');await live.p.screenshot({path:'fixture-started.png'});await live.p.touchscreen.tap(195,810);await live.p.waitForTimeout(500);assert.equal(await live.p.evaluate(()=>!!window.fsFixtureCompleted),true);assert.deepEqual(live.errors,[]);await live.p.close();console.log('PASS started: Complete callback');
 const completed=await render('&completed=1');await completed.p.screenshot({path:'fixture-completed.png'});await completed.p.touchscreen.tap(195,810);await completed.p.waitForTimeout(250);assert.equal(await completed.p.evaluate(()=>!!window.fsFixtureStarted||!!window.fsFixtureCompleted),false);assert.deepEqual(completed.errors,[]);await completed.p.close();console.log('PASS completed: no Start/Complete callback');
 await b.close();
})().catch(e=>{console.error(e);process.exit(1)});
