# FiberClash NextGen — Fiber Storm

This branch adds four legendary troop definitions, combat abilities, an updated Phaser presentation, a new cinematic intro, original synthesized music and two custom Phantom sounds. Existing Bruce, progression and Firebase integration are retained. The renderer is still 2.5D, not a fully rigged 3D engine.

## Optional premium art pack

Copy the supplied archive's `app/` directory into the repository root, preserving paths:
- `app/src/main/assets/phaser_arena/sprites/legendary_premium.png`
- `app/src/main/assets/phaser_arena/sprites/legendary_premium.json`
- `app/src/main/assets/nextgen/splash.jpg`
- `app/src/main/assets/nextgen/cards/VADIK_THUNDER_RIDER.jpg`
- `app/src/main/assets/nextgen/cards/ROMA_DEATH_SPLICER.jpg`
- `app/src/main/assets/nextgen/cards/VADIK_CRIMSON_PANDA.jpg`
- `app/src/main/assets/nextgen/cards/LESHA_PINK_PHANTOM.jpg`

The new asset loader validates the 32-frame atlas. Missing optional files fall back to existing assets and generated runtime composites. The premium sprites are variations of two rendered source poses per hero, not skeletal 3D animations.

## Before merging

1. Open the branch in Android Studio or AI Studio, using the existing Android SDK/Gradle configuration. The exported project does not include a complete Gradle wrapper.
2. Run `gradle :app:testDebugUnitTest :app:assembleDebug` in an environment configured with the required SDK and signing files.
3. Check all four new cards in collection, deck editing, deployment, attacks, defeat, UI text (RU/IT) and co-op.
4. Check sound toggles, intro, regular and overtime music and low-end Android performance.
5. Check that the asset report lists legendary_premium if the premium pack has been copied.

JS syntax and static card-ID coverage were checked; Android build and device gameplay have not been executed in the editing environment. New unit tests are included but not executed. Do not treat this branch as a finished release.
