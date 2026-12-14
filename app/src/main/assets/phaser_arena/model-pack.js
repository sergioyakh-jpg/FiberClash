/* Local CC0 model pack, optional: procedural renderer is always available. */
(function(){
  window.FiberModels=new Map();
  if(!window.FiberGLTFLoader){window.FiberModelsReady=Promise.resolve();return}
  const loader=new window.FiberGLTFLoader();
  window.FiberModelsReady=Promise.allSettled(["technician","foreman","soldier","dog"].map(async key=>{
    const response=await fetch("models/"+key+".json");
    if(!response.ok)throw Error(key+" HTTP "+response.status);
    const data=await response.json(),raw=atob(data.glb),bytes=new Uint8Array(raw.length);
    for(let i=0;i<raw.length;i++)bytes[i]=raw.charCodeAt(i);
    const gltf=await new Promise((ok,fail)=>loader.parse(bytes.buffer,"",ok,fail));
    if(!gltf.scene||!gltf.animations.length)throw Error("Invalid animated model "+key);
    window.FiberModels.set(key,gltf);
  }));
})();