using System;
using System.IO;
using System.Linq;
using UnityEditor;
using UnityEditor.Build.Reporting;
using UnityEditor.Build;
using UnityEngine;

namespace FiberClash.Native.Editor
{
    // Keep source artwork compressed and bounded for mobile UI use.
    public sealed class CardTextureImporter : AssetPostprocessor
    {
        void OnPreprocessTexture()
        {
            if(!assetPath.Contains("/Resources/HeroCards/")&&!assetPath.Contains("/Resources/FiberClash/Cards/")&&!assetPath.Contains("/Resources/FiberClash/CustomArt/"))return;
            var t=(TextureImporter)assetImporter;
            t.textureType=TextureImporterType.Default;t.mipmapEnabled=false;t.isReadable=false;
            t.maxTextureSize=assetPath.Contains("/HeroCards/")||assetPath.Contains("/CustomArt/")?1024:512;
            t.textureCompression=TextureImporterCompression.Compressed;
        }
    }

    public sealed class FiberClashShaderPrebuild : IPreprocessBuildWithReport
    {
        public int callbackOrder => -1000;
        public void OnPreprocessBuild(BuildReport report) { FiberClashBuild.EnsureMaterial(); }
    }

    public static class FiberClashBuild
    {
        const string Scene="Assets/Scenes/SampleScene.unity";
        [MenuItem("FiberClash/Validate game data and simulation")]
        public static void Validate()
        {
            EnsureMaterial();
            var catalog=new Catalog();
            Require(catalog.Data.cards.Length==127,"127 unique cards");
            Require(catalog.ById.Count==127,"Unique IDs");
            var p=new Progress(catalog,true);
            Require(p.Data.deck.Count==8&&p.Data.deck.Distinct().Count()==8,"Eight-card deck");
            foreach(var c in catalog.Data.cards){
                Require(c.costDbm>=0&&c.costDbm<=10,"Card cost "+c.id);
                Require(string.IsNullOrEmpty(c.periodicSpawnId)||catalog.ById.ContainsKey(c.periodicSpawnId),"Spawn reference "+c.id);
                Require(string.IsNullOrEmpty(c.deathSpawnId)||catalog.ById.ContainsKey(c.deathSpawnId),"Death spawn reference "+c.id);
                p.Get(c.id).unlocked=true;
                var deck=catalog.Data.starterDeck.Where(id=>id!=c.id).Take(7).ToList();
                deck.Insert(0,c.id);p.Data.deck=deck;
                var b=new Battle(catalog,p,false,12345);
                b.Energy[0]=10;
                Require(b.Deploy(0,0,new Vector2(4.5f,c.Spell?7.6f:19f)),"Deployment "+c.id);
                Require(Mathf.Abs(b.Energy[0]-(10-c.costDbm))<.001f,"Energy "+c.id);
                for(int i=0;i<80&&b.Winner==-2;i++)b.Step(.05f);
                Require(b.Actors.All(a=>!float.IsNaN(a.hp)&&!float.IsNaN(a.pos.x)&&!float.IsNaN(a.pos.y)),"Finite state "+c.id);
            }
            p.Data.deck=catalog.Data.starterDeck.ToList();
            var duel=new Battle(catalog,p,false,77);
            Require(!duel.CanDeploy(0,0,new Vector2(4,4)),"Reject enemy-side troop placement");
            for(int i=0;i<5000&&duel.Winner==-2;i++){
                for(int j=0;j<4;j++)if(duel.Deploy(0,j,new Vector2(j%2==0?4.5f:13.5f,21)))break;
                duel.Step(.05f);
            }
            Require(duel.Winner!=-2,"Match must terminate");
            ValidateFriendly(catalog);
            foreach(string k in new[]{"technician","foreman","soldier","dog","bruce_custom"}){
                if(k=="bruce_custom"&&!File.Exists("Assets/Resources/FiberClash/Models/bruce_custom.glb"))continue;
                string path="Assets/Resources/FiberClash/Models/"+k+".glb";
                var assets=AssetDatabase.LoadAllAssetsAtPath(path);
                int clips=assets.OfType<AnimationClip>().Count();
                if(clips==0)Debug.LogWarning("Model animation import not available: "+k+"; procedural fallback remains available.");
                else Debug.Log(k+": "+clips+" imported animation clips");
            }
            Debug.Log("FiberClash validation passed: 127 cards, all deployment paths, complete simulated match. Device rendering still requires testing.");
        }
        static void ValidateFriendly(Catalog catalog)
        {
            var a=new Progress(catalog,true);var b=new Progress(catalog,true);
            var deck=catalog.Data.starterDeck.ToArray();var guest=deck.Reverse().ToArray();
            foreach(var c in catalog.Data.cards)b.Get(c.id).level=14;
            var host=new Battle(catalog,a,false,9127,deck,guest);
            var peer=new Battle(catalog,b,false,9127,deck,guest);
            for(int tick=0;tick<5000&&host.Winner==-2;tick++){
                if(tick%20==0)for(int team=0;team<2;team++)for(int slot=0;slot<4;slot++){
                    var point=new Vector2(slot%2==0?4.5f:13.5f,team==0?21:9);
                    bool h=host.Deploy(team,slot,point),g=peer.Deploy(team,slot,point);
                    Require(h==g,"Friendly deployment agreement");
                    if(h)break;
                }
                host.Step(.05f);peer.Step(.05f);
                Require(host.Winner==peer.Winner&&host.Actors.Count==peer.Actors.Count&&host.Crowns.SequenceEqual(peer.Crowns),"Friendly state agreement");
                for(int i=0;i<host.Actors.Count;i++){
                    var x=host.Actors[i];var y=peer.Actors[i];
                    Require(x.uid==y.uid&&Mathf.Abs(x.hp-y.hp)<.001f&&Vector2.Distance(x.pos,y.pos)<.001f,"Friendly actor agreement");
                }
            }
            Require(host.Winner!=-2,"Friendly match must terminate");
            Debug.Log("Friendly simulation check passed (same-process; real Wi-Fi devices still need testing).");
        }
        [MenuItem("FiberClash/Prepare Android shaders")]
        public static void EnsureMaterial()
        {
            const string path="Assets/Resources/FiberClash/BaseLit.mat";
            var existing=AssetDatabase.LoadAssetAtPath<Material>(path);
            var shader=Shader.Find("Universal Render Pipeline/Lit");
            if(shader==null)throw new InvalidOperationException("URP Lit shader missing; resolve package import errors first.");
            var material=existing!=null?existing:new Material(shader);material.shader=shader;material.EnableKeyword("_EMISSION");material.SetColor("_EmissionColor",Color.white*.02f);
            if(existing==null)AssetDatabase.CreateAsset(material,path);else EditorUtility.SetDirty(material);
            var graphics=new SerializedObject(AssetDatabase.LoadAllAssetsAtPath("ProjectSettings/GraphicsSettings.asset")[0]);
            var shaders=graphics.FindProperty("m_AlwaysIncludedShaders");
            foreach(var name in new[]{"Universal Render Pipeline/Lit","Universal Render Pipeline/Unlit","UI/Default"}){
                var required=Shader.Find(name);if(required==null)continue;bool found=false;
                for(int i=0;i<shaders.arraySize;i++)if(shaders.GetArrayElementAtIndex(i).objectReferenceValue==required){found=true;break;}
                if(!found){int i=shaders.arraySize;shaders.InsertArrayElementAtIndex(i);shaders.GetArrayElementAtIndex(i).objectReferenceValue=required;}
            }
            graphics.ApplyModifiedPropertiesWithoutUndo();AssetDatabase.SaveAssets();
        }
        static void Require(bool condition,string message){if(!condition)throw new InvalidOperationException("FiberClash validation failed: "+message);}
        [MenuItem("FiberClash/Build Android APK")]
        public static void BuildAndroid()
        {
            if(!BuildPipeline.IsBuildTargetSupported(BuildTargetGroup.Android,BuildTarget.Android)){
                EditorUtility.DisplayDialog("FiberClash","Install Android Build Support, Android SDK & NDK Tools and OpenJDK in Unity Hub for this Unity version.","OK");return;
            }
            if(EditorApplication.isPlaying){EditorUtility.DisplayDialog("FiberClash","Exit Play mode before building.","OK");return;}
            string path=EditorUtility.SaveFilePanel("Save FiberClash APK",Directory.GetParent(Application.dataPath).FullName,"FiberClash","apk");
            if(string.IsNullOrEmpty(path))return;
            BuildAt(path);
        }
        public static void BuildAndroidBatch()
        {
            string path=Path.Combine(Directory.GetParent(Application.dataPath).FullName,"Builds","FiberClash.apk");
            Directory.CreateDirectory(Path.GetDirectoryName(path));BuildAt(path);
        }
        static void BuildAt(string path)
        {
            Validate();
            EditorUserBuildSettings.buildAppBundle=false;
            var options=new BuildPlayerOptions{scenes=new[]{Scene},locationPathName=path,target=BuildTarget.Android,options=BuildOptions.None};
            var report=BuildPipeline.BuildPlayer(options);
            if(report.summary.result!=BuildResult.Succeeded)throw new InvalidOperationException("Android build failed: "+report.summary.result);
            Debug.Log("FiberClash APK: "+path+" ("+report.summary.totalSize+" bytes)");
        }
    }
}