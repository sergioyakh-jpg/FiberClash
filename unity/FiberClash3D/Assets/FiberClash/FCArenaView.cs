using System;
using System.Collections.Generic;
using System.Linq;
using UnityEngine;
using UnityEngine.Animations;
using UnityEngine.Playables;
using UnityEngine.Rendering;
using Object=UnityEngine.Object;

namespace FiberClash.Native
{
    // Native Unity scene, independent of the legacy WebView.
    public sealed class ArenaView : IDisposable
    {
        public readonly GameObject Root;
        public readonly Camera Camera;
        readonly Transform units,fx;
        readonly Dictionary<int,ActorView> views=new Dictionary<int,ActorView>();
        readonly Dictionary<FieldEffect,GameObject> effects=new Dictionary<FieldEffect,GameObject>();
        sealed class Debris {public GameObject obj;public Vector3 velocity;public float remaining;}
        readonly List<Debris> debris=new List<Debris>();
        readonly Dictionary<string,Material> materials=new Dictionary<string,Material>();
        readonly Dictionary<string,GameObject> models=new Dictionary<string,GameObject>();
        readonly Dictionary<string,AnimationClip[]> clips=new Dictionary<string,AnimationClip[]>();
        readonly Color blue=new Color(.12f,.58f,.95f),red=new Color(.94f,.22f,.24f);
        readonly Color stone=new Color(.50f,.60f,.64f),steel=new Color(.27f,.38f,.46f),gold=new Color(.97f,.66f,.18f);
        readonly Color dark=new Color(.075f,.13f,.19f);
        GameObject preview;Material previewMaterial;
        public ArenaView()
        {
            Root=new GameObject("FiberClash Native Arena");
            foreach(var c in Object.FindObjectsByType<Camera>(FindObjectsSortMode.None))c.enabled=false;
            foreach(var l in Object.FindObjectsByType<Light>(FindObjectsSortMode.None))l.enabled=false;
            var cam=new GameObject("FC camera");cam.transform.SetParent(Root.transform);Camera=cam.AddComponent<Camera>();
            Camera.orthographic=true;Camera.orthographicSize=13.1f;Camera.nearClipPlane=.1f;Camera.farClipPlane=100;Camera.clearFlags=CameraClearFlags.SolidColor;
            Camera.backgroundColor=new Color(.025f,.055f,.095f);Camera.transform.position=new Vector3(0,35,-24);Camera.transform.LookAt(new Vector3(0,0,0));
            Camera.allowHDR=true;Camera.allowMSAA=true;
            cam.AddComponent<AudioListener>();
            foreach(var listener in Object.FindObjectsByType<AudioListener>(FindObjectsSortMode.None))if(listener.gameObject!=cam)listener.enabled=false;
            var sun=new GameObject("Arena sunlight");sun.transform.SetParent(Root.transform);var light=sun.AddComponent<Light>();light.type=LightType.Directional;light.color=new Color(1,.93f,.79f);light.intensity=2.1f;light.shadows=LightShadows.Soft;light.shadowStrength=.72f;sun.transform.rotation=Quaternion.Euler(43,-31,0);
            RenderSettings.ambientMode=AmbientMode.Flat;RenderSettings.ambientLight=new Color(.48f,.55f,.68f);
            var fill=new GameObject("Cool arena rim light");fill.transform.SetParent(Root.transform);fill.transform.rotation=Quaternion.Euler(28,145,0);var rim=fill.AddComponent<Light>();rim.type=LightType.Directional;rim.color=new Color(.32f,.65f,1);rim.intensity=.65f;rim.shadows=LightShadows.None;
            units=new GameObject("Fighters").transform;units.SetParent(Root.transform);
            fx=new GameObject("VFX").transform;fx.SetParent(Root.transform);
            foreach(string k in new[]{"technician","foreman","soldier","dog","hatchback","van","excavator","tree","banner","statue","column"}){
                models[k]=Resources.Load<GameObject>("FiberClash/Models/"+k);
                clips[k]=Resources.LoadAll<AnimationClip>("FiberClash/Models/"+k);
            }
            var customBruce=Resources.Load<GameObject>("FiberClash/Models/bruce_custom");
            if(customBruce!=null){models["dog"]=customBruce;clips["dog"]=Resources.LoadAll<AnimationClip>("FiberClash/Models/bruce_custom");}
            foreach(string k in new[]{"vadik","roma_death_splicer","lesha_pink_phantom","vadik_crimson_panda","vadik_thunder_rider","portal_duo"}){
                models[k]=Resources.Load<GameObject>("FiberClash/Models/"+k);clips[k]=Resources.LoadAll<AnimationClip>("FiberClash/Models/"+k);
            }
            BuildBoard();
            QualitySettings.antiAliasing=4;
        }
        GameObject showcaseRoot; Transform showcaseTurn; RigMotion showcaseRig; Camera showcaseCamera; RenderTexture showcaseTexture; float showcaseAge;
        public RenderTexture OpenShowcase(string id)
        {
            CloseShowcase();
            string key=id=="BRUCE"?"dog":id.ToLowerInvariant();
            if(id=="VADIK_THUNDER_RIDER"&&!HasModel(key)&&HasModel("vadik"))key="vadik";
            if(id!="BRUCE"&&!models.ContainsKey(key)){models[key]=Resources.Load<GameObject>("FiberClash/Models/"+key);clips[key]=Resources.LoadAll<AnimationClip>("FiberClash/Models/"+key);}
            if(!models.TryGetValue(key,out var prefab)||prefab==null)return null;
            showcaseRoot=new GameObject("Hero showroom");showcaseRoot.transform.SetParent(Root.transform,false);showcaseRoot.transform.localPosition=new Vector3(0,0,500);
            showcaseTurn=Pivot(showcaseRoot.transform,"Turntable",new Vector3(0,.35f,0));
            Cylinder(showcaseRoot.transform,new Color(.19f,.12f,.34f),0,.12f,0,2.7f,.24f,2.7f,.4f);
            Cylinder(showcaseRoot.transform,gold,0,.26f,0,2.45f,.055f,2.45f,.65f);
            Cylinder(showcaseRoot.transform,new Color(.20f,.24f,.45f),0,.30f,0,2.35f,.07f,2.35f,.2f);
            showcaseRig=Rig(showcaseTurn,key,key=="dog"?1.5f:2.1f,Vector3.zero);
            if(showcaseRig==null){CloseShowcase();return null;}
            var c=new GameObject("Showroom camera");c.transform.SetParent(showcaseRoot.transform,false);showcaseCamera=c.AddComponent<Camera>();showcaseCamera.transform.localPosition=new Vector3(0,2.0f,-6.2f);showcaseCamera.transform.LookAt(showcaseRoot.transform.position+Vector3.up*1.35f);
            showcaseCamera.orthographic=true;showcaseCamera.orthographicSize=1.8f;showcaseCamera.nearClipPlane=.1f;showcaseCamera.farClipPlane=18;showcaseCamera.clearFlags=CameraClearFlags.SolidColor;showcaseCamera.backgroundColor=new Color(.13f,.065f,.29f);showcaseCamera.allowHDR=false;showcaseCamera.allowMSAA=false;
            showcaseTexture=new RenderTexture(640,640,24,RenderTextureFormat.ARGB32);showcaseTexture.name="Fiber Clash showroom";showcaseTexture.Create();showcaseCamera.targetTexture=showcaseTexture;showcaseCamera.aspect=1;
            var fill=new GameObject("Showroom purple light");fill.transform.SetParent(showcaseRoot.transform,false);fill.transform.localPosition=new Vector3(-2,3,-2);var l=fill.AddComponent<Light>();l.type=LightType.Point;l.color=new Color(.65f,.35f,1);l.range=7;l.intensity=2;
            showcaseAge=0;return showcaseTexture;
        }
        public void TickShowcase(float dt)
        {
            if(showcaseTurn==null)return;showcaseAge+=dt;showcaseTurn.localRotation=Quaternion.Euler(0,180+Mathf.Sin(showcaseAge*.6f)*22,0);showcaseRig?.Tick("idle",1,dt);
        }
        public void CloseShowcase()
        {
            if(showcaseCamera!=null){showcaseCamera.enabled=false;showcaseCamera.targetTexture=null;showcaseCamera=null;}
            showcaseRig?.Dispose();showcaseRig=null;showcaseTurn=null;
            if(showcaseRoot!=null){showcaseRoot.SetActive(false);Object.Destroy(showcaseRoot);showcaseRoot=null;}
            if(showcaseTexture!=null){showcaseTexture.Release();Object.Destroy(showcaseTexture);showcaseTexture=null;}
        }
        public Color Team(int team)=>team==0?blue:red;
        public static Vector3 World(Vector2 point,float elevation=0)=>new Vector3(point.x-9,elevation,15-point.y);
        public Vector2 BoardPoint(Vector2 screen)
        {
            Ray r=Camera.ScreenPointToRay(screen);var plane=new Plane(Vector3.up,Vector3.zero);
            return plane.Raycast(r,out float d)?new Vector2(r.GetPoint(d).x+9,15-r.GetPoint(d).z):new Vector2(-1,-1);
        }
        public void SetViewport(Rect rect)
        {
            Camera.rect=rect;
            float aspect=Mathf.Max(.1f,Camera.pixelWidth/(float)Mathf.Max(1,Camera.pixelHeight));
            Camera.aspect=aspect;
            Camera.orthographicSize=Mathf.Max(13.3f,9.5f/aspect);
        }
        Material Mat(Color c,float metallic=0,float emission=0)
        {
            string key=ColorUtility.ToHtmlStringRGBA(c)+":"+metallic+":"+emission;
            if(materials.TryGetValue(key,out var m))return m;
            var template=Resources.Load<Material>("FiberClash/BaseLit");
            var shader=Shader.Find("Universal Render Pipeline/Lit")??Shader.Find("Universal Render Pipeline/Unlit")??Shader.Find("Standard")??Shader.Find("Sprites/Default")??Shader.Find("UI/Default");
            if(template!=null&&template.shader!=null&&template.shader.isSupported)m=new Material(template);
            else if(shader!=null)m=new Material(shader);
            else throw new InvalidOperationException("FiberClash: no usable runtime shader. Run FiberClash/Prepare Android shaders before building.");m.color=c;if(m.HasProperty("_BaseColor"))m.SetColor("_BaseColor",c);
            if(m.HasProperty("_Metallic"))m.SetFloat("_Metallic",metallic);
            if(m.HasProperty("_Smoothness"))m.SetFloat("_Smoothness",Mathf.Lerp(.30f,.72f,metallic));
            if(emission>0&&m.HasProperty("_EmissionColor")){m.EnableKeyword("_EMISSION");m.SetColor("_EmissionColor",c*emission);}else{m.DisableKeyword("_EMISSION");if(m.HasProperty("_EmissionColor"))m.SetColor("_EmissionColor",Color.black);}
            materials.Add(key,m);return m;
        }
        GameObject Shape(Transform p,PrimitiveType type,Color c,Vector3 pos,Vector3 size,float metal=0,float emission=0)
        {
            var o=GameObject.CreatePrimitive(type);o.transform.SetParent(p,false);o.transform.localPosition=pos;o.transform.localScale=size;
            var col=o.GetComponent<Collider>();if(col!=null)Object.Destroy(col);
            var r=o.GetComponent<Renderer>();r.sharedMaterial=Mat(c,metal,emission);return o;
        }
        GameObject Box(Transform p,Color c,float x,float y,float z,float w,float h,float d,float metal=0,float em=0)=>Shape(p,PrimitiveType.Cube,c,new Vector3(x,y,z),new Vector3(w,h,d),metal,em);
        GameObject Sphere(Transform p,Color c,float x,float y,float z,float w,float h,float d,float em=0)=>Shape(p,PrimitiveType.Sphere,c,new Vector3(x,y,z),new Vector3(w,h,d),0,em);
        GameObject Cylinder(Transform p,Color c,float x,float y,float z,float w,float h,float d,float metal=0)=>Shape(p,PrimitiveType.Cylinder,c,new Vector3(x,y,z),new Vector3(w,h,d),metal);
        Transform Pivot(Transform p,string name,Vector3 pos)
        {var o=new GameObject(name).transform;o.SetParent(p,false);o.localPosition=pos;return o;}
        void BuildBoard()
        {
            var b=Pivot(Root.transform,"Landscape",Vector3.zero);
            Box(b,dark,0,-.55f,0,19.5f,.9f,31.2f);
            Box(b,new Color(.25f,.53f,.31f),0,-.15f,0,18,.3f,30);
            var grass=new[]{new Color(.31f,.58f,.33f),new Color(.35f,.62f,.35f),new Color(.30f,.56f,.30f)};
            for(int x=0;x<9;x++)for(int z=0;z<15;z++)Box(b,grass[(x+z*2)%3],x*2-8,.012f,z*2-14,1.98f,.025f,1.98f);
            foreach(float x in new[]{-4.5f,4.5f}){
                Box(b,new Color(.68f,.64f,.46f),x,.04f,0,2.4f,.045f,29.8f);
                for(int z=-13;z<=13;z+=2)Box(b,new Color(.57f,.55f,.42f),x,.065f,z,2.25f,.025f,.035f);
            }
            Box(b,new Color(.07f,.29f,.42f),0,.085f,0,18,.12f,2.55f,.2f,.15f);
            for(int i=0;i<18;i++){
                foreach(float z in new[]{-1.42f,1.42f})Box(b,stone,i-8.5f,.18f,z,.97f,.30f,.28f);
                if(i%2==0)Box(b,new Color(.15f,.60f,.73f),i-8.5f,.155f,0,1.15f,.02f,.06f,0,.7f);
            }
            foreach(float x in new[]{-4.5f,4.5f}){
                Box(b,steel,x,.22f,0,2.9f,.36f,3.15f,.25f);
                for(int i=0;i<9;i++)Box(b,i%2==0?new Color(.72f,.45f,.23f):new Color(.62f,.37f,.19f),x,.44f,i*.34f-1.36f,2.65f,.14f,.31f);
                foreach(float s in new[]{-1f,1f}){
                    Box(b,steel,x+s*1.35f,.65f,0,.09f,.12f,3.2f,.45f);
                    foreach(float z in new[]{-1.4f,1.4f})Box(b,stone,x+s*1.35f,.5f,z,.22f,.70f,.25f);
                }
            }
            for(int z=-14;z<=14;z+=2)foreach(float x in new[]{-8.8f,8.8f}){
                Box(b,steel,x,.29f,z,.38f,.58f,1.97f);
                if(z%6==0){Box(b,stone,x,.68f,z,.52f,.28f,.52f);Sphere(b,gold,x,.96f,z,.23f,.3f,.23f,1.1f);}
            }
            foreach(float x in new[]{-7.5f,7.5f})foreach(float z in new[]{-13.5f,13.5f}){
                if(FitModel(b,"tree",1.85f,new Vector3(x,0,z))!=null)continue;
                Cylinder(b,new Color(.36f,.25f,.15f),x,.4f,z,.25f,.4f,.25f);
                Sphere(b,new Color(.12f,.36f,.19f),x,1.08f,z,1.35f,1.8f,1.35f);
                Sphere(b,new Color(.25f,.55f,.29f),x+.16f,1.5f,z,.93f,1.1f,.93f);
            }
            foreach(float x in new[]{-7.65f,7.65f})foreach(float z in new[]{-9.5f,9.5f})FitModel(b,"banner",1.70f,new Vector3(x,0,z));
            foreach(float x in new[]{-7.6f,7.6f})foreach(float z in new[]{-3.1f,3.1f})FitModel(b,"column",1.10f,new Vector3(x,0,z));
            foreach(float z in new[]{-13.8f,13.8f})FitModel(b,"statue",1.45f,new Vector3(0,0,z));
            AddArenaDetails(b);
            // Static batch reduces draw calls for the environment.
            StaticBatchingUtility.Combine(b.gameObject);
            preview=Cylinder(Root.transform,blue,0,.1f,0,1.6f,.012f,1.6f);previewMaterial=new Material(Mat(blue,0,.8f));preview.GetComponent<Renderer>().sharedMaterial=previewMaterial;preview.SetActive(false);
        }
        void AddArenaDetails(Transform b)
        {
            var rng=new System.Random(135);
            Color basalt=new Color(.16f,.23f,.30f),trim=new Color(.39f,.48f,.54f),cyan=new Color(.06f,.75f,.95f);
            // Raised architectural frame and inlaid optical cables.
            foreach(float side in new[]{-1f,1f}){
                Box(b,basalt,side*9.38f,-.05f,0,.32f,.72f,30.7f,.45f);
                Box(b,trim,side*9.39f,.34f,0,.39f,.10f,30.8f,.55f);
                Box(b,cyan,side*9.18f,.39f,0,.07f,.035f,30.6f,.2f,1.1f);
                for(int z=-12;z<=12;z+=4){
                    Box(b,basalt,side*8.15f,.08f,z,.52f,.13f,.72f,.2f);
                    Box(b,cyan,side*8.15f,.16f,z,.30f,.025f,.07f,0,1.5f);
                }
                foreach(float end in new[]{-1f,1f}){
                    Color team=end<0?blue:red;
                    Box(b,basalt,side*7.9f,.16f,end*14.75f,1.6f,.3f,.38f,.25f);
                    Box(b,team,side*7.9f,.34f,end*14.75f,1.35f,.08f,.24f,.2f,1.2f);
                }
            }
            foreach(float lane in new[]{-4.5f,4.5f}){
                foreach(float side in new[]{-1f,1f}){
                    foreach(float end in new[]{-1f,1f})
                        Box(b,trim,lane+side*1.22f,.071f,end*8.25f,.095f,.035f,13.2f,.15f);
                    for(int i=0;i<5;i++){
                        float z=-1.24f+i*.62f;
                        Box(b,cyan,lane+side*1.31f,.735f,z,.11f,.045f,.22f,0,1.2f);
                    }
                }
            }
            // Small surface details, kept away from deployment lanes.
            for(int i=0;i<72;i++){
                float x=(float)rng.NextDouble()*16-8,z=(float)rng.NextDouble()*28-14;
                if(Mathf.Abs(z)<2||Mathf.Min(Mathf.Abs(x-4.5f),Mathf.Abs(x+4.5f))<1.6f)continue;
                var c=Color.Lerp(new Color(.19f,.42f,.25f),new Color(.43f,.65f,.34f),(float)rng.NextDouble());
                var o=Box(b,c,x,.036f,z,.16f+(float)rng.NextDouble()*.23f,.018f,.13f+(float)rng.NextDouble()*.2f);
                o.transform.localRotation=Quaternion.Euler(0,rng.Next(360),0);
            }
        }
        public void Preview(Vector2 point,bool valid,float radius)
        {
            preview.SetActive(true);preview.transform.position=World(point,.19f);preview.transform.localScale=new Vector3(radius*2,.012f,radius*2);
            var c=valid?new Color(.2f,1,.65f):new Color(1,.16f,.20f);previewMaterial.color=c;
            if(previewMaterial.HasProperty("_BaseColor"))previewMaterial.SetColor("_BaseColor",c);
        }
        public void HidePreview()=>preview.SetActive(false);
        sealed class ActorView
        {
            public Transform root,body,turret,welder;
            public Transform[] legs,arms,wheels,rotors;
            public RigMotion rig,second,dog;
            public float movePhase,deathAge,seat,age; public Vector3 baseScale; public bool wasAttacking;
            public Vector3 last;public Quaternion turretRest;
            public Fighter actor;
            public string kind;
            public Renderer[] renderers;
        }
        sealed class RigMotion : IDisposable
        {
            readonly GameObject model;readonly Dictionary<string,AnimationClip> clips;
            readonly Animation legacy;readonly Animator animator;
            PlayableGraph graph;AnimationMixerPlayable mixer;AnimationClipPlayable current,old;
            string state="";float fade; bool restart; float proceduralTime; Vector3 restPosition,restScale; Quaternion restRotation;
            public RigMotion(GameObject model,AnimationClip[] source)
            {
                this.model=model;restPosition=model.transform.localPosition;restRotation=model.transform.localRotation;restScale=model.transform.localScale;clips=new Dictionary<string,AnimationClip>(StringComparer.OrdinalIgnoreCase);
                foreach(var c in source)if(c!=null&&!clips.ContainsKey(c.name)){clips.Add(c.name,c);foreach(var alias in new[]{"idle","walk","run","eat","die","drive","sit","attack-melee-right","holding-right-shoot"})if((c.name.EndsWith("."+alias,StringComparison.OrdinalIgnoreCase)||c.name.EndsWith("_"+alias,StringComparison.OrdinalIgnoreCase)||c.name.EndsWith("/"+alias,StringComparison.OrdinalIgnoreCase))&&!clips.ContainsKey(alias))clips.Add(alias,c);}
                legacy=model.GetComponentInChildren<Animation>();
                if(legacy!=null)foreach(var c in clips.Values)if(c.legacy&&legacy.GetClip(c.name)==null)legacy.AddClip(c,c.name);
                animator=model.GetComponentInChildren<Animator>();
                if(animator==null&&clips.Values.Any(c=>!c.legacy))animator=model.AddComponent<Animator>();
                if(animator!=null){animator.applyRootMotion=false;animator.runtimeAnimatorController=null;animator.cullingMode=AnimatorCullingMode.CullUpdateTransforms;}
            }
            public void Retrigger(){restart=true;}
            public bool Has(string n)=>clips.ContainsKey(n)||(legacy!=null&&legacy.GetClip(n)!=null);
            public void Tick(string want,float speed,float dt)
            {
                if(clips.Count==0&&legacy==null){
                    if(restart||state!=want){proceduralTime=0;restart=false;state=want;}
                    proceduralTime+=Mathf.Max(0,speed)*dt;
                    bool run=want=="run"||want=="walk";bool bite=want=="eat"||want.Contains("attack");
                    float phase=proceduralTime*(run?15f:4f);
                    float bob=run?Mathf.Abs(Mathf.Sin(phase))*.065f:Mathf.Sin(phase)*.012f;
                    float lunge=bite?Mathf.Sin(Mathf.PI*Mathf.Clamp01(proceduralTime*3f)):0;
                    model.transform.localPosition=restPosition+new Vector3(0,bob,lunge*.08f);
                    model.transform.localRotation=restRotation*Quaternion.Euler(want=="die"?Mathf.Min(85,proceduralTime*180):run?Mathf.Sin(phase)*5:-lunge*12,0,run?Mathf.Cos(phase)*3:0);
                    model.transform.localScale=restScale;return;
                }
                if(!Has(want)){if(want=="run"&&Has("walk"))want="walk";else if(want.Contains("attack")&&Has("eat"))want="eat";else want=Has("idle")?"idle":clips.Keys.FirstOrDefault();}
                if(string.IsNullOrEmpty(want))return;
                bool loop=want=="idle"||want=="walk"||want=="run"||want=="sprint"||want=="static";
                if(legacy!=null&&legacy.GetClip(want)!=null){
                    var st=legacy[want];st.wrapMode=loop?WrapMode.Loop:WrapMode.ClampForever;st.speed=speed;
                    if(state!=want||restart){if(restart&&state==want){st.time=0;legacy.Play(want);}else legacy.CrossFade(want,.12f);state=want;}restart=false;return;
                }
                if(animator==null||!clips.TryGetValue(want,out var clip)||clip.legacy)return;
                if(!graph.IsValid()){
                    graph=PlayableGraph.Create("FC rig");graph.SetTimeUpdateMode(DirectorUpdateMode.GameTime);
                    mixer=AnimationMixerPlayable.Create(graph,2);var output=AnimationPlayableOutput.Create(graph,"Pose",animator);output.SetSourcePlayable(mixer);graph.Play();
                }
                if(restart&&state==want&&current.IsValid())current.SetTime(0);restart=false;
                if(state!=want||!current.IsValid()){
                    if(old.IsValid()){graph.Disconnect(mixer,1);graph.DestroyPlayable(old);}
                    if(current.IsValid()){graph.Disconnect(mixer,0);old=current;graph.Connect(old,0,mixer,1);mixer.SetInputWeight(1,1);}
                    current=AnimationClipPlayable.Create(graph,clip);current.SetApplyFootIK(false);graph.Connect(current,0,mixer,0);fade=old.IsValid()?0:1;state=want;
                }
                current.SetSpeed(speed);if(loop&&clip.length>.01f&&current.GetTime()>=clip.length)current.SetTime(current.GetTime()%clip.length);
                if(!loop&&current.GetTime()>=clip.length){current.SetTime(Math.Max(0,clip.length-.001));current.SetSpeed(0);}
                fade=Mathf.Min(1,fade+dt*9);mixer.SetInputWeight(0,fade);mixer.SetInputWeight(1,old.IsValid()?1-fade:0);
                if(fade>=1&&old.IsValid()){graph.Disconnect(mixer,1);graph.DestroyPlayable(old);old=default;}
            }
            public void Dispose(){if(graph.IsValid())graph.Destroy();}
        }
        bool HasModel(string key)=>models.TryGetValue(key,out var obj)&&obj!=null;
        string PreferModel(string key,string fallback)=>HasModel(key)?key:fallback;
        GameObject FitModel(Transform parent,string key,float height,Vector3 offset)
        {
            if(!models.TryGetValue(key,out var prefab)||prefab==null)return null;
            var holder=Pivot(parent,key,offset);var o=Object.Instantiate(prefab,holder,false);o.name=key+" model";
            Bounds bounds=new Bounds();bool any=false;
            foreach(var r in o.GetComponentsInChildren<Renderer>(true)){if(!any){bounds=r.bounds;any=true;}else bounds.Encapsulate(r.bounds);}
            if(!any||bounds.size.y<.001f){Object.Destroy(holder.gameObject);return null;}
            var local=holder.InverseTransformPoint(new Vector3(bounds.center.x,bounds.min.y,bounds.center.z));
            float scale=height/bounds.size.y;o.transform.localScale*=scale;o.transform.localPosition-=local*scale;
            foreach(var collider in o.GetComponentsInChildren<Collider>())collider.enabled=false;
            return o;
        }
        RigMotion Rig(Transform parent,string key,float height,Vector3 offset)
        {
            if(!models.TryGetValue(key,out var prefab)||prefab==null)return null;
            var holder=Pivot(parent,key,offset);var o=Object.Instantiate(prefab,holder,false);o.name=key+" animated model";
            Bounds bounds=new Bounds();bool any=false;
            foreach(var r in o.GetComponentsInChildren<Renderer>(true)){if(!any){bounds=r.bounds;any=true;}else bounds.Encapsulate(r.bounds);}
            if(!any||bounds.size.y<.001f){Object.Destroy(holder.gameObject);return null;}
            var local=holder.InverseTransformPoint(new Vector3(bounds.center.x,bounds.min.y,bounds.center.z));
            float scale=height/bounds.size.y;o.transform.localScale*=scale;o.transform.localPosition-=local*scale;
            return new RigMotion(o,clips[key]);
        }
        void PersonFallback(ActorView v,Color c)
        {
            var p=v.body;Sphere(p,c,0,.94f,0,.68f,.78f,.48f);Sphere(p,new Color(.82f,.58f,.42f),0,1.51f,0,.51f,.54f,.48f);Sphere(p,dark,0,1.71f,0,.52f,.23f,.50f);
            v.legs=new Transform[2];v.arms=new Transform[2];
            for(int i=0;i<2;i++){float x=i==0?-.16f:.16f;
                v.legs[i]=Pivot(p,"leg",new Vector3(x,.66f,0));Box(v.legs[i],dark,0,-.24f,0,.21f,.54f,.22f);Box(v.legs[i],steel,0,-.53f,.09f,.27f,.18f,.34f);
                v.arms[i]=Pivot(p,"arm",new Vector3(x*2.35f,1.17f,0));Box(v.arms[i],c,0,-.18f,0,.19f,.43f,.2f);Sphere(v.arms[i],gold,0,-.44f,0,.20f,.2f,.2f);
            }
            Box(v.arms[1],steel,0,-.43f,.2f,.15f,.18f,.53f,.3f);
        }
        void DogFallback(ActorView v)
        {
            var p=v.body;Sphere(p,Color.white,0,.44f,0,.57f,.49f,1.02f);Sphere(p,new Color(.62f,.32f,.15f),0,.62f,.45f,.46f,.49f,.5f);
            Sphere(p,Color.white,0,.53f,.72f,.36f,.22f,.34f);Sphere(p,dark,0,.59f,.86f,.14f,.13f,.14f);
            v.legs=new Transform[4];int i=0;foreach(float x in new[]{-.20f,.20f})foreach(float z in new[]{-.30f,.30f}){
                v.legs[i]=Pivot(p,"paw",new Vector3(x,.39f,z));Box(v.legs[i],Color.white,0,-.16f,0,.14f,.34f,.15f);i++;
            }
        }
        ActorView Create(Fighter a)
        {
            var v=new ActorView{actor=a,root=Pivot(units,a.Tower?a.towerKind:a.card.id,World(a.pos)),kind="human"};
            v.body=Pivot(v.root,"Art",Vector3.zero);Color c=Team(a.team);
            if(a.Tower||a.card.Building){
                v.kind="tower";bool main=a.Tower&&a.towerKind=="ARLO";float scale=main?1.18f:a.Tower?1:.64f;
                v.body.localScale=Vector3.one*scale;v.root.rotation=Quaternion.Euler(0,a.team==0?0:180,0);var p=v.body;
                Box(p,stone,0,.15f,0,2.05f,.3f,2);Box(p,steel,0,.42f,0,1.86f,.24f,1.83f);
                Box(p,new Color(.67f,.72f,.70f),0,1.23f,0,1.58f,1.64f,1.52f);
                foreach(float x in new[]{-.77f,.77f})foreach(float z in new[]{-.72f,.72f})Box(p,stone,x,1.3f,z,.18f,1.75f,.18f);
                Box(p,c,0,2.12f,0,1.86f,.22f,1.77f);Box(p,steel,0,2.3f,0,1.91f,.14f,1.84f);
                foreach(float x in new[]{-.77f,0,.77f})foreach(float z in new[]{-.74f,.74f})Box(p,stone,x,2.5f,z,.35f,.37f,.33f);
                foreach(float side in new[]{-1f,1f}){Box(p,steel,side*.80f,.99f,0,.08f,.96f,.86f,.55f);Box(p,c,side*.85f,1.12f,0,.035f,.09f,.64f,.1f,1.25f);}
                Box(p,gold,0,2.24f,.89f,1.32f,.065f,.045f,.6f);Box(p,dark,0,.83f,.77f,.5f,.95f,.05f);Box(p,c,0,1.61f,.80f,.58f,.40f,.07f);
                Box(p,new Color(.32f,.9f,1),0,1.61f,.845f,.40f,.09f,.045f,0,1.6f);
                v.turret=Pivot(p,"turret",new Vector3(0,2.42f,0));Cylinder(v.turret,steel,0,.12f,0,.7f,.15f,.7f,.6f);Box(v.turret,steel,0,.22f,.42f,.27f,.24f,.72f,.6f);
                if(main){Box(p,c,0,2.80f,0,.93f,.30f,.90f);Box(p,gold,0,3.02f,0,.96f,.12f,.95f);Sphere(p,c,0,3.22f,0,.26f,.37f,.26f,2);}
            }else{
                string id=a.card.id;
                if(id=="BRUCE"){
                    v.kind="dog";v.rig=Rig(v.body,"dog",.86f,Vector3.zero);if(v.rig==null)DogFallback(v);
                }else if(id=="VADIK_THUNDER_RIDER"){
                    v.kind="rider";v.dog=Rig(v.body,"dog",1.08f,Vector3.zero);if(v.dog==null)DogFallback(v);
                    v.rig=Rig(v.body,PreferModel("vadik","technician"),1.15f,new Vector3(0,.68f,-.08f));
                    if(v.rig==null){var h=new ActorView{body=Pivot(v.body,"rider",new Vector3(0,.72f,0))};h.body.localScale=Vector3.one*.64f;PersonFallback(h, dark);}
                }else if(id=="PORTAL_DUO"||id=="RICK_MORTY"){
                    v.kind="duo";v.rig=Rig(v.body,PreferModel("vadik","technician"),1.48f,new Vector3(-.34f,0,0));v.second=Rig(v.body,PreferModel("lesha_pink_phantom","foreman"),1.42f,new Vector3(.36f,0,0));v.dog=Rig(v.body,"dog",.65f,new Vector3(0,0,.50f));if(v.rig==null)PersonFallback(v,c);
                    Box(v.body,new Color(.95f,.14f,.63f),.52f,.93f,.3f,.20f,.18f,.40f,0,.8f);
                }else if(id.Contains("VAN")||id.Contains("PANDA")||id.Contains("CART")||id.Contains("QUAD")||id.Contains("EXCAVATOR")){
                    v.kind="vehicle";var p=v.body;Color paint=id.Contains("PANDA")?red:id.Contains("EXCAVATOR")?gold:c;
                    var car=FitModel(p,id.Contains("PANDA")?PreferModel("vadik_crimson_panda","hatchback"):id.Contains("EXCAVATOR")?"excavator":"van",id.Contains("EXCAVATOR")?1.50f:1.28f,Vector3.zero);
                    if(car!=null){
                        v.wheels=car.GetComponentsInChildren<Transform>().Where(t=>t.name.StartsWith("wheel",StringComparison.OrdinalIgnoreCase)).ToArray();
                        if(id.Contains("EXCAVATOR"))v.turret=car.GetComponentsInChildren<Transform>().FirstOrDefault(t=>t.name=="shovel");
                        if(id.Contains("PANDA")){foreach(float x in new[]{-.20f,.20f})Box(p,steel,x,1.35f,0,.065f,.07f,1.46f);for(int k=0;k<6;k++)Box(p,steel,0,1.35f,k*.24f-.60f,.46f,.06f,.055f);}
                    }else{
                    Box(p,dark,0,.31f,0,1.03f,.42f,1.58f);Box(p,paint,0,.64f,.05f,.96f,.53f,1.49f);
                    Box(p,paint,0,1.02f,-.13f,.88f,.47f,.84f);Box(p,new Color(.26f,.65f,.76f),0,1.06f,.30f,.77f,.30f,.045f,.2f);
                    v.wheels=new Transform[4];int i=0;foreach(float x in new[]{-.51f,.51f})foreach(float z in new[]{-.53f,.53f}){
                        var wheel=Pivot(p,"wheel",new Vector3(x,.27f,z));var obj=Cylinder(wheel,dark,0,0,0,.48f,.10f,.48f);obj.transform.localRotation=Quaternion.Euler(0,0,90);Sphere(wheel,steel,Mathf.Sign(x)*.1f,0,0,.04f,.22f,.22f);v.wheels[i++]=wheel;
                    }
                    if(id.Contains("PANDA")){foreach(float x in new[]{-.22f,.22f})Box(p,steel,x,1.30f,0,.06f,.06f,1.38f);for(int k=0;k<6;k++)Box(p,steel,0,1.30f,k*.23f-.57f,.46f,.06f,.05f);}
                    if(id.Contains("EXCAVATOR")){v.turret=Pivot(p,"boom",new Vector3(0,.9f,.40f));Box(v.turret,paint,0,.45f,.15f,.24f,.92f,.23f);Box(v.turret,steel,0,.83f,.42f,.64f,.31f,.5f);}
                    }
                }else if(a.Flying){
                    v.kind="drone";Sphere(v.body,c,0,.05f,0,.67f,.35f,.72f);v.rotors=new Transform[4];int i=0;
                    foreach(float x in new[]{-.40f,.40f})foreach(float z in new[]{-.37f,.37f}){
                        Box(v.body,steel,x*.62f,0,z*.62f,.12f,.09f,.45f);var rotor=Pivot(v.body,"rotor",new Vector3(x,.16f,z));Box(rotor,dark,0,0,0,.52f,.045f,.09f);Box(rotor,dark,0,0,0,.09f,.045f,.52f);v.rotors[i++]=rotor;
                    }
                    Sphere(v.body,Color.cyan,0,.04f,.36f,.19f,.18f,.13f,2);
                }else{
                    string key=id=="ROMA_DEATH_SPLICER"?PreferModel("roma_death_splicer","foreman"):id=="LESHA_PINK_PHANTOM"?PreferModel("lesha_pink_phantom","technician"):id.Contains("KNIGHT")||id.Contains("SAMURAI")?"soldier":"technician";
                    float h=id.Contains("GIANT")||id.Contains("GOLEM")?1.94f:id.Contains("SKELETON")||id.Contains("GOBLIN")?1.08f:1.55f;
                    v.rig=Rig(v.body,key,h,Vector3.zero);if(v.rig==null)PersonFallback(v,c);
                    if(id=="ROMA_DEATH_SPLICER"){v.welder=Pivot(v.body,"Fusion splicer",new Vector3(0,.16f,.50f));Box(v.welder,steel,0,0,0,.61f,.32f,.46f,.25f);Box(v.welder,Color.cyan,0,.18f,0,.45f,.045f,.28f,0,1.5f);v.welder.gameObject.SetActive(false);}
                    if(id=="LESHA_PINK_PHANTOM")Box(v.body,new Color(1,.12f,.65f),.37f,.97f,.30f,.22f,.17f,.42f,0,.8f);
                }
                var ring=Cylinder(v.root,a.skin=="GOLD"?gold:a.skin=="VOID"?new Color(.7f,.25f,1):c,0,.075f,0,.72f,.025f,.72f);
                ring.GetComponent<Renderer>().shadowCastingMode=ShadowCastingMode.Off;
            }
            v.baseScale=v.body.localScale;v.last=v.root.position;if(v.turret!=null)v.turretRest=v.turret.localRotation;v.renderers=v.root.GetComponentsInChildren<Renderer>(true);return v;
        }
        void Drop(ActorView v){v.rig?.Dispose();v.second?.Dispose();v.dog?.Dispose();Object.Destroy(v.root.gameObject);}
        public void Clear()
        {
            foreach(var v in views.Values)Drop(v);views.Clear();foreach(var o in effects.Values)Object.Destroy(o);effects.Clear();foreach(var d in debris)Object.Destroy(d.obj);debris.Clear();HidePreview();
        }
        void Burst(Vector2 point,Color color,int count)
        {
            for(int i=0;i<count&&debris.Count<96;i++){
                var o=Box(fx,color,0,0,0,.10f,.10f,.10f,.25f,.6f);o.transform.position=World(point,.45f);o.GetComponent<Renderer>().shadowCastingMode=ShadowCastingMode.Off;
                var angle=UnityEngine.Random.Range(0f,Mathf.PI*2);float speed=UnityEngine.Random.Range(1.2f,3.8f);
                debris.Add(new Debris{obj=o,velocity=new Vector3(Mathf.Cos(angle)*speed,UnityEngine.Random.Range(2f,4.2f),Mathf.Sin(angle)*speed),remaining=UnityEngine.Random.Range(.35f,.80f)});
            }
        }
        public void Sync(Battle battle,float dt)
        {
            var live=new HashSet<int>();
            foreach(var a in battle.Actors){
                live.Add(a.uid);if(!views.TryGetValue(a.uid,out var v)){v=Create(a);views.Add(a.uid,v);}
                if(a.dead&&a.Tower){v.body.localScale=Vector3.Lerp(v.body.localScale,new Vector3(1,.22f,1),dt*4);continue;}
                float fly=a.Flying ? .9f+Mathf.Sin(Time.time*6+a.uid)*.08f:0;
                float jump=!a.Tower&&a.card.canJumpTrench&&a.pos.y>Battle.RiverLow&&a.pos.y<Battle.RiverHigh?Mathf.Sin((a.pos.y-Battle.RiverLow)/(Battle.RiverHigh-Battle.RiverLow)*Mathf.PI)*.82f:0;
                Vector3 p=World(a.pos,fly+jump);v.root.position=Vector3.Lerp(v.root.position,p,1-Mathf.Exp(-dt*20));
                float travelled=Vector3.Distance(v.root.position,v.last);v.last=v.root.position;
                bool moving=travelled>.0015f&&!a.Building&&a.stun<=0&&a.windup<=0;
                if(!a.Building&&a.heading.sqrMagnitude>.001f)v.root.rotation=Quaternion.Slerp(v.root.rotation,Quaternion.LookRotation(new Vector3(a.heading.x,0,-a.heading.y)),1-Mathf.Exp(-dt*15));
                bool attack=a.attackPulse>0,weld=!a.Tower&&a.card.id=="ROMA_DEATH_SPLICER"&&(a.windup>0||attack);
                string pose=weld?"sit":attack?(a.range>2?"holding-right-shoot":"attack-melee-right"):moving?"walk":"idle";
                float speed=a.stun>0?0:moving?Mathf.Clamp(a.speed/1.6f,.8f,1.8f):1;
                v.age+=dt;
                if(attack&&!v.wasAttacking){v.rig?.Retrigger();v.second?.Retrigger();v.dog?.Retrigger();}v.wasAttacking=attack;
                float spawn=a.Tower?1:Mathf.SmoothStep(.35f,1,Mathf.Clamp01(v.age/.28f));
                float strike=attack?Mathf.Sin(Mathf.PI*Mathf.Clamp01(a.attackPulse/.38f)):0;
                float impact=Mathf.Clamp01(a.hitPulse/.18f);
                if(!a.Building){
                    float bounce=moving?Mathf.Abs(Mathf.Sin(v.movePhase))*.075f:Mathf.Sin(v.age*3+a.uid)*.025f;
                    v.body.localPosition=new Vector3(0,bounce*(1-impact),strike*(a.range>2?-.08f:.16f));
                    v.body.localRotation=Quaternion.Euler(-strike*12+impact*10,0,moving?Mathf.Sin(v.movePhase)*5:impact*9);
                    v.body.localScale=Vector3.Scale(v.baseScale,new Vector3(spawn*(1+impact*.08f),spawn*(1-impact*.10f),spawn*(1+impact*.08f)));
                }else{v.body.localScale=v.baseScale*(1+strike*.025f-impact*.02f);}
                if(moving&&v.rig!=null&&a.speed>2.2f&&v.rig.Has("run"))pose="run";
                v.rig?.Tick(v.kind=="rider"?"drive":v.kind=="dog"?(attack?"eat":moving?"run":"idle"):pose,speed,dt);
                v.second?.Tick(pose,speed,dt);v.dog?.Tick(attack?"eat":moving?"run":"idle",speed,dt);
                if(v.welder!=null)v.welder.gameObject.SetActive(weld);
                v.seat=Mathf.Lerp(v.seat,weld?1:0,dt*10);if(v.rig==null&&v.kind=="human")v.body.localPosition+=Vector3.down*v.seat*.37f;
                v.movePhase+=travelled*9;
                if(v.legs!=null)for(int i=0;i<v.legs.Length;i++)v.legs[i].localRotation=Quaternion.Euler((moving?Mathf.Sin(v.movePhase+i*Mathf.PI)*35:0)-v.seat*50,0,0);
                if(v.arms!=null)for(int i=0;i<v.arms.Length;i++)v.arms[i].localRotation=Quaternion.Euler(attack?-65: moving?Mathf.Sin(v.movePhase+i*Mathf.PI)*-25:0,0,0);
                if(v.wheels!=null)foreach(var wheel in v.wheels)wheel.Rotate(Vector3.right,travelled*220,Space.Self);
                if(v.rotors!=null)foreach(var rotor in v.rotors)rotor.Rotate(Vector3.up,dt*2000,Space.Self);
                if(v.turret!=null){
                    if(a.Building&&a.heading.sqrMagnitude>.001f)v.turret.rotation=Quaternion.Slerp(v.turret.rotation,Quaternion.LookRotation(new Vector3(a.heading.x,0,-a.heading.y))*Quaternion.Euler(attack?-9:0,0,0),1-Mathf.Exp(-dt*15));
                    else if(v.kind=="vehicle")v.turret.localRotation=v.turretRest*Quaternion.Euler(attack?-14:0,0,0);
                }
            }
            foreach(var id in views.Keys.ToArray())if(!live.Contains(id)){
                var v=views[id];v.deathAge+=dt;v.rig?.Tick("die",1,dt);v.second?.Tick("die",1,dt);v.dog?.Tick("die",1,dt);
                if(v.rig==null)v.body.localRotation=Quaternion.Euler(0,0,Mathf.Min(90,v.deathAge*150));
                v.body.localScale=v.baseScale*Mathf.Lerp(1,.05f,Mathf.Clamp01((v.deathAge-.3f)/.5f));if(v.deathAge>.8f){Drop(v);views.Remove(id);}
            }
            var active=new HashSet<FieldEffect>(battle.Effects);
            foreach(var e in battle.Effects){
                if(!effects.TryGetValue(e,out var o)){
                    Color color=e.kind=="combo"?new Color(1,.72f,.12f):e.kind=="pinkDeath"?new Color(.32f,.75f,.18f):e.kind=="portal"?new Color(.67f,.15f,1):Team(e.team);
                    if(e.kind=="laser"||e.kind=="weld"){
                        o=new GameObject("Energy beam");o.transform.SetParent(fx);var line=o.AddComponent<LineRenderer>();line.positionCount=2;line.startWidth=.18f;line.endWidth=.055f;line.sharedMaterial=Mat(color,0,2);line.numCapVertices=2;
                        line.SetPosition(0,World(e.source!=null?e.source.pos:e.point,.9f));line.SetPosition(1,World(e.target!=null?e.target.pos:e.point,.6f));
                    }else if(e.kind=="pinkDeath"){
                        o=Sphere(fx,color,0,0,0,.1f,.1f,.1f,1.2f);o.transform.position=World(e.point,.18f);
                        o.GetComponent<Renderer>().shadowCastingMode=ShadowCastingMode.Off;
                    }else{
                        o=new GameObject("Area pulse");o.transform.SetParent(fx);var ring=o.AddComponent<LineRenderer>();
                        ring.loop=true;ring.positionCount=48;ring.startWidth=ring.endWidth=.16f;ring.sharedMaterial=Mat(color,0,2);ring.shadowCastingMode=ShadowCastingMode.Off;
                    }
                    if(e.kind=="combo"||e.kind=="death"||e.kind=="impact"||e.kind=="hit"||e.kind=="weld"||e.kind=="spawn"||e.kind=="portal")Burst(e.point,e.kind=="death"?stone:e.kind=="weld"?new Color(1,.65f,.14f):color,e.kind=="combo"?22:e.kind=="death"?18:e.kind=="weld"?14:7);
                    if(e.kind=="combo"||e.kind=="death"||e.kind=="portal"||e.kind=="weld"||e.kind=="impact"){
                        var flash=new GameObject("VFX flash");flash.transform.SetParent(o.transform,false);flash.transform.position=World(e.point,.65f);
                        var lamp=flash.AddComponent<Light>();lamp.type=LightType.Point;lamp.color=color;lamp.range=3.5f;lamp.intensity=2.2f;
                    }
                    effects.Add(e,o);
                }
                var line2=o.GetComponent<LineRenderer>();float t=Mathf.Clamp01(e.age/Mathf.Max(.01f,e.duration));var lamp2=o.GetComponentInChildren<Light>();if(lamp2!=null)lamp2.intensity=2.2f*Mathf.Pow(1-t,2);
                if(line2!=null){line2.widthMultiplier=Mathf.Max(.08f,1-t);if(line2.loop){float r=Mathf.Max(.05f,e.radius*Mathf.Lerp(.30f,1,t));for(int k=0;k<line2.positionCount;k++){float a=k*Mathf.PI*2/line2.positionCount;line2.SetPosition(k,World(e.point+new Vector2(Mathf.Cos(a),Mathf.Sin(a))*r,.18f));}}}
                else {float s=Mathf.Max(.12f,e.radius*2*Mathf.Sin(Mathf.PI*Mathf.Clamp(t,.04f,.98f)));o.transform.position=World(e.point,.18f);o.transform.localScale=new Vector3(s,e.kind=="pinkDeath"?s*.55f:.12f,s);}
            }
            foreach(var e in effects.Keys.ToArray())if(!active.Contains(e)){Object.Destroy(effects[e]);effects.Remove(e);}
            for(int i=debris.Count-1;i>=0;i--){var d=debris[i];d.remaining-=dt;if(d.remaining<=0){Object.Destroy(d.obj);debris.RemoveAt(i);continue;}d.velocity+=Vector3.down*9.81f*dt;var p=d.obj.transform.position+d.velocity*dt;if(p.y<.10f){p.y=.10f;d.velocity.y=Mathf.Abs(d.velocity.y)*.28f;d.velocity.x*=.65f;d.velocity.z*=.65f;}d.obj.transform.position=p;d.obj.transform.Rotate(new Vector3(140,90,120)*dt);}
        }
        public void Dispose()
        {
            CloseShowcase();Clear();Object.Destroy(previewMaterial);foreach(var m in materials.Values)Object.Destroy(m);Object.Destroy(Root);
        }
    }
}