# FiberClash 3D preview

This experimental renderer is installed on the existing fiberclash-nextgen branch. Kotlin remains the authoritative battle simulation; saved progress, shop, cards and multiplayer logic have not been migrated or rewritten. The prior 2D assets and renderer are retained. The renderer button in battle diagnostics can switch between 3D and 2D. If WebGL fails, bootstrap loads Phaser automatically.

## Third-party resources
- Three.js r159 and GLTFLoader: MIT, license included in app/src/main/assets/phaser_arena/js/THREE-LICENSE.txt.
- Kenney Mini Characters, Mini Arena, Cube Pets (CC0): four embedded GLB models, with provenance and license in models/LICENSE.txt. These contain 32 + 32 + 25 + 8 = 97 animation clips.
- UnityRoyale-Public and Noisyboy-9/clash-royale were consulted as technical references only; no assets or code from those projects were incorporated.

## Current implementation
3D arena, towers, lighting, shadows, articulated original vehicle/drone/rider/duo models, licensed skinned human models and animated dog, sit/weld/stand transitions, melee/ranged clips, basic visual particles with gravity. Card art and game definitions are unchanged. Some units share base models and the special modes still need individual 3D art. This is a prototype, not a fully polished 126-model commercial game.

## Verification
JavaScript syntax checked. Actual glTF parsing and animation evaluation verified in a simulated environment with Three.js, using stub image decoding and renderer. Tested all four models and Roma walk/sit/walk with bone changes. Ground projection checked at corners and center. No real GPU, Android build, visual device test, or multiplayer test was performed.
