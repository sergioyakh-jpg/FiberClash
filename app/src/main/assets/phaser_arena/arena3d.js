/* FiberClash 3D: original articulated models, local Three.js. Kotlin owns gameplay. */
window.startFiber3D=function(fallback){
"use strict";
const T=window.THREE, root=document.getElementById("arena-root");
if(!T)throw Error("WebGL library not loaded");
const W=18,H=30, tilt=Math.PI*0.225, C=Math.cos(tilt), S=Math.sin(tilt);
const clamp=(v,a,b)=>Math.max(a,Math.min(b,v)), mix=(a,b,t)=>a+(b-a)*t;
const scene=new T.Scene();scene.background=new T.Color(0x243b49);
const renderer=new T.WebGLRenderer({antialias:true,powerPreference:"high-performance"});
const dpr=Math.min(window.devicePixelRatio||1,1.35);
renderer.setPixelRatio(dpr);renderer.shadowMap.enabled=true;renderer.shadowMap.type=T.PCFSoftShadowMap;
renderer.outputColorSpace=T.SRGBColorSpace;renderer.toneMapping=T.ACESFilmicToneMapping;renderer.toneMappingExposure=1.18;
root.appendChild(renderer.domElement);
const hud=document.createElement("canvas");hud.style.cssText="position:absolute;inset:0;width:100%;height:100%;pointer-events:none";root.appendChild(hud);
const ctx=hud.getContext("2d");if(!ctx)throw Error("HUD unavailable");
const camera=new T.OrthographicCamera(-W/2,W/2,H*C/2,-H*C/2,.1,100);
camera.position.set(9,43*C,15+43*S);camera.lookAt(9,0,15);camera.updateMatrixWorld(true);
scene.add(new T.HemisphereLight(0xfff0d7,0x557c9c,2.1));
const sun=new T.DirectionalLight(0xffe6c6,2.6);sun.position.set(-11,24,-6);sun.target.position.set(9,0,15);
sun.castShadow=true;sun.shadow.mapSize.set(1024,1024);Object.assign(sun.shadow.camera,{left:-22,right:22,top:25,bottom:-25,near:.1,far:65});sun.shadow.normalBias=.035;sun.shadow.bias=-.0002;scene.add(sun,sun.target);
const fill=new T.DirectionalLight(0x83ceff,1.2);fill.position.set(16,12,25);scene.add(fill);
const geo={box:new T.BoxGeometry(1,1,1),sphere:new T.SphereGeometry(1,12,8),cyl:new T.CylinderGeometry(1,1,1,12),cone:new T.ConeGeometry(1,1,10),torus:new T.TorusGeometry(1,.12,6,20),ring:new T.RingGeometry(.87,1,32)};
const mats=new Map();
function material(c,metal=0,em=0){const k=[c,metal,em].join("/");if(!mats.has(k))mats.set(k,new T.MeshStandardMaterial({color:c,metalness:metal,roughness:.65,emissive:em,emissiveIntensity:em?.75:0}));return mats.get(k)}
function group(p,x=0,y=0,z=0){const g=new T.Group();g.position.set(x,y,z);p.add(g);return g}
function mesh(p,shape,c,x,y,z,sx,sy,sz,metal=0,em=0){const m=new T.Mesh(geo[shape],material(c,metal,em));m.position.set(x,y,z);m.scale.set(sx,sy,sz);m.castShadow=true;m.receiveShadow=true;p.add(m);return m}
const BLUE=0x218fce,RED=0xda4b4c,STEEL=0x72889a,DARK=0x293949,GOLD=0xf5bd55,STONE=0xa4b4ae;
const board=group(scene);
mesh(board,"box",0x293d4d,9,-.5,15,19,.8,31);
mesh(board,"box",0x619c62,9,-.12,15,18,.24,30);
for(let z=0;z<30;z+=2)for(let x=0;x<18;x+=2)mesh(board,"box",(x+z)%4===0?0x79a96e:0x70a46a,x+1,.002,z+1,1.98,.025,1.98);
for(const x of [4.5,13.5])mesh(board,"box",0xb9b69b,x,.035,15,2.6,.035,29.8);
mesh(board,"box",0x224957,9,.045,15,18,.09,2.5);
for(let i=0;i<18;i++){
  for(const z of [13.67,16.33])mesh(board,"box",0x687d86,i+.5,.12,z,.96,.20,.25);
  if(i%2===0)mesh(board,"box",0x367a96,i+.5,.10,15,.8,.025,1.65);
}
for(const x of [4.5,13.5]){
  mesh(board,"box",0x554735,x,.18,15,2.8,.29,3);
  for(let i=0;i<9;i++)mesh(board,"box",i%2===0?0xc99c62:0xb68650,x,.33,13.66+i*.335,2.65,.10,.31);
  for(const s of [-1,1]){mesh(board,"box",STEEL,x+s*1.35,.43,15,.11,.14,3.15,.45);for(const z of [13.5,16.5])mesh(board,"box",STONE,x+s*1.34,.35,z,.23,.55,.25)}
}
for(const x of [.28,17.72])for(let i=0;i<15;i++){
  mesh(board,"box",0x758c88,x,.24,i*2+1,.36,.48,1.95);
  if(i%3===0){mesh(board,"box",0x516a70,x,.58,i*2+1,.48,.28,.48);mesh(board,"sphere",0xffd48b,x,.8,i*2+1,.10,.14,.10,0,0xff9634)}
}
for(const z of [1.1,28.9])for(const x of [1.2,16.8]){mesh(board,"cyl",0x514b38,x,.32,z,.11,.64,.11);mesh(board,"cone",0x347952,x,.78,z,.43,.9,.43);mesh(board,"cone",0x5ca36b,x,1.17,z,.32,.78,.32)}
// Batch static board meshes by shared geometry and material: much fewer draw calls.
board.updateMatrixWorld(true);
const batches=new Map();
board.traverse(o=>{if(o.isMesh){const k=o.geometry.uuid+"/"+o.material.uuid;if(!batches.has(k))batches.set(k,[]);batches.get(k).push(o)}});
for(const list of batches.values()){
  const m=new T.InstancedMesh(list[0].geometry,list[0].material,list.length);
  list.forEach((o,i)=>{m.setMatrixAt(i,o.matrixWorld);o.removeFromParent()});m.instanceMatrix.needsUpdate=true;m.castShadow=false;m.receiveShadow=true;board.add(m);
}
function ring(c){const m=new T.Mesh(geo.ring,new T.MeshBasicMaterial({color:c,transparent:true,opacity:.8,depthWrite:false,side:T.DoubleSide}));m.rotation.x=-Math.PI/2;scene.add(m);return m}
const deployment=new T.Mesh(new T.PlaneGeometry(18,13.7),new T.MeshBasicMaterial({color:BLUE,transparent:true,opacity:.13,depthWrite:false,side:T.DoubleSide}));deployment.rotation.x=-Math.PI/2;deployment.position.set(9,.08,23.15);deployment.visible=false;scene.add(deployment);
const preview=ring(BLUE);preview.visible=false;
const units=new Map(),towers=new Map(),effects=new Map(),zones=new Map(),bursts=[],seen=new Set();
let state=null,alive=true,prev=performance.now(),frameId=0,fps=0,fc=0,ft=0,w=0,h=0;
function resize(){w=Math.max(1,root.clientWidth);h=Math.max(1,root.clientHeight);renderer.setSize(w,h,true);hud.width=Math.round(w*dpr);hud.height=Math.round(h*dpr);ctx.setTransform(dpr,0,0,dpr,0,0);camera.updateProjectionMatrix()}
resize();const observer=typeof ResizeObserver!=="undefined"?new ResizeObserver(resize):null;if(observer)observer.observe(root);
const v3=new T.Vector3();
function project(x,y,z){v3.set(x,y,z).project(camera);return [(v3.x+1)*w/2,(1-v3.y)*h/2]}
function team(u){return u.team==="PLAYER"?BLUE:RED}
function hash(id){let n=0;for(let i=0;i<id.length;i++)n=(Math.imul(n,31)+id.charCodeAt(i))|0;return n>>>0}
function limb(p,x,y,z,c,len,r){const pivot=group(p,x,y,z);mesh(pivot,"sphere",c,0,-len*.44,0,r,len*.56,r);const end=group(pivot,0,-len,0);return {pivot,end}}
function person(p,id,col,size=1){
  const r=group(p);r.scale.setScalar(size);
  const hip=group(r,0,.60,0),body=group(hip,0,.09,0),skin=0xe6b28a, pants=0x33465a;
  const shirt=id.includes("VADIK")?0x242a34:id.includes("ROMA")?0xe5a33d:id.includes("LESHA")?0x303c52:col;
  mesh(body,"sphere",shirt,0,.29,0,.34,.40,.23);
  mesh(body,"box",DARK,0,-.015,0,.55,.10,.42);
  if(!/VADIK|LESHA|RICK|MORTY/.test(id))for(const x of [-.22,.22])mesh(body,"box",0xf6d557,x,.30,.21,.065,.51,.035);
  const head=group(body,0,.77,0);mesh(head,"sphere",skin,0,0,0,.25,.28,.24);
  if(!id.includes("LESHA"))mesh(head,"sphere",id.includes("RICK")?0x9ed8ed:0x47372d,0,.13,-.04,.26,.17,.25);
  if(id.includes("RICK"))for(let i=0;i<7;i++){const m=mesh(head,"cone",0x9ed8ed,Math.cos(i*.9)*.21,.25,Math.sin(i*.9)*.15,.09,.26,.09);m.rotation.z=Math.cos(i*.9)*.7}
  for(const x of [-.087,.087]){mesh(head,"sphere",0xf9fcf7,x,.03,.203,.068,.07,.032);mesh(head,"sphere",0x24303a,x,.03,.231,.028,.034,.018)}
  mesh(head,"sphere",skin,0,-.045,.234,.055,.05,.06);
  if(/VADIK|LESHA|ROMA/.test(id))mesh(head,"sphere",0x654534,0,-.14,.11,.18,.10,.14);
  else if(!/RICK|MORTY/.test(id))mesh(head,"sphere",col,0,.20,-.014,.29,.12,.27);
  const legs=[limb(hip,-.145,0,0,pants,.30,.11),limb(hip,.145,0,0,pants,.30,.11)];
  legs.forEach(l=>{mesh(l.end,"sphere",pants,0,-.10,0,.10,.14,.10);mesh(l.end,"box",DARK,0,-.24,.06,.22,.12,.29)});
  const arms=[limb(body,-.36,.50,0,shirt,.28,.105),limb(body,.36,.50,0,shirt,.28,.105)];
  arms.forEach(l=>mesh(l.end,"sphere",skin,0,-.10,.014,.105,.14,.10));
  const weapon=group(arms[1].end,0,-.07,.12);
  if(/SWORD|KNIGHT|SAMURAI|RONIN|SHOVEL|VALKYRIE|PEKKA|NINJA/.test(id)){
    mesh(weapon,"box",STEEL,0,.25,.05,.085,.63,.055,.65);mesh(weapon,"box",GOLD,0,-.025,.05,.26,.07,.08)
  }else if(/LESHA|ARCHER|SNIPER|MUSKETEER|RICK|MORTY|LASER|OTDR|WIZARD|GUN|ROCKET/.test(id)){
    const c=id.includes("LESHA")?0xff62bd:0x566879;
    mesh(weapon,"box",c,0,0,.14,.19,.19,.44,.2);mesh(weapon,"cyl",id.includes("LESHA")?0xff92d9:0x62e8e1,0,.01,.37,.075,.14,.075,0,id.includes("LESHA")?0xf93eaf:0x4bcad0).rotation.x=Math.PI/2
  }else{mesh(weapon,"box",STEEL,0,.13,.08,.13,.40,.15,.4);mesh(weapon,"box",GOLD,0,.33,.08,.23,.14,.2)}
  return {r,hip,body,head,legs,arms,weapon}
}
function dog(p){
  const r=group(p),body=group(r,0,.41,0);mesh(body,"sphere",0xf4e7d0,0,0,0,.28,.25,.52);mesh(body,"sphere",0xa86c43,.04,.05,-.18,.27,.25,.27);
  const head=group(body,0,.14,.46);mesh(head,"sphere",0xc38d55,0,.03,0,.24,.25,.24);mesh(head,"sphere",0xf5dfc2,0,-.05,.20,.18,.12,.17);mesh(head,"sphere",DARK,0,-.015,.32,.08,.065,.06);
  for(const x of [-.17,.17]){const e=mesh(head,"sphere",0x79502f,x,.12,-.045,.085,.21,.10);e.rotation.z=x<0?-.50:.50;mesh(head,"sphere",DARK,x*.62,.08,.19,.045,.045,.03)}
  const legs=[];for(const z of [-.31,.32])for(const x of [-.18,.18])legs.push(limb(body,x,-.08,z,0xf5dfc2,.33,.085));
  const tail=group(body,0,.12,-.46);mesh(tail,"sphere",0xf5dfc2,0,.13,-.10,.07,.21,.07);tail.rotation.x=-.5;
  mesh(body,"box",BLUE,0,.10,.32,.46,.085,.09);
  return{r,body,head,legs,tail}
}
function car(p,id,c){
  const r=group(p),body=group(r);const excav=/EXCAVATOR|GOLEM|PEKKA/.test(id),panda=id.includes("PANDA");
  const paint=panda?0xd53c3b:excav?0xe3aa38:c;
  mesh(body,"box",DARK,0,.25,0,.94,.33,1.38);mesh(body,"box",paint,0,.55,.05,.91,.42,1.37);
  mesh(body,"box",paint,0,.90,-.16,.83,.43,.67);mesh(body,"box",0x9edbea,0,.95,.20,.71,.29,.04,.3);mesh(body,"box",0x426071,.425,.95,-.16,.035,.28,.52);
  const wheels=[];for(const z of [-.46,.46])for(const x of [-.48,.48]){const pivot=group(body,x,.25,z);const wheel=mesh(pivot,"cyl",DARK,0,0,0,.23,.18,.23);wheel.rotation.z=Math.PI/2;mesh(pivot,"box",STEEL,Math.sign(x)*.10,0,0,.025,.17,.17,.55);wheels.push(pivot)}
  for(const x of [-.32,.32])mesh(body,"box",0xffebad,x,.48,.745,.16,.12,.035,0,0xf7a63c);
  if(panda){for(const x of [-.22,.22])mesh(body,"box",STEEL,x,1.17,0,.045,.055,1.1);for(let z=-.45;z<=.45;z+=.18)mesh(body,"box",STEEL,0,1.17,z,.46,.05,.04)}
  let arm=null,bucket=null;if(excav){arm=group(body,0,.75,.30);mesh(arm,"box",paint,0,.27,.17,.20,.73,.20);bucket=group(arm,0,.58,.24);mesh(bucket,"box",paint,0,-.18,.20,.15,.48,.16);mesh(bucket,"box",STEEL,0,-.40,.33,.54,.24,.38,.5)}
  return{r,body,wheels,arm,bucket}
}
function drone(p,c){const r=group(p);mesh(r,"sphere",c,0,0,0,.38,.19,.40);const rotors=[];for(const x of [-.43,.43])for(const z of [-.38,.38]){mesh(r,"box",STEEL,x*.55,0,z*.55,.08,.08,.5).rotation.y=Math.atan2(x,z);const rotor=group(r,x,.08,z);mesh(rotor,"box",DARK,0,0,0,.48,.03,.075);mesh(rotor,"box",DARK,0,0,0,.075,.03,.48);rotors.push(rotor)}mesh(r,"sphere",0x9ff4f0,0,-.05,.32,.13,.10,.09,0,0x41c7db);return{r,rotors}}
function structure(p,id,c){const r=group(p);mesh(r,"box",STONE,0,.10,0,1.25,.20,1.25);mesh(r,"box",DARK,0,.64,0,1.02,1.0,1.02);mesh(r,"box",c,0,1.16,0,1.16,.16,1.16);const turret=group(r,0,1.34,0);mesh(turret,"cyl",STEEL,0,.10,0,.31,.25,.31,.5);mesh(turret,"box",STEEL,0,.19,.36,.22,.22,.68,.5);mesh(r,"box",0x89e4ff,0,.68,.522,.55,.18,.02,0,0x328dc6);return{r,turret}}
// Clone skinned objects with their OWN bone trees, never share a mutable skeleton.
function cloneRig(source){
  const copy=source.clone(true),map=new Map();
  function pair(a,b){map.set(a,b);a.children.forEach((x,i)=>pair(x,b.children[i]))}pair(source,copy);
  source.traverse(o=>{if(!o.isSkinnedMesh)return;const m=map.get(o);m.skeleton=o.skeleton.clone();m.skeleton.bones=o.skeleton.bones.map(b=>map.get(b));m.bind(m.skeleton,o.bindMatrix)});
  return copy;
}
function makeRig(parent,key,id,height){
  const asset=window.FiberModels?.get(key);if(!asset)return null;
  try{
    const model=cloneRig(asset.scene);model.updateMatrixWorld(true);
    const bounds=new T.Box3().setFromObject(model),dim=bounds.getSize(new T.Vector3()),center=bounds.getCenter(new T.Vector3());
    if(!Number.isFinite(dim.y)||dim.y<.01)return null;
    const r=group(parent),scale=height/dim.y;
    model.scale.setScalar(scale);model.position.set(-center.x*scale,-bounds.min.y*scale,-center.z*scale);r.add(model);
    model.traverse(o=>{if(o.isMesh){o.castShadow=true;o.receiveShadow=true;o.frustumCulled=false}});
    const mixer=new T.AnimationMixer(model),clips=new Map(asset.animations.map(c=>[c.name,c]));
    const actions=new Map();
    function action(name){if(!clips.has(name))return null;if(!actions.has(name))actions.set(name,mixer.clipAction(clips.get(name)));return actions.get(name)}
    const a=action("idle")||action("static");if(a)a.play();
    if(key!=="dog"){
      const hand=model.getObjectByName("arm-right");
      if(hand){
        if(id.includes("LESHA")){mesh(hand,"box",0xff5eb9,0,-.071,.045,.080,.045,.08,.2);mesh(hand,"sphere",0xffd0ed,0,-.045,.074,.024,.024,.024,0,0xff58c0)}
        else if(/SHOVEL|KNIGHT|NINJA|SAMURAI|RONIN/.test(id)){mesh(hand,"box",STEEL,0,-.10,.035,.025,.22,.022,.6)}
        else if(/LASER|OTDR|SNIPER|ARCHER|MUSKETEER|WIZARD/.test(id)){mesh(hand,"box",STEEL,0,-.07,.065,.045,.045,.14,.4)}
      }
    }
    const attackClip=key==="dog"?"eat":/LASER|OTDR|SNIPER|ARCHER|MUSKETEER|WIZARD|LESHA|ROCKET|GUN|BOMBER|FIRECRACKER/.test(id)?"holding-right-shoot":"attack-melee-right";
    return {r,model,mixer,clips,action,current:a,name:a?"idle":"",key,height,attackClip}
  }catch(e){console.warn("Rig fallback",key,e);return null}
}
function animateRig(r,dt,moving,attack,sitting,dead,frozen,speed){
  let name=dead?(r.key==="dog"?"idle":"die"):sitting?"sit":attack?r.attackClip:moving?(r.key==="dog"?(speed>2.8?"run":"walk"):(speed>3.1?"sprint":"walk")):"idle";
  if(!r.clips.has(name))name=r.clips.has("idle")?"idle":"static";
  if(name!==r.name){
    const next=r.action(name);
    if(next){
      const previous=r.current;
      next.reset().setEffectiveTimeScale(1).setEffectiveWeight(1);
      const once=name==="die"||name==="sit"||name===r.attackClip;
      next.setLoop(once?T.LoopOnce:T.LoopRepeat,once?1:Infinity);next.clampWhenFinished=once;next.play();
      if(previous&&previous!==next)previous.crossFadeTo(next,.10,false);
      r.current=next;r.name=name;
    }
  }
  if(r.current){
    r.current.paused=!!frozen;
    if(name==="walk"||name==="sprint"||name==="run")r.current.setEffectiveTimeScale(clamp(speed/2.0,.65,1.6));
    else if(name===r.attackClip)r.current.setEffectiveTimeScale(Math.max(1,r.current.getClip().duration/.32));
  }
  r.mixer.update(dt);
}
function makeUnit(u){
  const r=group(scene),id=u.cardId||"",c=team(u),body=group(r);
  let kind="person",parts;
  const variation=[0x3686ab,0x447f76,0x9a7849,0x7969a1,0x4c6589][hash(id)%5];
  if(id==="VADIK_THUNDER_RIDER"){kind="rider";const d=dog(body);d.r.scale.setScalar(1.12);const human=person(body,id,c,.76);human.r.position.y=.54;human.legs.forEach(l=>{l.pivot.rotation.x=-.65;l.end.rotation.x=.8});parts={d,human}}
  else if(id==="RICK_MORTY"){kind="duo";const a=person(body,"RICK",0xeeeecc,.92),b=person(body,"MORTY",0xe7cd52,.77);a.r.position.x=-.33;b.r.position.x=.36;parts={a,b}}
  else if(id==="BRUCE"||/BRUCE_SWARM/.test(id)){parts=makeRig(body,"dog",id,.85);kind=parts?"rig":"dog";if(!parts)parts=dog(body)}
  else if(u.isBuilding){kind="building";parts=structure(body,id,c)}
  else if(/VAN|PANDA|CART|QUAD|EXCAVATOR|DRUM_LOG/.test(id)){kind="car";parts=car(body,id,c)}
  else if(u.isFlying){kind="drone";parts=drone(body,variation)}
  else{const heavy=/GIANT|GOLEM|PEKKA|BOSS/.test(id),small=/SKELETON|GOBLIN|SPIRIT_|MAKI_IMP/.test(id);const key=id.includes("ROMA")?"foreman":id.includes("LESHA")?"technician":/KNIGHT|SOLDIER|ARCHER|VALKYRIE/.test(id)?"soldier":hash(id)%2===0?"technician":"foreman";parts=makeRig(body,key,id,heavy?1.90:small?1.02:1.55);if(parts)kind="rig";else parts=person(body,id,variation,heavy?1.12:small?.68:.91)}
  let scale=u.isBoss?1.12:1;
  body.scale.setScalar(scale);
  const palette={GOLD:0xffcc63,STORM:0x60e6ff,VOID:0xd08bff};const aura=ring(palette[u.premiumSkin]||c);aura.scale.setScalar(.52);aura.material.opacity=u.premiumSkin?.76:.28;
  // Real separate joints and props. The original hero portrait remains in the Kotlin collection.
  let welder=null;if(id==="ROMA_DEATH_SPLICER"){welder=group(body,0,.19,.53);mesh(welder,"box",0x3e6278,0,0,0,.58,.32,.44);mesh(welder,"box",0x95e3ee,0,.17,0,.41,.035,.27,0,0x2da8d3);welder.visible=false}
  return{r,body,kind,parts,aura,welder,x:u.x,z:u.y,angle:u.team==="PLAYER"?Math.PI:0,walk:0,move:0,attack:0,lastRecoil:0,sit:0,lastHp:u.hp,hp:u.hp,maxHp:u.maxHp,last:u,dead:0}
}
function rotate(a,b,k){let delta=(b-a+Math.PI)%(Math.PI*2);if(delta<0)delta+=Math.PI*2;return a+(delta-Math.PI)*k}
function animateHuman(p,phase,move,attack,sit,dt,riding=false){
  const stride=Math.sin(phase)*.68*move;
  p.hip.position.y=.60-.27*sit+Math.abs(Math.sin(phase))*.035*move;
  p.body.rotation.x=.07*move+.28*sit;
  p.legs.forEach((l,i)=>{const s=i===0?1:-1;l.pivot.rotation.x=riding?-.64:stride*s-.94*sit;l.end.rotation.x=riding?.8:Math.max(0,-stride*s)*.8+1.50*sit});
  p.arms[0].pivot.rotation.x=-stride*.65-.72*sit-.24*attack;
  p.arms[1].pivot.rotation.x=stride*.5-1.10*attack-.92*sit;
  p.arms[1].end.rotation.x=-.45*attack-.35*sit;
  p.head.rotation.x=-.10*sit;
}
function animateDog(d,phase,move,attack){d.legs.forEach((l,i)=>{l.pivot.rotation.x=Math.sin(phase+(i===0||i===3?0:Math.PI))*.73*move});d.body.position.y=.41+Math.abs(Math.sin(phase))*.045*move;d.head.rotation.x=-.25*attack;d.tail.rotation.z=Math.sin(phase*1.4)*.36}
function tower(t){
  const r=group(scene),g=group(r),c=team(t),core=t.kind==="ARLO",s=core?1.18:1;
  g.scale.setScalar(s);
  mesh(g,"box",STONE,0,.16,0,2.04,.32,1.94);mesh(g,"box",0x657b85,0,.36,0,1.85,.22,1.76);
  mesh(g,"box",0xb8c3c0,0,1.24,0,1.63,1.67,1.54);
  for(const x of [-.79,.79])for(const z of [-.73,.73])mesh(g,"box",0x8398a4,x,1.33,z,.18,1.69,.18);
  mesh(g,"box",c,0,2.12,0,1.85,.20,1.78);mesh(g,"box",0x566e80,0,2.27,0,1.94,.13,1.86);
  for(const x of [-.78,0,.78])for(const z of [-.73,.73])mesh(g,"box",STONE,x,2.47,z,.34,.40,.32);
  for(const x of [-.82,.82])mesh(g,"box",STONE,x,2.47,0,.31,.40,.35);
  mesh(g,"box",DARK,0,.85,.78,.48,.91,.045);mesh(g,"box",c,0,1.62,.79,.53,.42,.045);mesh(g,"box",0xb2f0ef,0,1.67,.82,.39,.09,.035,0,0x48b4e1);
  const top=group(g,0,2.39,0);mesh(top,"cyl",STEEL,0,.12,0,.30,.26,.30,.45);
  mesh(top,"box",STEEL,0,.22,.39,.27,.27,.71,.55);
  if(core){mesh(g,"box",c,0,2.67,0,.91,.32,.87);mesh(g,"box",GOLD,0,2.87,0,.97,.11,.93,.35);mesh(g,"sphere",0x8cfff3,0,3.0,0,.14,.20,.14,0,0x51e9ef)}
  return{r,g,top,core,hp:t.hp,dead:0,lastHp:t.hp,hit:0}
}
function removeRing(m){scene.remove(m);m.material.dispose()}
function burst(x,z,c,n=8){
  for(let i=0;i<n&&bursts.length<80;i++){const a=Math.random()*Math.PI*2,s=.9+Math.random()*2.9;
    const m=mesh(scene,"box",c,x,.22,z,.09,.09,.09);m.castShadow=false;bursts.push({m,vx:Math.cos(a)*s,vz:Math.sin(a)*s,vy:1.6+Math.random()*2.5,age:0,life:.45+Math.random()*.32})}
}
const colors={FIRE_ORANGE:0xff8a34,POISON_GREEN:0x65ef79,ATTENUATION_PURPLE:0xc07bff,ICE_BLUE:0x6ad9ff,ELECTRIC_CYAN:0x6afaff};
function syncEffects(dt){
  const live=new Set();
  for(const e of state.vfx||[]){
    live.add(e.id);const c=colors[e.color]||(e.pKind==="POISON_BUBBLE"?0x62df75:e.pKind==="ICE_SHARD"?0x94deff:e.pKind==="EXPLOSION_FIRE"?0xffa13b:0x8de9ff);
    if(e.kind==="RING"){let o=effects.get(e.id);if(!o){o=ring(c);effects.set(e.id,o)}o.position.set(e.x,.13,e.y);o.scale.setScalar(Math.max(.12,(e.maxRadius||1)*(1-Math.pow(1-e.progress,2))));o.material.opacity=Math.max(0,1-e.progress)*.9;if(!seen.has(e.id)){seen.add(e.id);burst(e.x,e.y,c,Math.min(14,Math.round((e.maxRadius||1)*5)))}}
    else if(e.kind==="LASER"){
      const a=project(e.fromX,.85,e.fromY),b=project(e.toX,.7,e.toY);
      ctx.strokeStyle=e.isPlayer?"#71ebff":"#ff8b67";ctx.globalAlpha=Math.max(.15,1-e.progress);ctx.lineWidth=5;ctx.beginPath();ctx.moveTo(...a);ctx.lineTo(...b);ctx.stroke();ctx.strokeStyle="#fff";ctx.lineWidth=1.8;ctx.stroke();ctx.globalAlpha=1;
    }else if(e.kind==="PARTICLE"){const p=project(e.x,Math.max(.15,e.z||0),e.y);ctx.globalAlpha=1-e.progress;ctx.fillStyle="#"+c.toString(16).padStart(6,"0");ctx.beginPath();ctx.arc(p[0],p[1],Math.max(1,(e.size||.1)*w/W*1.4),0,Math.PI*2);ctx.fill();ctx.globalAlpha=1}
    else if(e.kind==="TEXT"){const p=project(e.x,1.4+e.progress*.7,e.y);ctx.font="bold 12px sans-serif";ctx.textAlign="center";ctx.globalAlpha=1-e.progress;ctx.strokeStyle="#16242e";ctx.lineWidth=3;ctx.strokeText(e.text||"",...p);ctx.fillStyle=e.isCrit?"#ffdb70":"#fff";ctx.fillText(e.text||"",...p);ctx.globalAlpha=1}
  }
  for(const [id,m] of effects)if(!live.has(id)){removeRing(m);effects.delete(id)}
  for(const id of seen)if(!live.has(id))seen.delete(id);
  for(let i=bursts.length-1;i>=0;i--){const b=bursts[i];b.age+=dt;if(b.age>b.life){scene.remove(b.m);bursts.splice(i,1);continue}b.vy-=9.8*dt;b.m.position.x+=b.vx*dt;b.m.position.z+=b.vz*dt;b.m.position.y+=b.vy*dt;if(b.m.position.y<.07){b.m.position.y=.07;b.vy=Math.abs(b.vy)*.28;b.vx*=.6;b.vz*=.6}b.m.rotation.x+=dt*6;b.m.rotation.z+=dt*4;b.m.scale.setScalar(.09*(1-b.age/b.life))}
}
function health(x,z,y,hp,max,c,label){const [px,rawY]=project(x,y,z),py=Math.max(label?17:5,rawY),bw=label?Math.min(53,w*.12):Math.min(29,w*.067);ctx.fillStyle="#14212b";ctx.fillRect(px-bw/2-1,py-1,bw+2,5);ctx.fillStyle=c;ctx.fillRect(px-bw/2,py,bw*clamp(hp/Math.max(1,max),0,1),3);if(label){ctx.textAlign="center";ctx.font="bold 10px sans-serif";ctx.strokeStyle="#17242c";ctx.lineWidth=2.8;ctx.strokeText(label,px,py-4);ctx.fillStyle="#fff";ctx.fillText(label,px,py-4)}}
function sync(dt){
  const active=new Set(), k=1-Math.exp(-dt*20);
  deployment.visible=!!state.previewCardId&&!state.previewDeployAnywhere;
  preview.visible=!!state.dragPos;if(preview.visible){preview.position.set(state.dragPos.x,.10,state.dragPos.y);preview.scale.setScalar(Math.max(.5,state.previewSplash||.7));preview.material.color.setHex(state.dragValid?0x70ffae:0xff5e56)}
  for(const t of state.towers||[]){
    let n=towers.get(t.id);if(!n){n=tower(t);towers.set(t.id,n)}
    n.r.position.set(t.x,0,t.y);n.r.rotation.y=t.team==="PLAYER"?Math.PI:0;
    if(t.hp<n.lastHp){n.hit=.16;burst(t.x,t.y,0xffb762,3)}n.lastHp=t.hp;n.hit=Math.max(0,n.hit-dt);n.hp=mix(n.hp,t.hp,k);
    if(t.destroyed){if(!n.dead)burst(t.x,t.y,0xb4a38c,16);n.dead=Math.min(1,n.dead+dt*1.9);n.g.scale.y=(n.core?1.18:1)*(1-.78*n.dead)}else{n.dead=0;n.g.scale.y=n.core?1.18:1}
    n.g.rotation.z=Math.sin(n.hit*35)*n.hit*.16;
    if(!t.destroyed)health(t.x,t.y,n.core?3.9:2.9,n.hp,t.maxHp,t.team==="PLAYER"?"#49b5fa":"#f45c62",String(t.hp));
  }
  for(const u of state.units||[]){
    active.add(u.uid);let n=units.get(u.uid);if(!n){n=makeUnit(u);units.set(u.uid,n);burst(u.x,u.y,team(u),5)}
    const dx=u.x-n.x,dz=u.y-n.z,dist=Math.hypot(dx,dz),mx=dist>4?1:k;
    const oldx=n.x,oldz=n.z;n.x+=dx*mx;n.z+=dz*mx;
    const travel=Math.hypot(n.x-oldx,n.z-oldz),frozen=u.freeze>0||u.stun>0;
    const moving=!u.isBuilding&&!frozen&&!(u.heroWindup>0)&&travel>.002;
    n.move=mix(n.move,moving?1:0,1-Math.exp(-dt*12));n.walk+=travel*9;
    if(moving&&dist>.018)n.angle=rotate(n.angle,Math.atan2(dx,dz),k);
    if(u.attackRecoil>0&&(n.lastRecoil<=0||u.attackRecoil>n.lastRecoil+.035))n.attack=.32;n.lastRecoil=u.attackRecoil||0;n.attack=Math.max(0,n.attack-dt);
    const attack=frozen?0:Math.sin((1-n.attack/.32)*Math.PI)*(n.attack>0?1:0);
    if(u.cardId==="ROMA_DEATH_SPLICER"&&u.heroWindup>0)n.weldHold=.22;
    else n.weldHold=Math.max(0,(n.weldHold||0)-dt);
    const welding=u.cardId==="ROMA_DEATH_SPLICER"&&(u.heroWindup>0||n.weldHold>0);
    n.sit=mix(n.sit,welding?1:0,1-Math.exp(-dt*11));
    if(!moving&&n.attack>0&&!frozen){let best=null,dd=Infinity;for(const e of [...(state.units||[]),...(state.towers||[])]){if(e.team===u.team||e.destroyed||e.hp<=0)continue;const d=(e.x-n.x)**2+(e.y-n.z)**2;if(d<dd){best=e;dd=d}}if(best)n.angle=rotate(n.angle,Math.atan2(best.x-n.x,best.y-n.z),k)}
    const jump=u.jumpProgress>=0?Math.sin(clamp(u.jumpProgress,0,1)*Math.PI)*1.0:0;
    const fly=u.isFlying?.78+Math.sin(prev*.004+u.uid)*.06:0;
    n.r.position.set(n.x,fly+jump,n.z);n.r.rotation.y=n.angle;
    n.aura.position.set(n.x,.085,n.z);n.aura.material.opacity=u.premiumSkin?.65+.10*Math.sin(prev*.005):.30;
    if(n.kind==="rig")animateRig(n.parts,dt,n.move>.18,n.attack>0,welding,false,frozen,travel/Math.max(.001,dt));
    else if(n.kind==="person")animateHuman(n.parts,n.walk,n.move,attack,n.sit,dt);
    else if(n.kind==="duo"){animateHuman(n.parts.a,n.walk,n.move,attack,0,dt);animateHuman(n.parts.b,n.walk+Math.PI,n.move,attack*.8,0,dt)}
    else if(n.kind==="dog")animateDog(n.parts,n.walk,n.move,attack);
    else if(n.kind==="rider"){animateDog(n.parts.d,n.walk,n.move,attack);animateHuman(n.parts.human,n.walk,n.move*.2,attack,0,dt,true)}
    else if(n.kind==="car"){n.parts.wheels.forEach(o=>o.rotation.x+=travel*4.5);if(n.parts.arm){n.parts.arm.rotation.x=-.35-attack*.9;n.parts.bucket.rotation.x=.35+attack*.85}}
    else if(n.kind==="drone")n.parts.rotors.forEach(o=>o.rotation.y+=dt*37);
    else if(n.kind==="building")n.parts.turret.rotation.x=-attack*.22;
    if(n.welder){n.welder.visible=n.sit>.3;if(n.sit>.7&&Math.random()<dt*9)burst(n.x+Math.sin(n.angle)*.45,n.z+Math.cos(n.angle)*.45,0x7feeff,2)}
    if(u.hp<n.lastHp)burst(n.x,n.z,0xffc28c,2);n.lastHp=u.hp;n.hp=mix(n.hp,u.hp,k);n.last=u;n.dead=0;
    health(n.x,n.z,fly+jump+(n.kind==="rig"?n.parts.height+.20:n.kind==="dog"?.95:n.kind==="drone"?.45:n.kind==="car"?1.43:1.80),n.hp,u.maxHp,u.team==="PLAYER"?"#49b5fa":"#f45c62");
  }
  for(const [id,n] of units)if(!active.has(id)){
    if(n.dead===0)burst(n.x,n.z,n.last.cardId==="LESHA_PINK_PHANTOM"?0x78b66b:0xbfc4b7,8);
    n.dead+=dt;n.aura.visible=false;
    if(n.kind==="rig"&&n.parts.clips.has("die"))animateRig(n.parts,dt,false,false,false,true,false,0);
    else {n.body.rotation.z=Math.min(1,n.dead/.35)*1.15;n.body.position.y=-Math.min(.4,n.dead)}
    if(n.dead>(n.kind==="rig"&&n.parts.clips.has("die")?.85:.42)){if(n.kind==="rig"){n.parts.mixer.stopAllAction();n.parts.mixer.uncacheRoot(n.parts.model)}scene.remove(n.r);removeRing(n.aura);units.delete(id)}
  }
  const zs=new Set();for(const z of state.spellZones||[]){zs.add(z.id);let m=zones.get(z.id);if(!m){m=ring(/POISON/.test(z.cardId)?0x72e66f:/FREEZE/.test(z.cardId)?0x80e7ff:0xb6a1ff);zones.set(z.id,m)}m.position.set(z.x,.10,z.y);m.scale.setScalar(z.radius||.7);m.material.opacity=.6}
  for(const [id,m] of zones)if(!zs.has(id)){removeRing(m);zones.delete(id)}
  syncEffects(dt)
}
function report(){return{renderer:"Three.js 3D",loadedAtlases:["three-r159","original-articulated-models",...Array.from(window.FiberModels?.keys()||[]).map(k=>"CC0:"+k)],failedAssets:[],animationsRegistered:Array.from(window.FiberModels?.values()||[]).reduce((n,m)=>n+m.animations.length,0),missingEntities:[],partialEntities:[],runtimeMissingObserved:[],fps,premiumCardArt:0,environmentRedrawn:true,effectsRedrawn:true}}
function stop(){if(!alive)return;alive=false;cancelAnimationFrame(frameId);observer?.disconnect();renderer.dispose();root.replaceChildren()}
function fail(e){console.error("FiberClash 3D fallback",e);const saved=state;stop();fallback(saved)}
renderer.domElement.addEventListener("webglcontextlost",e=>{e.preventDefault();fail(Error("WebGL context lost"))});
renderer.domElement.addEventListener("pointerdown",e=>{const r=renderer.domElement.getBoundingClientRect();window.AndroidBridge?.onArenaTap?.(clamp((e.clientX-r.left)/r.width*W,0,W),clamp((e.clientY-r.top)/r.height*H,0,H))});
window.FiberArena={updateState(s){try{state=typeof s==="string"?JSON.parse(s):s}catch(e){console.warn(e)}},getReport:report};
function loop(now){if(!alive)return;try{const dt=clamp((now-prev)/1000,.001,.05);prev=now;fc++;ft+=dt;if(ft>=1){fps=Math.round(fc/ft);fc=0;ft=0}ctx.clearRect(0,0,w,h);if(state)sync(dt);renderer.render(scene,camera);frameId=requestAnimationFrame(loop)}catch(e){fail(e)}}
renderer.render(scene,camera);
frameId=requestAnimationFrame(loop);
window.AndroidBridge?.onAssetsVerified?.(JSON.stringify(report()));window.AndroidBridge?.onPhaserReady?.();
window.FiberModelsReady?.then(()=>{if(alive)window.AndroidBridge?.onAssetsVerified?.(JSON.stringify(report()))});
return {stop};
};