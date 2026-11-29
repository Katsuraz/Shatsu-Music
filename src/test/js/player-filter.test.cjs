const vm=require('node:vm');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const source=fs.readFileSync('src/main/resources/assets/shatsu_music/browser/player-filter.js','utf8');
function context(origin){
  const c=vm.createContext({URL,location:{origin,href:origin+'/watch'}});
  vm.runInContext('globalThis.window=globalThis;window.top=window; class R {constructor(url,value){this.url=url;this.value=value} json(){return Promise.resolve(this.value)} text(){return Promise.resolve(this.value)}};globalThis.Response=R;',c);
  vm.runInContext(source,c);return c;
}
(async()=>{
const c=context('https://music.youtube.com');
const run=s=>vm.runInContext(s,c);
assert.equal(run('window.__shatsuPlayerFilter.version'),1);
assert.equal(run('JSON.parse(\'{"videoDetails":{"title":"Music"},"adSlots":[1],"streamingData":{"formats":[2]}}\').adSlots'),undefined);
assert.equal(run('JSON.parse(\'{"adSlots":[1],"title":"other"}\').adSlots.length'),1);
assert.equal(run('JSON.parse(\'{"videoDetails":{},"adSlots":[1]}\',(k,v)=>v).adSlots.length'),1);
assert.equal(run('ytInitialPlayerResponse={videoDetails:{title:"ok"},playerAds:[1]};ytInitialPlayerResponse.videoDetails.title'),'ok');
assert.equal(run('ytInitialPlayerResponse.playerAds'),undefined);
assert.equal(await run('new Response("https://music.youtube.com/youtubei/v1/player",{playerResponse:{videoDetails:{id:"a"},adPlacements:[1],streamingData:{formats:[1]}}}).json().then(x=>x.playerResponse.adPlacements)'),undefined);
assert.equal(await run('new Response("https://other.example/youtubei/v1/player",{videoDetails:{},adSlots:[1]}).json().then(x=>x.adSlots.length)'),1);
assert.equal(await run('new Response("https://music.youtube.com/youtubei/v1/next",{queue:[{id:"music"}],playerResponse:{videoDetails:{},adSlots:[1]}}).json().then(x=>x.queue[0].id)'),'music');
assert.equal(run('window.__shatsuPlayerFilter.removed'),4);
vm.runInContext(source,c);
assert.equal(run('window.__shatsuPlayerFilter.removed'),4);
assert.equal(vm.runInContext('window.__shatsuPlayerFilter',context('https://example.com')),undefined);
const nested=JSON.stringify({playerResponse:JSON.stringify({endpoint:{playerResponse:{videoDetails:{title:'ok'},adSlots:[1],streamingData:{formats:[1]}}}})});
const parsed=run('JSON.parse('+JSON.stringify(nested)+')');
const decoded=JSON.parse(parsed.playerResponse);
assert.equal(decoded.endpoint.playerResponse.adSlots,undefined);
assert.equal(decoded.endpoint.playerResponse.streamingData.formats.length,1);
assert.equal(run('window.__shatsuPlayerFilter.removed'),5);
console.log('Shatsu document-start filter: 15 fixture assertions passed');
})().catch(e=>{console.error(e);process.exitCode=1});
