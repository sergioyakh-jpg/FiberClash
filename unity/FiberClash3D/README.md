# FiberClash Native Unity — Android alpha 0.2.0

## Open and play
Unity project: unity/FiberClash3D. Open it in the installed Unity 6000.7.0f1 editor. Wait for Package Manager and glTFast import to finish. Open Assets/Scenes/SampleScene.unity and press Play. FCGame bootstraps the native 3D arena and touch UI automatically at runtime; no scene setup or Antigravity credits are needed.

## Android APK
Install Android Build Support, SDK & NDK Tools and OpenJDK for the exact editor in Unity Hub. Select Android in File > Build Profiles and switch platform. Exit Play mode. Use FiberClash > Validate game data and simulation, then FiberClash > Build Android APK and select an output path. Use the resulting APK for private device testing. Android package ID: com.mesafiber.fiberclash (separate from the old Android app). This does not publish to Google Play.

## Current implementation
- Native C# 20 Hz combat simulation with card cycling, dBm, AI, towers, bridge navigation, deployment, match timer, overtime, rewards and campaign difficulty progression.
- Full 126-card legacy catalog plus PORTAL_DUO; new data is derived without changing old IDs. Basic and special spell handling, periodic/death spawning, shield, haste and other rules are implemented; some legacy bespoke mechanics still differ.
- Runtime-generated URP arena, actual CC0 GLB characters, dog, vehicles and decorations; procedural fallback models. Character animation clips are loaded from imported models and blended with Playables or legacy Animation.
- Original hero portrait files take precedence over legacy card art. Stock models are temporary visual approximations, not accurate custom 3D scans or bespoke hero faces. Rick & Morty is still represented by a stock duo; no proprietary likeness assets are bundled.
- Local wallet, unlocks, upgrades, 8-card deck editing, skins/mods, shard exchange and emotes. Local-only rewards and PlayerPrefs save. No real money.
- Russian and Italian UI, settings, synthetic original audio, Android portrait touch controls. 
- Existing Unity Services authentication, Cloud Save and LiveOps template files remain unchanged. The new game does not yet synchronize Firebase/old Android saves, implement online PvP, clans or account linking. It has an independent local save slot.
- Models from Kenney (CC0), via Hidencod/tge-assets. See Assets/Resources/FiberClash/Models/LICENSE.txt. glTFast package (Unity Package Manager) is used for model import.

## Verification
Source tree, catalog IDs, references and asset presence have been inspected. The included Editor validation is designed to deploy every card in an isolated simulation and run a complete bot match. Run it in Unity; it has not been executed in the actual editor by ChatGPT. No Unity compilation, real GPU rendering, Android APK build, FPS benchmark or network test has been completed here. This is a substantial playable-code alpha, not a fully validated production release.

Old Kotlin/Phaser project and the user's Unity Services setup are preserved. Do not force-push or apply the old local stash without reviewing possible conflicts.
