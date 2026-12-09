(() => {
  "use strict";

  const ARENA_W = 18.0;
  const ARENA_H = 30.0;

  const ATLAS_SPECS = [
    { key: "bruce_atlas", img: "sprites/bruce_atlas.png", json: "sprites/bruce_atlas.json" },
    { key: "technicians_atlas", img: "sprites/technicians_atlas.png", json: "sprites/technicians_atlas.json" },
    { key: "heroes_extra_atlas", img: "sprites/heroes_extra_atlas.png", json: "sprites/heroes_extra_atlas.json" },
    { key: "structures_vehicles_atlas", img: "sprites/structures_vehicles_atlas.png", json: "sprites/structures_vehicles_atlas.json" },
    { key: "sushi_atlas", img: "sprites/sushi_atlas.png", json: "sprites/sushi_atlas.json" },
    { key: "extended_troops_atlas", img: "sprites/extended_troops_atlas.png", json: "sprites/extended_troops_atlas.json" },
    { key: "extended_heavy_atlas", img: "sprites/extended_heavy_atlas.png", json: "sprites/extended_heavy_atlas.json" },
    { key: "extended_buildings_atlas", img: "sprites/extended_buildings_atlas.png", json: "sprites/extended_buildings_atlas.json" },
    { key: "vfx_atlas", img: "vfx/vfx_atlas.png", json: "vfx/vfx_atlas.json" }
  ];

  // Optional original core redraw: 25 isolated rendered subjects in five atlases.
  const CORE_REDRAW_IDS = ["BRUCE","UZK_CREW","SUMITOMO_WELDER","BOSCH_HAMMER","DRONE_MINI","DEAD_END_CLOSURE","OTDR_PULSE","ATTENUATION_SPELL","COIL_192","STRIPPER_NINJA","GENERATOR_220V","DUCATO_VAN","ARCHER_LASER","SHOVEL_KNIGHT","CABLE_SWARM","AIR_DRONES_PACK","VALKYRIE_SAW","MUSKETEER_OTDR","PNEUMATIC_PRINCE","FOREMAN_WITCH","LASER_DRAGON","SHIELD_NIKO","SNIPER_VIKTOR","EXCAVATOR_GOLEM","NAIL_VOLLEY_ARROWS"];
  const CORE_REDRAW_ATLASES = Array.from({length:5}, (_,i) => "core_redraw_"+i);

  // Full expansion: 96 additional card-specific images, compact 192px animation frames.
  const COMPLETE_REDRAW_IDS = ["NITROGEN_FREEZE","ESPRESSO_RAGE","CABLE_DRUM_LOG","EPOXY_POISON","VACUUM_TORNADO","ARC_LIGHTNING","TRENCH_GRAVEYARD","MEGA_EXCAVATOR","SPARKY_GEN","FIRECRACKER_FLARE","MINER_MOLE","INFERNO_LASER_TOWER","BARRACKS_DEPOT","BALLOON_ZEPPELIN","ELECTRO_WIZARD_TECH","ROCKET_SPLICE","CLONE_SPLITTER","MIRROR_PATCH","BARREL_GOBLINS","SNOWBALL_FOAM","EARTHQUAKE_TRENCH","HEAL_THERMOS","ROYAL_DELIVERY_DROP","SUSHI_MAKI_IMP","WASABI_SAMURAI","TEMPURA_KNIGHT","NIGIRI_CRAB","SOY_BOMBER","ONIGIRI_GOLEM","MATCHA_SPIRIT","FIBER_KATANA","GLITCH_SPIRIT","SIGNAL_SPIRIT","CRIMP_SKELETONS","PATCH_SPEAR_GOBLINS","FIBER_BATS","OPTIC_WALLBREAKERS","CABLE_BOMBER","DRILL_GOBLINS","SPLICE_GUARDS","SOLDER_DART_TECH","CABLE_GANG","MEGA_DRONE_HEAVY","ICE_COOLER_GOLEM","LASER_PRINCESS","FIBER_FISHERMAN","GHOST_SPLICER","ICE_TECH_MAGE","THIEF_CABLE","ELIXIR_ABSORBER","HYDRO_JET_MINER","DARK_DUCT_KNIGHT","OPTIC_LUMBERJACK","TWIN_SPLICERS","HUNTER_SHOTGUN","TRENCH_ZAPPER_DUO","BATTLE_HEALER_MEDIC","SKELETON_DRAGONS","NIGHT_DRONE_WITCH","MOTHER_OPTIC_WITCH","GOLDEN_FOREMAN","PHEONIX_DRONE","MAGIC_ARCHER_LASER","MORTAR_PIG_RIDER","GIANT_MINION_HORDE","BARBARIAN_SQUAD","ROYAL_HOGS_QUAD","WIZARD_INFERNO_ARC","EXECUTIONER_SAW","RAM_RIDER_QUAD","CANNON_CART_TURBO","ROYAL_GIANT_LASER","ELITE_BARBS_DUO","GIANT_SKELETON_BOMB","GOBLIN_GIANT_DRONE","BOSS_BANDIT_CAPO","PEKKA_EXCAVATOR","LAVA_HOUND_ZEPPELIN","ROYAL_RECRUITS_WALL","ELECTRO_GIANT_TESLA","THREE_MUSKETEERS_OTDR","CANNON_TURRET","MORTAR_TRENCH","BOMB_TOWER_BUNKER","TOMBSTONE_MANHOLE","GOBLIN_CAGE_CONTAINER","FURNACE_BOILER","XBOW_OPTIC_TURRET","DRILL_SUBWAY_SPAWNER","URAMAKI_SHRINE_BUILDING","BARBARIAN_BARREL_VAN","ROYAL_SHIELD_DOME","VOID_ATTENUATOR","GOBLIN_CURSE_BUG","THERMAL_SMOKE","OPTIC_PRISM"];
  const COMPLETE_REDRAW_ATLASES = Array.from({length:16}, (_,i) => "complete_redraw_"+i);
  const premiumArt = new Map();
  let activeVfxAtlas = "vfx_atlas";
  let activeEnvironmentAtlas = "structures_vehicles_atlas";
  let activeArenaTexture = "arena_bg";

  function states8(p) {
    return {
      IDLE: [`${p}_0`, `${p}_0`, `${p}_1`, `${p}_1`, `${p}_0`, `${p}_0`, `${p}_1`, `${p}_1`],
      WALK: [`${p}_2`, `${p}_3`, `${p}_4`, `${p}_5`, `${p}_2`, `${p}_3`, `${p}_4`, `${p}_5`, `${p}_2`, `${p}_3`, `${p}_4`, `${p}_5`],
      RUN: [`${p}_2`, `${p}_3`, `${p}_4`, `${p}_5`, `${p}_2`, `${p}_3`, `${p}_4`, `${p}_5`, `${p}_2`, `${p}_3`, `${p}_4`, `${p}_5`],
      ATTACK: [`${p}_0`, `${p}_6`, `${p}_6`, `${p}_1`, `${p}_6`, `${p}_6`, `${p}_0`, `${p}_6`, `${p}_6`, `${p}_1`, `${p}_6`, `${p}_6`],
      DAMAGE: [`${p}_7`, `${p}_0`, `${p}_7`, `${p}_0`, `${p}_7`, `${p}_0`],
      SPECIAL: [`${p}_6`, `${p}_2`, `${p}_6`, `${p}_4`, `${p}_6`, `${p}_2`, `${p}_6`, `${p}_4`, `${p}_6`, `${p}_2`, `${p}_6`, `${p}_4`],
      DEATH: [`${p}_7`, `${p}_7`]
    };
  }

  function states4(p) {
    return {
      IDLE: [`${p}_0`, `${p}_0`, `${p}_1`, `${p}_0`, `${p}_0`, `${p}_0`, `${p}_1`, `${p}_0`],
      WALK: [`${p}_1`, `${p}_2`, `${p}_1`, `${p}_2`, `${p}_1`, `${p}_2`, `${p}_1`, `${p}_2`, `${p}_1`, `${p}_2`, `${p}_1`, `${p}_2`],
      RUN: [`${p}_1`, `${p}_2`, `${p}_1`, `${p}_2`, `${p}_1`, `${p}_2`, `${p}_1`, `${p}_2`, `${p}_1`, `${p}_2`, `${p}_1`, `${p}_2`],
      ATTACK: [`${p}_2`, `${p}_3`, `${p}_3`, `${p}_0`, `${p}_3`, `${p}_3`, `${p}_2`, `${p}_3`, `${p}_3`, `${p}_0`, `${p}_3`, `${p}_3`],
      DAMAGE: [`${p}_0`, `${p}_1`, `${p}_0`, `${p}_1`, `${p}_0`, `${p}_1`],
      SPECIAL: [`${p}_3`, `${p}_2`, `${p}_3`, `${p}_1`, `${p}_3`, `${p}_2`, `${p}_3`, `${p}_1`, `${p}_3`, `${p}_2`, `${p}_3`, `${p}_1`],
      DEATH: [`${p}_0`, `${p}_0`]
    };
  }

  function states2Building(p) {
    return {
      IDLE: [`${p}_0`, `${p}_0`, `${p}_0`, `${p}_1`, `${p}_0`, `${p}_0`, `${p}_0`, `${p}_1`],
      WALK: [`${p}_0`, `${p}_1`, `${p}_0`, `${p}_1`],
      RUN: [`${p}_0`, `${p}_1`, `${p}_0`, `${p}_1`],
      ATTACK: [`${p}_1`, `${p}_1`, `${p}_0`, `${p}_1`, `${p}_1`, `${p}_0`, `${p}_1`, `${p}_1`, `${p}_0`, `${p}_1`, `${p}_1`, `${p}_0`],
      DAMAGE: [`${p}_0`, `${p}_1`, `${p}_0`, `${p}_1`],
      SPECIAL: [`${p}_1`, `${p}_0`, `${p}_1`, `${p}_0`],
      DEATH: [`${p}_0`]
    };
  }

  // Complete 100% animated sprite registry for all 97 Troop + Building CardIds & rolling projectiles
  const UNIT_SPRITE_CONFIG = {
    // === CORE HEROES & TECHNICIANS ===
    BRUCE: {
      atlas: "bruce_atlas",
      scale: 0.49,
      states: {
        IDLE: ["bruce_0", "bruce_1", "bruce_2", "bruce_3", "bruce_2", "bruce_1", "bruce_0", "bruce_1"],
        WALK: ["bruce_4", "bruce_5", "bruce_6", "bruce_7", "bruce_walk_4", "bruce_walk_5", "bruce_4", "bruce_5", "bruce_6", "bruce_7", "bruce_walk_4", "bruce_walk_5"],
        RUN: ["bruce_8", "bruce_9", "bruce_10", "bruce_11", "bruce_run_4", "bruce_run_5", "bruce_8", "bruce_9", "bruce_10", "bruce_11", "bruce_run_4", "bruce_run_5"],
        ATTACK: ["bruce_bite", "bruce_bark", "bruce_bite_2", "bruce_9", "bruce_bite", "bruce_bark", "bruce_bite_2", "bruce_9", "bruce_bite", "bruce_bark", "bruce_bite_2", "bruce_9"],
        DAMAGE: ["bruce_hit", "bruce_2", "bruce_hit", "bruce_2", "bruce_hit", "bruce_0"],
        SPECIAL: ["bruce_leap", "bruce_leap_2", "bruce_bark", "bruce_victory", "bruce_leap", "bruce_leap_2", "bruce_bark", "bruce_victory", "bruce_leap", "bruce_leap_2", "bruce_bark", "bruce_victory"],
        DEATH: ["bruce_death", "bruce_hit"]
      }
    },
    RICK_MORTY: { atlas: "portal_duo", scale: 0.64, frameFactor: 160/192, originY: 0.94, states: states8("duo") },
    VADIK_THUNDER_RIDER: { atlas: "legendary_runtime", scale: 0.53, states: states8("rider") },
    ROMA_DEATH_SPLICER: { atlas: "legendary_runtime", scale: 0.51, states: states8("roma") },
    VADIK_CRIMSON_PANDA: { atlas: "legendary_runtime", scale: 0.56, states: states8("panda") },
    LESHA_PINK_PHANTOM: { atlas: "legendary_runtime", scale: 0.50, states: states8("lesha") },
    SHIELD_NIKO: { atlas: "technicians_atlas", scale: 0.50, states: states8("niko") },
    SUMITOMO_WELDER: { atlas: "technicians_atlas", scale: 0.49, states: states8("welder") },
    MUSKETEER_OTDR: { atlas: "technicians_atlas", scale: 0.49, states: states8("elena") },
    THREE_MUSKETEERS_OTDR: { atlas: "technicians_atlas", scale: 0.49, states: states8("elena") },
    BOSCH_HAMMER: { atlas: "technicians_atlas", scale: 0.55, states: states8("bosch") },
    STRIPPER_NINJA: { atlas: "technicians_atlas", scale: 0.48, states: states8("ninja") },
    UZK_CREW: { atlas: "technicians_atlas", scale: 0.46, states: states8("uzk") },
    SHOVEL_KNIGHT: { atlas: "technicians_atlas", scale: 0.50, states: states8("shovel") },
    ARCHER_LASER: { atlas: "technicians_atlas", scale: 0.48, states: states8("archer") },

    PNEUMATIC_PRINCE: { atlas: "heroes_extra_atlas", scale: 0.52, states: states8("marco") },
    FOREMAN_WITCH: { atlas: "heroes_extra_atlas", scale: 0.52, states: states8("giuseppe") },
    ELECTRO_WIZARD_TECH: { atlas: "heroes_extra_atlas", scale: 0.50, states: states8("tony") },
    SNIPER_VIKTOR: { atlas: "heroes_extra_atlas", scale: 0.51, states: states8("viktor") },
    VALKYRIE_SAW: { atlas: "heroes_extra_atlas", scale: 0.50, states: states8("valkyrie") },
    FIRECRACKER_FLARE: { atlas: "heroes_extra_atlas", scale: 0.48, states: states8("firecracker") },
    MINER_MOLE: { atlas: "heroes_extra_atlas", scale: 0.49, states: states8("miner") },
    ICE_TECH_MAGE: { atlas: "heroes_extra_atlas", scale: 0.50, states: states8("ice_mage") },

    // === VEHICLES, MECHS, DRAGONS, BALLOONS & CORE BUILDINGS ===
    DUCATO_VAN: { atlas: "structures_vehicles_atlas", scale: 0.54, states: states4("van") },
    EXCAVATOR_GOLEM: { atlas: "structures_vehicles_atlas", scale: 0.58, states: states4("jcb") },
    MEGA_EXCAVATOR: { atlas: "structures_vehicles_atlas", scale: 0.62, states: states4("mega_exc") },
    SPARKY_GEN: { atlas: "structures_vehicles_atlas", scale: 0.55, states: states4("sparky") },
    COIL_192: { atlas: "structures_vehicles_atlas", scale: 0.49, states: states4("coil192") },
    LASER_DRAGON: { atlas: "structures_vehicles_atlas", scale: 0.50, states: states4("dragon") },
    BALLOON_ZEPPELIN: { atlas: "structures_vehicles_atlas", scale: 0.55, states: states4("balloon") },
    DEAD_END_CLOSURE: { atlas: "structures_vehicles_atlas", scale: 0.48, states: states2Building("closure") },
    GENERATOR_220V: { atlas: "structures_vehicles_atlas", scale: 0.50, states: states2Building("gen220") },
    INFERNO_LASER_TOWER: { atlas: "structures_vehicles_atlas", scale: 0.52, states: states2Building("inferno") },
    BARRACKS_DEPOT: { atlas: "structures_vehicles_atlas", scale: 0.52, states: states2Building("barracks") },

    // === SUSHI RAID TROOPS & URAMAKI BUILDING ===
    SUSHI_MAKI_IMP: { atlas: "sushi_atlas", scale: 0.46, states: states4("sushi_maki") },
    WASABI_SAMURAI: { atlas: "sushi_atlas", scale: 0.50, states: states4("sushi_wasabi") },
    TEMPURA_KNIGHT: { atlas: "sushi_atlas", scale: 0.51, states: states4("sushi_tempura") },
    NIGIRI_CRAB: { atlas: "sushi_atlas", scale: 0.49, states: states4("sushi_nigiri") },
    SOY_BOMBER: { atlas: "sushi_atlas", scale: 0.49, states: states4("sushi_soy") },
    ONIGIRI_GOLEM: { atlas: "sushi_atlas", scale: 0.58, states: states4("sushi_onigiri") },
    MATCHA_SPIRIT: { atlas: "sushi_atlas", scale: 0.46, states: states4("sushi_matcha") },
    FIBER_KATANA: { atlas: "sushi_atlas", scale: 0.51, states: states4("sushi_katana") },
    URAMAKI_SHRINE_BUILDING: { atlas: "sushi_atlas", scale: 0.52, states: states2Building("uramaki_tower") },

    // === EXTENDED TROOPS (20 BESPOKE MODELS) ===
    GLITCH_SPIRIT: { atlas: "extended_troops_atlas", scale: 0.45, states: states4("spirit_glitch") },
    SIGNAL_SPIRIT: { atlas: "extended_troops_atlas", scale: 0.45, states: states4("spirit_signal") },
    CRIMP_SKELETONS: { atlas: "extended_troops_atlas", scale: 0.45, states: states4("crimp_skel") },
    CABLE_SWARM: { atlas: "extended_troops_atlas", scale: 0.45, states: states4("crimp_skel") },
    PATCH_SPEAR_GOBLINS: { atlas: "extended_troops_atlas", scale: 0.46, states: states4("goblin_spear") },
    CABLE_GANG: { atlas: "extended_troops_atlas", scale: 0.46, states: states4("goblin_spear") },
    FIBER_BATS: { atlas: "extended_troops_atlas", scale: 0.44, states: states4("fiber_bat") },
    DRONE_MINI: { atlas: "extended_troops_atlas", scale: 0.46, states: states4("drone_mini") },
    AIR_DRONES_PACK: { atlas: "extended_troops_atlas", scale: 0.47, states: states4("air_drone") },
    GIANT_MINION_HORDE: { atlas: "extended_troops_atlas", scale: 0.47, states: states4("air_drone") },
    OPTIC_WALLBREAKERS: { atlas: "extended_troops_atlas", scale: 0.46, states: states4("wallbreaker") },
    CABLE_BOMBER: { atlas: "extended_troops_atlas", scale: 0.47, states: states4("bomber") },
    DRILL_GOBLINS: { atlas: "extended_troops_atlas", scale: 0.46, states: states4("goblin_drill") },
    SPLICE_GUARDS: { atlas: "extended_troops_atlas", scale: 0.49, states: states4("guard") },
    TWIN_SPLICERS: { atlas: "extended_troops_atlas", scale: 0.50, states: states4("guard") },
    SOLDER_DART_TECH: { atlas: "extended_troops_atlas", scale: 0.47, states: states4("dart_tech") },
    MEGA_DRONE_HEAVY: { atlas: "extended_troops_atlas", scale: 0.53, states: states4("mega_drone") },
    ICE_COOLER_GOLEM: { atlas: "extended_troops_atlas", scale: 0.53, states: states4("cryo_golem") },
    LASER_PRINCESS: { atlas: "extended_troops_atlas", scale: 0.49, states: states4("princess") },
    FIBER_FISHERMAN: { atlas: "extended_troops_atlas", scale: 0.50, states: states4("fisherman") },
    GHOST_SPLICER: { atlas: "extended_troops_atlas", scale: 0.50, states: states4("ghost") },
    THIEF_CABLE: { atlas: "extended_troops_atlas", scale: 0.49, states: states4("thief") },
    MAGIC_ARCHER_LASER: { atlas: "extended_troops_atlas", scale: 0.50, states: states4("magic_archer") },
    BARBARIAN_SQUAD: { atlas: "extended_troops_atlas", scale: 0.51, states: states4("barb") },
    ELITE_BARBS_DUO: { atlas: "extended_troops_atlas", scale: 0.55, states: states4("barb") },

    // === EXTENDED HEAVY & CHAMPION TROOPS (26 BESPOKE MODELS) ===
    ELIXIR_ABSORBER: { atlas: "extended_heavy_atlas", scale: 0.54, states: states4("elixir_golem") },
    HYDRO_JET_MINER: { atlas: "extended_heavy_atlas", scale: 0.52, states: states4("hydro_miner") },
    DARK_DUCT_KNIGHT: { atlas: "extended_heavy_atlas", scale: 0.51, states: states4("dark_knight") },
    OPTIC_LUMBERJACK: { atlas: "extended_heavy_atlas", scale: 0.50, states: states4("lumberjack") },
    HUNTER_SHOTGUN: { atlas: "extended_heavy_atlas", scale: 0.51, states: states4("hunter") },
    TRENCH_ZAPPER_DUO: { atlas: "extended_heavy_atlas", scale: 0.46, states: states4("zapper") },
    BATTLE_HEALER_MEDIC: { atlas: "extended_heavy_atlas", scale: 0.51, states: states4("healer") },
    SKELETON_DRAGONS: { atlas: "extended_heavy_atlas", scale: 0.50, states: states4("skel_dragon") },
    NIGHT_DRONE_WITCH: { atlas: "extended_heavy_atlas", scale: 0.51, states: states4("night_witch") },
    MOTHER_OPTIC_WITCH: { atlas: "extended_heavy_atlas", scale: 0.51, states: states4("mother_witch") },
    GOLDEN_FOREMAN: { atlas: "extended_heavy_atlas", scale: 0.55, states: states4("golden_foreman") },
    PHEONIX_DRONE: { atlas: "extended_heavy_atlas", scale: 0.52, states: states4("phoenix") },
    MORTAR_PIG_RIDER: { atlas: "extended_heavy_atlas", scale: 0.50, states: states4("quad_rider") },
    ROYAL_HOGS_QUAD: { atlas: "extended_heavy_atlas", scale: 0.48, states: states4("hog_mole") },
    WIZARD_INFERNO_ARC: { atlas: "extended_heavy_atlas", scale: 0.50, states: states4("inferno_wizard") },
    EXECUTIONER_SAW: { atlas: "extended_heavy_atlas", scale: 0.53, states: states4("executioner") },
    RAM_RIDER_QUAD: { atlas: "extended_heavy_atlas", scale: 0.52, states: states4("ram_buggy") },
    CANNON_CART_TURBO: { atlas: "extended_heavy_atlas", scale: 0.52, states: states4("cannon_cart") },
    ROYAL_GIANT_LASER: { atlas: "extended_heavy_atlas", scale: 0.62, states: states4("royal_giant") },
    GIANT_SKELETON_BOMB: { atlas: "extended_heavy_atlas", scale: 0.61, states: states4("giant_skel") },
    GOBLIN_GIANT_DRONE: { atlas: "extended_heavy_atlas", scale: 0.61, states: states4("goblin_giant") },
    BOSS_BANDIT_CAPO: { atlas: "extended_heavy_atlas", scale: 0.58, states: states4("boss_capo") },
    PEKKA_EXCAVATOR: { atlas: "extended_heavy_atlas", scale: 0.63, states: states4("pekka") },
    LAVA_HOUND_ZEPPELIN: { atlas: "extended_heavy_atlas", scale: 0.60, states: states4("lava_zepp") },
    ROYAL_RECRUITS_WALL: { atlas: "extended_heavy_atlas", scale: 0.50, states: states4("recruit") },
    ELECTRO_GIANT_TESLA: { atlas: "extended_heavy_atlas", scale: 0.63, states: states4("electro_giant") },

    // === EXTENDED BUILDINGS (8 BESPOKE MODELS) ===
    CANNON_TURRET: { atlas: "extended_buildings_atlas", scale: 0.49, states: states4("b_cannon") },
    MORTAR_TRENCH: { atlas: "extended_buildings_atlas", scale: 0.51, states: states4("b_mortar") },
    BOMB_TOWER_BUNKER: { atlas: "extended_buildings_atlas", scale: 0.51, states: states4("b_bunker") },
    TOMBSTONE_MANHOLE: { atlas: "extended_buildings_atlas", scale: 0.48, states: states4("b_tombstone") },
    GOBLIN_CAGE_CONTAINER: { atlas: "extended_buildings_atlas", scale: 0.50, states: states4("b_cage") },
    FURNACE_BOILER: { atlas: "extended_buildings_atlas", scale: 0.50, states: states4("b_furnace") },
    XBOW_OPTIC_TURRET: { atlas: "extended_buildings_atlas", scale: 0.52, states: states4("b_xbow") },
    DRILL_SUBWAY_SPAWNER: { atlas: "extended_buildings_atlas", scale: 0.50, states: states4("b_drill") }
  };

  let latestState = null;
  let sceneRef = null;
  // Keep the original pose sequences before the portrait-derived redraws overwrite them.
  const legacyMotion = Object.fromEntries(Object.entries(UNIT_SPRITE_CONFIG).map(([id,c])=>[id,{
    atlas:c.atlas,states:Object.fromEntries(Object.entries(c.states).map(([k,v])=>[k,v.slice()])),
    scale:c.scale,originY:c.originY,frameFactor:c.frameFactor
  }]));

  // The arena is 18 world tiles wide. Sizes below describe VISIBLE art, not padded textures.
  // Normal troops occupy roughly one tile; heavy troops never exceed a flank tower's height.
  function unitDimensions(id, building, flying, boss) {
    let h=1.40,w=1.17,step=.86;
    if(/^(BRUCE|CABLE_SWARM|FIBER_BATS|AIR_DRONES_PACK|DRONE_MINI|CRIMP_SKELETONS|GOBLIN_SPEAR|SPIRIT_|SUSHI_MAKI|MAKI_IMP)/.test(id)){
      h=.91;w=.97;step=.62;
    }
    if(/GOLEM|GIANT|PEKKA|MEGA_EXCAVATOR|BOSS_|ELECTRO_GIANT|COIL_192/.test(id)){
      h=1.82;w=1.66;step=1.08;
    }
    if(/VAN|PANDA|CART|QUAD|EXCAVATOR|DRUM_LOG|CANNON_CART/.test(id)){
      h=1.26;w=1.64;step=.95;
    }
    if(id==="VADIK_THUNDER_RIDER"){h=1.62;w=1.39;step=1.04;}
    if(id==="RICK_MORTY"){h=1.62;w=1.65;step=.89;}
    if(id==="ROMA_DEATH_SPLICER"||id==="LESHA_PINK_PHANTOM"){h=1.48;w=1.28;}
    if(flying){h=Math.min(h,1.32);w=Math.min(Math.max(w,1.12),1.55);}
    if(building){h=1.53;w=1.43;}
    if(boss){h=Math.min(1.94,h*1.12);w=Math.min(1.85,w*1.12);}
    return {h,w,step};
  }

  function fitUnitVisual(cfg,profile,tile,depthFactor){
    const bounds=cfg?.visual || {w:160,h:160,originX:.5,originY:.90,top:144};
    const scale=tile*depthFactor*Math.min(profile.h/Math.max(1,bounds.h),profile.w/Math.max(1,bounds.w));
    return {scale,top:bounds.top*scale,originX:bounds.originX,originY:bounds.originY};
  }

  const assetDiagnostics = {
    loadedAtlases: [],
    failedAssets: [],
    missingCardIdsObserved: new Set(),
    animationsRegistered: 0,
    completeRedrawLoaded: 0,
    completeRedrawMissing: [],
    environmentRedrawn: false,
    effectsRedrawn: false,
    poseFallbackIds: [],
    sizedUnits: 0
  };

  class PreloadScene extends Phaser.Scene {
    constructor() {
      super({ key: "PreloadScene" });
    }

    preload() {
      this.load.on("loaderror", (file) => {
        if (!/legendary_premium|core_redraw_|complete_redraw_|environment_complete|vfx_complete|arena_complete/.test(String(file.key))) assetDiagnostics.failedAssets.push(file.key + ":" + file.url);
      });

      this.load.image("arena_bg", "env/arena_isometric_ftth.jpg");
      this.load.svg("portal_duo", "sprites/portal_duo.svg", {width:1536,height:192});
      for (const spec of ATLAS_SPECS) {
        this.load.atlas(spec.key, spec.img, spec.json);
      }
      this.load.json("asset_manifest", "asset_manifest.json");
      // Optional original high-resolution artwork pack. Runtime composites remain a safe fallback.
      this.load.atlas("legendary_premium", "sprites/legendary_premium.png", "sprites/legendary_premium.json");
      for (const key of [...CORE_REDRAW_ATLASES,...COMPLETE_REDRAW_ATLASES]) {
        this.load.atlas(key, "sprites/"+key+".png", "sprites/"+key+".json");
      }
      this.load.atlas("environment_complete", "sprites/environment_complete.png", "sprites/environment_complete.json");
      this.load.atlas("vfx_complete", "vfx/vfx_complete.png", "vfx/vfx_complete.json");
      this.load.image("arena_complete", "env/arena_complete.jpg");
    }

    create() {
      if (this.textures.exists("arena_bg")) {
        assetDiagnostics.loadedAtlases.push("arena_bg");
      }
      for (const spec of ATLAS_SPECS) {
        if (this.textures.exists(spec.key)) {
          assetDiagnostics.loadedAtlases.push(spec.key);
        } else {
          assetDiagnostics.failedAssets.push(spec.key);
        }
      }

      this.createLegendaryAtlas();
      this.applyCoreRedraw();
      if(this.textures.exists("portal_duo")) {
        const tex=this.textures.get("portal_duo");
        for(let i=0;i<8;i++) if(!tex.has("duo_"+i)) tex.add("duo_"+i,0,i*192,0,192,192);
        premiumArt.set("RICK_MORTY",{atlas:"portal_duo",prefix:"duo"});
        assetDiagnostics.loadedAtlases.push("portal_duo");
      }
      this.applyCompleteRedraw();
      this.selectEnvironment();
      this.chooseBattleMotion();
      try { this.buildLegendaryMotion(); } catch(e) { console.warn("Legendary gait fallback",e); }
      this.measureUnitArt();
      this.registerCharacterAnimations();
      this.registerVfxAnimations();
      this.releaseUnusedTextures();
      this.emitVerificationReport();

      this.scene.start("ArenaScene");
    }

    chooseBattleMotion() {
      // The first redraw sheets contain a single illustration shifted/scaled into eight cells.
      // Use the existing independent limb/weapon poses for those cards, not the fake walk cycle.
      // New collection portraits stay intact. The later 72 geometry-rendered sheets retain their art.
      const flatPainted=new Set([...CORE_REDRAW_IDS,...COMPLETE_REDRAW_IDS.slice(0,24)]);
      for(const id of flatPainted){
        const current=UNIT_SPRITE_CONFIG[id], old=legacyMotion[id];
        if(!current||!old||current.atlas===old.atlas||!this.textures.exists(old.atlas))continue;
        if(!/^core_redraw_|^complete_redraw_/.test(current.atlas))continue;
        const tex=this.textures.get(old.atlas);
        const walk=[...new Set(old.states.WALK||[])].filter(n=>tex.has(n));
        const attack=[...new Set(old.states.ATTACK||[])].filter(n=>tex.has(n));
        if(walk.length<2||attack.length<2||!tex.has(old.states.IDLE[0]))continue;
        // Stationary structures have no gait to improve; keep the new structure artwork.
        if(/^extended_buildings_atlas$/.test(old.atlas)||/CLOSURE|BARRACKS|TOWER|BUNKER|SPAWNER|TURRET|HUT/.test(id))continue;
        current.atlas=old.atlas; current.states=old.states; current.scale=old.scale;
        current.originY=old.originY||.86;current.frameFactor=1;
        assetDiagnostics.poseFallbackIds.push(id);
      }
    }

    buildLegendaryMotion() {
      // The supplied sheet has two distinct painted poses per hero, not eight independent poses.
      // Build local lower-body movement; never alternate the seated/firing pose during travel.
      if(!this.textures.exists("legendary_premium")||typeof this.textures.createCanvas!=="function")return;
      const source=this.textures.get("legendary_premium");
      if(!["rider","roma","panda","lesha"].every(p=>Array.from({length:8},(_,i)=>p+"_"+i).every(n=>source.has(n))))return;
      const size=256, cols=8, rows=4;
      const canvas=this.textures.createCanvas("legendary_motion",size*cols,size*rows);
      if(!canvas)return;
      const ctx=canvas.context;
      const temp=document.createElement("canvas");temp.width=size;temp.height=size;
      const tc=temp.getContext("2d",{willReadFrequently:true});
      const ids=["VADIK_THUNDER_RIDER","ROMA_DEATH_SPLICER","VADIK_CRIMSON_PANDA","LESHA_PINK_PHANTOM"];
      const prefixes=["rider","roma","panda","lesha"];
      function readFrame(name){
        const f=source.get(name);
        tc.clearRect(0,0,size,size);
        tc.drawImage(f.source.image,f.cutX,f.cutY,f.cutWidth,f.cutHeight,0,0,size,size);
        return tc.getImageData(0,0,size,size);
      }
      function alphaBox(data){
        let l=size,t=size,r=0,b=0;
        for(let y=0;y<size;y++)for(let x=0;x<size;x++)if(data[(y*size+x)*4+3]>90){
          l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);b=Math.max(b,y);
        }
        return {l,t,r,b};
      }
      for(let row=0;row<rows;row++){
        const id=ids[row],p=prefixes[row],cfg=UNIT_SPRITE_CONFIG[id];
        const original=readFrame(p+"_0"),a=alphaBox(original.data);
        if(a.r<=a.l||a.b<=a.t)continue;
        // Feet move in opposite phases while the upper body retains the painted face/equipment.
        const lower=a.t+(a.b-a.t)*(row===0?.68:.59);
        const mid=(a.l+a.r)/2;
        const sides=Array.from({length:size},(_,x)=>Math.tanh((x-mid)/9));
        const weights=Array.from({length:size},(_,y)=>Math.pow(Math.max(0,Math.min(1,(y-lower)/Math.max(1,a.b-lower))),2));
        for(let i=0;i<cols;i++){
          const phase=i/cols*Math.PI*2, sin=Math.sin(phase), cos=Math.cos(phase);
          const out=tc.createImageData(size,size);
          for(let y=0;y<size;y++)for(let x=0;x<size;x++){
            const weight=weights[y], side=sides[x];
            const wave=sin*side;
            // Keep vehicles rigid. Their travel is handled by the continuous position renderer.
            const shiftX=row===2?0:wave*weight*(row===0?8:12);
            const shiftY=row===2?0:Math.max(0,cos*side)*weight*(row===0?4:8);
            const ox=Math.round(x-shiftX),oy=Math.round(y+shiftY);
            if(ox<0||ox>=size||oy<0||oy>=size)continue;
            const from=(oy*size+ox)*4,to=(y*size+x)*4;
            out.data[to]=original.data[from];out.data[to+1]=original.data[from+1];
            out.data[to+2]=original.data[from+2];out.data[to+3]=original.data[from+3];
          }
          ctx.putImageData(out,i*size,row*size);
          canvas.add(p+"_walk_"+i,0,i*size,row*size,size,size);
        }
      }
      canvas.refresh();
      // All poses of a given hero use a common pivot measured from standing frame.
      for(let row=0;row<rows;row++){
        const p=prefixes[row],cfg=UNIT_SPRITE_CONFIG[ids[row]];
        if(row!==2){
          cfg.travelAtlas="legendary_motion";
          cfg.travelFrames=Array.from({length:8},(_,i)=>p+"_walk_"+i);
        }
        cfg.states.IDLE=[p+"_0",p+"_1"];
        cfg.states.WALK=[p+"_0",p+"_1",p+"_2",p+"_4"];
        cfg.states.RUN=cfg.states.WALK.slice();
        cfg.states.ATTACK=[p+"_0",p+"_6",p+"_6",p+"_0"];
        cfg.states.SPECIAL=[p+"_6"];
        cfg.states.DAMAGE=[p+"_0",p+"_1"];
        // Only Lesha's source death pose contains the gas effect.
        cfg.states.DEATH=[row===3?p+"_7":p+"_0"];
      }
      assetDiagnostics.loadedAtlases.push("legendary_motion");
    }

    measureUnitArt() {
      // Scan alpha bounds once at startup. Never fit a unit to a 192/256px transparent cell.
      const sheetCache=new Map(), boundsCache=new Map();
      const boundsFor=(atlas,name)=>{
        const key=atlas+"/"+name;if(boundsCache.has(key))return boundsCache.get(key);
        const tex=this.textures.get(atlas),f=tex.get(name);
        const fw=f.realWidth||f.width||f.cutWidth||160,fh=f.realHeight||f.height||f.cutHeight||160;
        let result={l:0,t:0,r:fw,b:fh,fw,fh};
        try{
          const source=f.source.image;
          if(!sheetCache.has(source)){
            const c=document.createElement("canvas");c.width=source.width;c.height=source.height;
            const ctx=c.getContext("2d",{willReadFrequently:true});ctx.drawImage(source,0,0);
            sheetCache.set(source,{w:c.width,h:c.height,data:ctx.getImageData(0,0,c.width,c.height).data});
          }
          const img=sheetCache.get(source),x0=f.cutX||0,y0=f.cutY||0,cw=f.cutWidth||fw,ch=f.cutHeight||fh;
          let l=cw,t=ch,r=-1,b=-1;
          for(let y=0;y<ch;y++)for(let x=0;x<cw;x++){
            if(img.data[((y0+y)*img.w+x0+x)*4+3]<70)continue;
            if(x<l)l=x;if(x>r)r=x;if(y<t)t=y;if(y>b)b=y;
          }
          if(r>=l&&b>=t){
            const ox=f.trimmed?(f.x||0):0,oy=f.trimmed?(f.y||0):0;
            result={l:l+ox,t:t+oy,r:r+ox+1,b:b+oy+1,fw,fh};
          }
        }catch(e){ /* the fallback still uses the real frame dimensions */ }
        boundsCache.set(key,result);return result;
      };
      let previousAtlas="";
      // Process one sheet at a time: do not retain all decoded RGBA copies on mobile.
      const entries=Object.entries(UNIT_SPRITE_CONFIG).sort((a,b)=>a[1].atlas.localeCompare(b[1].atlas));
      for(const [id,cfg] of entries){
        if(!this.textures.exists(cfg.atlas))continue;
        if(cfg.atlas!==previousAtlas){sheetCache.clear();boundsCache.clear();previousAtlas=cfg.atlas;}
        const tex=this.textures.get(cfg.atlas);
        const names=[...new Set([...(cfg.states.IDLE||[]),...(cfg.states.WALK||[]),...(cfg.states.RUN||[]),...(cfg.states.ATTACK||[]),...(cfg.states.SPECIAL||[])])].filter(n=>tex.has(n));
        if(!names.length)continue;
        const frames=names.map(n=>boundsFor(cfg.atlas,n));
        const neutral=boundsFor(cfg.atlas,cfg.states.IDLE[0]);
        // Hold one ground pivot for every animation pose. Attack effects may extend beyond the silhouette.
        const center=(neutral.l+neutral.r)/2,foot=neutral.b;
        const left=Math.min(...frames.map(b=>b.l)),right=Math.max(...frames.map(b=>b.r));
        const top=Math.min(...frames.map(b=>b.t)),bottom=Math.max(...frames.map(b=>b.b));
        cfg.visual={w:Math.max(right-left,2*Math.max(center-left,right-center)),h:Math.max(1,bottom-top),
          top:Math.max(1,foot-top),originX:center/neutral.fw,originY:foot/neutral.fh};
        cfg.motionFrames={};
        for(const [name,list] of Object.entries(cfg.states)){
          let seq=list.filter(n=>tex.has(n));
          if(name==="RUN"||name==="WALK")seq=[...new Set(seq)];
          if(name==="ATTACK")seq=seq.slice(0,Math.min(4,seq.length));
          if(name==="IDLE")seq=[...new Set(seq)];
          cfg.motionFrames[name]=seq;
        }
        assetDiagnostics.sizedUnits++;
      }
      sheetCache.clear();boundsCache.clear();
    }

    releaseUnusedTextures() {
      // Loaded old troop atlases are only needed if a card has no replacement.
      // Keep environment and sushi assets for special mission overlays and legacy spell fallback.
      const keep=new Set(Object.values(UNIT_SPRITE_CONFIG).map(c=>c.atlas));
      keep.add(activeArenaTexture);keep.add(activeEnvironmentAtlas);keep.add(activeVfxAtlas);
      keep.add("structures_vehicles_atlas");keep.add("sushi_atlas");
      for(const key of ["bruce_atlas","technicians_atlas","heroes_extra_atlas","extended_troops_atlas","extended_heavy_atlas","extended_buildings_atlas","vfx_atlas","arena_bg"]){
        if(!keep.has(key)&&this.textures.exists(key)&&typeof this.textures.remove==="function"){
          this.textures.remove(key);
          assetDiagnostics.loadedAtlases=assetDiagnostics.loadedAtlases.filter(k=>k!==key);
        }
      }
    }

    selectEnvironment() {
      if (this.textures.exists("arena_complete")) {
        activeArenaTexture="arena_complete";
        assetDiagnostics.loadedAtlases.push(activeArenaTexture);
      }
      const towerPrefixes=["tower_blue_core","tower_blue_flank","tower_red_core","tower_red_flank","tower_sushi","tower_castle","prop_cabinet","prop_manhole"];
      if(this.textures.exists("environment_complete") &&
        towerPrefixes.every(p=>[0,1].every(i=>this.textures.get("environment_complete").has(p+"_"+i)))) {
        activeEnvironmentAtlas="environment_complete";
        assetDiagnostics.environmentRedrawn=true;
        assetDiagnostics.loadedAtlases.push(activeEnvironmentAtlas);
      }
      const sets={fire:9,arc:7,ice:8,poison:8,rage:8,spark:8};
      if(this.textures.exists("vfx_complete") &&
        Object.entries(sets).every(([p,n])=>Array.from({length:n},(_,i)=>"vfx_"+p+"_"+i).every(f=>this.textures.get("vfx_complete").has(f)))) {
        activeVfxAtlas="vfx_complete";
        assetDiagnostics.effectsRedrawn=true;
        assetDiagnostics.loadedAtlases.push(activeVfxAtlas);
      }
    }

    applyCompleteRedraw() {
      for (let group=0; group<COMPLETE_REDRAW_ATLASES.length; group++) {
        const key=COMPLETE_REDRAW_ATLASES[group];
        const ids=COMPLETE_REDRAW_IDS.slice(group*6,group*6+6);
        if (!this.textures.exists(key)) { assetDiagnostics.completeRedrawMissing.push(...ids); continue; }
        const tex=this.textures.get(key);
        if (!ids.every(id=>Array.from({length:8},(_,n)=>id.toLowerCase()+"_"+n).every(fn=>tex.has(fn)))) {
          assetDiagnostics.completeRedrawMissing.push(...ids); continue;
        }
        assetDiagnostics.loadedAtlases.push(key);
        for (const id of ids) {
          const p=id.toLowerCase();
          premiumArt.set(id,{atlas:key,prefix:p});
          assetDiagnostics.completeRedrawLoaded++;
          const cfg=UNIT_SPRITE_CONFIG[id];
          if (!cfg) continue;
          cfg.atlas=key;
          cfg.frameFactor=160/192;
          cfg.originY=.948;
          cfg.states={
            IDLE:[p+"_0",p+"_1"],WALK:[p+"_2",p+"_3",p+"_4",p+"_5"],
            RUN:[p+"_2",p+"_3",p+"_4",p+"_5"],ATTACK:[p+"_0",p+"_6",p+"_6",p+"_1"],
            DAMAGE:[p+"_7",p+"_0"],SPECIAL:[p+"_6",p+"_6",p+"_1"],DEATH:[p+"_7"]
          };
        }
      }
    }

    applyCoreRedraw() {
      for (let group=0; group<CORE_REDRAW_ATLASES.length; group++) {
        const key=CORE_REDRAW_ATLASES[group];
        if (!this.textures.exists(key)) continue;
        const tex=this.textures.get(key);
        const ids=CORE_REDRAW_IDS.slice(group*5,group*5+5);
        if (!ids.every(id=>Array.from({length:8},(_,n)=>id.toLowerCase()+"_"+n).every(fn=>tex.has(fn)))) continue;
        assetDiagnostics.loadedAtlases.push(key);
        for (const id of ids) {
          const p=id.toLowerCase();
          premiumArt.set(id,{atlas:key,prefix:p});
          const cfg=UNIT_SPRITE_CONFIG[id];
          if (!cfg) continue;
          cfg.atlas=key;
          cfg.frameFactor=160/256;
          cfg.originY=.945;
          cfg.states={
            IDLE:[p+"_0",p+"_1"],WALK:[p+"_2",p+"_3",p+"_4",p+"_5"],
            RUN:[p+"_2",p+"_3",p+"_4",p+"_5"],ATTACK:[p+"_0",p+"_6",p+"_6",p+"_1"],
            DAMAGE:[p+"_7",p+"_0"],SPECIAL:[p+"_6",p+"_6"],DEATH:[p+"_7"]
          };
        }
      }
    }

    createLegendaryAtlas() {
      const keys = ["VADIK_THUNDER_RIDER","ROMA_DEATH_SPLICER","VADIK_CRIMSON_PANDA","LESHA_PINK_PHANTOM"];
      const prefixes = ["rider","roma","panda","lesha"];
      if(this.textures.exists("legendary_premium")){
        const premium=this.textures.get("legendary_premium");
        const valid=prefixes.every(p=>Array.from({length:8},(_,i)=>p+"_"+i).every(f=>premium.has(f)));
        if(valid){
          keys.forEach((id,i)=>{
            const p=prefixes[i],cfg=UNIT_SPRITE_CONFIG[id];
            premiumArt.set(id,{atlas:"legendary_premium",prefix:p});
            cfg.atlas="legendary_premium";
            cfg.frameFactor=160/256;
            cfg.originY=0.945;
            cfg.states={
              IDLE:[p+"_0",p+"_1"],WALK:[p+"_2",p+"_3",p+"_4",p+"_5"],
              RUN:[p+"_2",p+"_3",p+"_4",p+"_5"],ATTACK:[p+"_6",p+"_6",p+"_6"],
              DAMAGE:[p+"_7",p+"_0"],SPECIAL:[p+"_6",p+"_6"],DEATH:[p+"_7"]
            };
          });
          assetDiagnostics.loadedAtlases.push("legendary_premium");
          return;
        }
      }
      const tex = this.textures.createCanvas("legendary_runtime", 1280, 640);
      if (!tex) return;
      const ctx = tex.context;
      const cell = 160;
      const draw = (atlas, frameName, x, y, w, h) => {
        if (!this.textures.exists(atlas)) return;
        const t = this.textures.get(atlas);
        if (!t.has(frameName)) return;
        const f = t.get(frameName);
        ctx.drawImage(f.source.image, f.cutX, f.cutY, f.cutWidth, f.cutHeight, x, y, w, h);
      };
      const glow = (x,y,r,color) => {
        const g = ctx.createRadialGradient(x,y,0,x,y,r);
        g.addColorStop(0,color); g.addColorStop(1,"rgba(0,0,0,0)");
        ctx.fillStyle=g;ctx.fillRect(x-r,y-r,r*2,r*2);
      };
      const rect=(x,y,w,h,top,bottom,r=6)=>{
        const g=ctx.createLinearGradient(x,y,x,y+h);g.addColorStop(0,top);g.addColorStop(1,bottom);
        ctx.fillStyle=g;ctx.beginPath();
        if (typeof ctx.roundRect === "function") ctx.roundRect(x,y,w,h,r);
        else {const q=Math.min(r,w/2,h/2);ctx.moveTo(x+q,y);ctx.arcTo(x+w,y,x+w,y+h,q);ctx.arcTo(x+w,y+h,x,y+h,q);ctx.arcTo(x,y+h,x,y,q);ctx.arcTo(x,y,x+w,y,q);ctx.closePath();}
        ctx.fill();
      };
      const specs = ["rider","roma","panda","lesha"];
      for (let row=0; row<specs.length; row++) for(let i=0;i<8;i++){
        const key=specs[row],x=i*cell,y=row*cell;
        ctx.save();ctx.translate(x,y);
        const bob=i>=2&&i<=5?Math.sin((i-2)*Math.PI/2)*3:0;
        if(key==="rider"){
          draw("bruce_atlas",i===6?"bruce_bite":i>=2&&i<=5?"bruce_"+(i+6):"bruce_0",0,35,160,125);
          draw("technicians_atlas","niko_"+i,40,-8+bob,86,100);
          glow(85,82,28,"rgba(46,195,255,.55)");
        }else if(key==="roma"){
          draw("technicians_atlas","welder_"+i,0,i===6?26:bob,160,i===6?132:160);
          if(i===6){
            rect(58,105,46,24,"#708da5","#142036");
            rect(66,109,29,6,"#dffcff","#16a7ff",3);glow(82,110,35,"rgba(41,210,255,.85)");
          }
        }else if(key==="panda"){
          // Original compact red telecom vehicle, not an animal.
          ctx.translate(0,bob);
          ctx.fillStyle="#101729";for(const wx of [35,119]){ctx.beginPath();ctx.ellipse(wx,121,16,19,0,0,Math.PI*2);ctx.fill();ctx.fillStyle="#7890a3";ctx.beginPath();ctx.ellipse(wx,121,8,10,0,0,Math.PI*2);ctx.fill();ctx.fillStyle="#101729";}
          rect(13,69,137,52,"#ff6551","#981222",12);
          rect(40,39,86,48,"#f54e45","#b71329",10);
          rect(46,45,34,32,"#b7e5ef","#29485f",4);rect(85,45,35,32,"#c6f4ff","#273f59",4);
          rect(13,89,137,12,"#f63d35","#7b192b",4);
          rect(21,101,20,10,"#fff9cf","#ffd260",3);rect(122,101,19,10,"#fff9cf","#ffd260",3);
          rect(12,117,137,7,"#506475","#172436",3);
          ctx.strokeStyle="#f1d8a2";ctx.lineWidth=4;ctx.beginPath();ctx.moveTo(24,33);ctx.lineTo(137,33);ctx.moveTo(24,24);ctx.lineTo(137,24);for(let n=28;n<137;n+=15){ctx.moveTo(n,24);ctx.lineTo(n,33);}ctx.stroke();
          if(i===6){glow(23,105,30,"rgba(255,173,47,.85)");glow(134,105,30,"rgba(255,173,47,.85)");}
        }else{
          draw("heroes_extra_atlas","viktor_"+i,0,bob,160,160);
          rect(82,79,32,20,"#ffbdf3","#ba167e",7);
          rect(86,83,8,5,"#fef4ff","#f9a3df",2);
          if(i===6) glow(116,89,38,"rgba(255,51,196,.88)");
        }
        ctx.restore();
        tex.add(key+"_"+i,0,x,y,cell,cell);
      }
      tex.refresh();
      assetDiagnostics.loadedAtlases.push("legendary_runtime");
    }

    registerCharacterAnimations() {
      let count = 0;
      for (const [cardId, cfg] of Object.entries(UNIT_SPRITE_CONFIG)) {
        if (!cfg.states || !this.textures.exists(cfg.atlas)) continue;
        const tex = this.textures.get(cfg.atlas);
        for (const [stateName, frameNames] of Object.entries(cfg.states)) {
          // Older sheets repeat the same four-frame attack several times. Play one clean strike.
          let sequence=frameNames;
          if(stateName==="ATTACK"&&frameNames.length>4)sequence=frameNames.slice(0,4);
          if((stateName==="RUN"||stateName==="WALK")&&frameNames.length>4){
            const unique=[...new Set(frameNames)];
            if(unique.length>=2)sequence=unique;
          }
          const validFrames = sequence
            .filter((fn) => tex.has(fn))
            .map((fn) => ({ key: cfg.atlas, frame: fn }));
          if (validFrames.length === 0) continue;
          const animKey = `${cardId}_${stateName}`;
          const frameRate =
            stateName === "RUN" ? 13 :
            stateName === "WALK" ? 13 :
            stateName === "ATTACK" ? 15 :
            stateName === "SPECIAL" ? 12 :
            stateName === "DAMAGE" ? 12 : stateName === "DEATH" ? 10 : 5;
          if (!this.anims.exists(animKey)) {
            this.anims.create({
              key: animKey,
              frames: validFrames,
              frameRate,
              repeat: (stateName === "IDLE" || stateName === "WALK" || stateName === "RUN") ? -1 : 0
            });
            count++;
          }
        }
      }

      // Rolling drum animation for spells (CABLE_DRUM_LOG / BARBARIAN_BARREL_VAN)
      if (this.textures.exists("structures_vehicles_atlas") && !this.anims.exists("ROLLING_CABLE_DRUM")) {
        this.anims.create({
          key: "ROLLING_CABLE_DRUM",
          frames: [0, 1, 2, 3].map((i) => ({ key: "structures_vehicles_atlas", frame: `cable_drum_log_${i}` })),
          frameRate: 14,
          repeat: -1
        });
        count++;
      }

      for (const id of ["CABLE_DRUM_LOG","BARBARIAN_BARREL_VAN"]) {
        const art=premiumArt.get(id), animKey="ROLL_"+id;
        if(!art || this.anims.exists(animKey)) continue;
        this.anims.create({key:animKey,frames:[2,3,4,5].map(i=>({key:art.atlas,frame:art.prefix+"_"+i})),frameRate:16,repeat:-1});
        count++;
      }
      assetDiagnostics.animationsRegistered += count;
    }

    registerVfxAnimations() {
      if (!this.textures.exists(activeVfxAtlas)) return;
      const tex = this.textures.get(activeVfxAtlas);
      const vfxSets = [
        { key: "vfx_fire", prefix: "vfx_fire_", max: 9, fps: 18, repeat: 0 },
        { key: "vfx_arc", prefix: "vfx_arc_", max: 7, fps: 20, repeat: 0 },
        { key: "vfx_ice", prefix: "vfx_ice_", max: 8, fps: 14, repeat: -1 },
        { key: "vfx_poison", prefix: "vfx_poison_", max: 8, fps: 12, repeat: -1 },
        { key: "vfx_rage", prefix: "vfx_rage_", max: 8, fps: 14, repeat: -1 },
        { key: "vfx_spark", prefix: "vfx_spark_", max: 8, fps: 18, repeat: 0 }
      ];
      let count = 0;
      for (const vs of vfxSets) {
        const frames = [];
        for (let i = 0; i < vs.max; i++) {
          const fn = `${vs.prefix}${i}`;
          if (tex.has(fn)) frames.push({ key: activeVfxAtlas, frame: fn });
        }
        if (frames.length > 0 && !this.anims.exists(vs.key)) {
          this.anims.create({
            key: vs.key,
            frames,
            frameRate: vs.fps,
            repeat: vs.repeat
          });
          count++;
        }
      }
      assetDiagnostics.animationsRegistered += count;
    }

    emitVerificationReport() {
      const manifest = this.cache.json.get("asset_manifest") || {};
      const report = {
        loadedAtlases: assetDiagnostics.loadedAtlases,
        failedAssets: assetDiagnostics.failedAssets,
        animationsRegistered: assetDiagnostics.animationsRegistered,
        manifestEntities: (manifest.entities || []).length,
        missingEntities: (manifest.entities || []).filter((e) => e.status === "MISSING").map((e) => e.id),
        partialEntities: (manifest.entities || []).filter((e) => e.status === "LOADED_PARTIAL" && !(UNIT_SPRITE_CONFIG[e.id]?.atlas === "legendary_premium" || /^core_redraw_/.test(UNIT_SPRITE_CONFIG[e.id]?.atlas || ""))).map((e) => e.id),
        runtimeMissingObserved: Array.from(assetDiagnostics.missingCardIdsObserved),
        premiumCardArt: premiumArt.size,
        completeRedrawLoaded: assetDiagnostics.completeRedrawLoaded,
        completeRedrawMissing: assetDiagnostics.completeRedrawMissing,
        environmentRedrawn: assetDiagnostics.environmentRedrawn,
        effectsRedrawn: assetDiagnostics.effectsRedrawn,
        poseFallbackIds: assetDiagnostics.poseFallbackIds,
        sizedUnits: assetDiagnostics.sizedUnits
      };
      if (window.AndroidBridge && window.AndroidBridge.onAssetsVerified) {
        window.AndroidBridge.onAssetsVerified(JSON.stringify(report));
      }
    }
  }

  class ArenaScene extends Phaser.Scene {
    constructor() {
      super({ key: "ArenaScene" });
      this.towerNodes = new Map();
      this.unitNodes = new Map();
      this.spellZoneNodes = new Map();
      this.vfxNodes = new Map();
      this.propSprites = [];
      this.fiberPulses = [];
      this.lastPositions = new Map();
      this.activeGags = [];
      this.currentLang = "RU";
      this.lastGlobalGagTime = 0;
      this.frameState = null;
      this.renderDeltaMs = 16.67;
      this.lastStateTime = 0;
      this.vfxMotion = new Map();
      this.lastRenderWidth = 0;
      this.lastRenderHeight = 0;
      this.debris = [];
      this.seenImpactIds = new Set();
      this.appearanceKey = "";
      this.deploymentKey = "";
    }

    create() {
      sceneRef = this;
      const w = this.scale.width;
      const h = this.scale.height;

      this.bgImage = this.add.image(w / 2, h / 2, activeArenaTexture).setDepth(0);
      this.fitBackground(w, h);
      this.arenaTintOverlay = this.add.rectangle(w / 2, h / 2, w, h, 0x000000, 0).setDepth(1);

      this.createEnvironmentProps();

      this.laserGfx = this.add.graphics().setDepth(900);
      this.projectileGfx = this.add.graphics().setDepth(945);
      this.impactGfx = this.add.graphics().setDepth(970);
      this.ambientGfx = this.add.graphics().setDepth(2);
      this.zoneGfx = this.add.graphics().setDepth(15);
      this.uiGfx = this.add.graphics().setDepth(1200);

      this.input.on("pointerdown", (pointer) => {
        const ax = (pointer.x / this.scale.width) * ARENA_W;
        const ay = (pointer.y / this.scale.height) * ARENA_H;
        if (window.AndroidBridge && window.AndroidBridge.onArenaTap) {
          window.AndroidBridge.onArenaTap(ax, ay);
        }
      });

      this.scale.on("resize", (gameSize) => {
        this.fitBackground(gameSize.width, gameSize.height);
        this.layoutEnvironmentProps();
        if (latestState) {
          this.syncBattleState(latestState);
        }
      });

      if (window.AndroidBridge && window.AndroidBridge.onPhaserReady) {
        window.AndroidBridge.onPhaserReady();
      }

      if (latestState) {
        this.syncBattleState(latestState);
      }
    }

    fitBackground(w, h) {
      if (!this.bgImage || w <= 0 || h <= 0) return;
      this.bgImage.setPosition(w / 2, h / 2);
      this.bgImage.setDisplaySize(w, h);
      if (this.arenaTintOverlay) {
        this.arenaTintOverlay.setPosition(w / 2, h / 2);
        this.arenaTintOverlay.setDisplaySize(w, h);
      }
    }

    toScreenX(ax) {
      return (ax / ARENA_W) * this.scale.width;
    }

    toScreenY(ay) {
      return (ay / ARENA_H) * this.scale.height;
    }

    createEnvironmentProps() {
      if (!this.textures.exists(activeEnvironmentAtlas)) return;
      const propSpecs = [
        { frame: "prop_cabinet_0", ax: 1.35, ay: 11.8, scale: 0.24 },
        { frame: "prop_cabinet_1", ax: 16.65, ay: 18.2, scale: 0.24 },
        { frame: "prop_manhole_0", ax: 6.75, ay: 11.6, scale: 0.24 },
        { frame: "prop_manhole_1", ax: 11.25, ay: 18.4, scale: 0.24 }
      ];
      for (const ps of propSpecs) {
        const shadow = this.add.ellipse(0, 0, 42, 18, 0x000000, 0.34).setDepth(5);
        const sprite = this.add.sprite(0, 0, activeEnvironmentAtlas, ps.frame)
          .setOrigin(0.5, 0.85)
          .setScale(ps.scale)
          .setDepth(8);
        this.propSprites.push({ spec: ps, shadow, sprite });
      }
      this.layoutEnvironmentProps();

      if (this.textures.exists(activeVfxAtlas)) {
        for (let i = 0; i < 4; i++) {
          const p = this.add.sprite(0, 0, activeVfxAtlas, "vfx_arc_0")
            .setScale(0.22)
            .setBlendMode(Phaser.BlendModes.ADD)
            .setAlpha(0.75)
            .setDepth(12);
          this.fiberPulses.push(p);
        }
      }
    }

    layoutEnvironmentProps() {
      const unitPx = Math.min(this.scale.width / ARENA_W, this.scale.height / ARENA_H);
      for (const item of this.propSprites) {
        const sx = this.toScreenX(item.spec.ax);
        const sy = this.toScreenY(item.spec.ay);
        item.shadow.setPosition(sx, sy + 2);
        item.sprite.setPosition(sx, sy);
        item.sprite.setScale((unitPx / 46) * item.spec.scale);
      }
    }

    syncBattleState(state) {
      if (!state || !this.scene.isActive()) return;
      this.frameState = state;
      this.lastStateTime = this.time.now;
      this.currentLang = state.lang === "IT" ? "IT" : "RU";
      const sx = this.scale.width / ARENA_W;
      const sy = this.scale.height / ARENA_H;
      const unitPx = (sx + sy) * 0.5;

      const key=[this.scale.width,this.scale.height,state.arenaTintHex,state.arenaTintAlpha].join("|");
      if(key!==this.appearanceKey){
        this.appearanceKey=key;
        this.arenaTintOverlay.setFillStyle(state.arenaTintHex||0,state.arenaTintAlpha||0);
        const aw=this.scale.width,ah=this.scale.height;
        this.ambientGfx.clear();
        this.ambientGfx.fillStyle(0x113654,.04);this.ambientGfx.fillRect(0,ah*.52,aw,ah*.48);
        this.ambientGfx.fillStyle(0x6a2431,.035);this.ambientGfx.fillRect(0,0,aw,ah*.48);
        for(let i=0;i<5;i++){
          this.ambientGfx.fillStyle(0x020714,.02+i*.008);
          this.ambientGfx.fillRect(0,0,aw,ah*(.01+i*.01));
          this.ambientGfx.fillRect(0,ah-ah*(.01+i*.01),aw,ah*(.01+i*.01));
        }
      }
      const drag=state.dragPos;
      const zoneKey=[this.scale.width,this.scale.height,state.previewCardId,state.previewDeployAnywhere,state.previewSplash,state.dragValid,drag?.x,drag?.y].join("|");
      if(zoneKey!==this.deploymentKey){
        this.deploymentKey=zoneKey;
        this.syncDeploymentZones(state,sx,sy,unitPx);
      }
    }

    // Kotlin stays authoritative. Only visual interpolation runs on every display frame.
    update(time, delta) {
      const state = this.frameState;
      if (!state) return;
      const w = this.scale.width, h = this.scale.height;
      if (w !== this.lastRenderWidth || h !== this.lastRenderHeight) {
        this.lastPositions.clear();
        this.vfxMotion.clear();
        this.lastRenderWidth = w;
        this.lastRenderHeight = h;
      }
      this.renderDeltaMs = Math.max(1, Math.min(50, delta || 16.67));
      const sx = w / ARENA_W, sy = h / ARENA_H, unitPx = (sx + sy) * 0.5;
      this.syncTowers(state.towers || [],sx,sy,unitPx,state);
      this.syncUnits(state.units || [], sx, sy, unitPx);
      this.syncSpellZones(state.spellZones || [], sx, sy, unitPx);
      this.syncVfx(state.vfx || [], sx, sy, unitPx);
      this.syncProjectiles(state.projectiles || [], sx, sy, unitPx);
      this.renderDebris(this.renderDeltaMs * .001);
      const pulseTime = ((state.fiberPulsePhase || 0) + Math.min(0.10, Math.max(0, time - this.lastStateTime) * 0.00035)) % 1;
      this.fiberPulses.forEach((p, i) => {
        const f = (pulseTime + i * 0.25) % 1;
        p.setPosition((i % 2 === 0 ? f : 1 - f) * w, this.toScreenY(15) + (i % 2 === 0 ? -4 : 4));
        p.setTint(i%2===0?0x22d3ee:0xf97316);
      });
    }

    syncDeploymentZones(state, sx, sy, unitPx) {
      this.zoneGfx.clear();
      if (!state.previewCardId) return;

      const isSpellOrAnywhere = !!state.previewDeployAnywhere;
      if (!isSpellOrAnywhere) {
        this.zoneGfx.fillStyle(0x38bdf8, 0.16);
        this.zoneGfx.fillRect(0, 16.3 * sy, this.scale.width, (ARENA_H - 16.3) * sy);
        this.zoneGfx.lineStyle(2, 0x38bdf8, 0.55);
        this.zoneGfx.strokeRect(2, 16.3 * sy, this.scale.width - 4, (ARENA_H - 16.3) * sy - 2);

        this.zoneGfx.fillStyle(0xef4444, 0.12);
        this.zoneGfx.fillRect(0, 0, this.scale.width, 14.2 * sy);
      }

      if (state.dragPos) {
        const cx = state.dragPos.x * sx;
        const cy = state.dragPos.y * sy;
        const r = Math.max(1.2, state.previewSplash || 1.2) * unitPx;
        const color = state.dragValid ? 0x38bdf8 : 0xef4444;
        this.zoneGfx.fillStyle(color, 0.22);
        this.zoneGfx.fillCircle(cx, cy, r);
        this.zoneGfx.lineStyle(2.5, color, 0.9);
        this.zoneGfx.strokeCircle(cx, cy, r);
      }
    }

    syncTowers(towers, sx, sy, unitPx, state) {
      const seenIds = new Set();
      const anyUramakiAlive = towers.some((tw) => tw.towerStyle === "URAMAKI" && !tw.destroyed);
      const defeatAnim = (state && typeof state.samuraiDefeatAnim === "number") ? state.samuraiDefeatAnim : -1;
      const restoresUsed = (state && typeof state.sushiRestoresUsed === "number") ? state.sushiRestoresUsed : 0;
      const nowSec = this.time.now * 0.001;

      for (const t of towers) {
        seenIds.add(t.id);
        let node = this.towerNodes.get(t.id);
        const px = t.x * sx;
        const py = t.y * sy;
        const isArlo = t.kind === "ARLO";
        const isUramaki = t.towerStyle === "URAMAKI";
        const isSamuraiCastle = t.towerStyle === "SAMURAI_CASTLE";
        // All six foundations use the SAME world coordinates as hit testing.
        // Scale by available footprint, not screen-height average, so towers fit their pads.
        const footprint = sx * (isArlo ? 2.50 : 2.04);
        const scaleMult = (sx / 23.0) * (isArlo ? .79 : .66);

        if (!node) {
          const shadow = this.add.ellipse(px, py + 10, isArlo ? 110 : 84, isArlo ? 42 : 34, 0x000000, 0.42);
          const hasSushi = this.textures.exists("sushi_atlas");
          const hasStruct = this.textures.exists("structures_vehicles_atlas");
          let sprite = null;
          let samuraiOverlay = null;
          let chestOverlay = null;
          let shieldRing = null;
          let missingLabel = null;

          let premiumTower=false;
          if (activeEnvironmentAtlas==="environment_complete") {
            const prefix = isSamuraiCastle ? "tower_castle" : isUramaki ? "tower_sushi" :
              "tower_"+(t.team==="PLAYER"?"blue":"red")+"_"+(isArlo?"core":"flank");
            // Atlas's visible foundation occupies y=132..181; its center is y=156.
            sprite=this.add.sprite(px,py,activeEnvironmentAtlas,prefix+"_0").setOrigin(.5,156/192);
            premiumTower=true;
            if(isSamuraiCastle && hasSushi) {
              const art=premiumArt.get("WASABI_SAMURAI");
              samuraiOverlay=art ? this.add.sprite(px,py-24,art.atlas,art.prefix+"_0").setOrigin(.5,.92) :
                this.add.sprite(px,py-24,"sushi_atlas","samurai_0").setOrigin(.5,.80);
              chestOverlay=this.add.sprite(px,py+8,"sushi_atlas","sushi_chest_0").setOrigin(.5,.65).setVisible(false);
              shieldRing=this.add.ellipse(px,py-8,96,62,0xfacc15,.08).setStrokeStyle(2.5,0xfacc15,.75).setVisible(false);
            }
          } else if ((isUramaki || isSamuraiCastle) && hasSushi) {
            const frame = isSamuraiCastle ? "samurai_castle_0" : "uramaki_tower_0";
            sprite = this.add.sprite(px, py, "sushi_atlas", frame).setOrigin(0.5, 0.74);
            if (isSamuraiCastle) {
              samuraiOverlay = this.add.sprite(px, py - 24, "sushi_atlas", "samurai_0").setOrigin(0.5, 0.80);
              chestOverlay = this.add.sprite(px, py + 8, "sushi_atlas", "sushi_chest_0").setOrigin(0.5, 0.65).setVisible(false);
              shieldRing = this.add.ellipse(px, py - 8, 96, 62, 0xfacc15, 0.08).setStrokeStyle(2.5, 0xfacc15, 0.75).setVisible(false);
            }
          } else if (hasStruct) {
            const frame = t.team === "PLAYER"
              ? (isArlo ? "tower_roe_blue_0" : "tower_roe_blue_1")
              : (isArlo ? "tower_arlo_red_0" : "tower_arlo_red_2");
            sprite = this.add.sprite(px, py, "structures_vehicles_atlas", frame).setOrigin(0.5, 0.74);
          } else {
            missingLabel = this.add.text(px, py, `[MISSING: ${t.id}]`, {
              fontSize: "10px",
              color: "#f87171",
              backgroundColor: "#0f172acc",
              padding: { x: 4, y: 2 }
            }).setOrigin(0.5);
          }

          const barBg = this.add.rectangle(px, py - 46, 56, 7, 0x0a0d1c).setStrokeStyle(1, 0x334155);
          const barFill = this.add.rectangle(px - 27, py - 46, 54, 5, t.team === "PLAYER" ? 0x38bdf8 : 0xef4444).setOrigin(0, 0.5);
          const hpText = this.add.text(px, py - 57, `${t.hp}`, {
            fontFamily: "sans-serif",
            fontSize: "11px",
            fontStyle: "bold",
            color: "#ffffff",
            stroke: "#0a0d1c",
            strokeThickness: 3
          }).setOrigin(0.5);

          const tagText = this.add.text(px, py + 14, t.label || (isArlo ? "ARLO" : "ROE"), {
            fontFamily: "sans-serif",
            fontSize: "10px",
            fontStyle: "bold",
            color: "#fde047",
            stroke: "#0a0d1c",
            strokeThickness: 3
          }).setOrigin(0.5);

          node = { shadow, sprite, samuraiOverlay, chestOverlay, shieldRing, missingLabel, barBg, barFill, hpText, tagText, premiumTower, wasDestroyed: false, displayHealth:t.hp/Math.max(1,t.maxHp), destroyAt:-1, hitAt:-1, lastHp:t.hp };
          this.towerNodes.set(t.id, node);
        }

        const depth = py + (isArlo ? 2 : 0);
        node.shadow.setPosition(px,py+sy*.14).setDisplaySize(footprint*.97,sy*(isArlo?1.06:.86)).setDepth(depth-1);
        if(t.hp<node.lastHp)node.hitAt=nowSec;
        node.lastHp=t.hp;
        if(t.destroyed&&!node.wasDestroyed)node.destroyAt=nowSec;
        if(!t.destroyed)node.destroyAt=-1;
        if (node.sprite) {
          // Measured opaque bounds: core 153x178, flank 178x173, sushi 157x178.
          // Keep the foundation on its pad; a slightly elevated vertical projection creates tower height.
          const visibleWidth=isUramaki||isSamuraiCastle?157:isArlo?153:178;
          const fittedScale=node.premiumTower?footprint/visibleWidth:scaleMult;
          const heightScale=node.premiumTower?fittedScale*(isArlo?1.06:1.16):fittedScale;
          const hitAge=nowSec-node.hitAt;
          const recoil=node.hitAt>=0&&hitAge<.20?Math.sin(hitAge*35)*Math.exp(-hitAge*16):0;
          const collapse=node.destroyAt>=0?Math.min(1,(nowSec-node.destroyAt)/.50):0;
          // Foundation stays fixed. Only the tower body reacts to impacts.
          node.sprite.setPosition(px,py).setScale(fittedScale,heightScale*(1-.67*collapse)).setAngle(recoil*.75*(1-collapse)).setDepth(depth);
          if(node.premiumTower) {
            const prefix = isSamuraiCastle ? "tower_castle" : isUramaki ? "tower_sushi" :
              "tower_"+(t.team==="PLAYER"?"blue":"red")+"_"+(isArlo?"core":"flank");
            node.sprite.setFrame(prefix+"_"+(t.hp<t.maxHp*.5?1:0));
          } else if (isUramaki && this.textures.exists("sushi_atlas")) {
            node.sprite.setFrame(t.hp < t.maxHp * 0.5 ? "uramaki_tower_1" : "uramaki_tower_0");
          } else if (isSamuraiCastle && this.textures.exists("sushi_atlas")) {
            node.sprite.setFrame(restoresUsed > 0 ? "samurai_castle_1" : "samurai_castle_0");
          } else if (this.textures.exists("structures_vehicles_atlas")) {
            const prefix = t.team === "PLAYER" ? "tower_roe_blue_" : "tower_arlo_red_";
            const baseIdx = isArlo ? 0 : 2;
            const frame=prefix+baseIdx;
            if(this.textures.get("structures_vehicles_atlas").has(frame)) node.sprite.setFrame(frame);
          }
          if (t.destroyed) {
            node.sprite.setTint(0x526372).setAlpha(.82-.45*collapse);
            if (!node.wasDestroyed && this.anims.exists("vfx_fire")) {
              this.emitDebris(px,py,0xffbb67,26,unitPx);
              this.spawnOneShotVfx("vfx_fire", px, py - 10, 1.4);
            }
          } else if (t.hitFlash > 0) {
            node.sprite.setTint(0xfef08a).setAlpha(1);
          } else if (t.freeze > 0) {
            node.sprite.setTint(0x67e8f9).setAlpha(1);
          } else {
            node.sprite.clearTint().setAlpha(1);
          }
        }
        if (node.samuraiOverlay) {
          const sScale = node.premiumTower?footprint/245:(unitPx / 22.0) * 0.38;
          node.samuraiOverlay.setPosition(px,py-sy*.95).setScale(sScale).setDepth(depth+3);
          if (defeatAnim >= 0) {
            const art=premiumArt.get("WASABI_SAMURAI");
            node.samuraiOverlay.setFrame(node.premiumTower&&art?art.prefix+"_7":"samurai_5");
            node.samuraiOverlay.setAlpha(Math.max(0.25, 1.0 - defeatAnim * 0.65));
            node.samuraiOverlay.setAngle(defeatAnim * 26);
            if (node.chestOverlay) {
              node.chestOverlay.setVisible(true).setPosition(px, py + 8).setScale(sScale * (0.7 + defeatAnim * 0.45)).setDepth(depth + 4);
              node.chestOverlay.setFrame(Math.floor(nowSec * 4) % 2 === 0 ? "sushi_chest_0" : "sushi_chest_1");
            }
          } else if (t.destroyed) {
            node.samuraiOverlay.setVisible(false);
          } else {
            node.samuraiOverlay.setVisible(true).setAlpha(1).setAngle(0);
            const samFrame = restoresUsed > 0 ? (Math.floor(nowSec * 3) % 2 === 0 ? "samurai_4" : "samurai_2")
              : (Math.floor(nowSec * 2.5) % 2 === 0 ? "samurai_0" : "samurai_1");
            const art=premiumArt.get("WASABI_SAMURAI");
            node.samuraiOverlay.setFrame(node.premiumTower&&art?art.prefix+"_"+(restoresUsed>0?6:Math.floor(nowSec*3)%2):samFrame);
            if (node.chestOverlay) node.chestOverlay.setVisible(false);
          }
        }
        if (node.shieldRing) {
          node.shieldRing.setPosition(px, py - 8).setVisible(isSamuraiCastle && anyUramakiAlive && !t.destroyed && defeatAnim < 0).setDepth(depth + 2);
        }
        node.wasDestroyed = !!t.destroyed;

        const frac = Math.max(0, Math.min(1, t.hp / Math.max(1, t.maxHp)));
        const barW=Math.max(24,footprint*.87);
        const visualTop=node.sprite?py-node.sprite.displayHeight*node.sprite.originY:py-sy*2.7;
        const barY=Math.max(20,visualTop-6);
        node.displayHealth+=(frac-node.displayHealth)*(1-Math.exp(-this.renderDeltaMs/95));
        node.barBg.setVisible(!t.destroyed).setPosition(px,barY).setDisplaySize(barW+2,6).setDepth(1050);
        node.barFill.setVisible(!t.destroyed).setPosition(px-barW/2,barY).setDisplaySize(Math.max(.1,barW*node.displayHealth),4).setDepth(1051);
        node.hpText.setVisible(!t.destroyed).setPosition(px,barY-9).setText(`${t.hp}`).setDepth(1052);
        node.tagText.setVisible(!t.destroyed).setPosition(px,py+sy*.67).setDepth(1052);
      }

      for (const [id, node] of this.towerNodes.entries()) {
        if (!seenIds.has(id)) {
          node.shadow.destroy();
          node.sprite?.destroy();
          node.samuraiOverlay?.destroy();
          node.chestOverlay?.destroy();
          node.shieldRing?.destroy();
          node.missingLabel?.destroy();
          node.barBg.destroy();
          node.barFill.destroy();
          node.hpText.destroy();
          node.tagText.destroy();
          this.towerNodes.delete(id);
        }
      }
    }

    resolveDirection(dx, dy, facingUp) {
      const vx = Math.abs(dx) < 0.002 ? 0 : dx;
      const vy = Math.abs(dy) < 0.002 ? (facingUp ? -0.1 : 0.1) : dy;
      const angle = Math.atan2(vy, vx) * (180 / Math.PI);
      if (angle >= -22.5 && angle < 22.5) return { dir: "E", flipX: false };
      if (angle >= 22.5 && angle < 67.5) return { dir: "SE", flipX: false };
      if (angle >= 67.5 && angle < 112.5) return { dir: "S", flipX: false };
      if (angle >= 112.5 && angle < 157.5) return { dir: "SW", flipX: true };
      if (angle >= 157.5 || angle < -157.5) return { dir: "W", flipX: true };
      if (angle >= -157.5 && angle < -112.5) return { dir: "NW", flipX: true };
      if (angle >= -112.5 && angle < -67.5) return { dir: "N", flipX: false };
      return { dir: "NE", flipX: false };
    }

    resolveAnimState(u, speedSq) {
      if (u.hp <= 0) return "DEATH";
      if (u.freeze > 0 || u.stun > 0) return "IDLE";
      if (u.heroWindup > 0) return "SPECIAL";
      if (u.attackRecoil > 0) return "ATTACK";
      if (u.hitFlash > 0.11) return "DAMAGE";
      if (u.jumpProgress >= 0 || u.thinkingState === "JUMPING") return "SPECIAL";
      if (speedSq > 0.0035) return "RUN";
      if (speedSq > 0.00012) return "WALK";
      return "IDLE";
    }

    pickGagForCard(cardId, eventType) {
      const it = this.currentLang === "IT";
      if (eventType === "JUMP") {
        const lines = it
          ? ["HOP-LA! PARKOUR!", "PONTE? NO GRAZIE!"]
          : ["ОП-ЛЯ! ПАРКУР!", "МОСТ ДЛЯ СЛАБАКОВ!"];
        return lines[Math.floor(Math.random() * lines.length)];
      }
      if (eventType === "DEATH") {
        const lines = it
          ? ["PAUSA CAFFÈ!", "CHIAMATE LO STAGISTA!", "SPRECATOOO!", "BATTERIA 0%..."]
          : ["УШЁЛ НА ОБЕД...", "ЗОВИТЕ СТАЖЁРА!", "СПИСАЛИ В УТИЛЬ!", "СИНЕЙ ИЗОЛЕНТОЙ!"];
        return lines[Math.floor(Math.random() * lines.length)];
      }
      const mapRu = {
        BRUCE: ["ГАВ-ОПТИКА!", "НЕ КУСАЙ КАБЕЛЬ!", "ГДЕ СОСИСКА?!"],
        UZK_CREW: ["ЗАБЫЛ ОБЖАТЬ!", "Я НА ПОЛСТАВКИ!", "ОЙ, НЕ ТОТ ПРОВОД!"],
        CRIMP_SKELETONS: ["ЗАБЫЛ ОБЖАТЬ!", "ГДЕ РАЗЪЁМ?!", "КЛЕЩИ ЗАЕЛИ!"],
        SHIELD_NIKO: ["БЕЗ КАСКИ НЕ ПУЩУ!", "ОХРАНА ТРУДА!", "ШТРАФ ПО ТБ!"],
        GOLDEN_FOREMAN: ["ПРЕМИЯ БУДЕТ?", "МАСТЕР НА МЕСТЕ!", "ЖИЛЕТ ЗАСТЕГНИ!"],
        SUMITOMO_WELDER: ["0.01 дБ ИДЕАЛ!", "ПАЯЛЬНИК ЖЖЁТ!", "ВАРИМ НАМЕРТВО!"],
        BOSCH_HAMMER: ["ЩА ПРОБУРИМ!", "ПОПАЛ В ТРУБУ!", "ПЕРФОРАТОР В БОЙ!"],
        SHOVEL_KNIGHT: ["КОПАЕМ ДО МЕТРО!", "ЛОПАТА НА ПЕРЕВЕС!"],
        MINER_MOLE: ["ТУТ МЕТРО?", "ВЫЛЕЗ У СОСЕДЕЙ!"],
        HYDRO_JET_MINER: ["ГИДРО-ДУШ!", "ПОДКОП ПОД БАЗУ!"],
        DUCATO_VAN: ["БИП-БИП, ЧАЙНИКИ!", "ПАРКОВКА НА ГАЗОНЕ!"],
        EXCAVATOR_GOLEM: ["СОЛЯРА КОНЧАЕТСЯ!", "СНОСИМ ЗАБОР!"],
        MEGA_EXCAVATOR: ["КОВШ ПО КАСКО!", "ДОРОГУ ТЕХНИКЕ!"],
        PEKKA_EXCAVATOR: ["БАБОЧКА-А-А?!", "МЕТАЛЛОЛОМ СЮДА!"],
        GIANT_SKELETON_BOMB: ["ЩА КАК БАХНЕТ!", "ПОСЫЛКА С СЮРПРИЗОМ!"],
        OPTIC_LUMBERJACK: ["ДВОЙНОЙ ЭСПРЕССО!", "КОФЕЕЕК!!"],
        ELECTRO_WIZARD_TECH: ["220В В ПОДАРОК!", "НЕ ТРОГАЙ НОЛЬ!"],
        SPARKY_GEN: ["ФАЗА НА КОРПУСЕ!", "ЗАРЯЖЕНО 100%!"],
        ELECTRO_GIANT_TESLA: ["Я - ЛЭП!", "БЬЁТ ТОКОМ!"],
        ICE_TECH_MAGE: ["ХОЛОДНЕЕ ТЁЩИ!", "РОУТЕР ЗАВИС!"],
        ICE_COOLER_GOLEM: ["СВЕЖАК -40°C!", "МОРОЗИМ ТРАФИК!"],
        MUSKETEER_OTDR: ["ЛИНК ПОЙМАН!", "СИГНАЛ 100%!"],
        SNIPER_VIKTOR: ["360 NO-SCOPE!", "В ЯБЛОЧКО!"],
        LASER_PRINCESS: ["ДОСТАНУ ИЗДАЛЕКА!", "ПРИЦЕЛ НА БАШНЮ!"],
        DRONE_MINI: ["БАТАРЕЙКА 4%!", "ВЖУХ-ДОСТАВКА!"],
        AIR_DRONES_PACK: ["СБРОС БУХТЫ!", "ОСТОРОЖНО, ДРОНЫ!"],
        BALLOON_ZEPPELIN: ["ПОСЫЛКА СВЕРХУ!", "БОМБА ПОШЛА!"],
        WASABI_SAMURAI: ["ОСТРОЕ ВАСАБИ!", "БАНЗАЙ ЗА ОБЕД!"],
        ONIGIRI_GOLEM: ["РИСОВЫЙ ТАНК!", "КТО СЪЕЛ СОУС?!"],
        SUSHI_MAKI_IMP: ["РОЛЛЫ СТЫНУТ!", "ПАЛОЧКИ К БОЮ!"],
        SOY_BOMBER: ["СОЕВЫЙ ЗАЛП!", "МАРИНАД В ЛИЦО!"],
        FIBER_KATANA: ["ОСТРЕЕ ЛАЗЕРА!", "ВЖУХ КАТАНОЙ!"]
      };
      const mapIt = {
        BRUCE: ["BAU-FIBRA!", "NON MORDERE IL CAVO!", "DOV'È LA SALSICCIA?!"],
        UZK_CREW: ["HO SCORDATO IL RJ45!", "SONO PART-TIME!", "OPS, CAVO SBAGLIATO!"],
        SHIELD_NIKO: ["NIENTE CASCO? STOP!", "SICUREZZA PRIMA!"],
        SUMITOMO_WELDER: ["0.01 dB PERFETTO!", "SALDATORE CALDO!"],
        BOSCH_HAMMER: ["TRAPANO ATTIVO!", "HO PRESO UN TUBO!"],
        DUCATO_VAN: ["BIP-BIP RAGAZZI!", "PARCHEGGIO SELVAGGIO!"],
        PEKKA_EXCAVATOR: ["FARFALLINA?!", "SCHIACCIO TUTTO!"],
        OPTIC_LUMBERJACK: ["DOPPIO ESPRESSO!", "CAFFÈÈÈ!!"],
        ELECTRO_WIZARD_TECH: ["220V IN OMAGGIO!", "ATTENTI ALLA SCOSSA!"],
        WASABI_SAMURAI: ["WASABI PICCANTE!", "BANZAI A PRANZO!"]
      };
      const dict = it ? mapIt : mapRu;
      const pool = dict[cardId];
      if (pool && pool.length > 0) {
        return pool[Math.floor(Math.random() * pool.length)];
      }
      const fallback = it
        ? ["AVANTI TUTTA!", "FIBRA AL 100%!", "DOV'È IL NASTRO?!", "TURNO INFINITO!"]
        : ["ГДЕ ИЗОЛЕНТА?!", "ВПЕРЁД ЗА ПРЕМИЕЙ!", "ОПТИКА РУЛИТ!", "СМЕНА БЕЗ ОБЕДА!"];
      return fallback[Math.floor(Math.random() * fallback.length)];
    }

    spawnComicGag(x, y, text, team, force) {
      const nowMs = this.time.now;
      this.activeGags = this.activeGags.filter((g) => g && g.active);
      if (!force && (this.activeGags.length >= 3 || nowMs - this.lastGlobalGagTime < 650)) return;
      if (this.activeGags.length >= 4) return;
      this.lastGlobalGagTime = nowMs;

      const bg = team === "PLAYER" ? "#fefce8" : "#fff1f2";
      const borderCol = team === "PLAYER" ? "#0284c7" : "#dc2626";
      const tilt = (Math.random() - 0.5) * 9;
      const bubble = this.add.text(x, y, text, {
        fontFamily: "sans-serif",
        fontSize: "10px",
        fontStyle: "bold",
        color: "#0f172a",
        backgroundColor: bg,
        stroke: borderCol,
        strokeThickness: 1.5,
        padding: { x: 6, y: 3 }
      })
        .setOrigin(0.5)
        .setDepth(1180)
        .setAngle(tilt)
        .setScale(0.35);

      this.activeGags.push(bubble);
      this.tweens.add({
        targets: bubble,
        scaleX: 1.05,
        scaleY: 1.05,
        duration: 140,
        ease: "Back.easeOut",
        onComplete: () => {
          if (!bubble.active) return;
          this.tweens.add({
            targets: bubble,
            y: y - 34,
            alpha: 0,
            scaleX: 0.94,
            scaleY: 0.94,
            delay: 780,
            duration: 420,
            ease: "Quad.easeIn",
            onComplete: () => bubble.destroy()
          });
        }
      });
    }

    syncUnits(units, sx, sy, unitPx) {
      const seenUids = new Set();
      const nowSec = this.time.now * 0.001;

      for (const u of units) {
        seenUids.add(u.uid);
        const targetPx = u.x * sx;
        const targetGroundY = u.y * sy;
        const prev = this.lastPositions.get(u.uid) || {
          x: u.x, y: u.y, sx: targetPx, sy: targetGroundY, dx: 0, dy: u.facingUp ? -1 : 1,
          lastMove: -100, lastPacket: this.lastStateTime, speed: 0, targetSpeed:0, flipX: false, facing: 1
        };
        const stepX = u.x - prev.x, stepY = u.y - prev.y;
        const rawMotion = Math.hypot(stepX, stepY);
        if (rawMotion > 0.0001) {
          const packetDelta = Math.max(16, Math.min(200, this.lastStateTime - prev.lastPacket));
          prev.targetSpeed = Math.min(12,rawMotion / (packetDelta * 0.001));
          prev.dx = stepX; prev.dy = stepY;
          if (Math.abs(stepX) > Math.max(.018,Math.abs(stepY)*.18)) prev.flipX = stepX < 0;
          prev.lastMove = nowSec;
        } else if (this.lastStateTime !== prev.lastPacket) {
          prev.targetSpeed = 0;
        }
        if(nowSec-prev.lastMove>.15)prev.targetSpeed=0;
        prev.speed+=(prev.targetSpeed-prev.speed)*(1-Math.exp(-this.renderDeltaMs/65));
        prev.lastPacket = this.lastStateTime;
        prev.x = u.x; prev.y = u.y;
        const dx = prev.dx, dy = prev.dy;
        const gap = Math.hypot(targetPx - prev.sx, targetGroundY - prev.sy);
        const smoothing = 1 - Math.exp(-this.renderDeltaMs / 38);
        const px = gap > Math.max(110, unitPx * 6) ? targetPx : prev.sx + (targetPx - prev.sx) * smoothing;
        const groundY = gap > Math.max(110, unitPx * 6) ? targetGroundY : prev.sy + (targetGroundY - prev.sy) * smoothing;
        const traveled=Math.hypot((px-prev.sx)/Math.max(1,sx),(groundY-prev.sy)/Math.max(1,sy));
        prev.sx = px; prev.sy = groundY;
        const moving = !u.isBuilding && u.freeze <= 0 && u.stun <= 0 && u.attackRecoil<=0 && !(u.heroWindup>0) &&
          (prev.speed > .20 || gap > 1.15);
        this.lastPositions.set(u.uid, prev);

        const hoverBob = u.isFlying ? Math.sin(nowSec * 4.2 + u.uid) * sx * .07 : 0;
        const elev = u.jumpProgress >= 0
          ? Math.sin(Math.max(0,Math.min(1,u.jumpProgress))*Math.PI)*sx*1.1
          : (u.isFlying?sx*.70+hoverBob:0);
        const py = groundY - elev;
        const dirInfo = this.resolveDirection(dx, dy, u.facingUp);
        // A direction stays latched while standing; repeated snapshots must not alternate flip states.
        // Hysteresis prevents run/walk flicker when a network packet arrives late.
        if(prev.speed>3.1)prev.running=true;
        else if(prev.speed<2.1)prev.running=false;
        const speedSq=moving?(prev.running?.01:.001):0;
        let fsmState = this.resolveAnimState(u, speedSq);
        const cfg = UNIT_SPRITE_CONFIG[u.cardId];
        const profile=unitDimensions(u.cardId,!!u.isBuilding,!!u.isFlying,!!u.isBoss);
        const perspective=.94+.09*Phaser.Math.Clamp(u.y/ARENA_H,0,1);
        const visual=fitUnitVisual(cfg,profile,sx,perspective);

        let node = this.unitNodes.get(u.uid);
        if (!node) {
          const softShadow = this.add.ellipse(px, groundY + 5, 43, 19, 0x000000, 0.19);
          const shadow = this.add.ellipse(px, groundY + 4, 34, 14, 0x000000, 0.42);
          const aura = this.add.ellipse(px, groundY + 3, 38, 17, u.team === "PLAYER" ? 0x1ba9f1 : 0xe94e6d, 0.10);
          const teamBadge = this.add.ellipse(px, groundY + 4, 36, 15, 0x000000, 0)
            .setStrokeStyle(2, u.team === "PLAYER" ? 0x38bdf8 : 0xef4444, 0.88);
          let sprite = null;
          let missingBox = null;

          if (cfg && this.textures.exists(cfg.atlas)) {
            const firstFrame = cfg.states.IDLE[0];
            sprite = this.add.sprite(px, py, cfg.atlas, firstFrame).setOrigin(visual.originX,visual.originY);
          } else {
            if (!assetDiagnostics.missingCardIdsObserved.has(u.cardId)) {
              assetDiagnostics.missingCardIdsObserved.add(u.cardId);
              if (window.AndroidBridge && window.AndroidBridge.onMissingAssetObserved) {
                window.AndroidBridge.onMissingAssetObserved(u.cardId);
              }
            }
            missingBox = this.add.text(px, py - 10, `[MISSING\n${u.cardId}]`, {
              fontFamily: "monospace",
              fontSize: "9px",
              fontStyle: "bold",
              align: "center",
              color: u.team === "PLAYER" ? "#7dd3fc" : "#fca5a5",
              backgroundColor: "#0f172add",
              padding: { x: 4, y: 2 }
            }).setOrigin(0.5);
          }

          const barBg = this.add.rectangle(px, py - 52, 42, 6, 0x0a0d1c);
          const barFill = this.add.rectangle(px - 20, py - 52, 40, 4, u.isBoss ? 0xfacc15 : (u.team === "PLAYER" ? 0x38bdf8 : 0xef4444)).setOrigin(0, 0.5);
          const stunStars = this.add.text(px, py - 58, "★ ★ ★", {
            fontFamily: "sans-serif",
            fontSize: "12px",
            fontStyle: "bold",
            color: "#facc15",
            stroke: "#0f172a",
            strokeThickness: 3
          }).setOrigin(0.5).setVisible(false);

          node = {
            softShadow, shadow, aura, teamBadge, sprite, missingBox, barBg, barFill, stunStars,
            lastAnim: "", cardId: u.cardId, team: u.team, isBoss: !!u.isBoss,
            lastX: px, lastY: groundY, spawnTime: nowSec, lastGagSec: nowSec - 10,
            wasJumping: false, lastBaseScale: 1, lastRecoil: 0, attackVisualStart: -100,
            lastHp: u.hp, lastWindup: -1, stride: 0, gaitDistance:0, visualState:"", visualStateAt:nowSec, lastFrame:"",
            displayHealth: u.hp / Math.max(1, u.maxHp)
          };
          this.unitNodes.set(u.uid, node);

          // Comedic spawn gag (higher chance for bosses/players)
          if (u.isBoss || Math.random()<.05) {
            this.spawnComicGag(px, py - 54, this.pickGagForCard(u.cardId, "SPAWN"), u.team, !!u.isBoss);
            node.lastGagSec = nowSec;
          }
        }

        const baseScale=visual.scale;
        if(moving)node.gaitDistance+=Math.min(.4,traveled);
        // A windup remains seated through the discharge, then returns to the standing pose.
        if(u.cardId==="ROMA_DEATH_SPLICER"){
          if(u.heroWindup>0){
            if(!(node.lastWindup>0))node.weldStartedAt=nowSec;
            node.weldUntil=nowSec+.35;
          }
          if(node.lastWindup>0&&u.heroWindup<=0&&u.attackRecoil>0)node.weldUntil=nowSec+.30;
        }
        if ((u.attackRecoil || 0) > 0 && ((node.lastRecoil || 0)<=0 || u.attackRecoil>(node.lastRecoil||0)+.025) && !(u.heroWindup > 0)) {
          node.attackVisualStart = nowSec;
        }
        node.lastRecoil = u.attackRecoil || 0;
        if(u.freeze<=0&&u.stun<=0&&u.heroWindup<=0&&nowSec-node.attackVisualStart<.30)fsmState="ATTACK";
        if (node.lastWindup > 0 && u.heroWindup <= 0 && u.attackRecoil > 0) node.attackVisualStart=nowSec;
        node.lastWindup=Number.isFinite(u.heroWindup)?u.heroWindup:-1;
        node.stride += this.renderDeltaMs * 0.001 * (moving ? Math.max(5, Math.min(15, prev.speed * 3.2)) : 3.4);
        node.lastBaseScale = baseScale;
        const ringScale=sx*profile.w*.78/36;
        const depth = groundY + (u.isFlying ? 320 : 10);
        const shadowScale = (u.isFlying || u.jumpProgress >= 0) ? 0.72 : 1.0;
        node.shadow.setPosition(px+sx*.045,groundY+sy*.06).setScale(shadowScale*ringScale*1.03,shadowScale*ringScale*.76).setAlpha(u.isFlying?.24:.42).setDepth(depth-2);
        node.softShadow.setPosition(px+sx*.045,groundY+sy*.08).setScale(ringScale*1.14,ringScale*.75).setAlpha(u.isFlying?.08:.15).setDepth(depth-4);
        const skinColor={GOLD:0xffcf61,STORM:0x52dfff,VOID:0xcc83ff}[u.premiumSkin];
        node.aura.setFillStyle(skinColor || (u.team==="PLAYER"?0x1ba9f1:0xe94e6d));
        node.aura.setPosition(px,groundY+3).setScale(ringScale*(skinColor?1.27:1.05)).setAlpha(skinColor?.24+.07*Math.sin(nowSec*5+u.uid):u.haste>0?.24:.08).setDepth(depth-3);
        if(skinColor){
          node.teamBadge.setStrokeStyle(2.4,skinColor,.9);
          if(moving && nowSec-(node.lastTrail||-10)>.10) {
            node.lastTrail=nowSec;this.emitDebris(px,groundY,skinColor,1,unitPx*.55);
          }
        }
        node.teamBadge.setPosition(px,groundY+sy*.05).setScale(ringScale).setDepth(depth-1).setAlpha(skinColor?.72:.36);
        node.lastX = px;
        node.lastY = py;

        // Jump gag trigger
        const isJumping = u.jumpProgress >= 0;
        if (isJumping && !node.wasJumping && nowSec - node.lastGagSec > 2.5) {
          this.spawnComicGag(px, py - 60, this.pickGagForCard(u.cardId, "JUMP"), u.team, false);
          node.lastGagSec = nowSec;
        }
        node.wasJumping = isJumping;

        // Attack/special occasional gag
        if (!isJumping && nowSec - node.attackVisualStart < 0.035 && nowSec - node.lastGagSec > 8 && Math.random() < 0.008) {
          this.spawnComicGag(px, py - 62, this.pickGagForCard(u.cardId, "ATTACK"), u.team, false);
          node.lastGagSec = nowSec;
        }

        const headOffset = visual.top + 6;
        if (node.sprite && cfg) {
          // 2.5D motion juice + cartoon spawn squash & stretch + freeze shiver + haste jitter
          const phase = node.stride + u.uid * 1.3;
          const isVehicle = /VAN|PANDA|EXCAVATOR|CART|QUAD|COIL|GENERATOR|GEN$/.test(u.cardId);
          const isDrone = !!u.isFlying;
          const frozen = u.freeze > 0 || u.stun > 0;
          let sxScale = baseScale;
          let syScale = baseScale;
          let tiltDeg = 0;
          let xJitter = 0;
          let yDropOffset = 0;

          const spawnAge = nowSec - node.spawnTime;
          if (spawnAge < .30) {
            const t=spawnAge/.30;
            const bounce=Math.sin(t*Math.PI)*(1-t);
            yDropOffset=-unitPx*.48*Math.pow(1-t,2);
            sxScale*=1+bounce*.12;
            syScale*=1-bounce*.10;
          }

          if (u.jumpProgress >= 0) {
            const stretch = Math.sin(u.jumpProgress * Math.PI) * 0.18;
            sxScale *= (1.0 - stretch * 0.45);
            syScale *= (1.0 + stretch);
          } else if (!frozen && u.cardId==="ROMA_DEATH_SPLICER" && (u.heroWindup>0||(!moving&&nowSec<(node.weldUntil||0)))) {
            // Seated art is drawn at a different zoom than standing art. Scale it at the ground pivot.
            const since=Math.max(0,nowSec-(node.weldStartedAt||nowSec));
            const kneel=Math.min(1,since/.14);
            sxScale*=1-.14*kneel;syScale*=1-.19*kneel;
          } else if (!frozen && fsmState === "IDLE") {
            const breath = Math.sin(nowSec * 2.5 + u.uid * 0.7) * (u.isBuilding ? 0 : .012);
            sxScale *= 1 - breath * 0.6;
            syScale *= 1 + breath;
          } else if (!frozen && (fsmState === "WALK" || fsmState === "RUN")) {
            const strideBounce = Math.abs(Math.sin(phase));
            if (isVehicle) {
              yDropOffset -= strideBounce * unitPx * 0.045;
              tiltDeg = Math.sin(phase * 0.6) * .8;
            } else if (isDrone) {
              tiltDeg = Math.sin(phase * 0.48) * 1.7;
              yDropOffset -= Math.sin(phase * 0.7) * unitPx * 0.07;
            } else {
              // Real sprite poses already include leg movement. Avoid a second exaggerated bounce.
              yDropOffset -= strideBounce * unitPx * .025;
              tiltDeg = Math.sin(phase) * (fsmState === "RUN" ? 1.3 : .65);
            }
          }
          if (!frozen && u.heroWindup <= 0 && nowSec - node.attackVisualStart < 0.28) {
            const p = Math.max(0, (nowSec - node.attackVisualStart) / 0.28);
            const lunge = Math.sin(p * Math.PI) * (1 - 0.45 * p);
            const mag = Math.max(0.01, Math.hypot(dx, dy));
            xJitter += dx / mag * lunge * unitPx * (isVehicle ? 0.45 : 0.23);
            yDropOffset += dy / mag * lunge * unitPx * 0.16;
            sxScale *= 1+lunge*.018;
            syScale *= 1-lunge*.012;
            tiltDeg += lunge*(prev.flipX?-1.5:1.5);
          }

          if (u.freeze > 0) {
            xJitter = Math.sin(nowSec * 24 + u.uid) * 0.7;
          } else if (u.haste > 0) {
            xJitter = Math.sin(nowSec * 22 + u.uid) * .35;
          }

          node.sprite
            .setPosition(px + xJitter, py + yDropOffset)
            .setScale(sxScale, syScale)
            .setAngle(tiltDeg)
            .setDepth(depth)
            .setFlipX(prev.flipX);

          // Select explicit pose frames. Foot travel drives gait and the attack clock drives strikes.
          // No pause/resume/play calls every display frame; neither the WebView tick nor frame rate resets the gait.
          const clips=cfg.motionFrames||cfg.states;
          const gait=fsmState==="WALK"||fsmState==="RUN";
          const stateKey=gait?"MOVE":fsmState;
          if(node.visualState!==stateKey){
            node.visualState=stateKey;node.visualStateAt=nowSec;
          }
          let frame=null, frameAtlas=cfg.atlas;
          if(!frozen){
            if(u.cardId==="ROMA_DEATH_SPLICER"&&(u.heroWindup>0||(!gait&&nowSec<(node.weldUntil||0)))){
              // Walk -> kneel/sit -> weld -> discharge -> stand. Never insert this pose into the walk clip.
              const kneeling=nowSec-(node.weldStartedAt||nowSec)<.10;
              frame=kneeling?clips.IDLE[0]:(clips.ATTACK||[]).find(n=>n.endsWith("_6"))||(clips.SPECIAL||[])[0];
              if(u.heroWindup>0 && nowSec-(node.lastWeldSpark||-10)>.085){
                node.lastWeldSpark=nowSec;
                this.emitDebris(px+sx*.10,py-sx*.35,0x71dcff,2,sx*.36);
              }
            }else if(gait&&cfg.travelAtlas&&this.textures.exists(cfg.travelAtlas)){
              frameAtlas=cfg.travelAtlas;
              const cycle=(node.gaitDistance/profile.step)%1;
              frame=cfg.travelFrames[Math.floor(cycle*cfg.travelFrames.length)];
            }else if(gait){
              const sequence=clips[fsmState]?.length?clips[fsmState]:clips.WALK;
              if(sequence?.length){
                const phase=(node.gaitDistance/profile.step)%1;
                frame=sequence[Math.min(sequence.length-1,Math.floor(phase*sequence.length))];
              }
            }else{
              const sequence=clips[fsmState]?.length?clips[fsmState]:clips.IDLE;
              if(sequence?.length){
                const elapsed=Math.max(0,nowSec-(fsmState==="ATTACK"?node.attackVisualStart:node.visualStateAt));
                const duration=fsmState==="ATTACK"?.30:fsmState==="DAMAGE"?.16:fsmState==="SPECIAL"?.35:1.1;
                const phase=fsmState==="IDLE"?(elapsed%duration)/duration:Math.min(.999,elapsed/duration);
                frame=sequence[Math.floor(phase*sequence.length)];
              }
            }
          }
          if(frame&&(frame!==node.lastFrame||frameAtlas!==node.lastFrameAtlas)&&this.textures.get(frameAtlas).has(frame)){
            if(node.lastFrameAtlas!==frameAtlas){
              node.sprite.setTexture(frameAtlas,frame);
              node.sprite.setOrigin(visual.originX,visual.originY);
            }else node.sprite.setFrame(frame);
            node.lastFrame=frame;
            node.lastFrameAtlas=frameAtlas;
          }

          if (u.hitFlash > 0.10) {
            node.sprite.setTintFill(0xffe6bf);
          } else if (u.freeze > 0) {
            node.sprite.clearTint().setTint(0x9de8ff);
          } else if (u.poison > 0) {
            node.sprite.clearTint().setTint(0xb4e86e);
          } else if (u.haste > 0) {
            node.sprite.clearTint().setTint(0xffe2a4);
          } else if (u.isClone) {
            node.sprite.clearTint().setTint(0x8ddaff).setAlpha(0.75);
          } else {
            node.sprite.clearTint().setAlpha(1);
            if(skinColor) node.sprite.setTint(u.premiumSkin==="GOLD"?0xffe6ad:u.premiumSkin==="STORM"?0xc2f4ff:0xe9c9ff);
          }
        } else if (node.missingBox) {
          node.missingBox.setPosition(px, py - 10).setDepth(depth);
        }

        const bw = Math.max(16,Math.min(34,sx*profile.w*.85));
        const barY = Math.max(12,py-headOffset);
        const hpFrac = Math.max(0, Math.min(1, u.hp / Math.max(1, u.maxHp)));
        node.barBg.setPosition(px, barY).setDisplaySize(bw + 2, 4).setDepth(1040);
        node.displayHealth += (hpFrac - node.displayHealth) * (1 - Math.exp(-this.renderDeltaMs / 85));
        node.barFill.setPosition(px - bw / 2, barY).setDisplaySize(Math.max(0.1, bw * node.displayHealth), 2.5).setDepth(1041);

        if (u.stun > 0) {
          node.stunStars
            .setVisible(true)
            .setPosition(px + Math.sin(nowSec * 8) * 6, barY - 12 + Math.cos(nowSec * 8) * 2.5)
            .setAngle(Math.sin(nowSec * 7) * 14)
            .setDepth(1045);
        } else {
          node.stunStars.setVisible(false);
        }
      }

      // Smooth comedic death collapse or cartoon spin-out for defeated units
      for (const [uid, node] of this.unitNodes.entries()) {
        if (!seenUids.has(uid)) {
          if (this.anims.exists("vfx_spark")) {
            this.spawnOneShotVfx("vfx_spark", node.lastX, node.lastY - 16, 0.92);
          }
          if (node.isBoss || Math.random()<.035) {
            this.spawnComicGag(node.lastX, node.lastY - 46, this.pickGagForCard(node.cardId, "DEATH"), node.team, node.isBoss);
          }
          if (node.sprite) {
            const deadSprite = node.sprite;
            const deathAnim = `${node.cardId}_DEATH`;
            const deathCfg=UNIT_SPRITE_CONFIG[node.cardId];
            if(deathCfg?.states.DEATH?.length&&this.textures.exists(deathCfg.atlas)){
              const deathFrame=deathCfg.states.DEATH[0];
              if(this.textures.get(deathCfg.atlas).has(deathFrame))deadSprite.setTexture(deathCfg.atlas,deathFrame);
            }
            const side = deadSprite.flipX ? -1 : 1;
            this.tweens.add({
              targets: deadSprite,
              alpha: 0,
              y: deadSprite.y + 8,
              angle: deadSprite.angle + side * (node.isBoss ? 18 : 10),
              scaleX: deadSprite.scaleX * 0.88,
              scaleY: deadSprite.scaleY * 0.78,
              duration: node.isBoss ? 480 : 350,
              ease: "Cubic.easeIn",
              onComplete: () => deadSprite.destroy()
            });
          }
          node.softShadow.destroy();
          node.aura.destroy();
          node.shadow.destroy();
          node.teamBadge.destroy();
          node.missingBox?.destroy();
          node.barBg.destroy();
          node.barFill.destroy();
          node.stunStars?.destroy();
          this.unitNodes.delete(uid);
          this.lastPositions.delete(uid);
        }
      }
    }

    syncSpellZones(zones, sx, sy, unitPx) {
      const seen = new Set();
      for (const z of zones) {
        seen.add(z.id);
        const px = z.x * sx;
        const py = z.y * sy;
        let node = this.spellZoneNodes.get(z.id);
        if (!node) {
          // Rolling 3D cable drum / barrel projectiles
          if ((z.cardId === "CABLE_DRUM_LOG" || z.cardId === "BARBARIAN_BARREL_VAN") &&
              this.textures.exists("structures_vehicles_atlas")) {
            const art=premiumArt.get(z.cardId);
            const drum = this.add.sprite(px,py-6,art?art.atlas:"structures_vehicles_atlas",art?art.prefix+"_0":"cable_drum_log_0")
              .setScale((unitPx / 22) * 0.54).setDepth(py+20);
            const anim=art&&this.anims.exists("ROLL_"+z.cardId)?"ROLL_"+z.cardId:"ROLLING_CABLE_DRUM";
            if(this.anims.exists(anim)) drum.play(anim);
            node = { sprite: drum, isSolid: true, x:px, y:py, born:this.time.now };
            this.spellZoneNodes.set(z.id, node);
          } else {
            let animKey = "vfx_rage";
            let tint = 0xffffff;
            if (z.cardId === "NITROGEN_FREEZE") animKey = "vfx_ice";
            else if (z.cardId === "EPOXY_POISON" || z.cardId === "GOBLIN_CURSE_BUG") animKey = "vfx_poison";
            else if (z.cardId === "ESPRESSO_RAGE") animKey = "vfx_rage";
            else if (z.cardId === "HEAL_THERMOS" || z.cardId === "ROYAL_SHIELD_DOME") { animKey = "vfx_rage"; tint = 0x4ade80; }
            else if (z.cardId === "VACUUM_TORNADO") { animKey = "vfx_rage"; tint = 0x38bdf8; }
            else if (z.cardId === "EARTHQUAKE_TRENCH") { animKey = "vfx_fire"; tint = 0xd97706; }
            else if (z.cardId === "TRENCH_GRAVEYARD" || z.cardId === "VOID_ATTENUATOR") { animKey = "vfx_poison"; tint = 0xa855f7; }
            else if (z.cardId === "THERMAL_SMOKE") { animKey = "vfx_poison"; tint = 0x94a3b8; }
            else if (z.cardId === "STATIC_FIELD") { animKey = "vfx_arc"; tint = 0x22d3ee; }
            else if (z.cardId === "OPTIC_PRISM") { animKey = "vfx_rage"; tint = 0xec4899; }

            const sprite = this.textures.exists(activeVfxAtlas)
              ? this.add.sprite(px, py, activeVfxAtlas, `${animKey}_0`)
                  .setBlendMode(Phaser.BlendModes.ADD)
                  .setDepth(25)
                  .setTint(tint)
              : null;
            if (sprite && this.anims.exists(animKey)) {
              sprite.play(animKey);
            }
            const art=premiumArt.get(z.cardId);
            const emblem=art?this.add.sprite(px,py-8,art.atlas,art.prefix+"_0").setOrigin(.5,.5).setDepth(26).setAlpha(.82):null;
            node = { sprite, emblem, isSolid: false, x:px, y:py, born:this.time.now };
            this.spellZoneNodes.set(z.id, node);
          }
        }
        const k=1-Math.exp(-this.renderDeltaMs/43);
        node.x+=(px-node.x)*k; node.y+=(py-node.y)*k;
        if (node.sprite) {
          if (node.isSolid) {
            node.sprite.setPosition(node.x,node.y-6).setScale((unitPx/22)*.54).setDepth(node.y+20);
          } else {
            const targetScale=(z.radius*unitPx*2.0)/128;
            node.sprite.setPosition(node.x,node.y).setScale(Math.max(.5,targetScale)).setAlpha(.82);
          }
        }
        if(node.emblem) {
          const age=Math.max(0,(this.time.now-node.born)/1000);
          const opacity=Math.max(0,.82-age*.85);
          node.emblem.setPosition(node.x,node.y-8-Math.sin(Math.min(age,1)*Math.PI)*6)
            .setScale(Math.min(.44,Math.max(.18,z.radius*unitPx/240))).setAlpha(opacity);
        }
      }

      for (const [id, node] of this.spellZoneNodes.entries()) {
        if (!seen.has(id)) {
          node.sprite?.destroy();
          node.emblem?.destroy();
          this.spellZoneNodes.delete(id);
        }
      }
    }

    syncVfx(vfxList, sx, sy, unitPx) {
      this.laserGfx.clear();
      this.impactGfx.clear();
      const seen = new Set();

      const liveIds = new Set();
      const elapsed = Math.min(0.045, Math.max(0, this.time.now - this.lastStateTime) * 0.001);
      for (const raw of vfxList) {
        liveIds.add(raw.id);
        const v = { ...raw, progress: Math.max(0, Math.min(1, raw.progress + elapsed / Math.max(0.08, raw.duration || 0.55))) };
        if (v.kind === "LASER") {
          const x1 = v.fromX * sx, y1 = v.fromY * sy;
          const x2 = v.toX * sx, y2 = v.toY * sy;
          const alpha = Math.max(0, 1 - v.progress);
          const beamColor=v.electric?0x36cfff:(v.isPlayer?0x38bdf8:0xff59be);
          this.laserGfx.lineStyle(15,beamColor,alpha*0.10);
          this.laserGfx.lineBetween(x1,y1,x2,y2);
          this.laserGfx.lineStyle(8,beamColor,alpha*0.22);
          this.laserGfx.lineBetween(x1,y1,x2,y2);
          this.impactGfx.fillStyle(beamColor,alpha*0.15);this.impactGfx.fillCircle(x2,y2,15*alpha+2);
          this.impactGfx.fillStyle(0xffffff,alpha*0.85);this.impactGfx.fillCircle(x2,y2,3+alpha*2);
          if (v.electric) {
            const mx = (x1 + x2) * 0.5 + Math.sin(v.progress * 24) * 10;
            const my = (y1 + y2) * 0.5 - 8;
            this.laserGfx.lineStyle(5, 0x22d3ee, alpha * 0.85);
            this.laserGfx.beginPath();
            this.laserGfx.moveTo(x1, y1);
            this.laserGfx.lineTo(mx, my);
            this.laserGfx.lineTo(x2, y2);
            this.laserGfx.strokePath();
            this.laserGfx.lineStyle(2, 0xffffff, alpha);
            this.laserGfx.beginPath();
            this.laserGfx.moveTo(x1, y1);
            this.laserGfx.lineTo(mx, my);
            this.laserGfx.lineTo(x2, y2);
            this.laserGfx.strokePath();
          } else {
            const col = v.isPlayer ? 0x38bdf8 : 0xff2e63;
            this.laserGfx.lineStyle(4, col, alpha);
            this.laserGfx.lineBetween(x1, y1, x2, y2);
            this.laserGfx.lineStyle(1.5, 0xffffff, alpha);
            this.laserGfx.lineBetween(x1, y1, x2, y2);
          }
          continue;
        }

        seen.add(v.id);
        let node = this.vfxNodes.get(v.id);
        const targetX = v.x * sx, targetY = v.y * sy;
        const motion = this.vfxMotion.get(v.id) || {x: targetX, y: targetY};
        const k = 1 - Math.exp(-this.renderDeltaMs / 28);
        motion.x += (targetX - motion.x) * k; motion.y += (targetY - motion.y) * k;
        this.vfxMotion.set(v.id, motion);
        const px = motion.x, py = motion.y;
        if(v.kind==="RING"){
          const p=Math.max(0,Math.min(1,v.progress||0));
          const col=v.color==="POISON_GREEN"?0x9fe738:v.color==="OTDR_CYAN"?0x35d7ff:v.color==="CHAOS_VIOLET"?0xff53cf:0xffa43f;
          const radius=Math.max(5,(v.maxRadius||2)*unitPx*(0.12+0.88*(1-Math.pow(1-p,2.4))));
          const a=(1-p)*(1-p);
          // Distinct hot flash and slower shockwave: layered additive effects without modifying hit detection.
          if(!this.seenImpactIds.has(v.id)){
            this.seenImpactIds.add(v.id);
            this.emitDebris(px,py,col,Math.min(18,Math.max(5,Math.round((v.maxRadius||2)*4))),unitPx);
          }
          if(p<0.24){
            const flash=(1-p/0.24);
            this.impactGfx.fillStyle(col,flash*0.32); this.impactGfx.fillEllipse(px,py,radius*1.65,radius*1.08);
            this.impactGfx.fillStyle(0xffffff,flash*0.65); this.impactGfx.fillCircle(px,py,Math.max(3,unitPx*flash*0.32));
          }
          this.impactGfx.fillStyle(col,a*0.08);this.impactGfx.fillEllipse(px,py,radius*2,radius*1.35);
          this.impactGfx.lineStyle(9,col,a*0.15);this.impactGfx.strokeEllipse(px,py,radius*2,radius*1.35);
          this.impactGfx.lineStyle(2,0xffffff,a*0.75);this.impactGfx.strokeEllipse(px,py,radius*2,radius*1.35);
          for(let k=0;k<12;k++){
            const angle=k*0.5236+v.id*0.31;
            const r=radius*(0.45+p*0.7);
            const xx=px+Math.cos(angle)*r,yy=py+Math.sin(angle)*r*0.7;
            this.impactGfx.lineStyle(2,col,a*0.8);
            this.impactGfx.lineBetween(xx,yy,xx+Math.cos(angle)*8,yy+Math.sin(angle)*8);
          }
        }

        if (!node) {
          if (v.kind === "TEXT") {
            const txt = this.add.text(px, py, v.text || "", {
              fontFamily: "sans-serif",
              fontSize: v.isCrit ? "15px" : "12px",
              fontStyle: "bold",
              color: v.isCrit ? "#facc15" : "#ffffff",
              stroke: "#0a0d1c",
              strokeThickness: 3.5
            }).setOrigin(0.5).setDepth(1150);
            node = { type: "TEXT", obj: txt };
          } else if (v.kind === "RING" && this.textures.exists(activeVfxAtlas)) {
            const animKey =
              v.color === "ICE_BLUE" ? "vfx_ice" :
              v.color === "POISON_GREEN" ? "vfx_poison" :
              v.color === "RAGE_PURPLE" || v.color === "ATTENUATION_PURPLE" || v.color === "CHAOS_VIOLET" ? "vfx_rage" :
              v.color === "OTDR_CYAN" ? "vfx_arc" : "vfx_fire";
            const sp = this.add.sprite(px, py, activeVfxAtlas, `${animKey}_0`)
              .setBlendMode(Phaser.BlendModes.ADD)
              .setDepth(950);
            if (this.anims.exists(animKey)) sp.play(animKey);
            let label = null;
            if (v.label) {
              label = this.add.text(px, py - 24, v.label, {
                fontFamily: "sans-serif",
                fontSize: "13px",
                fontStyle: "bold",
                color: "#fde047",
                stroke: "#0a0d1c",
                strokeThickness: 4
              }).setOrigin(0.5).setDepth(1155);
            }
            node = { type: "RING", obj: sp, label };
          } else if (v.kind === "PARTICLE" && this.textures.exists(activeVfxAtlas)) {
            const frame =
              v.pKind === "ELECTRIC_SPARK" ? "vfx_arc_1" :
              v.pKind === "ICE_SHARD" ? "vfx_ice_1" :
              v.pKind === "POISON_BUBBLE" ? "vfx_poison_1" :
              v.pKind === "EXPLOSION_FIRE" ? "vfx_fire_3" : "vfx_spark_2";
            const sp = this.add.sprite(px, py, activeVfxAtlas, frame)
              .setBlendMode(Phaser.BlendModes.ADD)
              .setDepth(920);
            if (v.pKind === "BLOOD_DROP") sp.setTint(0xdc2626);
            if (v.pKind === "HEAL_SPARK") sp.setTint(0x4ade80);
            node = { type: "PARTICLE", obj: sp };
          }
          if (node) this.vfxNodes.set(v.id, node);
        }

        if (node) {
          const alpha = Math.max(0, 1 - v.progress);
          if (node.type === "TEXT") {
            node.obj.setPosition(px, py).setAlpha(alpha);
          } else if (node.type === "RING") {
            const scale = Math.max(0.45, ((v.maxRadius || 2.0) * unitPx * 2.1) / 128);
            node.obj.setPosition(px, py).setScale(scale * (0.65 + 0.4 * v.progress)).setAlpha(alpha);
            if (node.label) node.label.setPosition(px, py - 24 - v.progress * 14).setAlpha(alpha);
          } else if (node.type === "PARTICLE") {
            const pz = (v.z || 0) * unitPx * 0.85;
            const sc = Math.max(0.18, ((v.size || 0.25) * unitPx * 3.0) / 128);
            node.obj.setPosition(px, py - pz).setScale(sc).setAlpha(alpha);
          }
        }
      }

      for (const id of this.vfxMotion.keys()) if (!liveIds.has(id)) this.vfxMotion.delete(id);
      for (const id of this.seenImpactIds) if (!liveIds.has(id)) this.seenImpactIds.delete(id);
      for (const [id, node] of this.vfxNodes.entries()) {
        if (!seen.has(id)) {
          node.obj?.destroy();
          node.label?.destroy();
          this.vfxNodes.delete(id);
        }
      }
    }

    syncProjectiles(projectiles, sx, sy, unitPx) {
      if (!this.projectileGfx) return;
      this.projectileGfx.clear();
      const nowSec = this.time.now * 0.001;
      for (const p of projectiles) {
        const gx = p.x * sx;
        const gy = p.y * sy;
        const pz = (p.z || 0) * unitPx * 0.92;
        const py = gy - pz;
        const dx = (p.targetX - p.fromX) * sx;
        const dy = (p.targetY - p.fromY) * sy;
        const len = Math.max(1, Math.hypot(dx, dy));
        const ux = dx / len;
        const uy = dy / len;
        const isPlayer = p.team === "PLAYER";
        const baseColor = isPlayer ? 0x38bdf8 : 0xf43f5e;

        // Ground shadow scaled inversely with altitude
        const shadowAlpha = Math.max(0.14, 0.36 - (p.z || 0) * 0.08);
        const shadowSize = Math.max(4, unitPx * (p.kind === "MORTAR_SHELL" ? 0.38 : 0.22));
        this.projectileGfx.fillStyle(0x000000, shadowAlpha);
        this.projectileGfx.fillEllipse(gx, gy + 2, shadowSize, shadowSize * 0.48);

        if (p.kind === "BOMB_SHELL" || p.kind === "MORTAR_SHELL") {
          const r = unitPx * (p.kind === "MORTAR_SHELL" ? 0.24 : 0.19);
          this.projectileGfx.fillStyle(0x0f172a, 0.95);
          this.projectileGfx.fillCircle(gx, py, r);
          this.projectileGfx.lineStyle(2, p.isCrit ? 0xfacc15 : baseColor, 0.9);
          this.projectileGfx.strokeCircle(gx, py, r);
          this.projectileGfx.fillStyle(0xf97316, 0.95);
          this.projectileGfx.fillCircle(gx - ux * r * 0.6, py - uy * r * 0.6 - 2, r * 0.45);
        } else if (p.kind === "SAW_DISC") {
          const r = unitPx * 0.22;
          const spin = nowSec * 18;
          this.projectileGfx.fillStyle(0xe2e8f0, 0.9);
          this.projectileGfx.fillCircle(gx, py, r);
          this.projectileGfx.lineStyle(2, baseColor, 0.95);
          this.projectileGfx.lineBetween(
            gx + Math.cos(spin) * r, py + Math.sin(spin) * r,
            gx - Math.cos(spin) * r, py - Math.sin(spin) * r
          );
          this.projectileGfx.lineBetween(
            gx + Math.cos(spin + 1.57) * r, py + Math.sin(spin + 1.57) * r,
            gx - Math.cos(spin + 1.57) * r, py - Math.sin(spin + 1.57) * r
          );
        } else if (p.kind === "ICE_SHARD") {
          const tail = unitPx * 0.34;
          this.projectileGfx.lineStyle(4, 0x67e8f9, 0.85);
          this.projectileGfx.lineBetween(gx - ux * tail, py - uy * tail, gx + ux * tail * 0.4, py + uy * tail * 0.4);
          this.projectileGfx.fillStyle(0xe0f2fe, 1);
          this.projectileGfx.fillCircle(gx, py, unitPx * 0.12);
        } else if (p.kind === "ROCKET_FLARE") {
          const tail = unitPx * 0.42;
          this.projectileGfx.lineStyle(5, 0xf97316, 0.85);
          this.projectileGfx.lineBetween(gx - ux * tail, py - uy * tail, gx, py);
          this.projectileGfx.fillStyle(0xfef08a, 1);
          this.projectileGfx.fillCircle(gx, py, unitPx * 0.14);
        } else if (p.kind === "ELECTRIC_ORB") {
          this.projectileGfx.fillStyle(0x22d3ee, 0.35);
          this.projectileGfx.fillCircle(gx, py, unitPx * 0.26);
          this.projectileGfx.fillStyle(0xffffff, 0.95);
          this.projectileGfx.fillCircle(gx, py, unitPx * 0.12);
        } else {
          // TOWER_BOLT or LASER_BOLT
          const tail = unitPx * (p.kind === "TOWER_BOLT" ? 0.46 : 0.36);
          this.projectileGfx.lineStyle(5, baseColor, 0.35);
          this.projectileGfx.lineBetween(gx - ux * tail, py - uy * tail, gx + ux * tail * 0.25, py + uy * tail * 0.25);
          this.projectileGfx.lineStyle(2.5, 0xffffff, 0.95);
          this.projectileGfx.lineBetween(gx - ux * tail * 0.7, py - uy * tail * 0.7, gx + ux * tail * 0.25, py + uy * tail * 0.25);
          this.projectileGfx.fillStyle(baseColor, 1);
          this.projectileGfx.fillCircle(gx, py, unitPx * 0.09);
        }
      }
    }

    // Cosmetic ballistic particles: gravity, drag and one ground rebound.
    // Simulation coordinates, collision and damage remain authoritative in Kotlin.
    emitDebris(x,y,color,count,unitPx) {
      if(!this.debris) return;
      for(let i=0;i<count && this.debris.length<160;i++){
        const angle=Math.random()*Math.PI*2, speed=unitPx*(1.4+Math.random()*2.6);
        this.debris.push({x,y,z:unitPx*.15,vx:Math.cos(angle)*speed,vy:Math.sin(angle)*speed*.55,
          vz:unitPx*(2+Math.random()*4),g:unitPx*16,color,life:.45+Math.random()*.42,age:0,bounced:false,size:1.4+Math.random()*2});
      }
    }
    renderDebris(dt) {
      if(!this.impactGfx) return;
      const out=[];
      for(const d of this.debris){
        d.age+=dt;if(d.age>=d.life)continue;
        d.x+=d.vx*dt;d.y+=d.vy*dt;d.z+=d.vz*dt;d.vz-=d.g*dt;
        const drag=Math.exp(-dt*2);d.vx*=drag;d.vy*=drag;
        if(d.z<0){d.z=0;d.vz=d.bounced?0:Math.abs(d.vz)*.27;d.bounced=true;}
        const a=Math.max(0,1-d.age/d.life),y=d.y-d.z;
        this.impactGfx.fillStyle(0x000000,a*.18);this.impactGfx.fillEllipse(d.x,d.y,d.size*2,d.size*.7);
        this.impactGfx.lineStyle(d.size,d.color,a*.6);this.impactGfx.lineBetween(d.x,y,d.x-d.vx*.028,y+(d.vz-d.vy)*.028);
        this.impactGfx.fillStyle(0xfff5dc,a*.85);this.impactGfx.fillCircle(d.x,y,d.size*.52);
        out.push(d);
      }
      this.debris=out;
    }

    spawnOneShotVfx(animKey, x, y, scale) {
      if (!this.textures.exists(activeVfxAtlas) || !this.anims.exists(animKey)) return;
      const sp = this.add.sprite(x, y, activeVfxAtlas)
        .setScale(scale)
        .setBlendMode(Phaser.BlendModes.ADD)
        .setDepth(980);
      sp.play(animKey);
      sp.once("animationcomplete", () => sp.destroy());
    }
  }

  const rootEl = document.getElementById("arena-root");
  const initW = Math.max(300, (rootEl && rootEl.clientWidth) || window.innerWidth || 420);
  const initH = Math.max(360, (rootEl && rootEl.clientHeight) || window.innerHeight || 680);

  const config = {
    type: Phaser.AUTO,
    render: { antialias: true, pixelArt: false, roundPixels: false },
    parent: "arena-root",
    width: initW,
    height: initH,
    transparent: false,
    backgroundColor: "#0b1120",
    fps: { target: 60, forceSetTimeOut: false },
    scale: {
      mode: Phaser.Scale.RESIZE,
      autoCenter: Phaser.Scale.CENTER_BOTH
    },
    scene: [PreloadScene, ArenaScene]
  };

  const game = new Phaser.Game(config);

  if (rootEl && typeof ResizeObserver !== "undefined") {
    const ro = new ResizeObserver((entries) => {
      for (const entry of entries) {
        const w = Math.floor(entry.contentRect.width);
        const h = Math.floor(entry.contentRect.height);
        if (w > 10 && h > 10 && (game.scale.width !== w || game.scale.height !== h)) {
          game.scale.resize(w, h);
        }
      }
    });
    ro.observe(rootEl);
  }

  window.FiberArena = {
    updateState(jsonStr) {
      try {
        latestState = typeof jsonStr === "string" ? JSON.parse(jsonStr) : jsonStr;
        if (sceneRef) {
          sceneRef.syncBattleState(latestState);
        }
      } catch (e) {
        console.error("FiberArena.updateState parse error", e);
      }
    },
    getReport() {
      return {
        loadedAtlases: assetDiagnostics.loadedAtlases,
        failedAssets: assetDiagnostics.failedAssets,
        animationsRegistered: assetDiagnostics.animationsRegistered,
        missingObserved: Array.from(assetDiagnostics.missingCardIdsObserved),
        fps: Math.round(game.loop.actualFps || 0),
        premiumCardArt: premiumArt.size,
        completeRedrawLoaded: assetDiagnostics.completeRedrawLoaded,
        completeRedrawMissing: assetDiagnostics.completeRedrawMissing,
        environmentRedrawn: assetDiagnostics.environmentRedrawn,
        effectsRedrawn: assetDiagnostics.effectsRedrawn,
        poseFallbackIds: assetDiagnostics.poseFallbackIds,
        sizedUnits: assetDiagnostics.sizedUnits
      };
    }
  };
})();
