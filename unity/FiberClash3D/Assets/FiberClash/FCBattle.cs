using System;
using System.Collections.Generic;
using System.Linq;
using UnityEngine;

namespace FiberClash.Native
{
    public sealed class Fighter
    {
        public int uid,team,level=1,comboCount;
        public CardData card;
        public string towerKind,skin="";
        public Vector2 pos,previous,heading=Vector2.up;
        public float hp,maxHp,shield,damage,speed,range,cooldown,stun,life,spawnClock,windup,attackPulse,hitPulse,travel,haste,slow,curse;
        public bool charged,dead;
        public bool Tower => towerKind!=null;
        public bool Building => Tower||card.Building;
        public bool Flying => !Tower&&card.isFlying;
    }
    public sealed class FieldEffect
    {
        public Vector2 point;public float radius,age,duration;public int team;public string kind;
        public Fighter source,target;
    }
    sealed class SpellField
    {
        public CardData card;public int team,level;public Vector2 point;public float time,tick;public FieldEffect visual;public HashSet<int> hit=new HashSet<int>();
    }
    public sealed class Battle
    {
        public const float Width=18,Height=30,RiverLow=13.7f,RiverHigh=16.3f;
        public readonly List<Fighter> Actors=new List<Fighter>();
        public readonly List<FieldEffect> Effects=new List<FieldEffect>();
        readonly List<SpellField> fields=new List<SpellField>();
        readonly Catalog catalog;readonly Progress progress;readonly System.Random random;
        readonly string[][] deck=new string[2][];
        readonly Queue<string>[] cycle={new Queue<string>(),new Queue<string>()};
        public readonly string[][] Hand={new string[4],new string[4]};
        public readonly float[] Energy={5,5};
        public readonly int[] Crowns={0,0};
        public float Remaining=180,Elapsed;
        public int Winner=-2;
        public bool Overtime,Campaign; public readonly bool Friendly;
        float botClock=1.5f;int nextId=1;readonly string[] lastPlayed=new string[2];
        public Battle(Catalog catalog,Progress progress,bool campaign,int seed,string[] hostDeck=null,string[] guestDeck=null)
        {
            this.catalog=catalog;this.progress=progress;Campaign=campaign;Friendly=hostDeck!=null&&guestDeck!=null;random=new System.Random(seed);
            deck[0]=Friendly?hostDeck:progress.Data.deck.ToArray();
            deck[1]=Friendly?guestDeck:new[]{"BRUCE","UZK_CREW","SHOVEL_KNIGHT","ARCHER_LASER","SUMITOMO_WELDER","OTDR_PULSE","DEAD_END_CLOSURE","BOSCH_HAMMER"};
            for(int t=0;t<2;t++){
                for(int i=0;i<4;i++)Hand[t][i]=deck[t][i];for(int i=4;i<deck[t].Length;i++)cycle[t].Enqueue(deck[t][i]);
                float y=t==0?22.4f:7.6f,king=t==0?26.4f:3.6f;
                AddTower(t,4.5f,y,"ROE",1500,65,6);AddTower(t,13.5f,y,"ROE",1500,65,6);AddTower(t,9,king,"ARLO",2600,82,6.6f);
            }
        }
        void AddTower(int t,float x,float y,string kind,int hp,int damage,float range)
        {
            if(Campaign&&t==1){hp=Mathf.RoundToInt(hp*(1+Mathf.Min(15,progress.Data.mission)*.075f));damage=Mathf.RoundToInt(damage*(1+Mathf.Min(15,progress.Data.mission)*.035f));}
            Actors.Add(new Fighter{uid=nextId++,team=t,towerKind=kind,pos=new Vector2(x,y),previous=new Vector2(x,y),hp=hp,maxHp=hp,damage=damage,range=range,cooldown=.4f,heading=t==0?Vector2.down:Vector2.up});
        }
        public string NextCard(int t)=>cycle[t].Peek();
        public bool CanDeploy(int team,int slot,Vector2 p)
        {
            if(Winner!=-2||team<0||team>1||slot<0||slot>=4||p.x<.35f||p.x>Width-.35f||p.y<.35f||p.y>Height-.35f)return false;
            var c=catalog.ById[Hand[team][slot]];
            if(Energy[team]+.001f<c.costDbm)return false;
            if(!c.Spell&&!c.canDeployAnywhere&&(team==0?p.y<RiverHigh:p.y>RiverLow))return false;
            if(c.Building&&Actors.Any(a=>!a.dead&&a.Building&&Vector2.Distance(a.pos,p)<1.15f))return false;
            return true;
        }
        public bool Deploy(int team,int slot,Vector2 point)
        {
            if(!CanDeploy(team,slot,point))return false;
            string id=Hand[team][slot];var c=catalog.ById[id];var own=!Friendly&&team==0?progress.Get(id):null;int level=Friendly?11:own!=null?own.level:1+(Campaign?Mathf.Min(5,progress.Data.mission/3):0);
            if(!c.Spell&&Actors.Count(a=>!a.dead&&!a.Tower)>145)return false;
            Energy[team]-=c.costDbm;cycle[team].Enqueue(id);Hand[team][slot]=cycle[team].Dequeue();
            if(c.Spell)Cast(c,team,point,level);else Spawn(c,team,point,level,own);if(id!="MIRROR_PATCH")lastPlayed[team]=id;
            Effect("spawn",point,team,.8f,.42f);return true;
        }
        void Spawn(CardData c,int team,Vector2 point,int level,OwnedCard own=null,int count=0)
        {
            if(c==null||c.Spell)return;int n=count>0?count:Mathf.Clamp(c.spawnCount,1,16);
            for(int i=0;i<n&&Actors.Count<180;i++){
                float ang=i*6.283185f/Mathf.Max(1,n);Vector2 p=point+(n>1?new Vector2(Mathf.Cos(ang),Mathf.Sin(ang))*.43f:Vector2.zero);
                p.x=Mathf.Clamp(p.x,.4f,17.6f);p.y=Mathf.Clamp(p.y,.4f,29.6f);
                float hp=Mathf.Max(1,c.Scale(c.baseHp,level)),damage=c.Scale(c.baseDamage,level),speed=c.speedUnitsPerSec;
                if(own!=null){if(own.mod=="ARMOR")hp*=1.12f;if(own.mod=="POWER")damage*=1.08f;if(own.mod=="TURBO")speed*=1.10f;}
                Actors.Add(new Fighter{uid=nextId++,team=team,card=c,level=level,pos=p,previous=p,heading=team==0?Vector2.down:Vector2.up,hp=hp,maxHp=hp,shield=c.Scale(c.baseShieldHp,level),damage=damage,speed=speed,range=c.rangeUnits,cooldown=.35f,life=c.lifetimeSec,spawnClock=c.periodicSpawnIntervalSec,skin=own?.skin??""});
            }
        }
        void Cast(CardData c,int t,Vector2 p,int level)
        {
            string id=c.id;
            if(id=="MIRROR_PATCH"){
                string previous=lastPlayed[t];if(previous!=null&&catalog.ById.TryGetValue(previous,out var last)&&last.id!="MIRROR_PATCH"){int mirrored=Mathf.Min(14,level+2);if(last.Spell)Cast(last,t,p,mirrored);else Spawn(last,t,p,mirrored);}return;
            }
            if(id=="CLONE_SPLITTER"){
                foreach(var a in Actors.Where(a=>!a.dead&&!a.Building&&a.team==t&&Vector2.Distance(a.pos,p)<=Mathf.Max(.8f,c.splashRadius)).ToArray()){
                    int before=Actors.Count;Spawn(a.card,t,a.pos+new Vector2(.35f,0),a.level,null,1);if(Actors.Count>before){Actors[Actors.Count-1].hp=1;Actors[Actors.Count-1].maxHp=1;Actors[Actors.Count-1].shield=120;}
                }return;
            }
            if(id=="BARREL_GOBLINS"){ApplySpell(c,t,p,level,1);Spawn(catalog.ById["UZK_CREW"],t,p,level,null,3);Effect(id,p,t,c.splashRadius,.55f);return;}
            if(id=="NITROGEN_FREEZE"||id=="ROYAL_SHIELD_DOME"){ApplySpell(c,t,p,level,1);Effect(id,p,t,c.splashRadius,Mathf.Max(.55f,c.lifetimeSec));return;}
            if(id=="ARC_LIGHTNING"){
                foreach(var a in Actors.Where(a=>!a.dead&&a.team!=t&&Vector2.Distance(a.pos,p)<=c.splashRadius).OrderByDescending(a=>a.hp).Take(3).ToArray()){
                    Damage(a,c.Scale(c.baseDamage,level)*(a.Tower ? .35f:1),c.stunDurationSec);Effect("laser",a.pos,t,.5f,.38f,null,a);}
                return;
            }
            if(id=="ROYAL_DELIVERY_DROP")Spawn(catalog.ById["SHOVEL_KNIGHT"],t,p,level,null,1);
            if(c.lifetimeSec>0||id=="TRENCH_GRAVEYARD"){
                var visual=new FieldEffect{kind=id,point=p,team=t,radius=Mathf.Max(.8f,c.splashRadius),duration=Mathf.Max(1,c.lifetimeSec)};
                Effects.Add(visual);fields.Add(new SpellField{card=c,team=t,level=level,point=p,time=Mathf.Max(1,c.lifetimeSec),tick=0,visual=visual});return;
            }
            ApplySpell(c,t,p,level,1f);Effect(id,p,t,Mathf.Max(.8f,c.splashRadius),.65f);
        }
        void ApplySpell(CardData c,int team,Vector2 p,int level,float factor)
        {
            float radius=Mathf.Max(.65f,c.splashRadius>0?c.splashRadius:c.rangeUnits);
            foreach(var a in Actors.ToArray()){
                if(a.dead||Vector2.Distance(a.pos,p)>radius)continue;
                bool ally=a.team==team;string id=c.id;
                if(id.Contains("HEAL")){if(ally&&!a.Tower)a.hp=Mathf.Min(a.maxHp,a.hp+c.Scale(c.baseDamage,level)*factor);continue;}
                if(id=="ROYAL_SHIELD_DOME"){if(ally&&!a.Tower)a.shield=Mathf.Max(a.shield,c.Scale(180,level));continue;}
                if(id=="OPTIC_PRISM"){if(ally&&!a.Building){a.haste=Mathf.Max(a.haste,.55f);a.hp=Mathf.Min(a.maxHp,a.hp+17.5f);}continue;}
                if(id.Contains("RAGE")){if(ally&&!a.Building)a.haste=Mathf.Max(a.haste,.55f);continue;}
                if(ally)continue;
                if(id.Contains("EARTHQUAKE")&&a.Flying)continue;
                if(id=="EPOXY_POISON"||id=="EARTHQUAKE_TRENCH"||id=="THERMAL_SMOKE"||id=="SNOWBALL_FOAM")a.slow=Mathf.Max(a.slow,.65f);
                if(id=="GOBLIN_CURSE_BUG")a.curse=Mathf.Max(a.curse,.65f);
                float boost=id=="EARTHQUAKE_TRENCH"&&a.Building?2:1;
                Damage(a,c.Scale(c.baseDamage,level)*factor*(a.Tower ? .35f:1)*boost,c.stunDurationSec);
                if(id.Contains("FREEZE"))a.stun=Mathf.Max(a.stun,Mathf.Max(.35f,c.stunDurationSec));
                if(!a.Building&&(c.knockbackUnits>0||id.Contains("TORNADO"))){
                    Vector2 d=(a.pos-p).normalized*(id.Contains("TORNADO")?-.45f:c.knockbackUnits);
                    a.pos+=d;a.pos.x=Mathf.Clamp(a.pos.x,.4f,17.6f);a.pos.y=Mathf.Clamp(a.pos.y,.4f,29.6f);
                }
            }
        }
        void Damage(Fighter a,float amount,float stun=0)
        {
            if(a.dead)return;float absorb=Mathf.Min(a.shield,Mathf.Max(0,amount));a.shield-=absorb;a.hp-=Mathf.Max(0,amount-absorb);a.hitPulse=.18f;a.stun=Mathf.Max(a.stun,stun);
            if(a.hp>0)return;a.hp=0;a.dead=true;Effect("death",a.pos,a.team,.8f,.65f);
            if(a.Tower){Crowns[1-a.team]+=a.towerKind=="ARLO"?3:1;if(a.towerKind=="ARLO"){Crowns[1-a.team]=3;Winner=1-a.team;}else Crowns[1-a.team]=Mathf.Min(3,Crowns[1-a.team]);return;}
            if(a.curse>0)Spawn(catalog.ById["UZK_CREW"],1-a.team,a.pos,1,null,1);
            if(a.card.deathSpawnCount>0&&catalog.ById.TryGetValue(a.card.deathSpawnId??"",out var c))Spawn(c,a.team,a.pos,a.level,null,a.card.deathSpawnCount);
            if(a.card.deathExplosionDamage>0)foreach(var enemy in Actors.ToArray())if(!enemy.dead&&enemy.team!=a.team&&Vector2.Distance(a.pos,enemy.pos)<=a.card.deathExplosionRadius)Damage(enemy,a.card.deathExplosionDamage);
            if(a.card.id=="LESHA_PINK_PHANTOM")Effect("pinkDeath",a.pos,a.team,2.1f,1.3f);
        }
        void Effect(string kind,Vector2 p,int team,float radius,float duration,Fighter from=null,Fighter to=null)
        { if(Effects.Count<160)Effects.Add(new FieldEffect{kind=kind,point=p,team=team,radius=radius,duration=duration,source=from,target=to}); }
        bool Targetable(Fighter a,Fighter b)
        {
            if(b.dead||a.team==b.team)return false;
            if(a.Tower)return true;
            if(a.card.targetRule=="BUILDINGS_ONLY")return b.Building;
            if(a.card.targetRule=="GROUND")return !b.Flying;
            if(a.card.targetRule=="AIR")return b.Flying;
            return true;
        }
        Fighter Target(Fighter a)
        {
            Fighter result=null;float best=float.MaxValue;
            foreach(var b in Actors){
                if(!Targetable(a,b))continue;
                float d=Vector2.Distance(a.pos,b.pos);
                if(a.Building&&d>a.range+(b.Building ? .6f:0))continue;
                if(!b.Tower&&d>Mathf.Max(a.range+1,4.9f)&&!a.Building)continue;
                float score=d+(b.Tower ? .7f:0);
                if(score<best){best=score;result=b;}
            }
            return result;
        }
        Vector2 Route(Fighter a,Vector2 goal)
        {
            if(a.Flying||a.card.canJumpTrench)return goal;
            if((a.pos.y>=RiverHigh&&goal.y<RiverLow)||(a.pos.y<=RiverLow&&goal.y>RiverHigh)||a.pos.y>RiverLow&&a.pos.y<RiverHigh){
                float x=Mathf.Abs(a.pos.x-4.5f)<Mathf.Abs(a.pos.x-13.5f)?4.5f:13.5f;
                if(a.pos.y>=RiverHigh&&Mathf.Abs(a.pos.x-x)>.24f)return new Vector2(x,RiverHigh+.15f);
                if(a.pos.y<=RiverLow&&Mathf.Abs(a.pos.x-x)>.24f)return new Vector2(x,RiverLow-.15f);
                return new Vector2(x,goal.y<15?RiverLow-.30f:RiverHigh+.30f);
            }
            return goal;
        }
        void Move(Fighter a,Fighter target,float dt)
        {
            if(a.Building||a.speed<=0)return;
            Vector2 goal=Route(a,target.pos),dir=(goal-a.pos).normalized;
            Vector2 repel=Vector2.zero;
            foreach(var b in Actors)if(!b.dead&&b!=a&&!b.Tower&&b.Flying==a.Flying){
                Vector2 d=a.pos-b.pos;float len=d.magnitude;if(len>.001f&&len<.48f)repel+=d/len*(.48f-len)*1.5f;
            }
            Vector2 step=Vector2.ClampMagnitude(dir+repel*.7f,1)*Mathf.Min(a.speed*dt*(a.haste>0?1.45f:1)*(a.slow>0 ? .65f:1),Vector2.Distance(a.pos,goal));
            var p=a.pos+step;p.x=Mathf.Clamp(p.x,.35f,17.65f);p.y=Mathf.Clamp(p.y,.35f,29.65f);
            if(!a.Flying&&!a.card.canJumpTrench&&p.y>RiverLow&&p.y<RiverHigh&&Mathf.Min(Mathf.Abs(p.x-4.5f),Mathf.Abs(p.x-13.5f))>1.0f)return;
            if(step.sqrMagnitude>.000001f)a.heading=step.normalized;a.pos=p;a.travel+=step.magnitude;
        }
        void Attack(Fighter a,Fighter target)
        {
            float charge=(!a.Tower&&!a.charged&&a.travel>2.5f)?Mathf.Max(1,a.card.chargeMultiplier):1;
            a.charged=true;a.attackPulse=.38f;a.cooldown=a.Tower?1.05f:Mathf.Max(.3f,a.card.attackSpeedSec);
            float splash=a.Tower?0:a.card.splashRadius,stun=a.Tower?0:a.card.stunDurationSec,damage=a.damage*charge;
            if(splash>.05f){foreach(var b in Actors.ToArray())if(Targetable(a,b)&&Vector2.Distance(b.pos,target.pos)<=splash)Damage(b,damage,stun);Effect("impact",target.pos,a.team,splash,.42f,a,target);}
            else{Damage(target,damage,stun);Effect(a.range>2?"laser":"hit",target.pos,a.team,.55f,.26f,a,target);}
            if(!a.Tower&&a.card.id=="ROMA_DEATH_SPLICER")Effect("weld",target.pos,a.team,3.8f,.62f,a,target);
            if(!a.Tower){
                string id=a.card.id;
                bool hero=id=="BRUCE"||id=="VADIK_THUNDER_RIDER"||id=="ROMA_DEATH_SPLICER"||id=="LESHA_PINK_PHANTOM"||id=="PORTAL_DUO"||id=="RICK_MORTY"||id.Contains("PANDA");
                if(hero&&++a.comboCount>=3){
                    a.comboCount=0;
                    float radius=id=="ROMA_DEATH_SPLICER"?2.2f:id=="LESHA_PINK_PHANTOM"?1.8f:1.35f;
                    foreach(var enemy in Actors.ToArray())if(Targetable(a,enemy)&&Vector2.Distance(enemy.pos,target.pos)<=radius)Damage(enemy,a.damage*(enemy.Tower ? .20f : .55f),.18f);
                    Effect("combo",target.pos,a.team,radius,.75f,a,target);
                    if(id=="BRUCE"||id=="VADIK_THUNDER_RIDER")Effect("laser",target.pos,a.team,.8f,.4f,a,target);
                    else if(id=="ROMA_DEATH_SPLICER")Effect("weld",target.pos,a.team,radius,.7f,a,target);
                    else if(id=="PORTAL_DUO"||id=="RICK_MORTY")Effect("portal",target.pos,a.team,radius,.8f,a,target);
                }
            }
        }
        void Bot(float dt)
        {
            botClock-=dt;if(botClock>0)return;botClock=.9f+(float)random.NextDouble()*1.5f;
            int[] slots=Enumerable.Range(0,4).OrderBy(_=>random.Next()).ToArray();
            foreach(int i in slots){var c=catalog.ById[Hand[1][i]];Vector2 p;
                if(c.Spell){var enemies=Actors.Where(a=>!a.dead&&a.team==0).ToArray();if(enemies.Length==0)continue;p=enemies.OrderBy(a=>a.Tower?1:0).ThenBy(a=>a.hp).First().pos;}
                else p=new Vector2(random.Next(2)==0?4.5f:13.5f,9.3f+(float)random.NextDouble()*3);
                if(Deploy(1,i,p))break;
            }
        }
        public void Step(float dt)
        {
            if(Winner!=-2)return;Elapsed+=dt;Remaining-=dt;
            for(int i=0;i<2;i++)Energy[i]=Mathf.Min(10,Energy[i]+dt*(Overtime||Remaining<60 ? .72f:.36f));
            if(!Friendly)Bot(dt);
            foreach(var a in Actors.ToArray()){
                if(a.dead)continue;a.previous=a.pos;a.haste=Mathf.Max(0,a.haste-dt);a.slow=Mathf.Max(0,a.slow-dt);a.curse=Mathf.Max(0,a.curse-dt);a.attackPulse=Mathf.Max(0,a.attackPulse-dt);a.hitPulse=Mathf.Max(0,a.hitPulse-dt);
                if(!a.Tower&&a.card.dbmBoostFactor>0)Energy[a.team]=Mathf.Min(10,Energy[a.team]+a.card.dbmBoostFactor*dt);
                if(!a.Tower&&a.card.lifetimeSec>0){a.life-=dt;if(a.life<=0){Damage(a,a.hp+a.shield+1);continue;}}
                if(!a.Tower&&a.card.periodicSpawnIntervalSec>0){a.spawnClock-=dt;if(a.spawnClock<=0){a.spawnClock=a.card.periodicSpawnIntervalSec;if(catalog.ById.TryGetValue(a.card.periodicSpawnId??"",out var c)){Spawn(c,a.team,a.pos,a.level,null,a.card.id=="PORTAL_DUO"||a.card.id=="RICK_MORTY"?3:1);Effect("portal",a.pos,a.team,1.1f,.65f);}}}
                if(a.stun>0){a.stun-=dt;continue;}
                a.cooldown=Mathf.Max(0,a.cooldown-dt*(a.haste>0?1.45f:1)*(a.slow>0 ? .70f:1));var target=Target(a);if(target==null){a.windup=0;continue;}
                Vector2 delta=target.pos-a.pos;float reach=a.range+(target.Building ? .6f:.15f);
                if(delta.magnitude<=reach){
                    if(delta.sqrMagnitude>.001f)a.heading=delta.normalized;
                    if(a.cooldown<=0){
                        if(!a.Tower&&a.card.id=="ROMA_DEATH_SPLICER"){a.windup+=dt;if(a.windup>=1f){Attack(a,target);a.windup=0;}}
                        else Attack(a,target);
                    }
                }else{a.windup=0;Move(a,target,dt);}
                if(Winner!=-2)break;
            }
            foreach(var f in fields.ToArray()){
                f.time-=dt;f.tick-=dt;
                if(f.card.id=="CABLE_DRUM_LOG"||f.card.id=="BARBARIAN_BARREL_VAN"){
                    f.point.y+=f.card.speedUnitsPerSec*dt*(f.team==0?-1:1);f.point.y=Mathf.Clamp(f.point.y,.3f,29.7f);f.visual.point=f.point;
                    foreach(var a in Actors.ToArray())if(!a.dead&&!a.Flying&&a.team!=f.team&&Vector2.Distance(a.pos,f.point)<=f.card.splashRadius&&f.hit.Add(a.uid)){
                        Damage(a,f.card.Scale(f.card.baseDamage,f.level)*(a.Tower ? .35f:1));if(!a.Building)a.pos.y=Mathf.Clamp(a.pos.y+(f.team==0?-1:1)*f.card.knockbackUnits,.35f,29.65f);
                    }
                    if(f.time<=0&&f.card.id=="BARBARIAN_BARREL_VAN")Spawn(catalog.ById["SHOVEL_KNIGHT"],f.team,f.point,f.level,null,1);
                }else if(f.tick<=0){
                    f.tick=.5f;
                    if(f.card.id=="TRENCH_GRAVEYARD")Spawn(catalog.ById["UZK_CREW"],f.team,f.point+new Vector2((float)random.NextDouble()-.5f,(float)random.NextDouble()-.5f),f.level,null,1);
                    else if(f.card.id=="VOID_ATTENUATOR"){
                        var targets=Actors.Where(a=>!a.dead&&a.team!=f.team&&Vector2.Distance(a.pos,f.point)<=f.card.splashRadius).OrderByDescending(a=>a.hp).ToArray();
                        if(targets.Length>0)Damage(targets[0],f.card.Scale(f.card.baseDamage,f.level)*.5f/Mathf.Max(1,f.card.lifetimeSec)/Mathf.Max(1,targets.Length)*(targets[0].Tower ? .35f:1),f.card.stunDurationSec);
                    }else ApplySpell(f.card,f.team,f.point,f.level,.5f/Mathf.Max(1,f.card.lifetimeSec));
                }
                if(f.time<=0)fields.Remove(f);
            }
            for(int i=Effects.Count-1;i>=0;i--){Effects[i].age+=dt;if(Effects[i].age>=Effects[i].duration)Effects.RemoveAt(i);}
            Actors.RemoveAll(a=>a.dead&&!a.Tower);
            if(Winner!=-2)return;
            if(Overtime&&Crowns[0]!=Crowns[1]){Winner=Crowns[0]>Crowns[1]?0:1;return;}
            if(Remaining<=0){
                if(Crowns[0]!=Crowns[1])Winner=Crowns[0]>Crowns[1]?0:1;
                else if(!Overtime){Overtime=true;Remaining=60;}
                else{float a=Actors.Where(x=>x.Tower&&x.team==0).Sum(x=>x.hp),b=Actors.Where(x=>x.Tower&&x.team==1).Sum(x=>x.hp);Winner=Mathf.Abs(a-b)<.1f?-1:a>b?0:1;}
            }
        }
    }
}