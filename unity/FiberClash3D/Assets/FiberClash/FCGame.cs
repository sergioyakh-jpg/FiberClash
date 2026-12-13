using System;
using System.Collections.Generic;
using System.Linq;
using UnityEngine;
using UnityEngine.UI;
using UnityEngine.Video;
using UnityEngine.EventSystems;
using UnityEngine.InputSystem.UI;
using Object=UnityEngine.Object;

namespace FiberClash.Native
{
    public sealed class CardDrag : MonoBehaviour, IPointerClickHandler, IBeginDragHandler, IDragHandler, IEndDragHandler
    {
        public Action Click;
        public Action<Vector2> Begin,Move,End;
        public void OnPointerClick(PointerEventData e){if(!e.dragging)Click?.Invoke();}
        public void OnBeginDrag(PointerEventData e)=>Begin?.Invoke(e.position);
        public void OnDrag(PointerEventData e)=>Move?.Invoke(e.position);
        public void OnEndDrag(PointerEventData e)=>End?.Invoke(e.position);
    }
    public sealed class FCGame : MonoBehaviour
    {
        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
        static void Boot()
        {
            if(Object.FindFirstObjectByType<FCGame>()!=null)return;
            var o=new GameObject("FiberClash Game");o.AddComponent<FCGame>();
        }
        Catalog catalog;Progress progress;ArenaView arena;Battle battle;
        Canvas canvas;RectTransform safe,page,board,healthLayer;Font font;
        FCLan lan; Text lanStatus; InputField lanIP; bool lanHello,startingFriendly; int localTeam; float lanLast; readonly Queue<string> remoteMoves=new Queue<string>();
        int secretTaps,secretPage,showcaseIndex; float secretTapTime; string[] showcaseIds={"BRUCE","VADIK_THUNDER_RIDER","ROMA_DEATH_SPLICER","LESHA_PINK_PHANTOM","VADIK_CRIMSON_PANDA","PORTAL_DUO"};
        RectTransform homeBackdrop,homeLogo,homeHero; RawImage homeArt; Texture2D homeGradient; float homeAge; readonly List<RectTransform> homeItems=new List<RectTransform>(); readonly List<CanvasGroup> homeFades=new List<CanvasGroup>(); readonly List<RectTransform> homeSparks=new List<RectTransform>();
        AudioSource sfx,music; AudioClip introTrack,battleTrack; readonly System.Collections.Generic.List<AudioClip> playlist=new System.Collections.Generic.List<AudioClip>(); int lastTrack=-1; bool combatMusic; float menuVolume,battleVolume,soundVolume; Sprite rounded,buttonGradient;AudioClip ping,hit,victory,theme,laserSound,spawnSound,deathSound,weldSound,portalSound;
        Text clock,energy,crowns,tip,emoteText;
        RectTransform introOverlay,introFrame; Text introTitle; RawImage introPortrait; VideoPlayer introVideo; RenderTexture introTexture; float introAge; bool introducing; int introHero=-1; Vector3 introRestPosition; Quaternion introRestRotation; float introRestSize; readonly Dictionary<string,AudioClip> heroVoices=new Dictionary<string,AudioClip>(); readonly HashSet<int> announced=new HashSet<int>(); float voiceCooldown;
        RectTransform energyFill;
        readonly Text[] cardNames=new Text[4],cardCosts=new Text[4];
        readonly RawImage[] cardArt=new RawImage[4];
        readonly Image[] cardFrames=new Image[4];
        readonly string[] displayed=new string[4];
        readonly Dictionary<int,Bar> bars=new Dictionary<int,Bar>();
        readonly HashSet<FieldEffect> audible=new HashSet<FieldEffect>();
        readonly Color navy=new Color(.035f,.07f,.13f),panel=new Color(.08f,.15f,.23f),gold=new Color(1,.74f,.25f),white=new Color(.94f,.97f,1);
        readonly Color blue=new Color(.13f,.61f,.96f),purple=new Color(.50f,.21f,.85f);
        int selected=-1,replaceSlot=0;float accumulator,emoteTime;bool finished,paused;string screen="";string filter="ALL",search="",exchangeFrom="";
        string T(string ru,string it)=>progress.Data.italian?it:ru;
        sealed class Bar{public RectTransform root,fill;public Text label;}
        void Awake()
        {
            Application.targetFrameRate=60;Screen.sleepTimeout=SleepTimeout.NeverSleep;
            Screen.orientation=ScreenOrientation.Portrait;
            font=Resources.GetBuiltinResource<Font>("LegacyRuntime.ttf");
            catalog=new Catalog();progress=new Progress(catalog);
            arena=new ArenaView();
            CreateUI();CreateAudio();ShowHome();
        }
        void CreateUI()
        {
            var c=new GameObject("FiberClash Canvas",typeof(RectTransform),typeof(Canvas),typeof(CanvasScaler),typeof(GraphicRaycaster));
            c.transform.SetParent(transform,false);canvas=c.GetComponent<Canvas>();canvas.renderMode=RenderMode.ScreenSpaceOverlay;canvas.sortingOrder=100;
            var scaler=c.GetComponent<CanvasScaler>();scaler.uiScaleMode=CanvasScaler.ScaleMode.ScaleWithScreenSize;scaler.referenceResolution=new Vector2(1080,1920);scaler.matchWidthOrHeight=.5f;
            rounded=MakeRounded();buttonGradient=MakeRounded(true); safe=CreateRect(c.transform,"Safe Area");SafeArea();
            if(EventSystem.current==null){var ev=new GameObject("FiberClash Input",typeof(EventSystem),typeof(InputSystemUIInputModule));ev.transform.SetParent(transform,false);ev.GetComponent<InputSystemUIInputModule>().AssignDefaultActions();}
            else if(EventSystem.current.GetComponent<InputSystemUIInputModule>()==null){var m=EventSystem.current.gameObject.AddComponent<InputSystemUIInputModule>();m.AssignDefaultActions();}
        }
        void SafeArea()
        {
            if(safe==null)return; Rect a=Screen.safeArea;
            float w=Mathf.Min(a.width,a.height*9f/16f),x=a.center.x-w*.5f;
            safe.anchorMin=new Vector2(x/Mathf.Max(1,Screen.width),a.yMin/Mathf.Max(1,Screen.height));
            safe.anchorMax=new Vector2((x+w)/Mathf.Max(1,Screen.width),a.yMax/Mathf.Max(1,Screen.height));
            safe.offsetMin=safe.offsetMax=Vector2.zero;
        }
        Sprite MakeRounded(bool shaded=false)
        {
            const int n=64;var tex=new Texture2D(n,n,TextureFormat.RGBA32,false);tex.wrapMode=TextureWrapMode.Clamp;
            var px=new Color[n*n];for(int y=0;y<n;y++)for(int x=0;x<n;x++){
                float dx=Mathf.Max(0,Mathf.Abs(x-31.5f)-19),dy=Mathf.Max(0,Mathf.Abs(y-31.5f)-19);
                float shade=shaded?Mathf.Lerp(.62f,1,y/(float)(n-1)):1;
                px[y*n+x]=new Color(shade,shade,shade,Mathf.Clamp01(12.5f-Mathf.Sqrt(dx*dx+dy*dy)));
            }tex.SetPixels(px);tex.Apply();return Sprite.Create(tex,new Rect(0,0,n,n),new Vector2(.5f,.5f),100,0,SpriteMeshType.FullRect,new Vector4(14,14,14,14));
        }
        void FitArt(RawImage art)
        {
            if(art.texture==null)return;
            var rect=art.rectTransform; if(art.GetComponent<AspectRatioFitter>()==null){var holder=CreateRect(rect.parent,"Art bounds");holder.anchorMin=rect.anchorMin;holder.anchorMax=rect.anchorMax;holder.offsetMin=rect.offsetMin;holder.offsetMax=rect.offsetMax;rect.SetParent(holder,false);Place(rect,0,0,1,1);} var fit=art.GetComponent<AspectRatioFitter>();if(fit==null)fit=art.gameObject.AddComponent<AspectRatioFitter>();
            fit.aspectMode=AspectRatioFitter.AspectMode.FitInParent;fit.aspectRatio=(float)art.texture.width/art.texture.height;
        }
        void Track(bool combat)
        {
            if(music==null)return;
            bool changed=combatMusic!=combat;combatMusic=combat;
            ApplyVolume();
            if(combat){if(changed||!music.isPlaying)NextBattleTrack();return;}
            var clip=introTrack??theme;
            if(music.clip==clip&&music.isPlaying)return;
            music.clip=clip;music.loop=true;music.Play();
        }
        void NextBattleTrack()
        {
            if(playlist.Count==0){music.clip=theme;music.loop=true;music.Play();return;}
            int next=playlist.Count==1?0:lastTrack<0?UnityEngine.Random.Range(0,playlist.Count):(lastTrack+UnityEngine.Random.Range(1,playlist.Count))%playlist.Count;
            lastTrack=next;music.clip=playlist[next];music.loop=false;music.Play();
        }
        void ApplyVolume(){if(music!=null)music.volume=combatMusic?battleVolume:menuVolume;if(sfx!=null)sfx.volume=soundVolume;}
        void VolumeSlider(Transform parent,string title,float value,float bottom,System.Action<float> change)
        {
            var holder=Panel(parent,"Volume "+title,panel,.10f,bottom,.90f,bottom+.095f);
            var label=Label(holder,title+"  "+Mathf.RoundToInt(value*100)+"%",30,white);Place(label.rectTransform,.04f,.52f,.96f,1);
            var root=CreateRect(holder,"Slider");Place(root,.07f,.13f,.93f,.46f);
            var slider=root.gameObject.AddComponent<Slider>();slider.minValue=0;slider.maxValue=1;
            var track=Panel(root,"Track",new Color(.025f,.045f,.085f),0,.30f,1,.70f);track.GetComponent<Image>().raycastTarget=false;
            var fillArea=CreateRect(root,"Fill area");Place(fillArea,0,.30f,1,.70f,12,0,12,0);
            var fill=Panel(fillArea,"Fill",blue);fill.GetComponent<Image>().raycastTarget=false;slider.fillRect=fill;
            var handles=CreateRect(root,"Handles");Place(handles,0,0,1,1,14,0,14,0);
            var handle=Panel(handles,"Handle",white);handle.anchorMin=handle.anchorMax=new Vector2(0,.5f);handle.sizeDelta=new Vector2(28,36);handle.anchoredPosition=Vector2.zero;
            slider.handleRect=handle;slider.targetGraphic=handle.GetComponent<Image>();slider.value=value;
            slider.onValueChanged.AddListener(v=>{label.text=title+"  "+Mathf.RoundToInt(v*100)+"%";change(v);ApplyVolume();PlayerPrefs.Save();});
        }
        RectTransform CreateRect(Transform p,string name)
        {var o=new GameObject(name,typeof(RectTransform));var r=o.GetComponent<RectTransform>();r.SetParent(p,false);return r;}
        void Place(RectTransform r,float l,float b,float rr,float t,float pl=0,float pb=0,float pr=0,float pt=0)
        {r.anchorMin=new Vector2(l,b);r.anchorMax=new Vector2(rr,t);r.offsetMin=new Vector2(pl,pb);r.offsetMax=new Vector2(-pr,-pt);}
        RectTransform Panel(Transform p,string name,Color color,float l=0,float b=0,float rr=1,float t=1,float pad=0)
        {var r=CreateRect(p,name);Place(r,l,b,rr,t,pad,pad,pad,pad);var img=r.gameObject.AddComponent<Image>();img.color=color;return r;}
        Text Label(Transform p,string value,int size,Color color,TextAnchor anchor=TextAnchor.MiddleCenter)
        {
            var r=CreateRect(p,"Text");Place(r,0,0,1,1);var t=r.gameObject.AddComponent<Text>();t.font=font;t.text=value;t.fontSize=size;t.color=color;t.alignment=anchor;t.fontStyle=FontStyle.Bold;t.supportRichText=false;t.raycastTarget=false;t.resizeTextForBestFit=true;t.resizeTextMinSize=Mathf.Max(12,size/2);t.resizeTextMaxSize=size;return t;
        }
        Button Button(Transform p,string value,Color color,Action action,float l,float b,float rr,float t,int size=35)
        {var r=Panel(p,"Button "+value,color,l,b,rr,t,6);var graphic=r.GetComponent<Image>();graphic.sprite=rounded;graphic.type=Image.Type.Sliced;var shadow=r.gameObject.AddComponent<Shadow>();shadow.effectColor=new Color(0,0,0,.65f);shadow.effectDistance=new Vector2(0,-5);var btn=r.gameObject.AddComponent<Button>();btn.targetGraphic=r.GetComponent<Image>();var colors=btn.colors;colors.highlightedColor=new Color(1.13f,1.13f,1.13f);colors.pressedColor=new Color(.8f,.8f,.8f);btn.colors=colors;Label(r,value,size,white);btn.onClick.AddListener(()=>{Play(ping);action();});return btn;}
        void SetPage(string name,Color color)
        {
            arena.CloseShowcase();if(page!=null){page.gameObject.SetActive(false);Destroy(page.gameObject);}
            if(homeBackdrop!=null){homeBackdrop.gameObject.SetActive(false);Destroy(homeBackdrop.gameObject);homeBackdrop=null;}homeItems.Clear();homeFades.Clear();homeSparks.Clear();homeLogo=null;homeHero=null;homeArt=null;
            screen=name;board=null;healthLayer=null;bars.Clear();
            page=Panel(safe,name,color);page.GetComponent<Image>().raycastTarget=false;
            Canvas.ForceUpdateCanvases();var corners=new Vector3[4];safe.GetWorldCorners(corners);var lo=RectTransformUtility.WorldToScreenPoint(null,corners[0]);var hi=RectTransformUtility.WorldToScreenPoint(null,corners[2]);arena.SetViewport(Rect.MinMaxRect(lo.x/Screen.width,lo.y/Screen.height,hi.x/Screen.width,hi.y/Screen.height));arena.HidePreview();Track(name=="Battle");
        }
        void StopBattle(){if(!startingFriendly){CloseLan();localTeam=0;}EndBattleIntro();announced.Clear();battle=null;paused=false;finished=false;selected=-1;arena.Clear();bars.Clear();audible.Clear();}
        void Header(string title)
        {
            var top=Panel(page,"Header",navy,0,.91f,1,1);
            Label(top,title,46,white);Button(top,"‹",panel,ShowHome,0,.05f,.12f,.95f,52);
            var wallet=Label(page,"€ "+progress.Data.euros+"    ◆ "+progress.Data.crystals+"    ♜ "+progress.Data.trophies,30,gold);
            Place(wallet.rectTransform,0,.865f,1,.91f);
        }
        Texture2D HomeGradient()
        {
            if(homeGradient!=null)return homeGradient;
            const int w=128,h=256;homeGradient=new Texture2D(w,h,TextureFormat.RGBA32,false);homeGradient.wrapMode=TextureWrapMode.Clamp;
            var pixels=new Color[w*h];
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                float u=x/(float)(w-1),v=y/(float)(h-1);
                float halo=Mathf.Exp(-((u-.5f)*(u-.5f)*7+(v-.54f)*(v-.54f)*10));
                float d=Mathf.Min(Mathf.Abs(Mathf.Repeat(u*7+v*13,.999f)-.5f),Mathf.Abs(Mathf.Repeat(u*7-v*13,.999f)-.5f));
                var c=Color.Lerp(new Color(.035f,.055f,.16f),new Color(.32f,.14f,.51f),halo);c*=Mathf.Lerp(.70f,1,Mathf.Clamp01(d*35));c.a=1;
                pixels[y*w+x]=c;
            }
            homeGradient.SetPixels(pixels);homeGradient.Apply();return homeGradient;
        }
        RectTransform HomePanel(Transform p,string name,Color c,float l,float b,float rr,float t)
        {
            var r=Panel(p,name,c,l,b,rr,t);var img=r.GetComponent<Image>();img.sprite=rounded;img.type=Image.Type.Sliced;img.raycastTarget=false;return r;
        }
        void AnimateHomeItem(RectTransform r)
        {
            var cg=r.gameObject.AddComponent<CanvasGroup>();cg.alpha=0;homeItems.Add(r);homeFades.Add(cg);
        }
        void HomeButton(string title,string subtitle,Color color,float l,float b,float rr,float t,Action action,bool primary=false)
        {
            var shell=HomePanel(page,"Menu "+title,new Color(.015f,.024f,.055f),l,b,rr,t);
            var border=HomePanel(shell,"Metal rim",primary?new Color(1,.70f,.20f):new Color(.28f,.42f,.66f),0,.05f,1,1);
            var face=HomePanel(border,"Button face",color,.018f,.08f,.982f,.97f);
            var shine=HomePanel(face,"Top highlight",new Color(1,1,1,.19f),.025f,.55f,.975f,.96f);
            var btn=face.gameObject.AddComponent<Button>();var im=face.GetComponent<Image>();im.sprite=buttonGradient;im.raycastTarget=true;btn.targetGraphic=im;
            var colors=btn.colors;colors.highlightedColor=new Color(1.13f,1.13f,1.13f);colors.pressedColor=new Color(.70f,.78f,.90f);btn.colors=colors;
            var label=Label(face,title,primary?60:39,white);Place(label.rectTransform,.035f,subtitle.Length>0?.30f:.04f,.965f,.96f);
            var shadow=label.gameObject.AddComponent<Outline>();shadow.effectColor=new Color(.025f,.02f,.06f,.95f);shadow.effectDistance=new Vector2(2,-3);
            if(subtitle.Length>0){var sub=Label(face,subtitle,25,new Color(.88f,.93f,1));Place(sub.rectTransform,.05f,.03f,.95f,.34f);}
            btn.onClick.AddListener(()=>{Play(ping);action();});AnimateHomeItem(shell);
        }
        void ReferenceBackground()
        {
            homeBackdrop=CreateRect(canvas.transform,"Full screen diamond background");homeBackdrop.SetAsFirstSibling();Place(homeBackdrop,0,0,1,1);
            var bg=homeBackdrop.gameObject.AddComponent<RawImage>();bg.texture=HomeGradient();bg.raycastTarget=false;homeAge=0;
        }
        bool MenuIcon(Transform parent,string key,float l,float b,float rr,float t)
        {
            var tex=Resources.Load<Texture2D>("FiberClash/Menu/"+key);if(tex==null)return false;
            var rect=CreateRect(parent,"Icon "+key);Place(rect,l,b,rr,t);var img=rect.gameObject.AddComponent<RawImage>();img.texture=tex;img.raycastTarget=false;FitArt(img);return true;
        }
        void ReferenceWallet()
        {
            var top=HomePanel(page,"Resources",new Color(.035f,.075f,.15f),.015f,.935f,.985f,.982f);
            string[] vals={progress.Data.trophies.ToString(),progress.Data.euros.ToString("N0"),progress.Data.crystals.ToString("N0")};string[] keys={"trophy","coin","gem"};string[] fallback={"♜ ","€ ","◆ "};
            Color[] accents={new Color(.20f,.83f,1),gold,new Color(.42f,1,.48f)};
            for(int i=0;i<3;i++){var tile=HomePanel(top,"Balance",new Color(.06f,.16f,.29f),i/3f+.007f,.07f,(i+1)/3f-.007f,.93f);bool has=MenuIcon(tile,keys[i],.01f,.02f,.25f,.98f);var label=Label(tile,(has?"":fallback[i])+vals[i],37,accents[i]);if(has)Place(label.rectTransform,.25f,0,.98f,1);var outline=label.gameObject.AddComponent<Outline>();outline.effectColor=Color.black;outline.effectDistance=new Vector2(2,-2);}
        }
        void ReferenceNav(string active)
        {
            var nav=HomePanel(page,"Bottom navigation",new Color(.18f,.31f,.43f),0,0,1,.079f);
            string[] names={T("МАГАЗИН","NEGOZIO"),T("КАРТЫ","CARTE"),T("БОЙ","BATTAGLIA"),T("СОБЫТИЯ","EVENTI"),T("ДРУЗЬЯ","AMICI")};
            string[] icons={"€","▣","⚔","★","♟"};
            Action[] actions={ ()=>ShowCollection(true),()=>ShowCollection(false),ShowHome,ShowLocalEvents,ShowFriendly };
            string[] ids={"Shop","Collection","Home","Events","Friendly"};
            for(int i=0;i<5;i++){
                int k=i;bool chosen=active==ids[i];
                var tile=HomePanel(nav,"Navigation "+ids[i],chosen?new Color(.13f,.52f,.81f):new Color(.18f,.27f,.40f),i*.2f+.002f,.025f,(i+1)*.2f-.002f,.98f);
                if(!MenuIcon(tile,new[]{"shop","cards","battle","events","friends"}[i],.10f,.30f,.90f,.98f)){var icon=Label(tile,icons[i],65,chosen?gold:new Color(.65f,.87f,1));Place(icon.rectTransform,0,.33f,1,1);}
                var title=Label(tile,names[i],25,white);Place(title.rectTransform,.02f,0,.98f,.38f);
                var outline=title.gameObject.AddComponent<Outline>();outline.effectColor=Color.black;outline.effectDistance=new Vector2(1.5f,-1.5f);
                var im=tile.GetComponent<Image>();im.raycastTarget=true;var btn=tile.gameObject.AddComponent<Button>();btn.targetGraphic=im;btn.onClick.AddListener(()=>{Play(ping);actions[k]();});
            }
        }
        void ReferenceIcon(string icon,string caption,float bottom,Action action,Color color)
        {
            var outer=HomePanel(page,"Shortcut "+caption,new Color(.035f,.19f,.36f),.018f,bottom,.172f,bottom+.088f);
            var inner=HomePanel(outer,"Rim",color,.06f,.08f,.94f,.95f);
            string key=icon=="▣"?"cards":icon=="€"?"shop":icon=="★"?"events":"battle";if(!MenuIcon(inner,key,.08f,.27f,.92f,.98f)){var symbol=Label(inner,icon,58,gold);Place(symbol.rectTransform,0,.27f,1,1);}
            var text=Label(inner,caption,20,white);Place(text.rectTransform,.01f,0,.99f,.35f);
            var image=inner.GetComponent<Image>();image.raycastTarget=true;var btn=inner.gameObject.AddComponent<Button>();btn.targetGraphic=image;btn.onClick.AddListener(()=>{Play(ping);action();});
        }
        void ShowModes()
        {
            StopBattle();SetPage("Modes",Color.clear);ReferenceBackground();ReferenceWallet();
            var ribbon=HomePanel(page,"Mode heading",new Color(.79f,.19f,.09f),0,.81f,1,.90f);Label(ribbon,T("ИГРОВЫЕ РЕЖИМЫ","MODALITÀ DI GIOCO"),51,white);
            ModeTile(T("ПУТЬ К СЛАВЕ","VIA DELLA GLORIA"),T("1 × 1 • против ИИ","1 × 1 • contro IA"),"BRUCE","♜",blue,.59f,()=>StartBattle(false));
            ModeTile(T("КАМПАНИЯ","CAMPAGNA"),T("Миссия ","Missione ")+(progress.Data.mission+1),"ROMA_DEATH_SPLICER","★",purple,.37f,()=>StartBattle(true));
            ModeTile(T("ДРУЖЕСКИЙ БОЙ","AMICHEVOLE"),T("Два игрока • Wi-Fi","Due giocatori • Wi-Fi"),"PORTAL_DUO","⚔",new Color(.88f,.33f,.08f),.15f,ShowFriendly);
            ReferenceNav("Home");
        }
        void ModeTile(string title,string subtitle,string id,string icon,Color color,float y,Action action)
        {
            var shell=HomePanel(page,"Mode ticket",new Color(.05f,.04f,.15f),.025f,y,.975f,y+.195f);
            var face=HomePanel(shell,"Ticket face",color,.01f,.04f,.99f,.99f);
            var art=CreateRect(face,"Illustration");Place(art,.32f,.04f,.68f,.96f);var img=art.gameObject.AddComponent<RawImage>();img.texture=catalog.Art(id);img.raycastTarget=false;FitArt(img);
            var label=Label(face,title,37,white,TextAnchor.MiddleLeft);Place(label.rectTransform,.035f,.53f,.68f,.95f);
            var shadow=label.gameObject.AddComponent<Outline>();shadow.effectColor=Color.black;shadow.effectDistance=new Vector2(2,-2);
            var sub=Label(face,subtitle,28,white,TextAnchor.MiddleLeft);Place(sub.rectTransform,.035f,.09f,.67f,.46f);
            var right=HomePanel(face,"Ticket stub",new Color(1,1,1,.16f),.70f,0,1,1);if(!MenuIcon(right,icon=="♜"?"trophy":icon=="★"?"events":"battle",.10f,.10f,.90f,.90f))Label(right,icon,100,gold);
            var im=face.GetComponent<Image>();im.raycastTarget=true;var btn=face.gameObject.AddComponent<Button>();btn.targetGraphic=im;btn.onClick.AddListener(()=>{Play(ping);action();});
        }
        void ShowLocalEvents()
        {
            StopBattle();SetPage("Events",Color.clear);ReferenceBackground();ReferenceWallet();
            var title=HomePanel(page,"Season header",new Color(.75f,.36f,.07f),.035f,.81f,.965f,.91f);Label(title,"FIBER PASS",60,gold);
            var info=Label(page,T("Награды за победы • офлайн","Premi per vittorie • offline"),30,white);Place(info.rectTransform,0,.75f,1,.81f);
            int claimed=PlayerPrefs.GetInt("FC.SeasonClaim",0);var content=Scroll(page,.09f,.73f,30,126);
            for(int i=1;i<=30;i++){
                int tier=i;var row=Cell(content,i-1,0,1,126,i%2==0?new Color(.34f,.13f,.42f):new Color(.43f,.24f,.13f));
                var number=Label(row,"★ "+i,36,gold);Place(number.rectTransform,.02f,.06f,.23f,.94f);
                var reward=Label(row,"+"+(i*100)+" €   +"+(i*2)+" ◆",32,white);Place(reward.rectTransform,.24f,.06f,.66f,.94f);
                bool ready=progress.Data.wins>=i&&claimed==i-1;
                string status=claimed>=i?"✓":ready?T("ЗАБРАТЬ","RITIRA"):T("ЗАКРЫТО","BLOCCATO");
                var btn=Button(row,status,ready?blue:panel,()=>{if(PlayerPrefs.GetInt("FC.SeasonClaim",0)==tier-1&&progress.Data.wins>=tier){progress.Data.euros=Math.Min(100000000,progress.Data.euros+tier*100);progress.Data.crystals=Math.Min(100000000,progress.Data.crystals+tier*2);PlayerPrefs.SetInt("FC.SeasonClaim",tier);progress.Save();ShowLocalEvents();}},.67f,.06f,.99f,.94f,25);btn.interactable=ready;
            }
            ReferenceNav("Events");
        }
        void ShowHome()
        {
            StopBattle();SetPage("Home",Color.clear);ReferenceBackground();ReferenceWallet();
            var profile=HomePanel(page,"Player banner",new Color(.22f,.13f,.36f),.012f,.758f,.572f,.917f);
            var banner=CreateRect(profile,"Player art");Place(banner,.01f,.32f,.99f,.98f);var bannerArt=banner.gameObject.AddComponent<RawImage>();bannerArt.texture=catalog.Art("PORTAL_DUO");bannerArt.raycastTarget=false;FitArt(bannerArt);
            var pname=Label(profile,progress.Data.playerName,35,white,TextAnchor.MiddleLeft);Place(pname.rectTransform,.035f,.10f,.95f,.33f);
            var team=Label(profile,"MESA FIBER SOLUTIONS",21,new Color(.57f,.87f,1),TextAnchor.MiddleLeft);Place(team.rectTransform,.035f,0,.95f,.14f);
            HomeButton("♟","",purple,.585f,.858f,.71f,.917f,ShowFriendly);
            HomeButton("★","",purple,.72f,.858f,.845f,.917f,ShowLocalEvents);
            HomeButton("≡","",purple,.855f,.858f,.98f,.917f,ShowSettings);
            HomeButton("FIBER PASS",progress.Data.wins+" / 30",new Color(.96f,.56f,.07f),.59f,.758f,.98f,.849f,ShowLocalEvents,true);
            var frame=HomePanel(page,"Hero chamber",new Color(.24f,.12f,.43f),.13f,.31f,.985f,.747f);
            homeHero=CreateRect(frame,"Hero viewport");Place(homeHero,.025f,.14f,.975f,.98f);homeArt=homeHero.gameObject.AddComponent<RawImage>();homeArt.raycastTarget=false;
            string id=showcaseIds[showcaseIndex%showcaseIds.Length];if(!catalog.ById.ContainsKey(id))id="BRUCE";
            var rt=arena.OpenShowcase(id);homeArt.texture=rt!=null?(Texture)rt:catalog.Art(id);FitArt(homeArt);
            var baseplate=HomePanel(frame,"Hero name",new Color(.28f,.15f,.12f),.10f,.018f,.90f,.15f);
            var caption=Label(baseplate,catalog.ById[id].shortName+" • Lv "+progress.Get(id).level,36,white);Place(caption.rectTransform,.035f,.11f,.965f,.96f);
            ReferenceIcon("▣",T("КАРТЫ","CARTE"),.646f,()=>ShowCollection(false),blue);
            ReferenceIcon("€",T("МАГАЗИН","SHOP"),.545f,()=>ShowCollection(true),new Color(.84f,.47f,.08f));
            ReferenceIcon("★",T("НАГРАДЫ","PREMI"),.444f,ShowLocalEvents,blue);
            ReferenceIcon("⚔",T("РЕЖИМЫ","MODI"),.343f,ShowModes,purple);
            Button(page,"‹",purple,()=>{showcaseIndex=(showcaseIndex+showcaseIds.Length-1)%showcaseIds.Length;ShowHome();},.19f,.32f,.29f,.38f,45);
            Button(page,"›",purple,()=>{showcaseIndex=(showcaseIndex+1)%showcaseIds.Length;ShowHome();},.85f,.32f,.95f,.38f,45);
            var streak=HomePanel(page,"Win progress",new Color(.18f,.10f,.30f),.29f,.246f,.75f,.302f);
            for(int j=0;j<4;j++){var tile=HomePanel(streak,"Progress marker",new Color(.39f,.24f,.58f),j*.25f+.015f,.09f,(j+1)*.25f-.015f,.91f);Label(tile,progress.Data.wins%4>j?"✓":j==3?"★":"·",40,gold);}
            HomeButton(T("КАРТЫ","CARTE"),"",purple,.10f,.126f,.31f,.236f,()=>ShowCollection(false));
            HomeButton(T("В БОЙ","BATTAGLIA"),"",new Color(1,.70f,.045f),.32f,.126f,.70f,.236f,()=>StartBattle(false),true);
            HomeButton("★",T("РЕЖИМЫ","MODI"),purple,.71f,.126f,.92f,.236f,ShowModes);
            Button(page,"FIBER CLASH • "+catalog.Data.cards.Length,new Color(.075f,.06f,.18f),()=>{if(Time.unscaledTime-secretTapTime>2.5f)secretTaps=0;secretTapTime=Time.unscaledTime;if(++secretTaps>=5){secretTaps=0;ShowSecret();}},.12f,.083f,.88f,.12f,19);
            ReferenceNav("Home");
        }
        void ShowFriendly()
        {
            StopBattle();SetPage("Friendly",Color.clear);ReferenceBackground();Header(T("ДРУЖЕСКИЙ БОЙ","AMICHEVOLE"));
            var box=HomePanel(page,"LAN room",panel,.06f,.61f,.94f,.83f);
            var info=Label(box,T("Два устройства в одной Wi-Fi сети.\nУровень карт: 11 • Без трофеев","Due dispositivi sulla stessa rete Wi-Fi.\nCarte livello 11 • Nessun trofeo"),33,white);Place(info.rectTransform,.04f,.05f,.96f,.95f);
            Button(page,T("СОЗДАТЬ КОМНАТУ","CREA STANZA"),blue,()=>BeginLan(true),.08f,.50f,.92f,.59f,39);
            var field=HomePanel(page,"Host IP",new Color(.14f,.22f,.33f),.08f,.39f,.92f,.48f);field.GetComponent<Image>().raycastTarget=true;
            lanIP=field.gameObject.AddComponent<InputField>();var entered=Label(field,"",36,white);Place(entered.rectTransform,.03f,0,.97f,1);var placeholder=Label(field,"192.168.1.10",36,new Color(.55f,.65f,.77f));Place(placeholder.rectTransform,.03f,0,.97f,1);
            entered.resizeTextForBestFit=false;lanIP.textComponent=entered;lanIP.placeholder=placeholder;lanIP.characterLimit=15;lanIP.text=PlayerPrefs.GetString("FC.FriendIP","");
            Button(page,T("ПОДКЛЮЧИТЬСЯ","CONNETTI"),purple,()=>BeginLan(false),.08f,.28f,.92f,.37f,38);
            lanStatus=Label(page,T("Введите IP устройства друга","Inserisci IP del dispositivo amico"),30,gold);Place(lanStatus.rectTransform,.06f,.14f,.94f,.26f);
            ReferenceNav("Friendly");
        }
        void CloseLan()
        {
            lan?.Dispose();lan=null;lanHello=false;remoteMoves.Clear();
        }
        void BeginLan(bool host)
        {
            string ip=lanIP!=null?lanIP.text.Trim():"";CloseLan();lan=new FCLan();lanLast=Time.unscaledTime;
            try{
                if(host){lan.Listen();lanStatus.text=T("Ожидание друга. IP: ","Attesa amico. IP: ")+FCLan.Address()+": "+FCLan.Port;}
                else{PlayerPrefs.SetString("FC.FriendIP",ip);PlayerPrefs.Save();lan.Connect(ip);lanStatus.text=T("Подключение…","Connessione…");}
            }catch(Exception e){lanStatus.text=e.Message;CloseLan();}
        }
        string[] ParseDeck(string text)
        {
            var ids=text.Split(',');return ids.Length==8&&ids.Distinct().Count()==8&&ids.All(id=>catalog.ById.ContainsKey(id))?ids:null;
        }
        void StartFriendly(string[] host,string[] guest,int seed)
        {
            startingFriendly=true;localTeam=lan.Host?0:1;
            try{StartBattle(false,host,guest,seed);}finally{startingFriendly=false;}
        }
        void NetworkLost(string error)
        {
            bool inMatch=battle!=null&&battle.Friendly;CloseLan();
            if(inMatch){ShowHome();Toast(T("Соединение прервано: ","Connessione interrotta: ")+error);}
            else if(lanStatus!=null)lanStatus.text=error;
        }
        void PollLan()
        {
            if(lan==null)return;lan.Poll();
            if(lan.Error!=null){if(finished){CloseLan();return;}NetworkLost(lan.Error);return;}
            if(!lan.Connected){if(!lan.Host&&Time.unscaledTime-lanLast>20)NetworkLost("Connection timeout");return;}
            if(!lanHello){lanHello=true;lanLast=Time.unscaledTime;if(!lan.Host)lan.Send("HELLO|1|"+string.Join(",",progress.Data.deck));}
            while(lan!=null&&lan.Take(out var msg)){
                lanLast=Time.unscaledTime;var p=msg.Split('|');
                if(p[0]=="HELLO"&&lan.Host&&battle==null&&p.Length==3&&p[1]=="1"){
                    var guest=ParseDeck(p[2]);var host=progress.Data.deck.ToArray();if(guest==null){NetworkLost("Invalid deck");return;}
                    int seed=Environment.TickCount;lan.Send("START|"+seed+"|"+string.Join(",",host)+"|"+string.Join(",",guest));StartFriendly(host,guest,seed);
                }else if(p[0]=="START"&&!lan.Host&&battle==null&&p.Length==4&&int.TryParse(p[1],out int seed)){
                    var host=ParseDeck(p[2]);var guest=ParseDeck(p[3]);if(host==null||guest==null){NetworkLost("Invalid deck");return;}StartFriendly(host,guest,seed);
                }else if(battle!=null&&battle.Friendly&&!finished){
                    if(p[0]=="MOVE"&&lan.Host&&p.Length==4){if(remoteMoves.Count<32)remoteMoves.Enqueue(msg);}
                    else if(p[0]=="PLAY"&&!lan.Host&&p.Length==5&&int.TryParse(p[1],out int team)&&team>=0&&team<=1&&int.TryParse(p[2],out int slot)&&int.TryParse(p[3],out int x)&&int.TryParse(p[4],out int y))battle.Deploy(team,slot,new Vector2(x/100f,y/100f));
                    else if(p[0]=="TICK"&&!lan.Host){battle.Step(.05f);if(Mathf.FloorToInt(battle.Elapsed*20)%40==0)lan.Send("PING");}
                }
            }
            if(lan!=null&&Time.unscaledTime-lanLast>20&&!finished&&(!lan.Host||battle!=null))NetworkLost("Connection timeout");
        }
        bool LanDeploy(int team,int slot,int x,int y)
        {
            if(!battle.Deploy(team,slot,new Vector2(x/100f,y/100f)))return false;
            lan.Send("PLAY|"+team+"|"+slot+"|"+x+"|"+y);return true;
        }
        void ShowSecret()
        {
            StopBattle();SetPage("Local test tools",navy);Header(T("СЕКРЕТНОЕ МЕНЮ","MENU SEGRETO"));
            Button(page,"+10 000 €",blue,()=>{progress.Data.euros=Math.Min(100000000,progress.Data.euros+10000);progress.Save();ShowSecret();},.04f,.78f,.49f,.86f);
            Button(page,"+1 000 ◆",purple,()=>{progress.Data.crystals=Math.Min(100000000,progress.Data.crystals+1000);progress.Save();ShowSecret();},.51f,.78f,.96f,.86f);
            Button(page,T("ОТКРЫТЬ ВСЕ","SBLOCCA TUTTE"),blue,()=>{foreach(var c in catalog.Data.cards)progress.Get(c.id).unlocked=true;progress.Save();ShowSecret();},.04f,.69f,.49f,.77f,30);
            Button(page,T("ВСЕ УРОВЕНЬ 14","TUTTE LIV. 14"),purple,()=>{foreach(var c in catalog.Data.cards){var o=progress.Get(c.id);o.unlocked=true;o.level=14;}progress.Save();ShowSecret();},.51f,.69f,.96f,.77f,30);
            var all=catalog.Data.cards;int pages=Mathf.Max(1,(all.Length+7)/8);secretPage=Mathf.Clamp(secretPage,0,pages-1);
            int i=0;foreach(var c in all.Skip(secretPage*8).Take(8)){
                var id=c.id;var owned=progress.Get(id);float top=.67f-i*.068f;var row=HomePanel(page,id,panel,.03f,top-.062f,.97f,top);
                var txt=Label(row,c.shortName+" • "+(owned.unlocked?"Lv "+owned.level:"LOCK"),27,white);Place(txt.rectTransform,.02f,0,.56f,1);
                Button(row,T("ОТКРЫТЬ","SBLOCCA"),blue,()=>{owned.unlocked=true;progress.Save();ShowSecret();},.56f,.03f,.80f,.97f,20);
                Button(row,"Lv +",purple,()=>{owned.unlocked=true;owned.level=Math.Min(14,owned.level+1);progress.Save();ShowSecret();},.81f,.03f,1,.97f,26);i++;
            }
            Button(page,"‹",panel,()=>{secretPage--;ShowSecret();},.04f,.035f,.30f,.11f);
            var pg=Label(page,(secretPage+1)+" / "+pages,30,gold);Place(pg.rectTransform,.30f,.035f,.70f,.11f);
            Button(page,"›",panel,()=>{secretPage++;ShowSecret();},.70f,.035f,.96f,.11f);
        }
        void TickHome(float dt)
        {
            if(homeBackdrop==null)return;homeAge+=dt;arena.TickShowcase(dt);
            if(homeLogo!=null)homeLogo.localScale=Vector3.one*(1+.018f*Mathf.Sin(homeAge*2));
            if(homeArt!=null&&!(homeArt.texture is RenderTexture))homeArt.rectTransform.localScale=Vector3.one*(1.005f+.005f*Mathf.Sin(homeAge*.45f));
            for(int i=0;i<homeItems.Count;i++){float t=Mathf.Clamp01((homeAge-i*.075f)/.38f);float ease=1-Mathf.Pow(1-t,3);homeFades[i].alpha=ease;homeItems[i].localScale=Vector3.one*Mathf.Lerp(.88f,1,ease);}
            for(int i=0;i<homeSparks.Count;i++){float x=Mathf.Repeat(i*.618034f+Mathf.Sin(homeAge*.25f+i)*.04f,1);float y=Mathf.Repeat(i*.173f+homeAge*(.026f+i%4*.009f),1);var p=homeSparks[i];p.anchorMin=p.anchorMax=new Vector2(x,y);p.anchoredPosition=Vector2.zero;p.localScale=Vector3.one*(.65f+.35f*Mathf.Sin(homeAge*2+i));}
        }
        void ShowSettings()
        {
            StopBattle();SetPage("Settings",navy);Header(T("НАСТРОЙКИ","IMPOSTAZIONI"));
            Button(page,T("Язык: русский","Lingua: italiano"),panel,()=>{progress.Data.italian=!progress.Data.italian;progress.Save();ShowSettings();},.10f,.77f,.90f,.855f);
            Button(page,T("Музыка: ","Musica: ")+(progress.Data.music?"ON":"OFF"),panel,()=>{progress.Data.music=!progress.Data.music;progress.Save();music.mute=!progress.Data.music;ShowSettings();},.10f,.68f,.49f,.765f,28);
            Button(page,T("Звуки: ","Suoni: ")+(progress.Data.sound?"ON":"OFF"),panel,()=>{progress.Data.sound=!progress.Data.sound;progress.Save();ShowSettings();},.51f,.68f,.90f,.765f,28);
            VolumeSlider(page,T("Музыка меню","Musica menu"),menuVolume,.57f,v=>{menuVolume=v;PlayerPrefs.SetFloat("FC.MenuVolume",v);});
            VolumeSlider(page,T("Музыка боя","Musica battaglia"),battleVolume,.46f,v=>{battleVolume=v;PlayerPrefs.SetFloat("FC.BattleVolume",v);});
            VolumeSlider(page,T("Звуковые эффекты","Effetti sonori"),soundVolume,.35f,v=>{soundVolume=v;PlayerPrefs.SetFloat("FC.SoundVolume",v);});
            Button(page,T("Графика: высокая","Grafica: alta"),panel,()=>{QualitySettings.shadowDistance=48;Application.targetFrameRate=60;},.10f,.245f,.90f,.335f);
            Button(page,T("Графика: экономная","Grafica: risparmio"),panel,()=>{QualitySettings.shadowDistance=16;Application.targetFrameRate=30;},.10f,.15f,.90f,.24f);
            var stats=Label(page,T("Победы: ","Vittorie: ")+progress.Data.wins+"   "+T("Поражения: ","Sconfitte: ")+progress.Data.losses,30,white);Place(stats.rectTransform,0,.04f,1,.14f);
        }
        RectTransform Scroll(Transform p,float bottom,float top,int rows,float rowHeight)
        {
            var r=Panel(p,"Scroll",panel,0,bottom,1,top,10);var scroll=r.gameObject.AddComponent<ScrollRect>();
            var vp=CreateRect(r,"Viewport");Place(vp,0,0,1,1);vp.gameObject.AddComponent<RectMask2D>();
            var content=CreateRect(vp,"Content");content.anchorMin=new Vector2(0,1);content.anchorMax=new Vector2(1,1);content.pivot=new Vector2(.5f,1);content.anchoredPosition=Vector2.zero;content.sizeDelta=new Vector2(0,Mathf.Max(100,rows*rowHeight));
            scroll.viewport=vp;scroll.content=content;scroll.horizontal=false;scroll.vertical=true;scroll.movementType=ScrollRect.MovementType.Clamped;scroll.scrollSensitivity=55;return content;
        }
        RectTransform Cell(RectTransform p,int row,int col,int columns,float height,Color c)
        {
            var r=Panel(p,"Cell",c,col/(float)columns,1,(col+1)/(float)columns,1);
            r.offsetMin=new Vector2(7,-(row+1)*height+7);r.offsetMax=new Vector2(-7,-row*height-7);return r;
        }
        void ShowCollection(bool shop)
        {
            StopBattle();SetPage(shop?"Shop":"Collection",Color.clear);ReferenceBackground();Header(shop?T("МАГАЗИН","NEGOZIO"):T("КОЛЛЕКЦИЯ","COLLEZIONE"));
            if(!shop){
                for(int i=0;i<8;i++){int slot=i;var id=progress.Data.deck[i];int row=i/4,col=i%4;
                    var tile=Panel(page,"Deck slot",i==replaceSlot?blue:panel,col*.25f,.73f-row*.083f,(col+1)*.25f,.81f-row*.083f,5);
                    Label(tile,(i+1)+". "+catalog.ById[id].shortName,26,white);
                    var btn=tile.gameObject.AddComponent<Button>();btn.targetGraphic=tile.GetComponent<Image>();btn.onClick.AddListener(()=>{replaceSlot=slot;ShowCollection(false);});}
            }else{
                Button(page,T("ЭМОЦИИ","EMOTE"),panel,ShowEmotes,0,.775f,.50f,.855f,29);
                Button(page,T("ОБМЕН","SCAMBIO"),panel,()=>{exchangeFrom="";ShowExchange();},.50f,.775f,1,.855f,29);
            }
            float filterY=shop ? .71f : .58f;
            string[] filters={"ALL","TROOP","BUILDING","SPELL"};
            string[] names={T("ВСЕ","TUTTE"),T("БОЙЦЫ","TRUPPE"),T("ЗДАНИЯ","EDIFICI"),T("МАГИЯ","MAGIE")};
            for(int i=0;i<4;i++){string key=filters[i];Button(page,names[i],filter==key?blue:panel,()=>{filter=key;ShowCollection(shop);},i*.25f,filterY,(i+1)*.25f,filterY+.06f,24);}
            // Pages avoid loading every large portrait at once on mobile.
            var all=catalog.Data.cards.Where(c=>filter=="ALL"||c.type==filter).ToList();
            int pages=Mathf.Max(1,(all.Count+15)/16);listPage=Mathf.Clamp(listPage,0,pages-1);
            var content=Scroll(page,.15f,filterY,Mathf.CeilToInt(Mathf.Min(16,all.Count-listPage*16)/4f),250);
            int k=0;
            foreach(var c in all.Skip(listPage*16).Take(16)){
                string id=c.id;var owned=progress.Get(id);var tile=Cell(content,k/4,k%4,4,250,Rarity(c));
                var pic=CreateRect(tile,"Portrait");Place(pic,.025f,.30f,.975f,.98f);var img=pic.gameObject.AddComponent<RawImage>();img.texture=catalog.Art(id);img.raycastTarget=false;FitArt(img);
                var text=Label(tile,c.shortName+"\n"+(shop?"€ "+catalog.Price(c):owned.unlocked?"Lv "+owned.level+" • "+owned.shards:"LOCKED")+"  ⚡"+c.costDbm,29,white);
                Place(text.rectTransform,.02f,0,.98f,.32f);var btn=tile.gameObject.AddComponent<Button>();btn.targetGraphic=tile.GetComponent<Image>();btn.onClick.AddListener(()=>ShowDetails(id,shop));k++;
            }
            Button(page,"‹",panel,()=>{listPage=Mathf.Max(0,listPage-1);ShowCollection(shop);},0,.082f,.25f,.145f,44);
            var pg=Label(page,(listPage+1)+" / "+pages,30,white);Place(pg.rectTransform,.25f,.082f,.75f,.145f);
            Button(page,"›",panel,()=>{listPage=Mathf.Min(pages-1,listPage+1);ShowCollection(shop);},.75f,.082f,1,.145f,44);
            ReferenceNav(shop?"Shop":"Collection");
        }
        int listPage;
        Color Rarity(CardData c)=>c.rarity=="LEGENDARY"?new Color(.49f,.31f,.10f):c.rarity=="EPIC"?new Color(.34f,.15f,.53f):c.rarity=="RARE"?new Color(.10f,.30f,.53f):panel;
        void ShowDetails(string id,bool shop)
        {
            var c=catalog.ById[id];var o=progress.Get(id);
            SetPage("Details",navy);Header(c.Title(progress.Data.italian));
            Button(page,"‹ "+T("СПИСОК","LISTA"),panel,()=>ShowCollection(shop),.02f,.79f,.32f,.86f,26);
            var pic=CreateRect(page,"Portrait");Place(pic,.12f,.52f,.88f,.79f);var raw=pic.gameObject.AddComponent<RawImage>();raw.texture=catalog.Art(id);FitArt(raw);
            var description=Label(page,c.Desc(progress.Data.italian)+"\nHP "+c.Scale(c.baseHp,o.level)+"   DMG "+c.Scale(c.baseDamage,o.level)+"   dBm "+c.costDbm,29,white);
            Place(description.rectTransform,.05f,.39f,.95f,.52f);
            Button(page,T("КУПИТЬ","COMPRA")+"  €"+catalog.Price(c),blue,()=>{if(progress.Purchase(id))ShowDetails(id,shop);else Toast(T("Недостаточно евро","Euro insufficienti"));},.02f,.31f,.50f,.39f,31);
            Button(page,T("УЛУЧШИТЬ","MIGLIORA")+"  Lv "+o.level,blue,()=>{if(progress.Upgrade(id))ShowDetails(id,shop);else Toast(T("Нужны осколки и евро","Servono frammenti ed euro"));},.50f,.31f,.98f,.39f,29);
            if(o.unlocked){
                Button(page,T("В КОЛОДУ: слот ","NEL MAZZO: slot ")+(replaceSlot+1),panel,()=>{if(progress.Replace(replaceSlot,id))ShowCollection(false);else Toast(T("Карта уже в колоде","Carta già nel mazzo"));},.02f,.24f,.98f,.31f,31);
                for(int i=0;i<catalog.Data.premiumSkins.Length;i++){var e=catalog.Data.premiumSkins[i];Button(page,(o.skin==e.id?"✓ ":"")+(progress.Data.italian?e.titleIt:e.titleRu)+"\n"+(o.skins.Contains(e.id)?"OWNED":"◆ "+e.price),purple,()=>{if(progress.Cosmetic(id,e,true))ShowDetails(id,shop);else Toast(T("Недостаточно кристаллов","Cristalli insufficienti"));},i/3f,.14f,(i+1)/3f,.24f,23);}
                for(int i=0;i<catalog.Data.mods.Length;i++){var e=catalog.Data.mods[i];Button(page,(o.mod==e.id?"✓ ":"")+(progress.Data.italian?e.titleIt:e.titleRu)+"\n"+(o.mods.Contains(e.id)?"OWNED":"€ "+e.price),panel,()=>{if(progress.Cosmetic(id,e,false))ShowDetails(id,shop);else Toast(T("Недостаточно евро","Euro insufficienti"));},i/3f,.035f,(i+1)/3f,.14f,22);}
            }
        }
        void ShowEmotes()
        {
            SetPage("Emotes",navy);Header(T("ЭМОЦИИ","EMOTE"));var content=Scroll(page,.10f,.855f,catalog.Data.emotes.Length,115);
            int i=0;foreach(var e in catalog.Data.emotes){var p=Cell(content,i++,0,1,115,panel);Button(p,e.glyph+"  "+(progress.Data.italian?e.titleIt:e.titleRu)+(progress.Data.emotes.Contains(e.id)?"   ✓":"   ◆ "+e.price),blue,()=>{if(progress.BuyEmote(e))ShowEmotes();else Toast(T("Уже куплено или мало кристаллов","Già acquistato o cristalli insufficienti"));},0,0,1,1,30);}
            Button(page,T("МАГАЗИН","NEGOZIO"),panel,()=>ShowCollection(true),.12f,.01f,.88f,.09f);
        }
        void ShowExchange()
        {
            SetPage("Exchange",navy);Header(T("ОБМЕН 10 → 5","SCAMBIO 10 → 5"));
            var candidates=catalog.Data.cards.Where(c=>string.IsNullOrEmpty(exchangeFrom)?progress.Get(c.id).shards>=10:c.id!=exchangeFrom&&c.rarity==catalog.ById[exchangeFrom].rarity).ToArray();
            var content=Scroll(page,.10f,.855f,Math.Max(1,candidates.Length),85);int i=0;
            if(candidates.Length==0){var p=Cell(content,0,0,1,85,panel);Label(p,T("Нет подходящих карт","Nessuna carta idonea"),29,white);}
            foreach(var c in candidates){string id=c.id;var p=Cell(content,i++,0,1,85,panel);Button(p,c.shortName+"  •  "+progress.Get(id).shards,blue,()=>{if(string.IsNullOrEmpty(exchangeFrom)){exchangeFrom=id;ShowExchange();}else{if(progress.Exchange(exchangeFrom,id)){exchangeFrom="";ShowExchange();}else Toast(T("Обмен недоступен","Scambio non disponibile"));}},0,0,1,1,27);}
            Button(page,T("МАГАЗИН","NEGOZIO"),panel,()=>ShowCollection(true),.12f,.01f,.88f,.09f);
        }
        void Toast(string message)
        {
            var p=Panel(safe,"Toast",new Color(.10f,.14f,.22f,.98f),.08f,.45f,.92f,.54f,6);
            Label(p,message,33,white);Destroy(p.gameObject,2);
        }
        void StartBattle(bool campaign,string[] hostDeck=null,string[] guestDeck=null,int seed=0)
        {
            StopBattle();SetPage("Battle",Color.clear);battle=new Battle(catalog,progress,campaign,hostDeck!=null?seed:Environment.TickCount,hostDeck,guestDeck);
            arena.Camera.transform.position=new Vector3(0,35,localTeam==0?-24:24);arena.Camera.transform.LookAt(Vector3.zero);
            accumulator=0;finished=false;paused=false;selected=-1;
            var top=Panel(page,"HUD",navy,0,.87f,1,1);
            clock=Label(top,"03:00",50,white);Place(clock.rectTransform,.32f,.43f,.68f,.95f);
            crowns=Label(top,"0  :  0",36,gold);Place(crowns.rectTransform,.30f,.03f,.70f,.42f);
            Button(top,"Ⅱ",panel,TogglePause,.02f,.15f,.20f,.9f,44);
            Button(top,"☻",purple,ShowBattleEmotes,.80f,.15f,.98f,.9f,42);
            board=Panel(page,"Arena tap target",new Color(0,0,0,0),0,.22f,1,.87f);
            var triggers=board.gameObject.AddComponent<EventTrigger>();
            var entry=new EventTrigger.Entry{eventID=EventTriggerType.PointerClick};entry.callback.AddListener(d=>DeployAt(((PointerEventData)d).position));triggers.triggers.Add(entry);
            var hover=new EventTrigger.Entry{eventID=EventTriggerType.Drag};hover.callback.AddListener(d=>PreviewAt(((PointerEventData)d).position));triggers.triggers.Add(hover);
            healthLayer=CreateRect(page,"World HUD");Place(healthLayer,0,0,1,1);
            var bottom=Panel(page,"Deck tray",navy,0,0,1,.22f);
            tip=Label(bottom,T("Выбери карту и коснись арены","Scegli una carta e tocca l'arena"),25,white);Place(tip.rectTransform,0,.81f,1,1);
            for(int i=0;i<4;i++){int slot=i;
                var card=Panel(bottom,"Hand "+i,panel,i*.25f,.18f,(i+1)*.25f,.81f,5);cardFrames[i]=card.GetComponent<Image>();
                var p=CreateRect(card,"Art");Place(p,.03f,.23f,.97f,.98f);cardArt[i]=p.gameObject.AddComponent<RawImage>();cardArt[i].raycastTarget=false;
                cardNames[i]=Label(card,"",24,white);Place(cardNames[i].rectTransform,.01f,0,.99f,.25f);
                cardCosts[i]=Label(card,"",36,gold);Place(cardCosts[i].rectTransform,0,.74f,.30f,1);
                var drag=card.gameObject.AddComponent<CardDrag>();drag.Click=()=>Choose(slot);drag.Begin=pnt=>{Choose(slot);PreviewAt(pnt);};drag.Move=PreviewAt;drag.End=DeployAt;
                displayed[i]=null;
            }
            var back=Panel(bottom,"Energy track",panel,.035f,.025f,.965f,.17f);
            energyFill=Panel(back,"Energy",purple);energyFill.GetComponent<Image>().raycastTarget=false;
            for(int i=1;i<10;i++){var tick=Panel(back,"Energy divider",new Color(.035f,.025f,.10f,.7f),i/10f-.002f,0,i/10f+.002f,1);tick.GetComponent<Image>().raycastTarget=false;} energy=Label(back,"5 / 10 dBm",32,white);
            emoteText=Label(page,"",42,gold);Place(emoteText.rectTransform,.1f,.76f,.9f,.865f);
            Canvas.ForceUpdateCanvases();UpdateViewport();arena.Sync(battle,.016f);UpdateHud();if(!battle.Friendly)BeginBattleIntro();
        }
        void BeginBattleIntro()
        {
            introducing=true;introAge=0;introHero=-1;voiceCooldown=0;
            var cam=arena.Camera;introRestPosition=cam.transform.position;introRestRotation=cam.transform.rotation;introRestSize=cam.orthographicSize;
            introOverlay=Panel(page,"Cinematic intro",new Color(.015f,.025f,.055f,.97f));
            var frame=introFrame=Panel(introOverlay,"Cinematic framing",new Color(.08f,.16f,.28f),.035f,.25f,.965f,.87f);
            var art=CreateRect(frame,"Hero reveal");Place(art,.015f,.015f,.985f,.985f);introPortrait=art.gameObject.AddComponent<RawImage>();introPortrait.raycastTarget=false;
            introTitle=Label(introOverlay,T("ПУТЬ НА АРЕНУ","VERSO L'ARENA"),54,gold);Place(introTitle.rectTransform,.035f,.875f,.965f,.985f);
            var footer=Label(introOverlay,T("FIBER CLASH • ПОДГОТОВКА К БОЮ","FIBER CLASH • PREPARAZIONE ALLO SCONTRO"),25,white);Place(footer.rectTransform,.04f,.16f,.96f,.24f);
            Button(introOverlay,T("ПРОПУСТИТЬ ›","SALTA ›"),panel,EndBattleIntro,.55f,.045f,.96f,.125f,31);
            var clip=Resources.Load<VideoClip>("FiberClash/Video/BattleIntro");
            if(clip!=null){
                introVideo=introOverlay.gameObject.AddComponent<VideoPlayer>();introVideo.playOnAwake=false;introVideo.source=VideoSource.VideoClip;introVideo.clip=clip;introVideo.audioOutputMode=VideoAudioOutputMode.None;
                introTexture=new RenderTexture(720,1280,0);introTexture.Create();introVideo.renderMode=VideoRenderMode.RenderTexture;introVideo.targetTexture=introTexture;
                introVideo.loopPointReached+=p=>EndBattleIntro();introVideo.errorReceived+=(p,msg)=>{Debug.LogWarning(msg);if(introVideo!=null){introVideo.Stop();Destroy(introVideo);introVideo=null;}introAge=2.2f;introHero=-1;};introVideo.Prepare();
            }
        }
        void TickBattleIntro(float dt)
        {
            introAge+=dt;
            if(introAge<2.2f){
                introOverlay.GetComponent<Image>().color=new Color(.01f,.025f,.05f,.12f);
                introFrame.gameObject.SetActive(false);
                var cam=arena.Camera;float p=Mathf.SmoothStep(0,1,introAge/2.2f);
                cam.transform.position=Vector3.Lerp(new Vector3(7,12,-22),introRestPosition,p);cam.transform.LookAt(Vector3.Lerp(new Vector3(0,1,-6),Vector3.zero,p));
                cam.orthographicSize=Mathf.Lerp(introRestSize*.52f,introRestSize,p);
                return;
            }
            if(introVideo!=null){
                introFrame.gameObject.SetActive(true);introOverlay.GetComponent<Image>().color=new Color(.015f,.025f,.055f,.98f);
                if(introVideo.isPrepared&&!introVideo.isPlaying){introPortrait.texture=introTexture;FitArt(introPortrait);introTitle.text="FIBER CLASH • NEXTGEN";introVideo.Play();}
                if(!introVideo.isPrepared&&introAge>7f){introVideo.Stop();Destroy(introVideo);introVideo=null;introAge=2.2f;introHero=-1;return;}
                if(introAge>Mathf.Max(14f,(float)introVideo.clip.length+10f))EndBattleIntro();
                return;
            }
            introOverlay.GetComponent<Image>().color=new Color(.015f,.025f,.055f,.98f);
            introFrame.gameObject.SetActive(true);
            int index=Mathf.FloorToInt((introAge-2.2f)/.8f);
            if(index>=4){EndBattleIntro();return;}
            if(index!=introHero){introHero=index;voiceCooldown=0;string id=battle.Hand[localTeam][index];introPortrait.texture=catalog.Art(id);FitArt(introPortrait);introTitle.text=catalog.ById[id].Title(progress.Data.italian);PlayHeroVoice(id,"intro");}
            introPortrait.rectTransform.localScale=Vector3.one*Mathf.Lerp(.96f,1.04f,Mathf.Repeat((introAge-2.2f)/.8f,1));
        }
        void EndBattleIntro()
        {
            if(!introducing)return;introducing=false;
            if(introVideo!=null){introVideo.Stop();introVideo.targetTexture=null;introVideo=null;}
            if(introTexture!=null){introTexture.Release();Destroy(introTexture);introTexture=null;}
            if(introOverlay!=null){introOverlay.gameObject.SetActive(false);Destroy(introOverlay.gameObject);introOverlay=null;}
            if(arena!=null){arena.Camera.transform.position=introRestPosition;arena.Camera.transform.rotation=introRestRotation;arena.Camera.orthographicSize=introRestSize;}
        }
        void PlayHeroVoice(string id,string action)
        {
            if(voiceCooldown>0||!progress.Data.sound)return;
            string key=id+"/"+(progress.Data.italian?"it":"ru")+"/"+action;
            if(!heroVoices.TryGetValue(key,out var clip)){clip=Resources.Load<AudioClip>("FiberClash/Voices/"+key)??Resources.Load<AudioClip>("FiberClash/Voices/"+id+"/"+action);heroVoices[key]=clip;}
            if(clip!=null){Play(clip,.85f);voiceCooldown=Mathf.Max(.8f,clip.length);}
        }
        void Choose(int slot){if(introducing||paused||finished||battle==null)return;selected=slot;Play(ping);UpdateHud();}
        void PreviewAt(Vector2 p)
        {
            if(introducing||battle==null||selected<0||board==null||paused||!RectTransformUtility.RectangleContainsScreenPoint(board,p,null)){arena.HidePreview();return;}
            var c=catalog.ById[battle.Hand[localTeam][selected]];var point=arena.BoardPoint(p);arena.Preview(point,battle.CanDeploy(localTeam,selected,point),c.Spell?Mathf.Max(.55f,c.splashRadius):.65f);
        }
        void DeployAt(Vector2 p)
        {
            arena.HidePreview();if(introducing||battle==null||selected<0||paused||finished||board==null||!RectTransformUtility.RectangleContainsScreenPoint(board,p,null))return;
            var point=arena.BoardPoint(p);bool ok;
            if(battle.Friendly){if(lan==null||!battle.CanDeploy(localTeam,selected,point))return;int x=Mathf.RoundToInt(point.x*100),y=Mathf.RoundToInt(point.y*100);if(lan.Host)ok=LanDeploy(0,selected,x,y);else{lan.Send("MOVE|"+selected+"|"+x+"|"+y);ok=true;}}
            else ok=battle.Deploy(0,selected,point);
            if(ok){selected=-1;Play(ping);UpdateHud();}
            else {tip.text=T("Недостаточно dBm или нельзя здесь","dBm insufficienti o zona non valida");}
        }
        void UpdateViewport()
        {
            if(board==null)return;var corners=new Vector3[4];board.GetWorldCorners(corners);
            Vector2 a=RectTransformUtility.WorldToScreenPoint(null,corners[0]),b=RectTransformUtility.WorldToScreenPoint(null,corners[2]);
            arena.SetViewport(Rect.MinMaxRect(a.x/Screen.width,a.y/Screen.height,b.x/Screen.width,b.y/Screen.height));
        }
        void UpdateHud()
        {
            if(battle==null||clock==null)return;int sec=Mathf.Max(0,Mathf.CeilToInt(battle.Remaining));clock.text=(battle.Overtime?"OT ":"")+(sec/60).ToString("00")+":"+(sec%60).ToString("00");
            crowns.text=battle.Crowns[localTeam]+"  :  "+battle.Crowns[1-localTeam];
            energy.text=battle.Energy[localTeam].ToString("0.0")+" / 10 dBm";energyFill.anchorMax=new Vector2(battle.Energy[localTeam]/10,1);
            for(int i=0;i<4;i++){
                string id=battle.Hand[localTeam][i];var c=catalog.ById[id];
                if(displayed[i]!=id){displayed[i]=id;cardNames[i].text=c.shortName;cardCosts[i].text=c.costDbm.ToString();cardArt[i].texture=catalog.Art(id);FitArt(cardArt[i]);}
                cardFrames[i].color=selected==i?blue:Rarity(c);cardArt[i].color=battle.Energy[localTeam]>=c.costDbm?white:new Color(.47f,.49f,.54f);
            }
            if(selected>=0)tip.text=catalog.ById[battle.Hand[localTeam][selected]].Title(progress.Data.italian);
            else tip.text=T("Следующая: ","Prossima: ")+catalog.ById[battle.NextCard(localTeam)].shortName;
        }
        void Health()
        {
            if(healthLayer==null||battle==null)return;var live=new HashSet<int>();
            foreach(var a in battle.Actors){
                if(a.dead)continue;live.Add(a.uid);if(!bars.TryGetValue(a.uid,out var bar)){
                    var r=CreateRect(healthLayer,"HP");r.anchorMin=r.anchorMax=new Vector2(.5f,.5f);r.pivot=new Vector2(.5f,.5f);r.sizeDelta=new Vector2(a.Tower?110:52,a.Tower?26:8);
                    var bg=r.gameObject.AddComponent<Image>();bg.color=navy;bg.raycastTarget=false;
                    var fill=Panel(r,"HP fill",a.team==localTeam?blue:new Color(.96f,.20f,.24f));fill.GetComponent<Image>().raycastTarget=false;
                    var txt=a.Tower?Label(r,a.towerKind,19,white):null;bar=new Bar{root=r,fill=fill,label=txt};bars.Add(a.uid,bar);
                }
                var pos=arena.Camera.WorldToScreenPoint(ArenaView.World(a.pos,a.Tower?(a.towerKind=="ARLO"?4:3):a.Flying?1.8f:a.card.id=="BRUCE"?1.05f:1.9f));
                if(RectTransformUtility.ScreenPointToLocalPointInRectangle(healthLayer,pos,null,out var local))bar.root.anchoredPosition=local;
                bar.root.gameObject.SetActive(board!=null&&RectTransformUtility.RectangleContainsScreenPoint(board,pos,null));
                bar.fill.anchorMax=new Vector2(Mathf.Clamp01(a.hp/a.maxHp),1);if(bar.label!=null)bar.label.text=Mathf.CeilToInt(a.hp).ToString();
            }
            foreach(var id in bars.Keys.ToArray())if(!live.Contains(id)){Destroy(bars[id].root.gameObject);bars.Remove(id);}
        }
        void TogglePause()
        {
            if(introducing||paused||finished||battle==null)return;if(battle.Friendly){ShowHome();return;}paused=true;
            var modal=Panel(page,"Pause",new Color(0,0,0,.85f));var p=Panel(modal,"Panel",panel,.08f,.36f,.92f,.65f);
            Label(p,T("ПАУЗА","PAUSA"),48,white);
            Button(p,T("ПРОДОЛЖИТЬ","CONTINUA"),blue,()=>{paused=false;Destroy(modal.gameObject);},.10f,.34f,.90f,.58f,32);
            Button(p,T("ВЫЙТИ","ESCI"),panel,()=>{progress.Finish(1,false);ShowHome();},.10f,.06f,.90f,.30f,32);
        }
        void ShowBattleEmotes()
        {
            if(introducing||battle==null||finished)return;
            var modal=Panel(page,"Emote picker",panel,.10f,.60f,.90f,.86f);
            var offers=catalog.Data.emotes.Where(e=>progress.Data.emotes.Contains(e.id)).ToArray();
            for(int i=0;i<offers.Length;i++){var e=offers[i];int col=i%4,row=i/4;Button(modal,e.glyph+"\n"+(progress.Data.italian?e.titleIt:e.titleRu),purple,()=>{emoteText.text=e.glyph+" "+(progress.Data.italian?e.titleIt:e.titleRu);emoteTime=2.5f;Destroy(modal.gameObject);},col*.25f,.48f-row*.36f,(col+1)*.25f,.83f-row*.36f,22);}
            Button(modal,"×",panel,()=>Destroy(modal.gameObject),.84f,.84f,1,1,29);
        }
        void Result()
        {
            if(finished)return;finished=true;paused=true;if(!battle.Friendly)progress.Finish(battle.Winner,battle.Campaign);
            var modal=Panel(page,"Result",new Color(.015f,.04f,.09f,.95f));var title=Label(modal,battle.Winner==localTeam?T("ПОБЕДА!","VITTORIA!"):battle.Winner==1-localTeam?T("ПОРАЖЕНИЕ","SCONFITTA"):T("НИЧЬЯ","PAREGGIO"),70,gold);Place(title.rectTransform,.05f,.68f,.95f,.88f);
            var result=Label(modal,battle.Crowns[localTeam]+" : "+battle.Crowns[1-localTeam]+"\n"+(battle.Friendly?T("Дружеский бой • без наград","Amichevole • nessun premio"):battle.Winner==0?"+180 €  +3 ◆  +25 ♜":battle.Winner==1?"+45 €":"+80 €"),48,white);Place(result.rectTransform,.05f,.43f,.95f,.68f);
            bool campaign=battle.Campaign;Button(modal,T("ЕЩЁ БОЙ","RIGIOCA"),blue,()=>{if(battle.Friendly)ShowFriendly();else StartBattle(campaign);},.10f,.29f,.90f,.41f,40);Button(modal,T("ГЛАВНАЯ","HOME"),panel,ShowHome,.10f,.16f,.90f,.28f,40);
            if(battle.Winner==localTeam)Play(victory);
        }
        void Update()
        {
            SafeArea();PollLan();if(homeBackdrop!=null)TickHome(Time.unscaledDeltaTime);if(combatMusic&&music!=null&&!music.isPlaying)NextBattleTrack();if(battle==null)return;
            voiceCooldown=Mathf.Max(0,voiceCooldown-Time.unscaledDeltaTime);if(introducing){TickBattleIntro(Time.unscaledDeltaTime);return;}
            if(emoteTime>0){emoteTime-=Time.unscaledDeltaTime;if(emoteTime<=0&&emoteText!=null)emoteText.text="";}
            if(paused||finished)return;
            float dt=Mathf.Min(.15f,Time.deltaTime);accumulator+=dt;
            while(accumulator>=.05f&&battle.Winner==-2){if(!battle.Friendly)battle.Step(.05f);else if(lan!=null&&lan.Host){while(remoteMoves.Count>0){var p=remoteMoves.Dequeue().Split('|');if(int.TryParse(p[1],out int slot)&&int.TryParse(p[2],out int x)&&int.TryParse(p[3],out int y))LanDeploy(1,slot,x,y);}battle.Step(.05f);lan.Send("TICK");}accumulator-=.05f;}
            UpdateViewport();arena.Sync(battle,dt);UpdateHud();Health();
            foreach(var actor in battle.Actors)if(!actor.Tower&&actor.team==localTeam&&announced.Add(actor.uid))PlayHeroVoice(actor.card.id,"spawn");
            foreach(var e in battle.Effects)if(audible.Add(e)){switch(e.kind){case "combo":Play(portalSound,.42f);if(e.source!=null&&!e.source.Tower&&e.source.team==localTeam)PlayHeroVoice(e.source.card.id,"combo");break;case "hit": case "impact": Play(hit,.25f);break;case "laser":Play(laserSound,.28f);break;case "weld":Play(weldSound,.35f);break;case "spawn":Play(spawnSound,.30f);break;case "death":Play(deathSound,.32f);break;case "portal":Play(portalSound,.35f);break;default:Play(portalSound,.15f);break;}}
            audible.RemoveWhere(e=>!battle.Effects.Contains(e));
            if(battle.Winner!=-2)Result();
        }
        void LateUpdate(){if(board!=null&&!introducing)UpdateViewport();}
        void OnApplicationPause(bool value){if(value){progress?.Save();if(battle!=null&&!paused&&!finished&&!battle.Friendly)TogglePause();}}
        void OnDestroy(){CloseLan();EndBattleIntro();arena?.CloseShowcase();arena?.Dispose();if(homeGradient!=null)Destroy(homeGradient);}
        void CreateAudio()
        {
            sfx=gameObject.AddComponent<AudioSource>();sfx.playOnAwake=false;music=gameObject.AddComponent<AudioSource>();music.playOnAwake=false;
            ping=Tone("UI glass",.14f,740,1240);hit=Tone("Heavy impact",.24f,125,38,.65f);victory=Tone("Victory fanfare",1.3f,330,880);
            laserSound=Tone("Optical laser",.22f,1900,240);spawnSound=Tone("Deployment",.34f,180,660,.12f);
            deathSound=Tone("Collapse",.48f,110,28,.8f);weldSound=Tone("Fusion arc",.45f,850,430,.65f);portalSound=Tone("Portal",.52f,260,1250,.2f);
            const int rate=24000; const float beat=.5f; int n=rate*32;var wave=new float[n*2];var rng=new System.Random(182);
            int[] roots={45,41,48,43};int[] melody={0,7,12,7,3,7,10,7};float tau=2*Mathf.PI;
            for(int i=0;i<n;i++){
                float t=i/(float)rate,beats=t/beat,b=beats%1,half=(beats*2)%1,sec=b*beat;
                int bar=(int)(beats/4),root=roots[bar%4];float f=440*Mathf.Pow(2,(root-69)/12f);
                float noise=(float)(rng.NextDouble()*2-1);
                float kick=.32f*Mathf.Sin(tau*(48*sec+4*(1-Mathf.Exp(-sec*45))))*Mathf.Exp(-sec*13);
                float hat=.045f*noise*Mathf.Exp(-half*17);float snare=((int)beats%2==1?.09f:0)*noise*Mathf.Exp(-b*12);
                float duck=.3f+.7f*Mathf.Min(1,b*5);
                float bass=.13f*duck*(Mathf.Sin(tau*f*t)+.25f*Mathf.Sin(tau*f*2*t))*Mathf.Exp(-half*2);
                int step=(int)(beats*2)%8;float lead=440*Mathf.Pow(2,(root+12+melody[step]-69)/12f);
                float env=Mathf.Min(1,half*25)*Mathf.Exp(-half*4);
                float arp=.075f*env*(Mathf.Sin(tau*lead*half*beat/2)+.32f*Mathf.Sin(tau*lead*2*half*beat/2));
                float pad=.018f*(Mathf.Sin(tau*f*t)+Mathf.Sin(tau*f*1.498307f*t)+Mathf.Sin(tau*f*2*t));
                float edge=Mathf.Min(1,Mathf.Min(t,32-t)*20);
                wave[i*2]=Mathf.Clamp((kick+hat+snare+bass+arp+pad)*edge,-.85f,.85f);
                wave[i*2+1]=Mathf.Clamp((kick+hat*.8f+snare+bass+arp*.78f+pad)*edge,-.85f,.85f);
            }
            theme=AudioClip.Create("Fiber Clash - Neon Arena",n,2,rate,false);theme.SetData(wave,0);introTrack=Resources.Load<AudioClip>("FiberClash/Audio/Intro");battleTrack=Resources.Load<AudioClip>("FiberClash/Audio/Battle");foreach(var clip in Resources.LoadAll<AudioClip>("FiberClash/Audio"))if(clip!=null&&clip!=introTrack&&!string.Equals(clip.name,"intro",System.StringComparison.OrdinalIgnoreCase)&&!playlist.Contains(clip))playlist.Add(clip);if(battleTrack!=null&&!playlist.Contains(battleTrack))playlist.Add(battleTrack);menuVolume=Mathf.Clamp01(PlayerPrefs.GetFloat("FC.MenuVolume",.25f));battleVolume=Mathf.Clamp01(PlayerPrefs.GetFloat("FC.BattleVolume",.12f));soundVolume=Mathf.Clamp01(PlayerPrefs.GetFloat("FC.SoundVolume",.65f));music.clip=introTrack??theme;music.loop=true;ApplyVolume();music.mute=!progress.Data.music;music.Play();
        }
        AudioClip Tone(string name,float length,float f0,float f1,float grit=0)
        {
            int rate=24000,n=Mathf.CeilToInt(rate*length);var data=new float[n];float phase=0;var rng=new System.Random(42);
            for(int i=0;i<n;i++){float t=i/(float)n;phase+=Mathf.Lerp(f0,f1,t)*6.283185f/rate;float env=Mathf.Min(1,t*80)*Mathf.Pow(1-t,2);data[i]=env*(.35f*Mathf.Sin(phase)+.10f*Mathf.Sin(phase*2)+grit*.32f*(float)(rng.NextDouble()*2-1));}
            var c=AudioClip.Create(name,n,1,rate,false);c.SetData(data,0);return c;
        }
        void Play(AudioClip clip,float volume=.6f){if(progress!=null&&progress.Data.sound&&sfx!=null&&clip!=null)sfx.PlayOneShot(clip,volume);}
    }
}