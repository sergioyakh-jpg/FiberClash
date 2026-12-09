/* Offline 3D renderer with the existing Phaser game as a recovery path. */
(function(){
  let fallbackStarted=false;
  function load(src){return new Promise((ok,fail)=>{const s=document.createElement("script");s.src=src;s.onload=ok;s.onerror=fail;document.body.appendChild(s)})}
  function fallback(state){
    if(fallbackStarted)return;fallbackStarted=true;
    document.getElementById("arena-root").replaceChildren();
    let pending=state;
    window.FiberArena={updateState(s){pending=s},getReport(){return {renderer:"Loading Phaser fallback",failedAssets:[]}}};
    load("js/phaser.min.js").then(()=>load("game.js")).then(()=>{
      if(pending&&window.FiberArena)window.FiberArena.updateState(pending);
    }).catch(e=>{console.error("Both renderers failed",e);const root=document.getElementById("arena-root");root.textContent="Renderer unavailable. Restart the battle.";window.AndroidBridge?.onAssetsVerified?.(JSON.stringify({failedAssets:["3D and Phaser initialization"]}))});
  }
  if(new URLSearchParams(location.search).get("renderer")==="2d"){fallback(null);return}
  Promise.race([window.FiberModelsReady||Promise.resolve(),new Promise(resolve=>setTimeout(resolve,3500))]).then(()=>{
    try{window.startFiber3D(fallback)}catch(e){console.error("3D initialization failed",e);fallback(null)}
  });
})();