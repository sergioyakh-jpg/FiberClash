using System;
using System.Collections.Generic;
using System.Linq;
using UnityEngine;
using UnityEngine.UI;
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
        AudioSource sfx,music;AudioClip ping,hit,victory,theme;
        Text clock,energy,crowns,tip,emoteText;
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
            safe=CreateRect(c.transform,"Safe Area");SafeArea();
            if(EventSystem.current==null){var ev=new GameObject("FiberClash Input",typeof(EventSystem),typeof(InputSystemUIInputModule));ev.transform.SetParent(transform,false);ev.GetComponent<InputSystemUIInputModule>().AssignDefaultActions();}
            else if(EventSystem.current.GetComponent<InputSystemUIInputModule>()==null){var m=EventSystem.current.gameObject.AddComponent<InputSystemUIInputModule>();m.AssignDefaultActions();}
        }
        void SafeArea(){if(safe==null)return;Rect a=Screen.safeArea;safe.anchorMin=new Vector2(a.xMin/Mathf.Max(1,Screen.width),a.yMin/Mathf.Max(1,Screen.height));safe.anchorMax=new Vector2(a.xMax/Mathf.Max(1,Screen.width),a.yMax/Mathf.Max(1,Screen.height));safe.offsetMin=safe.offsetMax=Vector2.zero;}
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
        {var r=Panel(p,"Button "+value,color,l,b,rr,t,6);var btn=r.gameObject.AddComponent<Button>();btn.targetGraphic=r.GetComponent<Image>();var colors=btn.colors;colors.highlightedColor=new Color(1.13f,1.13f,1.13f);colors.pressedColor=new Color(.8f,.8f,.8f);btn.colors=colors;Label(r,value,size,white);btn.onClick.AddListener(()=>{Play(ping);action();});return btn;}
        void SetPage(string name,Color color)
        {
            if(page!=null){page.gameObject.SetActive(false);Destroy(page.gameObject);}
            screen=name;board=null;healthLayer=null;bars.Clear();
            page=Panel(safe,name,color);page.GetComponent<Image>().raycastTarget=false;
            arena.SetViewport(new Rect(0,0,1,1));arena.HidePreview();
        }
        void StopBattle(){battle=null;paused=false;finished=false;selected=-1;arena.Clear();bars.Clear();audible.Clear();}
        void Header(string title)
        {
            var top=Panel(page,"Header",navy,0,.91f,1,1);
            Label(top,title,46,white);Button(top,"‹",panel,ShowHome,0,.05f,.12f,.95f,52);
            var wallet=Label(page,"€ "+progress.Data.euros+"    ◆ "+progress.Data.crystals+"    ♜ "+progress.Data.trophies,30,gold);
            Place(wallet.rectTransform,0,.865f,1,.91f);
        }
        void ShowHome()
        {
            StopBattle();SetPage("Home",new Color(.025f,.055f,.095f,.94f));
            var title=Label(page,"FIBERCLASH",88,gold);Place(title.rectTransform,.05f,.79f,.95f,.95f);
            var tag=Label(page,"NEXT GENERATION  •  FTTH",30,white);Place(tag.rectTransform,0,.73f,1,.81f);
            var art=CreateRect(page,"Legendary art");Place(art,.12f,.42f,.88f,.72f);var im=art.gameObject.AddComponent<RawImage>();im.texture=catalog.Art("PORTAL_DUO");im.raycastTarget=false;
            var profile=Label(page,progress.Data.playerName+"   ♜ "+progress.Data.trophies+"   € "+progress.Data.euros+"   ◆ "+progress.Data.crystals,35,white);Place(profile.rectTransform,.03f,.35f,.97f,.42f);
            Button(page,T("БОЙ 1×1","BATTAGLIA 1×1"),blue,()=>StartBattle(false),.10f,.25f,.90f,.35f,52);
            Button(page,T("КАМПАНИЯ","CAMPAGNA")+"  "+(progress.Data.mission+1),purple,()=>StartBattle(true),.10f,.16f,.90f,.25f,40);
            Button(page,T("КОЛОДА","MAZZO"),panel,()=>ShowCollection(false),.02f,.06f,.34f,.15f,30);
            Button(page,T("МАГАЗИН","NEGOZIO"),panel,()=>ShowCollection(true),.34f,.06f,.67f,.15f,30);
            Button(page,"⚙ "+T("НАСТРОЙКИ","OPZIONI"),panel,ShowSettings,.67f,.06f,.98f,.15f,29);
            var bottom=Label(page,T("Офлайн • Локальное сохранение","Offline • Salvataggio locale"),23,new Color(.57f,.69f,.78f));Place(bottom.rectTransform,0,0,1,.055f);
        }
        void ShowSettings()
        {
            StopBattle();SetPage("Settings",navy);Header(T("НАСТРОЙКИ","IMPOSTAZIONI"));
            Button(page,T("Язык: русский","Lingua: italiano"),panel,()=>{progress.Data.italian=!progress.Data.italian;progress.Save();ShowSettings();},.10f,.70f,.90f,.81f);
            Button(page,T("Музыка: ","Musica: ")+(progress.Data.music?"ON":"OFF"),panel,()=>{progress.Data.music=!progress.Data.music;progress.Save();music.mute=!progress.Data.music;ShowSettings();},.10f,.59f,.90f,.69f);
            Button(page,T("Звуки: ","Suoni: ")+(progress.Data.sound?"ON":"OFF"),panel,()=>{progress.Data.sound=!progress.Data.sound;progress.Save();ShowSettings();},.10f,.48f,.90f,.58f);
            Button(page,T("Графика: высокая","Grafica: alta"),panel,()=>{QualitySettings.shadowDistance=48;Application.targetFrameRate=60;},.10f,.37f,.90f,.47f);
            Button(page,T("Графика: экономная","Grafica: risparmio"),panel,()=>{QualitySettings.shadowDistance=16;Application.targetFrameRate=30;},.10f,.26f,.90f,.36f);
            var stats=Label(page,T("Победы: ","Vittorie: ")+progress.Data.wins+"   "+T("Поражения: ","Sconfitte: ")+progress.Data.losses,30,white);Place(stats.rectTransform,0,.10f,1,.23f);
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
            StopBattle();SetPage(shop?"Shop":"Collection",navy);Header(shop?T("МАГАЗИН","NEGOZIO"):T("КОЛЛЕКЦИЯ","COLLEZIONE"));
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
            int pages=Mathf.Max(1,(all.Count+11)/12);listPage=Mathf.Clamp(listPage,0,pages-1);
            var content=Scroll(page,.09f,filterY,Mathf.CeilToInt(Mathf.Min(12,all.Count-listPage*12)/3f),285);
            int k=0;
            foreach(var c in all.Skip(listPage*12).Take(12)){
                string id=c.id;var owned=progress.Get(id);var tile=Cell(content,k/3,k%3,3,285,Rarity(c));
                var pic=CreateRect(tile,"Portrait");Place(pic,.025f,.30f,.975f,.98f);var img=pic.gameObject.AddComponent<RawImage>();img.texture=catalog.Art(id);img.raycastTarget=false;
                var text=Label(tile,c.shortName+"\n"+(shop?"€ "+catalog.Price(c):owned.unlocked?"Lv "+owned.level+" • "+owned.shards:"LOCKED")+"  ⚡"+c.costDbm,29,white);
                Place(text.rectTransform,.02f,0,.98f,.32f);var btn=tile.gameObject.AddComponent<Button>();btn.targetGraphic=tile.GetComponent<Image>();btn.onClick.AddListener(()=>ShowDetails(id,shop));k++;
            }
            Button(page,"‹",panel,()=>{listPage=Mathf.Max(0,listPage-1);ShowCollection(shop);},0,.01f,.25f,.085f,44);
            var pg=Label(page,(listPage+1)+" / "+pages,30,white);Place(pg.rectTransform,.25f,.01f,.75f,.085f);
            Button(page,"›",panel,()=>{listPage=Mathf.Min(pages-1,listPage+1);ShowCollection(shop);},.75f,.01f,1,.085f,44);
        }
        int listPage;
        Color Rarity(CardData c)=>c.rarity=="LEGENDARY"?new Color(.49f,.31f,.10f):c.rarity=="EPIC"?new Color(.34f,.15f,.53f):c.rarity=="RARE"?new Color(.10f,.30f,.53f):panel;
        void ShowDetails(string id,bool shop)
        {
            var c=catalog.ById[id];var o=progress.Get(id);
            SetPage("Details",navy);Header(c.Title(progress.Data.italian));
            Button(page,"‹ "+T("СПИСОК","LISTA"),panel,()=>ShowCollection(shop),.02f,.79f,.32f,.86f,26);
            var pic=CreateRect(page,"Portrait");Place(pic,.12f,.52f,.88f,.79f);var raw=pic.gameObject.AddComponent<RawImage>();raw.texture=catalog.Art(id);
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
        void StartBattle(bool campaign)
        {
            StopBattle();SetPage("Battle",Color.clear);battle=new Battle(catalog,progress,campaign,Environment.TickCount);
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
            var back=Panel(bottom,"Energy track",panel,.035f,.04f,.965f,.16f);
            energyFill=Panel(back,"Energy",purple);energyFill.GetComponent<Image>().raycastTarget=false;
            energy=Label(back,"5 / 10 dBm",28,white);
            emoteText=Label(page,"",42,gold);Place(emoteText.rectTransform,.1f,.76f,.9f,.865f);
            Canvas.ForceUpdateCanvases();UpdateViewport();arena.Sync(battle,.016f);UpdateHud();
        }
        void Choose(int slot){if(paused||finished||battle==null)return;selected=slot;Play(ping);UpdateHud();}
        void PreviewAt(Vector2 p)
        {
            if(battle==null||selected<0||board==null||paused||!RectTransformUtility.RectangleContainsScreenPoint(board,p,null)){arena.HidePreview();return;}
            var c=catalog.ById[battle.Hand[0][selected]];var point=arena.BoardPoint(p);arena.Preview(point,battle.CanDeploy(0,selected,point),c.Spell?Mathf.Max(.55f,c.splashRadius):.65f);
        }
        void DeployAt(Vector2 p)
        {
            arena.HidePreview();if(battle==null||selected<0||paused||finished||board==null||!RectTransformUtility.RectangleContainsScreenPoint(board,p,null))return;
            if(battle.Deploy(0,selected,arena.BoardPoint(p))){selected=-1;Play(ping);UpdateHud();}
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
            crowns.text=battle.Crowns[0]+"  :  "+battle.Crowns[1];
            energy.text=battle.Energy[0].ToString("0.0")+" / 10 dBm";energyFill.anchorMax=new Vector2(battle.Energy[0]/10,1);
            for(int i=0;i<4;i++){
                string id=battle.Hand[0][i];var c=catalog.ById[id];
                if(displayed[i]!=id){displayed[i]=id;cardNames[i].text=c.shortName;cardCosts[i].text=c.costDbm.ToString();cardArt[i].texture=catalog.Art(id);}
                cardFrames[i].color=selected==i?blue:Rarity(c);cardArt[i].color=battle.Energy[0]>=c.costDbm?white:new Color(.47f,.49f,.54f);
            }
            if(selected>=0)tip.text=catalog.ById[battle.Hand[0][selected]].Title(progress.Data.italian);
            else tip.text=T("Следующая: ","Prossima: ")+catalog.ById[battle.NextCard(0)].shortName;
        }
        void Health()
        {
            if(healthLayer==null||battle==null)return;var live=new HashSet<int>();
            foreach(var a in battle.Actors){
                if(a.dead)continue;live.Add(a.uid);if(!bars.TryGetValue(a.uid,out var bar)){
                    var r=CreateRect(healthLayer,"HP");r.anchorMin=r.anchorMax=new Vector2(.5f,.5f);r.pivot=new Vector2(.5f,.5f);r.sizeDelta=new Vector2(a.Tower?110:52,a.Tower?26:8);
                    var bg=r.gameObject.AddComponent<Image>();bg.color=navy;bg.raycastTarget=false;
                    var fill=Panel(r,"HP fill",a.team==0?blue:new Color(.96f,.20f,.24f));fill.GetComponent<Image>().raycastTarget=false;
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
            if(paused||finished||battle==null)return;paused=true;
            var modal=Panel(page,"Pause",new Color(0,0,0,.85f));var p=Panel(modal,"Panel",panel,.08f,.36f,.92f,.65f);
            Label(p,T("ПАУЗА","PAUSA"),48,white);
            Button(p,T("ПРОДОЛЖИТЬ","CONTINUA"),blue,()=>{paused=false;Destroy(modal.gameObject);},.10f,.34f,.90f,.58f,32);
            Button(p,T("ВЫЙТИ","ESCI"),panel,()=>{progress.Finish(1,false);ShowHome();},.10f,.06f,.90f,.30f,32);
        }
        void ShowBattleEmotes()
        {
            if(battle==null||finished)return;
            var modal=Panel(page,"Emote picker",panel,.10f,.60f,.90f,.86f);
            var offers=catalog.Data.emotes.Where(e=>progress.Data.emotes.Contains(e.id)).ToArray();
            for(int i=0;i<offers.Length;i++){var e=offers[i];int col=i%4,row=i/4;Button(modal,e.glyph+"\n"+(progress.Data.italian?e.titleIt:e.titleRu),purple,()=>{emoteText.text=e.glyph+" "+(progress.Data.italian?e.titleIt:e.titleRu);emoteTime=2.5f;Destroy(modal.gameObject);},col*.25f,.48f-row*.36f,(col+1)*.25f,.83f-row*.36f,22);}
            Button(modal,"×",panel,()=>Destroy(modal.gameObject),.84f,.84f,1,1,29);
        }
        void Result()
        {
            if(finished)return;finished=true;paused=true;progress.Finish(battle.Winner,battle.Campaign);
            var modal=Panel(page,"Result",new Color(.015f,.04f,.09f,.95f));var title=Label(modal,battle.Winner==0?T("ПОБЕДА!","VITTORIA!"):battle.Winner==1?T("ПОРАЖЕНИЕ","SCONFITTA"):T("НИЧЬЯ","PAREGGIO"),70,gold);Place(title.rectTransform,.05f,.68f,.95f,.88f);
            var result=Label(modal,battle.Crowns[0]+" : "+battle.Crowns[1]+"\n"+(battle.Winner==0?"+180 €  +3 ◆  +25 ♜":battle.Winner==1?"+45 €":"+80 €"),48,white);Place(result.rectTransform,.05f,.43f,.95f,.68f);
            bool campaign=battle.Campaign;Button(modal,T("ЕЩЁ БОЙ","RIGIOCA"),blue,()=>StartBattle(campaign),.10f,.29f,.90f,.41f,40);Button(modal,T("ГЛАВНАЯ","HOME"),panel,ShowHome,.10f,.16f,.90f,.28f,40);
            if(battle.Winner==0)Play(victory);
        }
        void Update()
        {
            SafeArea();if(battle==null)return;
            if(emoteTime>0){emoteTime-=Time.unscaledDeltaTime;if(emoteTime<=0&&emoteText!=null)emoteText.text="";}
            if(paused||finished)return;
            float dt=Mathf.Min(.15f,Time.deltaTime);accumulator+=dt;
            while(accumulator>=.05f&&battle.Winner==-2){battle.Step(.05f);accumulator-=.05f;}
            UpdateViewport();arena.Sync(battle,dt);UpdateHud();Health();
            foreach(var e in battle.Effects)if(audible.Add(e)&&(e.kind=="hit"||e.kind=="impact"||e.kind=="weld"||e.kind=="laser"))Play(hit,.20f);
            audible.RemoveWhere(e=>!battle.Effects.Contains(e));
            if(battle.Winner!=-2)Result();
        }
        void LateUpdate(){if(board!=null)UpdateViewport();}
        void OnApplicationPause(bool value){if(value){progress?.Save();if(battle!=null&&!paused&&!finished)TogglePause();}}
        void OnDestroy(){arena?.Dispose();}
        void CreateAudio()
        {
            sfx=gameObject.AddComponent<AudioSource>();sfx.playOnAwake=false;music=gameObject.AddComponent<AudioSource>();music.playOnAwake=false;
            ping=Tone("UI",.12f,620,930);hit=Tone("Impact",.14f,160,52);victory=Tone("Win",.65f,440,880);
            int rate=22050,n=rate*8;var wave=new float[n];float[] notes={110,130.81f,164.81f,146.83f};
            for(int i=0;i<n;i++){float t=i/(float)rate,beat=t*2,env=Mathf.Exp(-7*(beat-Mathf.Floor(beat))),f=notes[(int)(t/2)%notes.Length];
                wave[i]=.12f*Mathf.Sin(2*Mathf.PI*f*t)*env+.035f*Mathf.Sin(2*Mathf.PI*f*3*t)+.06f*Mathf.Sin(2*Mathf.PI*50*t)*Mathf.Exp(-18*(beat-Mathf.Floor(beat)));
            }
            theme=AudioClip.Create("Original Fiber pulse",n,1,rate,false);theme.SetData(wave,0);music.clip=theme;music.loop=true;music.volume=.28f;music.mute=!progress.Data.music;music.Play();
        }
        AudioClip Tone(string name,float length,float f0,float f1)
        {int rate=22050,n=Mathf.CeilToInt(rate*length);var data=new float[n];float phase=0;for(int i=0;i<n;i++){float t=i/(float)n;phase+=Mathf.Lerp(f0,f1,t)*6.283185f/rate;data[i]=Mathf.Sin(phase)*.36f*Mathf.Pow(1-t,2);}var c=AudioClip.Create(name,n,1,rate,false);c.SetData(data,0);return c;}
        void Play(AudioClip clip,float volume=.6f){if(progress!=null&&progress.Data.sound&&sfx!=null&&clip!=null)sfx.PlayOneShot(clip,volume);}
    }
}