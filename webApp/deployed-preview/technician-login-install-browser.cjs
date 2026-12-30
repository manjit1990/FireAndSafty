const {chromium}=require('playwright');
(async()=>{const ch=(await import('../fire-map-work/tools-cache/chromium/node_modules/@sparticuz/chromium/build/index.js')).default;
const b=await chromium.launch({executablePath:await ch.executablePath(),args:ch.args.filter(x=>!x.startsWith('--disable-webgl')).concat(['--no-sandbox','--enable-unsafe-swiftshader','--use-gl=angle','--use-angle=swiftshader'])});
const uaIOS='Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1';
const uaAndroid='Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36';
for(const [mode,ua] of [['ios',uaIOS],['android',uaAndroid],['installed',uaIOS],['desktop','Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36']]){
 const p=await b.newPage({viewport:{width:390,height:844},deviceScaleFactor:1,isMobile:mode!=='desktop',hasTouch:mode!=='desktop',userAgent:ua});const errors=[];p.on('pageerror',e=>errors.push(String(e)));
 if(mode==='installed')await p.addInitScript(()=>Object.defineProperty(navigator,'standalone',{value:true}));
 await p.goto('http://127.0.0.1:8774/',{waitUntil:'domcontentloaded'});await p.waitForTimeout(5500);
 const show=await p.evaluate(()=>window.fsShouldShowTorbramInstall());if(show!==(mode==='ios'||mode==='android'))throw Error(mode+' display mismatch');
 await p.screenshot({path:mode+'-login-actual.png'});
 if(mode==='ios'||mode==='android'){
  await p.touchscreen.tap(195,697);const dialog=p.locator('#fs-install-sheet');await dialog.waitFor({state:'visible'});
  if(!(await dialog.innerText()).includes(mode==='ios'?'Add to Home Screen':'Install and create shortcut'))throw Error('incorrect platform guide');
  await p.screenshot({path:mode+'-guide-actual.png'});
  await p.locator('#fs-install-done').click();await dialog.waitFor({state:'detached'});
  if(mode==='android'){await p.evaluate(()=>{let e=new Event('beforeinstallprompt',{cancelable:true});e.prompt=()=>{window.fsPromptCalls=(window.fsPromptCalls||0)+1;return Promise.resolve()};e.userChoice=Promise.resolve({outcome:'dismissed'});window.dispatchEvent(e);});await p.evaluate(()=>fsInstallTorbram());if(await p.evaluate(()=>window.fsPromptCalls)!==1)throw Error('native prompt did not dispatch');if(await dialog.count())throw Error('guide shown instead of prompt')}
 }
 if(errors.length)throw Error(mode+': '+errors.join(';'));await p.close();console.log('PASS',mode)
}
await b.close();})().catch(e=>{console.error(e);process.exit(1)})
