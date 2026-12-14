# FiberClash visual refresh

Backup before this change: `fiberclash-before-full-art`.

## What's in this branch
- New portrait composition for the entire 125-card catalog, including 24 distinct spell scenes composed from existing assets. Existing independently drawn JPEG portraits have priority.
- Display-frame animation interpolation, stable movement direction, separate vehicle and drone animation, attack recoil, seated Roma windup, smoother health bars, shadows, defeat animation and smoother VFX.
- Original core art pack loader (25 new subjects, 22 unit/building IDs with 8 derived animation frames each, plus 3 spell portraits).
- No game damage values or saved progression changed.
- Hero filter includes the four previously added legendary cards.

## Install the additional original art
Unzip `FiberClash_Core_Redraw.zip` at the repository root. Commit and push its `app/` directory in `fiberclash-nextgen`. The pack supplies 25 JPG portraits and 5 PNG/JSON atlases, and preserves the earlier premium hero art.
The remaining 96 old cards use enhanced existing sprite artwork until their bespoke illustrations are created. The engine is not a full 3D renderer, and the core pack's animation frames are transforms of single rendered poses.

## Validation
Static checks: all 125 card IDs have portrait source entries; all referenced original sprite and effect frames exist; JavaScript parses. A mocked Phaser test registered 714 animation states with no missing frame names, tested the optional core registry, and exercised interpolation, attack switching and unit removal. This is not a native Android build or device test. Actual core binary assets still need to be uploaded, and performance must be measured on a device.
