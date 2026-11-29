/* Shatsu independent player-response filter, based on lessons from Kangetsu v26–v29. */
(() => {
  "use strict";
  if (window !== window.top || location.origin !== "https://music.youtube.com") return;
  if (Object.prototype.hasOwnProperty.call(window,"__shatsuPlayerFilter")) return;
  let removed = 0;
  const adFields = new Set(["playerAds","adPlacements","adSlots"]);
  const wrappers = new Set(["playerResponse","player","response","endpoint","watchEndpoint",
    "unserializedPrefetchData","playerResponseData"]);
  const protectedFields = new Set(["streamingData","videoDetails","playabilityStatus","playerConfig",
    "trackingParams","responseContext","serviceTrackingParams","authentication","credentials"]);
  const originalParse = JSON.parse;
  const originalStringify = JSON.stringify;
  const own = (o,k) => Object.prototype.hasOwnProperty.call(o,k);
  Object.defineProperty(window,"__shatsuPlayerFilter", {
    configurable:false, enumerable:false, get:()=>Object.freeze({version:1,removed})
  });
  function filter(value,deep=false) {
    const seen = new WeakSet(), stack = [[value,0]];
    let budget=deep?12000:96;
    while(stack.length && budget-- > 0) {
      const [node,depth]=stack.pop();
      if (!node || typeof node !== "object" || depth>(deep?16:6) || seen.has(node)) continue;
      seen.add(node);
      if (!Array.isArray(node) &&
        ["videoDetails","playabilityStatus","streamingData","playerConfig"].some(k=>own(node,k))) {
        for (const key of adFields) {
          if(own(node,key)) try { if(delete node[key]) removed++; } catch {}
        }
      }
      const keys = deep?Object.keys(node):wrappers;
      let count=0;
      for (const key of keys) {
        if (++count>12000 || stack.length>=12000) break;
        if (protectedFields.has(key)||!own(node,key)) continue;
        let child;try {child=node[key]} catch {continue}
        if(child && typeof child==="object") stack.push([child,depth+1]);
        else if(wrappers.has(key) && typeof child==="string" && child.length<=4000000 &&
          /^\s*[\[{]/.test(child)) {
          try {
            // Give nested serialized containers their own strictly bounded shallow pass.
            const decoded=originalParse(child), before=removed;
            if(decoded && typeof decoded==="object" && !Array.isArray(decoded) &&
              ["videoDetails","playabilityStatus","streamingData","playerConfig"].some(k=>own(decoded,k))) {
              for(const ad of adFields)if(own(decoded,ad)&&delete decoded[ad])removed++;
            }
            if(removed!==before)node[key]=originalStringify(decoded);
          } catch {}
        }
      }
    }
    return value;
  }
  function isPlayerEndpoint(url) {
    try {
      const u=new URL(url,location.href);
      return u.origin==="https://music.youtube.com" &&
        /^\/youtubei\/v1\/(player|next|resolve_url)$/.test(u.pathname);
    } catch {return false}
  }
  function filteredText(text) {
    if(typeof text!=="string"||text.length>4000000)return text;
    try {
      const before=removed, result=filter(originalParse(text),true);
      return removed===before?text:originalStringify(result);
    }catch{return text}
  }
  // Conservative pass for inline serialized player objects. Preserve explicit reviver behavior.
  JSON.parse=function(...args){
    const value=Reflect.apply(originalParse,this,args);
    if(args.length<2 && typeof args[0]==="string" && args[0].length<=4000000)return filter(value);
    return value;
  };
  if(typeof Response!=="undefined"){
    const json=Response.prototype.json, text=Response.prototype.text;
    Response.prototype.json=function(...args){
      return Reflect.apply(json,this,args).then(value=>isPlayerEndpoint(this.url)?filter(value,true):value);
    };
    Response.prototype.text=function(...args){
      return Reflect.apply(text,this,args).then(value=>isPlayerEndpoint(this.url)?filteredText(value):value);
    };
  }
  if(typeof XMLHttpRequest!=="undefined"){
    for(const key of ["response","responseText"])try{
      const d=Object.getOwnPropertyDescriptor(XMLHttpRequest.prototype,key);
      if(!d?.get||!d.configurable)continue;
      Object.defineProperty(XMLHttpRequest.prototype,key,{...d,get(){
        const value=Reflect.apply(d.get,this,[]);
        if(this.readyState!==4||!isPlayerEndpoint(this.responseURL))return value;
        return typeof value==="string"?filteredText(value):
          this.responseType==="json"?filter(value,true):value;
      }});
    }catch{}
  }
  for(const key of ["ytInitialPlayerResponse","ytInitialData"])try{
    const d=Object.getOwnPropertyDescriptor(window,key);
    if(d&&(!d.configurable||d.get||d.set))continue;
    let value=filter(window[key],true);
    Object.defineProperty(window,key,{configurable:true,enumerable:d?.enumerable??true,
      get(){return value},set(next){value=filter(next,true)}});
  }catch{}
})()
