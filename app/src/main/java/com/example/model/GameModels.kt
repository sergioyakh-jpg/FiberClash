package com.example.model

import kotlin.math.pow

enum class CardRarity(val displayName: String, val displayNameIt: String, val maxLevel: Int) {
    COMMON("Обычная", "Comune", 16),
    RARE("Редкая", "Rara", 16),
    EPIC("Эпическая", "Epica", 16),
    LEGENDARY("Легендарная", "Leggendaria", 16);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.IT) displayNameIt else displayName
}

enum class CardType(val displayName: String, val displayNameIt: String) {
    TROOP("Юнит", "Truppa"),
    BUILDING("Здание", "Struttura"),
    SPELL("Заклинание", "Incantesimo");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.IT) displayNameIt else displayName
}

enum class TargetRule(val displayName: String, val displayNameIt: String) {
    GROUND("Земля", "Terra"),
    AIR_AND_GROUND("Земля и воздух", "Terra e Aria"),
    BUILDINGS_ONLY("Только здания", "Solo Edifici"),
    AREA("По области", "Ad Area");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.IT) displayNameIt else displayName
}

enum class CardId {
    BRUCE,
    UZK_CREW,
    SUMITOMO_WELDER,
    BOSCH_HAMMER,
    DRONE_MINI,
    DEAD_END_CLOSURE,
    OTDR_PULSE,
    ATTENUATION_SPELL,
    COIL_192,
    STRIPPER_NINJA,
    GENERATOR_220V,
    DUCATO_VAN,
    // Clash Royale Troop Cards & Hero Champions adapted to FTTH
    ARCHER_LASER,
    SHOVEL_KNIGHT,
    CABLE_SWARM,
    AIR_DRONES_PACK,
    VALKYRIE_SAW,
    MUSKETEER_OTDR,
    PNEUMATIC_PRINCE,
    FOREMAN_WITCH,
    LASER_DRAGON,
    SHIELD_NIKO,
    SNIPER_VIKTOR,
    EXCAVATOR_GOLEM,
    // Clash Royale Spell Cards adapted to FTTH
    NAIL_VOLLEY_ARROWS,
    NITROGEN_FREEZE,
    ESPRESSO_RAGE,
    CABLE_DRUM_LOG,
    EPOXY_POISON,
    VACUUM_TORNADO,
    ARC_LIGHTNING,
    TRENCH_GRAVEYARD,
    // 16 Additional Clash Royale Troops, Buildings & Spells (48 total!)
    MEGA_EXCAVATOR,
    SPARKY_GEN,
    FIRECRACKER_FLARE,
    MINER_MOLE,
    INFERNO_LASER_TOWER,
    BARRACKS_DEPOT,
    BALLOON_ZEPPELIN,
    ELECTRO_WIZARD_TECH,
    ROCKET_SPLICE,
    CLONE_SPLITTER,
    MIRROR_PATCH,
    BARREL_GOBLINS,
    SNOWBALL_FOAM,
    EARTHQUAKE_TRENCH,
    HEAL_THERMOS,
    ROYAL_DELIVERY_DROP,
    // 73 Additional Cards -> 121 Total (matching full Clash Royale roster!)
    SUSHI_MAKI_IMP,
    WASABI_SAMURAI,
    TEMPURA_KNIGHT,
    NIGIRI_CRAB,
    SOY_BOMBER,
    ONIGIRI_GOLEM,
    MATCHA_SPIRIT,
    FIBER_KATANA,
    GLITCH_SPIRIT,
    SIGNAL_SPIRIT,
    CRIMP_SKELETONS,
    PATCH_SPEAR_GOBLINS,
    FIBER_BATS,
    OPTIC_WALLBREAKERS,
    CABLE_BOMBER,
    DRILL_GOBLINS,
    SPLICE_GUARDS,
    SOLDER_DART_TECH,
    CABLE_GANG,
    MEGA_DRONE_HEAVY,
    ICE_COOLER_GOLEM,
    LASER_PRINCESS,
    FIBER_FISHERMAN,
    GHOST_SPLICER,
    ICE_TECH_MAGE,
    THIEF_CABLE,
    ELIXIR_ABSORBER,
    HYDRO_JET_MINER,
    DARK_DUCT_KNIGHT,
    OPTIC_LUMBERJACK,
    TWIN_SPLICERS,
    HUNTER_SHOTGUN,
    TRENCH_ZAPPER_DUO,
    BATTLE_HEALER_MEDIC,
    SKELETON_DRAGONS,
    NIGHT_DRONE_WITCH,
    MOTHER_OPTIC_WITCH,
    GOLDEN_FOREMAN,
    PHEONIX_DRONE,
    MAGIC_ARCHER_LASER,
    MORTAR_PIG_RIDER,
    GIANT_MINION_HORDE,
    BARBARIAN_SQUAD,
    ROYAL_HOGS_QUAD,
    WIZARD_INFERNO_ARC,
    EXECUTIONER_SAW,
    RAM_RIDER_QUAD,
    CANNON_CART_TURBO,
    ROYAL_GIANT_LASER,
    ELITE_BARBS_DUO,
    GIANT_SKELETON_BOMB,
    GOBLIN_GIANT_DRONE,
    BOSS_BANDIT_CAPO,
    PEKKA_EXCAVATOR,
    LAVA_HOUND_ZEPPELIN,
    ROYAL_RECRUITS_WALL,
    ELECTRO_GIANT_TESLA,
    THREE_MUSKETEERS_OTDR,
    CANNON_TURRET,
    MORTAR_TRENCH,
    BOMB_TOWER_BUNKER,
    TOMBSTONE_MANHOLE,
    GOBLIN_CAGE_CONTAINER,
    FURNACE_BOILER,
    XBOW_OPTIC_TURRET,
    DRILL_SUBWAY_SPAWNER,
    URAMAKI_SHRINE_BUILDING,
    BARBARIAN_BARREL_VAN,
    ROYAL_SHIELD_DOME,
    VOID_ATTENUATOR,
    GOBLIN_CURSE_BUG,
    THERMAL_SMOKE,
    OPTIC_PRISM,
    VADIK_THUNDER_RIDER,
    ROMA_DEATH_SPLICER,
    VADIK_CRIMSON_PANDA,
    LESHA_PINK_PHANTOM,
    RICK_MORTY
}

data class CardDefinition(
    val id: CardId,
    val name: String,
    val nameIt: String,
    val shortName: String,
    val costDbm: Int,
    val rarity: CardRarity,
    val type: CardType,
    val targetRule: TargetRule,
    val isFlying: Boolean = false,
    val canJumpTrench: Boolean = false,
    val canDeployAnywhere: Boolean = false,
    val baseHp: Int,
    val baseDamage: Int,
    val attackSpeedSec: Float,
    val speedUnitsPerSec: Float,
    val rangeUnits: Float,
    val splashRadius: Float = 0f,
    val stunDurationSec: Float = 0f,
    val knockbackUnits: Float = 0f,
    val spawnCount: Int = 1,
    val lifetimeSec: Float = 0f,
    val dbmBoostFactor: Float = 0f,
    val chargeMultiplier: Float = 1f,
    val baseShieldHp: Int = 0,
    val deathSpawnId: CardId? = null,
    val deathSpawnCount: Int = 0,
    val deathExplosionDamage: Int = 0,
    val deathExplosionRadius: Float = 0f,
    val periodicSpawnId: CardId? = null,
    val periodicSpawnIntervalSec: Float = 0f,
    val clashArchetypeRu: String = "",
    val clashArchetypeIt: String = "",
    val linkedHero: BrigadierId? = null,
    val roleTag: String,
    val description: String,
    val descriptionIt: String,
    val isBiological: Boolean = true
) {
    fun localizedName(lang: AppLanguage): String = if (lang == AppLanguage.IT) nameIt else name
    fun localizedDesc(lang: AppLanguage): String = if (lang == AppLanguage.IT) descriptionIt else description
    fun localizedArchetype(lang: AppLanguage): String = if (lang == AppLanguage.IT) clashArchetypeIt else clashArchetypeRu

    fun scaledHp(level: Int): Int {
        if (baseHp <= 0) return 0
        return (baseHp * 1.09f.pow(level - 1)).toInt()
    }

    fun scaledDamage(level: Int): Int {
        if (baseDamage <= 0) return 0
        return (baseDamage * 1.09f.pow(level - 1)).toInt()
    }

    fun scaledShieldHp(level: Int): Int {
        if (baseShieldHp <= 0) return 0
        return (baseShieldHp * 1.09f.pow(level - 1)).toInt()
    }
}

object CardCatalog {
    val allCards: List<CardDefinition> = listOf(
        CardDefinition(
            id = CardId.BRUCE,
            name = "Пёс Брюс",
            nameIt = "Cane Bruce",
            shortName = "Bruce",
            costDbm = 3,
            rarity = CardRarity.LEGENDARY,
            type = CardType.TROOP,
            targetRule = TargetRule.GROUND,
            canJumpTrench = true,
            baseHp = 390,
            baseDamage = 88,
            attackSpeedSec = 0.85f,
            speedUnitsPerSec = 3.8f,
            rangeUnits = 1.1f,
            stunDurationSec = 0.4f,
            chargeMultiplier = 1.6f,
            clashArchetypeRu = "Всадник на кабане",
            clashArchetypeIt = "Domatore di Cinghiali",
            linkedHero = BrigadierId.BRUCE_PRO,
            roleTag = "Молниеносный штурмовик",
            description = "Гиперактивный джек-рассел! Перепрыгивает траншею без моста, оглушает врагов лаем на 0.4 сек и грызет кабели до обрыва связи.",
            descriptionIt = "Jack Russell iperattivo! Salta lo scavo senza ponte, stordisce i nemici abbaiando 0.4s e mastica i cavi in fibra.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.UZK_CREW,
            name = "Бригада с УЗК",
            nameIt = "Squadra Sonda",
            shortName = "УЗК x3",
            costDbm = 2,
            rarity = CardRarity.COMMON,
            type = CardType.TROOP,
            targetRule = TargetRule.GROUND,
            baseHp = 130,
            baseDamage = 38,
            attackSpeedSec = 0.9f,
            speedUnitsPerSec = 2.6f,
            rangeUnits = 1.0f,
            spawnCount = 3,
            clashArchetypeRu = "Гоблины / Скелеты",
            clashArchetypeIt = "Goblin / Scheletri",
            roleTag = "Быстрая тройка",
            description = "Спавнит 3 стажеров без страховки с бухтой УЗК. Дешевое мясо для отвлечения башен ROE.",
            descriptionIt = "Evoca 3 stagisti senza contratto con sonda tiracavi. Carne da cannone perfetta per distrarre le torri ROE.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.SUMITOMO_WELDER,
            name = "Сварщик Sumitomo",
            nameIt = "Giuntista Sumitomo",
            shortName = "Sumitomo",
            costDbm = 4,
            rarity = CardRarity.RARE,
            type = CardType.TROOP,
            targetRule = TargetRule.AIR_AND_GROUND,
            baseHp = 260,
            baseDamage = 72,
            attackSpeedSec = 1.25f,
            speedUnitsPerSec = 1.7f,
            rangeUnits = 5.2f,
            splashRadius = 0.85f,
            clashArchetypeRu = "Маг (Wizard)",
            clashArchetypeIt = "Stregone",
            roleTag = "Дальняя дуга",
            description = "Мастер сварки: жарит электродугой наземные и воздушные цели. Техника безопасности вышла из чата.",
            descriptionIt = "Maestro della fusione ottica: frigge bersagli aerei e terrestri ad arco elettrico senza guanti isolanti.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.BOSCH_HAMMER,
            name = "Перфоратор Bosch",
            nameIt = "Martello Bosch",
            shortName = "Bosch",
            costDbm = 5,
            rarity = CardRarity.RARE,
            type = CardType.TROOP,
            targetRule = TargetRule.BUILDINGS_ONLY,
            baseHp = 980,
            baseDamage = 115,
            attackSpeedSec = 1.5f,
            speedUnitsPerSec = 1.15f,
            rangeUnits = 1.2f,
            clashArchetypeRu = "Гигант (Giant)",
            clashArchetypeIt = "Gigante",
            roleTag = "Тяжелый осадный танк",
            description = "Бронированный бурильщик. Игнорирует жалобы жильцов и сносит вражеские муфты и башни.",
            descriptionIt = "Demolitore corazzato. Ignora le proteste del condominio e distrugge direttamente cabine e torri nemiche.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.DRONE_MINI,
            name = "Дрон Mini 4K",
            nameIt = "Drone Mini 4K",
            shortName = "Drone 4K",
            costDbm = 3,
            rarity = CardRarity.COMMON,
            type = CardType.TROOP,
            targetRule = TargetRule.AIR_AND_GROUND,
            isFlying = true,
            baseHp = 210,
            baseDamage = 58,
            attackSpeedSec = 1.1f,
            speedUnitsPerSec = 2.4f,
            rangeUnits = 3.6f,
            clashArchetypeRu = "Летучая машина",
            clashArchetypeIt = "Macchina Volante",
            roleTag = "Воздушная разведка",
            description = "Летит над траншеей с лазером. Снимает нарушения ТБ и тут же их ликвидирует.",
            descriptionIt = "Vola sopra lo scavo con laser integrato. Riprende gli incidenti di cantiere in 4K mentre spara.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.DEAD_END_CLOSURE,
            name = "Муфта-тупик",
            nameIt = "Muffola Cieca",
            shortName = "Муфта",
            costDbm = 4,
            rarity = CardRarity.COMMON,
            type = CardType.BUILDING,
            targetRule = TargetRule.AIR_AND_GROUND,
            baseHp = 480,
            baseDamage = 56,
            attackSpeedSec = 0.9f,
            speedUnitsPerSec = 0f,
            rangeUnits = 5.6f,
            lifetimeSec = 30f,
            clashArchetypeRu = "Тесла (Tesla)",
            clashArchetypeIt = "Torre Tesla",
            roleTag = "Защитный узел",
            description = "Укрепленная муфта на 30 сек. Бьет лазером по любому подрядчику без пропуска.",
            descriptionIt = "Giunto fortificato per 30s. Spara fasci laser su qualunque subappaltatore non autorizzato.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.OTDR_PULSE,
            name = "Импульс OTDR",
            nameIt = "Impulso OTDR",
            shortName = "OTDR",
            costDbm = 4,
            rarity = CardRarity.RARE,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 235,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 2.9f,
            splashRadius = 2.9f,
            knockbackUnits = 1.6f,
            clashArchetypeRu = "Огненный шар",
            clashArchetypeIt = "Sfera Infuocata",
            roleTag = "Мощный разряд",
            description = "Рефлектометр в режиме перегрузки: сжигает все живое в радиусе и отбрасывает обломки.",
            descriptionIt = "Riflettometro in sovraccarico: incenerisce l'area e scaraventa via tutto quello che respira.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.ATTENUATION_SPELL,
            name = "Затухание -30 dB",
            nameIt = "Attenuazione -30 dB",
            shortName = "-30 dB",
            costDbm = 2,
            rarity = CardRarity.COMMON,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 84,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 2.3f,
            splashRadius = 2.3f,
            stunDurationSec = 0.7f,
            clashArchetypeRu = "Разряд (Zap)",
            clashArchetypeIt = "Scarica (Zap)",
            roleTag = "Стан и сброс цели",
            description = "Резкая потеря сигнала: враги впадают в ступор на 0.7 сек, как абонент без роутера.",
            descriptionIt = "Perdita totale di segnale: stordisce i nemici per 0.7s come un cliente senza Wi-Fi.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.COIL_192,
            name = "Катушка 192 FO",
            nameIt = "Bobina 192 FO",
            shortName = "Катушка",
            costDbm = 6,
            rarity = CardRarity.EPIC,
            type = CardType.TROOP,
            targetRule = TargetRule.GROUND,
            baseHp = 820,
            baseDamage = 112,
            attackSpeedSec = 1.45f,
            speedUnitsPerSec = 1.35f,
            rangeUnits = 1.4f,
            splashRadius = 1.85f,
            clashArchetypeRu = "Вышибала (Bowler)",
            clashArchetypeIt = "Bocciatore",
            roleTag = "Сплеш-таран",
            description = "Двухтонная катушка, сорвавшаяся с домкрата. Раскатывает бригады в тонкий блин.",
            descriptionIt = "Bobina da due tonnellate senza freni. Appiattisce intere squadre di cantiere in un attimo.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.STRIPPER_NINJA,
            name = "Стриппер-ниндзя",
            nameIt = "Ninja Spelafili",
            shortName = "Ниндзя",
            costDbm = 3,
            rarity = CardRarity.EPIC,
            type = CardType.TROOP,
            targetRule = TargetRule.GROUND,
            baseHp = 295,
            baseDamage = 128,
            attackSpeedSec = 0.8f,
            speedUnitsPerSec = 3.1f,
            rangeUnits = 1.1f,
            chargeMultiplier = 1.5f,
            clashArchetypeRu = "Мини-П.Е.К.К.А / Бандитка",
            clashArchetypeIt = "Mini P.E.K.K.A / Fuorilegge",
            roleTag = "Критический дуэлянт",
            description = "Срезает изоляцию и сухожилия одним движением стриппера. Критический удар гарантирован.",
            descriptionIt = "Taglia guaine e tendini con un colpo di spelafili. Colpo critico letale al primo contatto.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.GENERATOR_220V,
            name = "Генератор 220В",
            nameIt = "Generatore 220V",
            shortName = "220V",
            costDbm = 5,
            rarity = CardRarity.RARE,
            type = CardType.BUILDING,
            targetRule = TargetRule.BUILDINGS_ONLY,
            baseHp = 410,
            baseDamage = 0,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 0f,
            lifetimeSec = 40f,
            dbmBoostFactor = 0.35f,
            clashArchetypeRu = "Сборщик эликсира",
            clashArchetypeIt = "Estrattore di Elisir",
            linkedHero = BrigadierId.TONY,
            roleTag = "Ускоритель dBm",
            description = "Дымящий бензогенератор на 40 сек. Ускоряет приток dBm на +35%, пока не взорвется.",
            descriptionIt = "Generatore a benzina fumante per 40s. Aumenta l'energia dBm del +35% a rischio esplosione.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.DUCATO_VAN,
            name = "Фургон Ducato",
            nameIt = "Furgone Ducato",
            shortName = "Ducato",
            costDbm = 7,
            rarity = CardRarity.LEGENDARY,
            type = CardType.TROOP,
            targetRule = TargetRule.BUILDINGS_ONLY,
            baseHp = 940,
            baseDamage = 145,
            attackSpeedSec = 1.5f,
            speedUnitsPerSec = 2.4f,
            rangeUnits = 1.4f,
            chargeMultiplier = 2.1f,
            deathSpawnId = CardId.SUMITOMO_WELDER,
            deathSpawnCount = 2,
            clashArchetypeRu = "Боевой таран (Battle Ram)",
            clashArchetypeIt = "Ariete da Battaglia",
            roleTag = "Таран + десант",
            description = "Белый Ducato без тормозов! Таранит замки подрядчиков и выбрасывает 2 злых сварщиков.",
            descriptionIt = "Furgone bianco senza freni! Sfonda le torri nemiche e scarica 2 giuntisti inferociti.",
            isBiological = false
        ),
        // --- 12 NEW CLASH ROYALE TROOP CARDS & HERO CHAMPIONS ADAPTED TO FTTH ---
        CardDefinition(
            id = CardId.ARCHER_LASER,
            name = "Оптик-снайперы x2",
            nameIt = "Tiratori VFL x2",
            shortName = "VFL x2",
            costDbm = 3,
            rarity = CardRarity.COMMON,
            type = CardType.TROOP,
            targetRule = TargetRule.AIR_AND_GROUND,
            baseHp = 135,
            baseDamage = 48,
            attackSpeedSec = 0.85f,
            speedUnitsPerSec = 2.2f,
            rangeUnits = 4.9f,
            spawnCount = 2,
            clashArchetypeRu = "Лучницы (Archers)",
            clashArchetypeIt = "Arcieri",
            roleTag = "Парный дальний бой",
            description = "Два техника с боевыми указками VFL: светят в глаза дронам и руководству с безопасной дистанции.",
            descriptionIt = "Due tecnici con penne laser VFL: accecano droni e ispettori a distanza di sicurezza.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.SHOVEL_KNIGHT,
            name = "Землекоп с лопатой",
            nameIt = "Palista di Trincea",
            shortName = "Землекоп",
            costDbm = 3,
            rarity = CardRarity.COMMON,
            type = CardType.TROOP,
            targetRule = TargetRule.GROUND,
            baseHp = 480,
            baseDamage = 76,
            attackSpeedSec = 1.0f,
            speedUnitsPerSec = 2.0f,
            rangeUnits = 1.15f,
            clashArchetypeRu = "Рыцарь (Knight)",
            clashArchetypeIt = "Cavaliere",
            roleTag = "Надёжный боец передовой",
            description = "Бронежилет из старой каски и заточенная лопата. Перерубает и чужой кабель, и премиальный фонд.",
            descriptionIt = "Elmetto d'acciaio e vanga affilata: trancia cavi elettrici e budget con la stessa freddezza.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.CABLE_SWARM,
            name = "Толпа стажёров x6",
            nameIt = "Orda Stagisti x6",
            shortName = "Толпа x6",
            costDbm = 3,
            rarity = CardRarity.EPIC,
            type = CardType.TROOP,
            targetRule = TargetRule.GROUND,
            baseHp = 52,
            baseDamage = 32,
            attackSpeedSec = 0.75f,
            speedUnitsPerSec = 2.95f,
            rangeUnits = 1.0f,
            spawnCount = 6,
            clashArchetypeRu = "Армия скелетов (Skarmy)",
            clashArchetypeIt = "Orda di Scheletri",
            roleTag = "Массовый зерг-раш",
            description = "6 стажёров за миску доширака и строчку в резюме. Разберут любой экскаватор за секунды, пока не прилетит сплэш.",
            descriptionIt = "6 stagisti pagati in esperienza e caffè bruciato. Smontano qualunque furgone finché non arriva un OTDR.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.AIR_DRONES_PACK,
            name = "Рой коптеров x3",
            nameIt = "Sciame Droni x3",
            shortName = "Рой x3",
            costDbm = 3,
            rarity = CardRarity.COMMON,
            type = CardType.TROOP,
            targetRule = TargetRule.AIR_AND_GROUND,
            isFlying = true,
            baseHp = 110,
            baseDamage = 44,
            attackSpeedSec = 0.9f,
            speedUnitsPerSec = 2.85f,
            rangeUnits = 2.2f,
            spawnCount = 3,
            clashArchetypeRu = "Миньоны (Minions)",
            clashArchetypeIt = "Sgherri",
            roleTag = "Воздушная стая",
            description = "Тройка быстрых дронов с Алиэкспресс без сертификации. Безнаказанно пилят танки сверху.",
            descriptionIt = "Tre droni cinesi fuori norma: segano i carri pesanti dall'alto ignorando qualsiasi regolamento.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.VALKYRIE_SAW,
            name = "Болгарка 360°",
            nameIt = "Flessibile 360°",
            shortName = "Болгарка",
            costDbm = 4,
            rarity = CardRarity.RARE,
            type = CardType.TROOP,
            targetRule = TargetRule.GROUND,
            baseHp = 560,
            baseDamage = 94,
            attackSpeedSec = 1.2f,
            speedUnitsPerSec = 2.0f,
            rangeUnits = 1.35f,
            splashRadius = 2.05f,
            clashArchetypeRu = "Валькирия (Valkyrie)",
            clashArchetypeIt = "Valchiria",
            roleTag = "Круговой сплеш 360°",
            description = "Суровый монтажник с болгаркой без защитного кожуха. Круговым вихрем выпиливает толпы стажёров.",
            descriptionIt = "Operaio con smerigliatrice senza carter: falcia qualsiasi orda a 360 gradi in una pioggia di scintille.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.MUSKETEER_OTDR,
            name = "Герой Елена (OTDR)",
            nameIt = "Eroina Elena (OTDR)",
            shortName = "Елена",
            costDbm = 4,
            rarity = CardRarity.RARE,
            type = CardType.TROOP,
            targetRule = TargetRule.AIR_AND_GROUND,
            baseHp = 310,
            baseDamage = 104,
            attackSpeedSec = 0.95f,
            speedUnitsPerSec = 1.95f,
            rangeUnits = 5.8f,
            clashArchetypeRu = "Мушкетёр (Musketeer)",
            clashArchetypeIt = "Moschettiere",
            linkedHero = BrigadierId.ELENA,
            roleTag = "Герой-дальнобойщик",
            description = "Сама Елена с боевым рефлектометром! Снимает дронов и вражеских сварщиков ещё на подходе к мосту.",
            descriptionIt = "Elena in persona col suo OTDR d'assalto! Abbatte droni e giuntisti prima ancora che tocchino il ponte.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.PNEUMATIC_PRINCE,
            name = "Герой Марко (Таран)",
            nameIt = "Eroe Marco (Principe)",
            shortName = "Марко",
            costDbm = 5,
            rarity = CardRarity.EPIC,
            type = CardType.TROOP,
            targetRule = TargetRule.GROUND,
            baseHp = 580,
            baseDamage = 126,
            attackSpeedSec = 1.2f,
            speedUnitsPerSec = 2.75f,
            rangeUnits = 1.55f,
            chargeMultiplier = 2.0f,
            clashArchetypeRu = "Принц (Prince)",
            clashArchetypeIt = "Principe",
            linkedHero = BrigadierId.MARCO,
            roleTag = "Герой-копейщик x2",
            description = "Бригадир Марко мчится на тележке с копьём заземления. Первый таран наносит двойной смертельный урон!",
            descriptionIt = "Marco sfreccia sul carrello con la lancia di rame! La carica iniziale infligge danno x2 devastante!",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.FOREMAN_WITCH,
            name = "Герой Джузеппе (Призыв)",
            nameIt = "Eroe Giuseppe (Evocatore)",
            shortName = "Джузеппе",
            costDbm = 5,
            rarity = CardRarity.EPIC,
            type = CardType.TROOP,
            targetRule = TargetRule.AIR_AND_GROUND,
            baseHp = 295,
            baseDamage = 58,
            attackSpeedSec = 1.0f,
            speedUnitsPerSec = 1.75f,
            rangeUnits = 4.9f,
            splashRadius = 1.0f,
            periodicSpawnId = CardId.UZK_CREW,
            periodicSpawnIntervalSec = 6.5f,
            clashArchetypeRu = "Ведьма (Witch)",
            clashArchetypeIt = "Strega",
            linkedHero = BrigadierId.GIUSEPPE,
            roleTag = "Герой-призыватель",
            description = "Шеф Джузеппе бьет по площади и каждые 6.5 сек вызывает новых стажёров с УЗК прямо в бой.",
            descriptionIt = "Capo Giuseppe colpisce ad area e ogni 6.5s richiama nuovi stagisti con sonda in prima linea.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.LASER_DRAGON,
            name = "Тепловизор-Дракон",
            nameIt = "Termo-Drago Drone",
            shortName = "Дракон",
            costDbm = 4,
            rarity = CardRarity.EPIC,
            type = CardType.TROOP,
            targetRule = TargetRule.AIR_AND_GROUND,
            isFlying = true,
            baseHp = 485,
            baseDamage = 82,
            attackSpeedSec = 1.25f,
            speedUnitsPerSec = 2.25f,
            rangeUnits = 3.5f,
            splashRadius = 1.65f,
            clashArchetypeRu = "Дракончик (Baby Dragon)",
            clashArchetypeIt = "Cucciolo di Drago",
            roleTag = "Летающий сплеш-танк",
            description = "Бронированный гексакоптер с плазменным резаком. Поджаривает рои врагов с воздуха, игнорируя траншею.",
            descriptionIt = "Esacottero corazzato con torcia al plasma: incenerisce sciami nemici dal cielo senza badare allo scavo.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.SHIELD_NIKO,
            name = "Герой Нико (Щит FTTH)",
            nameIt = "Eroe Niko (Scudo FTTH)",
            shortName = "Нико",
            costDbm = 4,
            rarity = CardRarity.LEGENDARY,
            type = CardType.TROOP,
            targetRule = TargetRule.GROUND,
            baseHp = 490,
            baseDamage = 104,
            attackSpeedSec = 1.05f,
            speedUnitsPerSec = 2.35f,
            rangeUnits = 1.25f,
            stunDurationSec = 0.35f,
            chargeMultiplier = 1.45f,
            baseShieldHp = 240,
            clashArchetypeRu = "Чемпион Золотой Рыцарь",
            clashArchetypeIt = "Campione Cavaliere d'Oro",
            linkedHero = BrigadierId.NIKO,
            roleTag = "Чемпион с щитом",
            description = "Мастер Нико со щитом 240 HP! Врывается в строй, поглощает первые выстрелы и оглушает врагов.",
            descriptionIt = "Mastro Niko con scudo dielettrico da 240 HP! Assorbe il primo fuoco e sfonda le difese.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.SNIPER_VIKTOR,
            name = "Герой Виктор (Снайпер)",
            nameIt = "Eroe Viktor (Cecchino)",
            shortName = "Виктор",
            costDbm = 5,
            rarity = CardRarity.LEGENDARY,
            type = CardType.TROOP,
            targetRule = TargetRule.AIR_AND_GROUND,
            baseHp = 285,
            baseDamage = 66,
            attackSpeedSec = 0.48f,
            speedUnitsPerSec = 2.15f,
            rangeUnits = 6.2f,
            clashArchetypeRu = "Чемпион Королева лучниц",
            clashArchetypeIt = "Campione Regina degli Arcieri",
            linkedHero = BrigadierId.VIKTOR,
            roleTag = "Чемпион-пулемётчик",
            description = "Профи Виктор с лазерным визором строчит с предельной скоростью и перестреливает даже башни.",
            descriptionIt = "Pro Viktor col visore ottico spara raffiche laser supersoniche da oltre 6 metri di gittata.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.EXCAVATOR_GOLEM,
            name = "Экскаватор JCB (Голем)",
            nameIt = "Escavatore JCB (Golem)",
            shortName = "JCB Голем",
            costDbm = 8,
            rarity = CardRarity.LEGENDARY,
            type = CardType.TROOP,
            targetRule = TargetRule.BUILDINGS_ONLY,
            baseHp = 1680,
            baseDamage = 175,
            attackSpeedSec = 2.0f,
            speedUnitsPerSec = 0.92f,
            rangeUnits = 1.45f,
            deathSpawnId = CardId.SHOVEL_KNIGHT,
            deathSpawnCount = 2,
            deathExplosionDamage = 185,
            deathExplosionRadius = 2.7f,
            clashArchetypeRu = "Голем (Golem)",
            clashArchetypeIt = "Golem",
            linkedHero = BrigadierId.ALEX,
            roleTag = "Супер-танк + взрыв",
            description = "Тяжёлый экскаватор JCB: давит башни, взрывает всё вокруг при поломке и высаживает 2 землекопов!",
            descriptionIt = "Mostro giallo JCB: distrugge le torri, esplode al crollo spazzando la trincea e lancia 2 palisti!",
            isBiological = false
        ),
        // --- 8 NEW CLASH ROYALE SPELL CARDS ADAPTED TO FTTH ---
        CardDefinition(
            id = CardId.NAIL_VOLLEY_ARROWS,
            name = "Залп дюбелей",
            nameIt = "Pioggia di Tasselli",
            shortName = "Дюбели",
            costDbm = 3,
            rarity = CardRarity.COMMON,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 148,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 3.9f,
            splashRadius = 3.9f,
            clashArchetypeRu = "Стрелы (Arrows)",
            clashArchetypeIt = "Frecce (Arrows)",
            roleTag = "Широкий залп по рою",
            description = "Пневмопистолет засыпает огромный радиус стальными дюбелями: сбривает дронов и толпу стажёров за секунду.",
            descriptionIt = "Sparachiodi a raffica su un'area enorme: spazza via droni e orde di stagisti all'istante.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.NITROGEN_FREEZE,
            name = "Жидкий азот",
            nameIt = "Azoto Liquido",
            shortName = "Азот",
            costDbm = 4,
            rarity = CardRarity.EPIC,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 65,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 3.0f,
            splashRadius = 3.0f,
            stunDurationSec = 3.6f,
            lifetimeSec = 3.6f,
            clashArchetypeRu = "Заморозка (Freeze)",
            clashArchetypeIt = "Congelamento (Freeze)",
            roleTag = "Заморозка башен и войск",
            description = "Прорыв крио-бака: превращает врагов и башни ROE в ледяные глыбы на 3.6 сек. Охрана даже моргнуть не успеет!",
            descriptionIt = "Perdita criogenica: congela nemici e torri ROE per 3.6s! La sicurezza resta di ghiaccio.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.ESPRESSO_RAGE,
            name = "Двойной эспрессо",
            nameIt = "Doppio Espresso",
            shortName = "Эспрессо",
            costDbm = 2,
            rarity = CardRarity.EPIC,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 72,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 3.2f,
            splashRadius = 3.2f,
            lifetimeSec = 5.5f,
            clashArchetypeRu = "Ярость (Rage)",
            clashArchetypeIt = "Furia (Rage)",
            roleTag = "Ускорение +45% атаки",
            description = "Смертельная доза итальянского кофе: ускоряет бег и сварку ваших бойцов на 45%, пока сердце не выскочит!",
            descriptionIt = "Dose letale di caffè italiano: accelera movimento e attacchi del +45% finché reggono le coronarie!",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.CABLE_DRUM_LOG,
            name = "Катушка-Бревно",
            nameIt = "Rullo Inarrestabile",
            shortName = "Бревно",
            costDbm = 2,
            rarity = CardRarity.LEGENDARY,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 132,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 4.6f,
            rangeUnits = 1.9f,
            splashRadius = 1.9f,
            knockbackUnits = 2.1f,
            lifetimeSec = 2.3f,
            clashArchetypeRu = "Бревно (The Log)",
            clashArchetypeIt = "Il Tronco (The Log)",
            roleTag = "Волна отбрасывания",
            description = "Тяжёлый кабельный барабан катится вперёд по линии, сбивая с ног и отбрасывая любую наземную бригаду.",
            descriptionIt = "Pesante bobina di legno che rotola lungo la corsia travolgendo e respingendo ogni truppa a terra.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.EPOXY_POISON,
            name = "Токсичная эпоксидка",
            nameIt = "Resina Tossica",
            shortName = "Эпоксидка",
            costDbm = 4,
            rarity = CardRarity.EPIC,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 260,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 3.3f,
            splashRadius = 3.3f,
            lifetimeSec = 6.0f,
            clashArchetypeRu = "Яд (Poison)",
            clashArchetypeIt = "Veleno (Poison)",
            roleTag = "Урон по области 6 сек",
            description = "Разлитая без вентиляции смола: 6 секунд душит врагов, замедляет шаг и плавит респираторы.",
            descriptionIt = "Resina tossica senza mascherina: avvelena e rallenta i nemici nell'area per 6 secondi.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.VACUUM_TORNADO,
            name = "Вихрь УЗК-турбины",
            nameIt = "Tornado Aspiratore",
            shortName = "Торнадо",
            costDbm = 3,
            rarity = CardRarity.EPIC,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 96,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 3.8f,
            splashRadius = 3.8f,
            lifetimeSec = 1.4f,
            clashArchetypeRu = "Торнадо (Tornado)",
            clashArchetypeIt = "Tornado",
            roleTag = "Стягивание в центр",
            description = "Промышленный компрессор засасывает всех подрядчиков в одну кучу прямо под удар вашей башни или OTDR!",
            descriptionIt = "Compressore industriale che risucchia tutti i nemici al centro sotto il tiro delle tue torri!",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.ARC_LIGHTNING,
            name = "Пробой 10 кВ",
            nameIt = "Fulmine 10 kV",
            shortName = "10 кВ",
            costDbm = 6,
            rarity = CardRarity.EPIC,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 410,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 3.5f,
            splashRadius = 3.5f,
            stunDurationSec = 0.65f,
            clashArchetypeRu = "Молния (Lightning)",
            clashArchetypeIt = "Fulmine (Lightning)",
            roleTag = "Удар по 3 самым жирным",
            description = "Обрыв ЛЭП на объект: 3 мощнейших разряда бьют в 3 самые прочные цели в радиусе. Прощай, гарантия!",
            descriptionIt = "Cavo ad alta tensione spezzato: 3 scariche devastanti colpiscono i 3 bersagli più robusti!",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.TRENCH_GRAVEYARD,
            name = "Кладбище стажёров",
            nameIt = "Cimitero Stagisti",
            shortName = "Кладбище",
            costDbm = 5,
            rarity = CardRarity.LEGENDARY,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 0,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 3.6f,
            splashRadius = 3.6f,
            lifetimeSec = 7.5f,
            periodicSpawnId = CardId.UZK_CREW,
            periodicSpawnIntervalSec = 0.72f,
            clashArchetypeRu = "Кладбище (Graveyard)",
            clashArchetypeIt = "Cimitero (Graveyard)",
            roleTag = "Осадный призыв в точке",
            description = "Сверхурочный вызов в любой точке арены! Из-под земли 7.5 сек вылезают стажёры с УЗК прямо у вражеской башни.",
            descriptionIt = "Straordinari notturni ovunque nell'arena: per 7.5s spuntano stagisti dal sottosuolo!",
            isBiological = false
        ),
        // --- 8 MORE CLASH ROYALE TROOPS & BUILDINGS ---
        CardDefinition(
            id = CardId.MEGA_EXCAVATOR,
            name = "Мега-бульдозер CAT",
            nameIt = "Mega Ruspa CAT",
            shortName = "CAT 7т",
            costDbm = 7,
            rarity = CardRarity.LEGENDARY,
            type = CardType.TROOP,
            targetRule = TargetRule.GROUND,
            canJumpTrench = true,
            baseHp = 1480,
            baseDamage = 132,
            attackSpeedSec = 1.5f,
            speedUnitsPerSec = 1.65f,
            rangeUnits = 1.45f,
            splashRadius = 2.25f,
            knockbackUnits = 1.4f,
            chargeMultiplier = 1.9f,
            clashArchetypeRu = "Мегарыцарь (Mega Knight)",
            clashArchetypeIt = "Gran Cavaliere",
            roleTag = "Прыгающий мега-танк",
            description = "Прыгает прямо через траншею и с грохотом приземляется на врагов (2.25 сплеш)! Кошмар любого прораба.",
            descriptionIt = "Salta lo scavo e schianta i nemici all'atterraggio con danno ad area devastante!",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.SPARKY_GEN,
            name = "Трансформатор 10кВ",
            nameIt = "Trasformatore 10kV",
            shortName = "10кВ Спарки",
            costDbm = 6,
            rarity = CardRarity.LEGENDARY,
            type = CardType.TROOP,
            targetRule = TargetRule.GROUND,
            baseHp = 710,
            baseDamage = 410,
            attackSpeedSec = 3.2f,
            speedUnitsPerSec = 1.15f,
            rangeUnits = 4.5f,
            splashRadius = 2.0f,
            stunDurationSec = 0.4f,
            clashArchetypeRu = "Спарки (Sparky)",
            clashArchetypeIt = "Scintilla (Sparky)",
            roleTag = "Ядерный электрозалп",
            description = "Перегруженная катушка Тесла на колёсах: заряжается 3.2 сек и аннигилирует целую колонну одним выстрелом!",
            descriptionIt = "Carrello ad alta tensione: carica 3.2s e vaporizza un'intera colonna nemica in un colpo solo!",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.FIRECRACKER_FLARE,
            name = "Сигнальщик-пиротехник",
            nameIt = "Pirotecnico Fibra",
            shortName = "Пиротехник",
            costDbm = 3,
            rarity = CardRarity.COMMON,
            type = CardType.TROOP,
            targetRule = TargetRule.AIR_AND_GROUND,
            baseHp = 150,
            baseDamage = 74,
            attackSpeedSec = 1.55f,
            speedUnitsPerSec = 2.35f,
            rangeUnits = 5.4f,
            splashRadius = 1.85f,
            clashArchetypeRu = "Огненная лучница",
            clashArchetypeIt = "Pirotecnica (Firecracker)",
            roleTag = "Дальний шрапнель-сплеш",
            description = "Стреляет трассирующим зарядом для фальшфейера, задевая и цели позади, и дроны сверху.",
            descriptionIt = "Spara razzi di segnalazione con schegge ad area che colpiscono terra e aria.",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.MINER_MOLE,
            name = "Крот ГНБ (Туннель)",
            nameIt = "Talpa Perforatrice",
            shortName = "Крот ГНБ",
            costDbm = 3,
            rarity = CardRarity.LEGENDARY,
            type = CardType.TROOP,
            targetRule = TargetRule.GROUND,
            canDeployAnywhere = true,
            baseHp = 610,
            baseDamage = 78,
            attackSpeedSec = 1.05f,
            speedUnitsPerSec = 2.4f,
            rangeUnits = 1.15f,
            clashArchetypeRu = "Шахтёр (Miner)",
            clashArchetypeIt = "Minatore (Miner)",
            roleTag = "Десант в любую точку",
            description = "Буровая установка ГНБ вылезает в ЛЮБОЙ точке арены — прямо под носом у вражеской башни ARLO!",
            descriptionIt = "Trivella sotterranea che sbuca OVUNQUE nell'arena, persino sotto la torre ARLO nemica!",
            isBiological = true
        ),
        CardDefinition(
            id = CardId.INFERNO_LASER_TOWER,
            name = "Вышка «Гиперлазер»",
            nameIt = "Torre Laser Inferno",
            shortName = "Гиперлазер",
            costDbm = 5,
            rarity = CardRarity.RARE,
            type = CardType.BUILDING,
            targetRule = TargetRule.AIR_AND_GROUND,
            baseHp = 780,
            baseDamage = 112,
            attackSpeedSec = 0.65f,
            speedUnitsPerSec = 0f,
            rangeUnits = 5.9f,
            lifetimeSec = 35f,
            clashArchetypeRu = "Адская башня (Inferno)",
            clashArchetypeIt = "Torre Infernale",
            roleTag = "Анти-танк башня",
            description = "Промышленный СО2-лазер 35 сек: за секунды прожигает броню Экскаваторов и Фургонов Ducato.",
            descriptionIt = "Laser industriale da 35s: scioglie in pochi istanti qualsiasi Escavatore o Furgone!",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.BARRACKS_DEPOT,
            name = "Бытовка субподряда",
            nameIt = "Baracca Cantiere",
            shortName = "Бытовка",
            costDbm = 5,
            rarity = CardRarity.RARE,
            type = CardType.BUILDING,
            targetRule = TargetRule.GROUND,
            baseHp = 650,
            baseDamage = 0,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 0f,
            lifetimeSec = 40f,
            periodicSpawnId = CardId.UZK_CREW,
            periodicSpawnIntervalSec = 7.2f,
            clashArchetypeRu = "Хижина гоблинов",
            clashArchetypeIt = "Capanna dei Goblin",
            roleTag = "Генератор отрядов",
            description = "Тесный вагончик без кондиционера: каждые 7 сек оттуда выбегают свежие стажёры с УЗК.",
            descriptionIt = "Container rovente di cantiere: ogni 7s sforna nuovi stagisti disperati!",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.BALLOON_ZEPPELIN,
            name = "Дирижабль Wi-Fi",
            nameIt = "Dirigibile Ripetitore",
            shortName = "Дирижабль",
            costDbm = 5,
            rarity = CardRarity.EPIC,
            type = CardType.TROOP,
            targetRule = TargetRule.BUILDINGS_ONLY,
            isFlying = true,
            baseHp = 790,
            baseDamage = 295,
            attackSpeedSec = 2.4f,
            speedUnitsPerSec = 1.65f,
            rangeUnits = 1.3f,
            deathExplosionDamage = 190,
            deathExplosionRadius = 2.6f,
            clashArchetypeRu = "Шар (Balloon)",
            clashArchetypeIt = "Mongolfiera",
            roleTag = "Воздушный бомбардир",
            description = "Летит прямо к башням ROE и сбрасывает 200-кг антенны! При падении взрывает всех внизу.",
            descriptionIt = "Vola dritto sulle torri sganciando antenne da 200 kg! Esplode in caduta.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.ELECTRO_WIZARD_TECH,
            name = "Электрик 380В",
            nameIt = "Elettricista 380V",
            shortName = "Электрик",
            costDbm = 4,
            rarity = CardRarity.LEGENDARY,
            type = CardType.TROOP,
            targetRule = TargetRule.AIR_AND_GROUND,
            baseHp = 335,
            baseDamage = 86,
            attackSpeedSec = 1.15f,
            speedUnitsPerSec = 2.25f,
            rangeUnits = 4.6f,
            splashRadius = 1.55f,
            stunDurationSec = 0.55f,
            clashArchetypeRu = "Электромаг (E-Wiz)",
            clashArchetypeIt = "Stregone Elettrico",
            linkedHero = BrigadierId.TONY,
            roleTag = "Стан при выходе и выстреле",
            description = "Работает под напряжением без перчаток! При выходе бьёт разрядом вокруг и оглушает врагов каждым выстрелом.",
            descriptionIt = "Lavora sotto tensione senza guanti! Scarica all'arrivo e stordisce a ogni colpo.",
            isBiological = true
        ),
        // --- 8 MORE CLASH ROYALE SPELL CARDS (18 SPELLS TOTAL!) ---
        CardDefinition(
            id = CardId.ROCKET_SPLICE,
            name = "Ракета «Магистраль»",
            nameIt = "Razzo Dorsale",
            shortName = "Ракета",
            costDbm = 6,
            rarity = CardRarity.RARE,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 510,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 2.1f,
            splashRadius = 2.1f,
            knockbackUnits = 2.4f,
            clashArchetypeRu = "Ракета (Rocket)",
            clashArchetypeIt = "Razzo (Rocket)",
            roleTag = "Уничтожение башен",
            description = "Запуск тяжелого реактивного снаряда прямо в узел конкурента. Сносит пол-башни и испаряет охрану!",
            descriptionIt = "Missile balistico sul nodo avversario: polverizza torri e scorta in un secondo!",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.CLONE_SPLITTER,
            name = "Сплиттер-Клон 1:2",
            nameIt = "Splitter Clone 1:2",
            shortName = "Клон 1:2",
            costDbm = 3,
            rarity = CardRarity.EPIC,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 0,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 3.1f,
            splashRadius = 3.1f,
            clashArchetypeRu = "Клон (Clone)",
            clashArchetypeIt = "Specchio Clone",
            roleTag = "Дублирует вашу армию",
            description = "Оптический разветвитель клонирует ВСЕХ ваших юнитов в зоне! Клоны хрупкие, но со щитом 120 HP и полным уроном.",
            descriptionIt = "Duplica TUTTE le tue truppe nell'area! I cloni hanno scudo da 120 HP e danno pieno!",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.MIRROR_PATCH,
            name = "Зеркало Патч-Корд",
            nameIt = "Patch Cord Specchio",
            shortName = "Зеркало",
            costDbm = 3,
            rarity = CardRarity.EPIC,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 0,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 2.0f,
            splashRadius = 2.0f,
            clashArchetypeRu = "Зеркало (Mirror)",
            clashArchetypeIt = "Specchio (Mirror)",
            roleTag = "Повтор +2 уровня",
            description = "Мгновенно повторяет вашу предыдущую сыгранную карту с усилением +2 уровня прямо в указанной точке!",
            descriptionIt = "Duplica la tua ultima carta giocata potenziata di +2 livelli nel punto scelto!",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.BARREL_GOBLINS,
            name = "Бочка со стажёрами",
            nameIt = "Barile di Stagisti",
            shortName = "Бочка x3",
            costDbm = 3,
            rarity = CardRarity.EPIC,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            canDeployAnywhere = true,
            baseHp = 0,
            baseDamage = 64,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 1.9f,
            splashRadius = 1.9f,
            spawnCount = 3,
            clashArchetypeRu = "Бочка с гоблинами",
            clashArchetypeIt = "Barile Goblin",
            roleTag = "Десант в тыл к башне",
            description = "Швыряет стальную бочку в ЛЮБУЮ точку арены, нанося урон при ударе и высаживая 3 злых стажёров!",
            descriptionIt = "Lancia un barile OVUNQUE nell'arena liberando 3 stagisti direttamente sulle torri!",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.SNOWBALL_FOAM,
            name = "Монтажная пена",
            nameIt = "Schiuma Espansa",
            shortName = "Пена",
            costDbm = 2,
            rarity = CardRarity.COMMON,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 88,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 2.9f,
            splashRadius = 2.9f,
            knockbackUnits = 1.9f,
            stunDurationSec = 0.5f,
            clashArchetypeRu = "Гигантский снежок",
            clashArchetypeIt = "Palla di Neve Gigante",
            roleTag = "Отброс и замедление",
            description = "Взрыв баллона с пеной: раскидывает мелких врагов и замедляет уцелевших липким клеем.",
            descriptionIt = "Esplosione di schiuma poliuretanica: respinge e incolla i nemici rallentandoli.",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.EARTHQUAKE_TRENCH,
            name = "Виброплита 900 Гц",
            nameIt = "Piastra Vibrante",
            shortName = "Виброплита",
            costDbm = 3,
            rarity = CardRarity.RARE,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 210,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 3.5f,
            splashRadius = 3.5f,
            lifetimeSec = 3.5f,
            clashArchetypeRu = "Землетрясение (Earthquake)",
            clashArchetypeIt = "Terremoto (Earthquake)",
            roleTag = "Снос зданий x2.5",
            description = "3.5 сек сотрясает грунт: замедляет наземных врагов и наносит усиленный урон вражеским муфтам и башням!",
            descriptionIt = "Scuote il cantiere per 3.5s: rallenta le truppe a terra e distrugge edifici e torri!",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.HEAL_THERMOS,
            name = "Термос со спиртом",
            nameIt = "Thermos Saldatura",
            shortName = "Термос HP",
            costDbm = 2,
            rarity = CardRarity.RARE,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 220,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 3.3f,
            splashRadius = 3.3f,
            lifetimeSec = 3.0f,
            clashArchetypeRu = "Исцеление (Heal)",
            clashArchetypeIt = "Cura (Heal)",
            roleTag = "Лечение вашей бригады",
            description = "Живительный спирт для протирки волокна (и бригады): 3 сек восстанавливает здоровье союзников в зоне!",
            descriptionIt = "Alcol isopropilico multiuso: cura per 3s tutti i tuoi alleati dentro il cerchio!",
            isBiological = false
        ),
        CardDefinition(
            id = CardId.ROYAL_DELIVERY_DROP,
            name = "Паллета Bosch-Express",
            nameIt = "Pallet Espresso",
            shortName = "Паллета",
            costDbm = 3,
            rarity = CardRarity.COMMON,
            type = CardType.SPELL,
            targetRule = TargetRule.AREA,
            baseHp = 0,
            baseDamage = 172,
            attackSpeedSec = 0f,
            speedUnitsPerSec = 0f,
            rangeUnits = 2.8f,
            splashRadius = 2.8f,
            spawnCount = 1,
            clashArchetypeRu = "Королевская почта",
            clashArchetypeIt = "Consegna Reale",
            roleTag = "Сброс груза + Землекоп",
            description = "Тяжелая паллета с оборудованием падает с крана: давит врагов вокруг и высаживает Землекопа с лопатой!",
            descriptionIt = "Pallet da 500 kg scaricato dall'alto: schiaccia i nemici e schiera un Palista!",
            isBiological = false
        )
    ) + ExtendedCardCatalog.cards + listOf(
        CardDefinition(id = CardId.VADIK_THUNDER_RIDER, name = "Вадик — Грозовой всадник", nameIt = "Vadik — Cavaliere del Tuono", shortName = "Thunder Rider", costDbm = 4, rarity = CardRarity.LEGENDARY, type = CardType.TROOP, targetRule = TargetRule.GROUND, baseHp = 620, baseDamage = 130, attackSpeedSec = 0.95f, speedUnitsPerSec = 3.80f, rangeUnits = 1.30f, canJumpTrench = true, chargeMultiplier = 1.8f, stunDurationSec = 0.45f, roleTag = "Thunder Rider", description = "Брюс несёт Вадика в бой. Прыжок через траншею, усиленный первый удар.", descriptionIt = "Vadik cavalca Bruce, salta lo scavo e carica con un primo colpo potente."),
        CardDefinition(id = CardId.ROMA_DEATH_SPLICER, name = "Рома — Повелитель дуги", nameIt = "Roma — Maestro dell'Arco", shortName = "Death Splicer", costDbm = 5, rarity = CardRarity.LEGENDARY, type = CardType.TROOP, targetRule = TargetRule.AIR_AND_GROUND, baseHp = 510, baseDamage = 330, attackSpeedSec = 3.00f, speedUnitsPerSec = 1.65f, rangeUnits = 3.40f, splashRadius = 3.8f, roleTag = "Death Splicer", description = "Останавливается, готовит сварку 1 секунду и уничтожает слабых врагов ударной волной.", descriptionIt = "Si ferma, prepara la giunzione per un secondo e scatena un'onda devastante."),
        CardDefinition(id = CardId.VADIK_CRIMSON_PANDA, name = "Вадик — Алая Панда", nameIt = "Vadik — Panda Cremisi", shortName = "Crimson Panda", costDbm = 5, rarity = CardRarity.LEGENDARY, type = CardType.TROOP, targetRule = TargetRule.BUILDINGS_ONLY, baseHp = 990, baseDamage = 145, attackSpeedSec = 1.10f, speedUnitsPerSec = 2.70f, rangeUnits = 1.40f, chargeMultiplier = 2.0f, deathSpawnId = CardId.VADIK_THUNDER_RIDER, deathSpawnCount = 1, isBiological = false, roleTag = "Crimson Panda", description = "Красный автомобиль с лестницей таранит здания. После разрушения появляется всадник.", descriptionIt = "La Panda rossa con scala assalta gli edifici; alla distruzione libera il cavaliere."),
        CardDefinition(id = CardId.LESHA_PINK_PHANTOM, name = "Лёша — Розовый фантом", nameIt = "Lesha — Fantasma Rosa", shortName = "Pink Phantom", costDbm = 4, rarity = CardRarity.LEGENDARY, type = CardType.TROOP, targetRule = TargetRule.AIR_AND_GROUND, baseHp = 370, baseDamage = 104, attackSpeedSec = 0.85f, speedUnitsPerSec = 1.90f, rangeUnits = 5.40f, deathExplosionDamage = 190, deathExplosionRadius = 2.8f, roleTag = "Pink Phantom", description = "Стреляет розовыми импульсами. При гибели выпускает комичное зелёное облако.", descriptionIt = "Spara impulsi rosa e alla sconfitta rilascia una nube verde comica."),
        CardDefinition(id = CardId.RICK_MORTY, name = "Рик и Морти — Портальный хаос", nameIt = "Rick e Morty — Caos Portale", shortName = "Portal Chaos", costDbm = 7, rarity = CardRarity.LEGENDARY, type = CardType.TROOP, targetRule = TargetRule.AIR_AND_GROUND, baseHp = 820, baseDamage = 205, attackSpeedSec = 1.65f, speedUnitsPerSec = 1.85f, rangeUnits = 4.7f, splashRadius = 1.8f, periodicSpawnId = CardId.BRUCE, periodicSpawnIntervalSec = 9f, deathSpawnId = CardId.BRUCE, deathSpawnCount = 3, roleTag = "Portal Chaos", description = "Дуэт стреляет портальными зарядами по площади. Каждые 9 секунд открывает портал с тремя Брюсами, при гибели призывает ещё троих.", descriptionIt = "Il duo spara cariche ad area. Ogni 9 secondi apre un portale con tre Bruce; alla sconfitta ne evoca altri tre.")
    )

    private val map = allCards.associateBy { it.id }

    fun get(id: CardId): CardDefinition = map.getValue(id)
}

enum class BrigadierId(
    val title: String,
    val titleIt: String,
    val subtitle: String,
    val subtitleIt: String,
    val bonusLabel: String,
    val bonusLabelIt: String,
    val towerHpBonusPct: Int,
    val rarity: CardRarity,
    val superpowerNameRu: String,
    val superpowerNameIt: String,
    val superpowerDescRu: String,
    val superpowerDescIt: String,
    val superpowerPriceEuro: Int,
    val superpowerPriceCrystals: Int
) {
    NIKO(
        title = "Мастер Нико", titleIt = "Mastro Niko",
        subtitle = "Старший инженер FTTH", subtitleIt = "Capo Ingegnere FTTH",
        bonusLabel = "ARLO +8% HP", bonusLabelIt = "ARLO +8% HP",
        towerHpBonusPct = 8, rarity = CardRarity.COMMON,
        superpowerNameRu = "Протокол Авария", superpowerNameIt = "Protocollo Emergenza",
        superpowerDescRu = "Вся команда получает щит +240 HP и сбрасывает -25 dB ударной волной.",
        superpowerDescIt = "Scudo +240 HP a tutte le tue truppe e onda d'urto attorno alle torri.",
        superpowerPriceEuro = 350, superpowerPriceCrystals = 0
    ),
    MARCO(
        title = "Бригадир Марко", titleIt = "Capocantiere Marco",
        subtitle = "Эксперт магистралей", subtitleIt = "Esperto Dorsali",
        bonusLabel = "Лазер +10% урона", bonusLabelIt = "Laser +10% Danno",
        towerHpBonusPct = 4, rarity = CardRarity.RARE,
        superpowerNameRu = "Красный луч VFL", superpowerNameIt = "Raggio VFL Mortale",
        superpowerDescRu = "Прожигает врагов 3 сдвоенными лазерами VFL по всему фронту (340 урона).",
        superpowerDescIt = "Incenerisce il fronte con 3 doppi fasci VFL da 340 danni ciascuno.",
        superpowerPriceEuro = 600, superpowerPriceCrystals = 0
    ),
    GIUSEPPE(
        title = "Шеф Джузеппе", titleIt = "Capo Giuseppe",
        subtitle = "Ветеран оптоволокна", subtitleIt = "Veterano della Fibra",
        bonusLabel = "Старт +1 dBm", bonusLabelIt = "Avvio +1 dBm",
        towerHpBonusPct = 5, rarity = CardRarity.RARE,
        superpowerNameRu = "Откат подрядчику", superpowerNameIt = "Bustarella d'Urto",
        superpowerDescRu = "Мгновенно заливает +4.0 dBm и призывает подмогу УЗК x3.",
        superpowerDescIt = "Ricarica subito +4.0 dBm e lancia rinforzi Squadra Sonda.",
        superpowerPriceEuro = 750, superpowerPriceCrystals = 0
    ),
    ELENA(
        title = "Инженер Елена", titleIt = "Ingegnere Elena",
        subtitle = "Королева OTDR", subtitleIt = "Regina dell'OTDR",
        bonusLabel = "OTDR +15% урона", bonusLabelIt = "OTDR +15% Danno",
        towerHpBonusPct = 6, rarity = CardRarity.EPIC,
        superpowerNameRu = "Инквизиция OTDR", superpowerNameIt = "Inquisizione OTDR",
        superpowerDescRu = "Накрывает вражескую половину орбитальным сканером (420 урона + стан 1.4с).",
        superpowerDescIt = "Colpisce la metà nemica con scansione OTDR (420 danni + stordimento 1.4s).",
        superpowerPriceEuro = 0, superpowerPriceCrystals = 25
    ),
    ALEX(
        title = "Капитан Алекс", titleIt = "Capitano Alex",
        subtitle = "Мастер ПНД труб", subtitleIt = "Signore dei Tubi",
        bonusLabel = "ROE +12% HP", bonusLabelIt = "ROE +12% HP",
        towerHpBonusPct = 10, rarity = CardRarity.EPIC,
        superpowerNameRu = "Бетонная заливка", superpowerNameIt = "Colata di Cemento",
        superpowerDescRu = "Чинит ваши башни на +320 HP и ставит защитную Муфту-тупик на базе.",
        superpowerDescIt = "Ripara le tue torri di +320 HP e piazza una Muffola difensiva.",
        superpowerPriceEuro = 950, superpowerPriceCrystals = 0
    ),
    TONY(
        title = "Механик Тони", titleIt = "Meccanico Tony",
        subtitle = "Турбо-монтажник", subtitleIt = "Turbo Tecnico",
        bonusLabel = "Реген +10% dBm", bonusLabelIt = "Rigenerazione +10% dBm",
        towerHpBonusPct = 5, rarity = CardRarity.EPIC,
        superpowerNameRu = "Разряд 380 Вольт", superpowerNameIt = "Scossa 380 Volt",
        superpowerDescRu = "Все юниты ускоряются на 60% и бьют цепной дугой 380В.",
        superpowerDescIt = "Tutte le truppe accelerano del 60% e scaricano fulmini da 380V.",
        superpowerPriceEuro = 0, superpowerPriceCrystals = 30
    ),
    VIKTOR(
        title = "Профи Виктор", titleIt = "Pro Viktor",
        subtitle = "Оптический снайпер", subtitleIt = "Cecchino Ottico",
        bonusLabel = "Дальность башен +1", bonusLabelIt = "Gittata Torri +1",
        towerHpBonusPct = 7, rarity = CardRarity.LEGENDARY,
        superpowerNameRu = "Снайперский срез", superpowerNameIt = "Taglio Cecchino",
        superpowerDescRu = "Критически расстреливает самую жирную цель врага (680 урона + кровь).",
        superpowerDescIt = "Colpo critico chirurgico sul nemico più forte (680 danni + sangue).",
        superpowerPriceEuro = 0, superpowerPriceCrystals = 45
    ),
    BRUCE_PRO(
        title = "Коммандо Брюс", titleIt = "Commando Bruce",
        subtitle = "Легенда арены FTTH", subtitleIt = "Leggenda Arena FTTH",
        bonusLabel = "Скорость Брюса +15%", bonusLabelIt = "Velocità Bruce +15%",
        towerHpBonusPct = 12, rarity = CardRarity.LEGENDARY,
        superpowerNameRu = "Стая Брюсов", superpowerNameIt = "Branco di Bruce",
        superpowerDescRu = "Выпускает 2 боевых Брюсов в бронежилетах прямо в центр фронта!",
        superpowerDescIt = "Libera 2 cani Bruce corazzati direttamente sul fronte con stordimento!",
        superpowerPriceEuro = 0, superpowerPriceCrystals = 60
    );

    fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.IT) titleIt else title
    fun localizedSubtitle(lang: AppLanguage): String = if (lang == AppLanguage.IT) subtitleIt else subtitle
    fun localizedBonus(lang: AppLanguage): String = if (lang == AppLanguage.IT) bonusLabelIt else bonusLabel
    fun localizedPowerName(lang: AppLanguage): String = if (lang == AppLanguage.IT) superpowerNameIt else superpowerNameRu
    fun localizedPowerDesc(lang: AppLanguage): String = if (lang == AppLanguage.IT) superpowerDescIt else superpowerDescRu
}

object HeroSynergyCatalog {
    fun comboTitle(primary: BrigadierId, partner: BrigadierId?, lang: AppLanguage): String {
        if (partner == null) {
            return L10n.t(lang, "Соло-режим (выберите напарника)", "Modalità Solo (scegli un partner)")
        }
        val pair = setOf(primary, partner)
        return when {
            pair == setOf(BrigadierId.NIKO, BrigadierId.BRUCE_PRO) ->
                L10n.t(lang, "Синергия: Бешеная бригада", "Sinergia: Squadra Rabbiosa")
            pair == setOf(BrigadierId.MARCO, BrigadierId.ELENA) ->
                L10n.t(lang, "Синергия: Лазерная инквизиция", "Sinergia: Inquisizione Laser")
            pair == setOf(BrigadierId.TONY, BrigadierId.GIUSEPPE) ->
                L10n.t(lang, "Синергия: Откат 380 Вольт", "Sinergia: Sovratensione 380V")
            pair == setOf(BrigadierId.ALEX, BrigadierId.VIKTOR) ->
                L10n.t(lang, "Синергия: Смерть на объекте", "Sinergia: Morte in Cantiere")
            else ->
                L10n.t(
                    lang,
                    "Комбо: ${primary.title.substringAfter(' ')} + ${partner.title.substringAfter(' ')}",
                    "Combo: ${primary.titleIt.substringAfter(' ')} + ${partner.titleIt.substringAfter(' ')}"
                )
        }
    }

    fun comboCooldownReductionSec(partner: BrigadierId?): Float =
        if (partner != null) 2.5f else 0f
}

data class MissionDefinition(
    val id: String,
    val titleRu: String,
    val titleIt: String,
    val subtitleRu: String,
    val subtitleIt: String,
    val darkHumorBriefRu: String,
    val darkHumorBriefIt: String,
    val contractorTag: String,
    val wavesCount: Int,
    val bossNameRu: String,
    val bossNameIt: String,
    val rewardEuro: Int,
    val rewardCrystals: Int,
    val rewardSuperpowerHero: BrigadierId,
    val recommendedLevel: Int,
    val enemyScale: Float
) {
    fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.IT) titleIt else titleRu
    fun localizedSubtitle(lang: AppLanguage): String = if (lang == AppLanguage.IT) subtitleIt else subtitleRu
    fun localizedBrief(lang: AppLanguage): String = if (lang == AppLanguage.IT) darkHumorBriefIt else darkHumorBriefRu
    fun localizedBoss(lang: AppLanguage): String = if (lang == AppLanguage.IT) bossNameIt else bossNameRu
}

object MissionCatalog {
    val allMissions: List<MissionDefinition> = listOf(
        MissionDefinition(
            id = "ASSAULT_SIRTI",
            titleRu = "Захват Сирти",
            titleIt = "Assalto a Sirti",
            subtitleRu = "Прорвите 4 линии охраны подрядчиков и свергните Короля Сирти в его замке!",
            subtitleIt = "Sfonda 4 linee di subappaltatori e rovescia il Re di Sirti nel suo castello!",
            darkHumorBriefRu = "«В Sirti пообещали премию за сдачу района — но премии выдают только лопатой по каске.»",
            darkHumorBriefIt = "«Alla Sirti hanno promesso premi produzione: peccato siano in pale sui denti.»",
            contractorTag = "SIRTI CASTLE • 4 ВОЛНЫ",
            wavesCount = 4,
            bossNameRu = "Король Сирти (Замок Sirti)",
            bossNameIt = "Re di Sirti (Castello Sirti)",
            rewardEuro = 650,
            rewardCrystals = 22,
            rewardSuperpowerHero = BrigadierId.MARCO,
            recommendedLevel = 1,
            enemyScale = 1.0f
        ),
        MissionDefinition(
            id = "TRENCH_HELL",
            titleRu = "Адский колодец",
            titleIt = "Tombino Infernale",
            subtitleRu = "Зачистите квартал субподрядчика Cantiere Nero от заминированных муфт.",
            subtitleIt = "Ripulisci il quartiere di Cantiere Nero dalle muffole trappola.",
            darkHumorBriefRu = "«В колодце темно, сыро и кто-то до сих пор ищет потерянный стриппер.»",
            darkHumorBriefIt = "«Nel tombino fa buio e qualcuno sta ancora cercando lo spelafili del 2018.»",
            contractorTag = "CANTIERE NERO • 3 ВОЛНЫ",
            wavesCount = 3,
            bossNameRu = "Прораб Карло (Cantiere Nero)",
            bossNameIt = "Geometra Carlo (Cantiere Nero)",
            rewardEuro = 480,
            rewardCrystals = 14,
            rewardSuperpowerHero = BrigadierId.NIKO,
            recommendedLevel = 1,
            enemyScale = 0.9f
        ),
        MissionDefinition(
            id = "OPENFIBER_SIEGE",
            titleRu = "Штурм OpenFiber",
            titleIt = "Assedio OpenFiber",
            subtitleRu = "Взломайте укрепленный магистральный узел и перережьте резервную трассу.",
            subtitleIt = "Sfonda il nodo dorsale corazzato e trancia la linea di backup.",
            darkHumorBriefRu = "«Акт приемки подпишут посмертно. Но зато тариф гигабитный!»",
            darkHumorBriefIt = "«Il collaudo verrà firmato postumo, ma almeno la fibra va a 10 Giga!»",
            contractorTag = "OPENFIBER HQ • 4 ВОЛНЫ",
            wavesCount = 4,
            bossNameRu = "Инспектор Валтери",
            bossNameIt = "Ispettore Valteri",
            rewardEuro = 820,
            rewardCrystals = 28,
            rewardSuperpowerHero = BrigadierId.ELENA,
            recommendedLevel = 3,
            enemyScale = 1.18f
        ),
        MissionDefinition(
            id = "NIGHT_SHIFT_380V",
            titleRu = "Ночная смена 380В",
            titleIt = "Turno Notturno 380V",
            subtitleRu = "Авральный выезд в 3 ночи без фонарика и заземления.",
            subtitleIt = "Intervento d'urgenza alle 3 di notte senza torcia né messa a terra.",
            darkHumorBriefRu = "«Не волнуйся, если заискрит — просто не дыши в сторону генератора.»",
            darkHumorBriefIt = "«Se fa scintille non preoccuparti, smetti solo di respirare vicino al quadro.»",
            contractorTag = "ENEL & TLC • 4 ВОЛНЫ",
            wavesCount = 4,
            bossNameRu = "Мастер Высокого Напряжения",
            bossNameIt = "Signore dell'Alta Tensione",
            rewardEuro = 950,
            rewardCrystals = 34,
            rewardSuperpowerHero = BrigadierId.TONY,
            recommendedLevel = 5,
            enemyScale = 1.32f
        ),
        MissionDefinition(
            id = "RED_TAPE_CITADEL",
            titleRu = "Бюрократия Пермесси",
            titleIt = "Cittadella dei Permessi",
            subtitleRu = "Пробейтесь через 5 кордонов муниципальной полиции и инспекторов.",
            subtitleIt = "Sfonda 5 posti di blocco di vigili e burocrazia comunale.",
            darkHumorBriefRu = "«Нет разрешения на раскопку? Перфоратор Bosch является разрешением!»",
            darkHumorBriefIt = "«Manca il permesso di scavo? Il martello Bosch è il tuo nuovo permesso!»",
            contractorTag = "COMUNE MILANO • 5 ВОЛН",
            wavesCount = 5,
            bossNameRu = "Главный Инспектор Запретов",
            bossNameIt = "Gran Visir dei Divieti",
            rewardEuro = 1200,
            rewardCrystals = 45,
            rewardSuperpowerHero = BrigadierId.ALEX,
            recommendedLevel = 8,
            enemyScale = 1.48f
        ),
        MissionDefinition(
            id = "BRUCE_LAST_STAND",
            titleRu = "Последний кабель Сирти",
            titleIt = "L'Ultimo Cavo di Sirti",
            subtitleRu = "Финальный рейд в сердце корпорации Sirti против элитной гвардии.",
            subtitleIt = "Raid finale nel cuore di Sirti contro la guardia scelta dei subappalti.",
            darkHumorBriefRu = "«Пёс Брюс уже попробовал их кабель на вкус. В живых не уйдет никто.»",
            darkHumorBriefIt = "«Bruce ha già assaggiato la loro fibra. Nessun appaltatore ne uscirà vivo.»",
            contractorTag = "SIRTI CORE • 5 ВОЛН",
            wavesCount = 5,
            bossNameRu = "Император Сирти IX",
            bossNameIt = "Imperatore Sirti IX",
            rewardEuro = 1800,
            rewardCrystals = 65,
            rewardSuperpowerHero = BrigadierId.BRUCE_PRO,
            recommendedLevel = 12,
            enemyScale = 1.65f
        )
    )

    fun get(id: String): MissionDefinition = allMissions.firstOrNull { it.id == id } ?: allMissions.first()
}

enum class ChestType(
    val title: String,
    val titleIt: String,
    val unlockSeconds: Int,
    val crystalInstantCost: Int,
    val euroMin: Int,
    val euroMax: Int,
    val cardCount: Int,
    val shopPriceEuro: Int,
    val shopPriceCrystals: Int,
    val heroUnlockChance: Float
) {
    WOODEN_BOX("Деревянный ящик", "Cassa di Legno", 15, 3, 90, 180, 6, 300, 0, 0.25f),
    KNIPEX_CASE("Кейс Knipex", "Valigetta Knipex", 35, 7, 260, 480, 14, 0, 25, 0.45f),
    SUMITOMO_CASE("Чемодан Sumitomo", "Baule Sumitomo", 70, 14, 700, 1200, 26, 0, 60, 0.78f);

    fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.IT) titleIt else title
}

data class ChestSlot(
    val slotIndex: Int,
    val chestType: ChestType? = null,
    val unlockEndEpochMs: Long = 0L,
    val isUnlocking: Boolean = false
) {
    fun isReady(nowMs: Long): Boolean =
        chestType != null && isUnlocking && nowMs >= unlockEndEpochMs

    fun remainingSeconds(nowMs: Long): Int {
        if (chestType == null) return 0
        if (!isUnlocking) return chestType.unlockSeconds
        return ((unlockEndEpochMs - nowMs).coerceAtLeast(0L) / 1000L).toInt()
    }
}

data class CardProgress(
    val cardId: CardId,
    val level: Int,
    val shards: Int,
    val unlocked: Boolean = true,
    val ownedSkins: Set<PremiumSkin> = emptySet(),
    val activeSkin: PremiumSkin? = null,
    val ownedMods: Set<CardMod> = emptySet(),
    val activeMod: CardMod? = null
) {
    fun requiredShardsForNext(): Int = when {
        !unlocked -> 0
        level >= 16 -> 0
        level == 1 -> 5
        level == 2 -> 10
        level in 3..5 -> 20
        level in 6..9 -> 35
        level in 10..11 -> 50
        level in 12..13 -> 100
        else -> 200
    }

    fun upgradeCostEuro(): Int = when {
        !unlocked || level >= 16 -> 0
        level == 1 -> 50
        level == 2 -> 150
        level == 3 -> 400
        level in 4..6 -> 900
        level in 7..10 -> 2000
        else -> 4000 * (level - 10)
    }

    fun canUpgrade(euroBudget: Int): Boolean {
        val req = requiredShardsForNext()
        return unlocked && level < 16 && req > 0 && shards >= req && euroBudget >= upgradeCostEuro()
    }
}

data class ClanMember(
    val name: String,
    val role: String,
    val trophies: Int,
    val donations: Int,
    val isOnline: Boolean,
    val isPlayer: Boolean = false
)

data class ChatMessage(
    val id: String,
    val sender: String,
    val roleTag: String,
    val text: String,
    val timeLabel: String,
    val isMine: Boolean
)

data class BattleHistoryItem(
    val id: String,
    val modeName: String,
    val opponentName: String,
    val playerCrowns: Int,
    val botCrowns: Int,
    val trophyDelta: Int,
    val timeLabel: String
)

data class TrophyMilestone(
    val trophies: Int,
    val rewardTitle: String,
    val rewardEuro: Int = 0,
    val rewardCrystals: Int = 0,
    val rewardCardId: CardId? = null,
    val rewardCardsCount: Int = 0
)

enum class BattleMode(
    val title: String,
    val titleIt: String,
    val subtitle: String,
    val subtitleIt: String,
    val durationSec: Int,
    val alwaysDoubleDbm: Boolean,
    val suddenDeath: Boolean
) {
    TUTORIAL(
        "Обучение FTTH", "Addestramento FTTH",
        "Первая стажировка: разгроми учебную базу", "Primo turno: distruggi la base scuola",
        150, false, false
    ),
    LADDER(
        "Рейтинговая смена", "Turno Classificato",
        "Классический бой 1v1 • x2 dBm в финале + Овертайм", "Sfida 1v1 • x2 dBm finale + Supplementari",
        180, false, false
    ),
    TWO_V_TWO(
        "Командный 2v2", "Battaglia 2v2",
        "Сражайся плечом к плечу с напарником против дуэта подрядчиков!", "Lotta 2v2 con un alleato contro due subappaltatori!",
        180, false, false
    ),
    CLAN_WAR(
        "Война подрядчиков", "Guerra Subappalti",
        "Бой за медали группы против конкурентов", "Battaglia per medaglie di squadra",
        180, false, false
    ),
    AVRAL_24_7(
        "Двойной dBm (x2)", "Doppio dBm (x2)",
        "Ускоренный x2 dBm с первой секунды и x3 в финале!", "dBm x2 dall'inizio e x3 nel finale!",
        150, true, false
    ),
    TRIPLE_DBM(
        "Тройной dBm (x3)", "Triplo dBm (x3)",
        "Безумный поток энергии x3 с 0:00 — непрерывный штурм!", "Flusso dBm x3 sin dall'inizio — assalto totale!",
        120, true, false
    ),
    SPEED_SPLICE(
        "Внезапная смерть", "Morte Improvvisa",
        "Побеждает первый, кто снесёт любую башню!", "Vince subito chi abbatte la prima torre!",
        90, true, true
    ),
    RAGE_ARENA(
        "Арена Ярости", "Arena della Furia",
        "Весь состав ускорен кофеином на +35% весь бой!", "Tutte le truppe accelerate del +35% per tutta la sfida!",
        150, false, false
    ),
    DRAFT_CHAOS(
        "Мега-Драфт", "Mega Draft",
        "Случайная боевая колода из всех 121 карт FTTH!", "Mazzo casuale generato tra tutte le 121 carte!",
        150, false, false
    ),
    CHAOS_MODE(
        "Режим ХАОС", "Modalità C.H.A.O.S.",
        "Выбор безумных модификаторов карт во время боя с паузой!", "Scegli modificatori folli permanenti in pausa durante il match!",
        150, false, false
    ),
    MISSION(
        "Рейд-миссия", "Missione Raid",
        "Прорыв обороны подрядчиков и штурм босса замка", "Sfonda le ondate nemiche e batti il boss",
        210, false, false
    ),
    FRIEND_DUEL(
        "Дуэль с другом", "Duello tra Amici",
        "Онлайн PvP 1v1 против друга с общими ходами!", "Sfida PvP online 1v1 contro un amico in tempo reale!",
        180, false, false
    ),
    SUSHI_RAID(
        "Режим СУШИ", "Modalità SUSHI",
        "Самурай ставит 2 башни Урамаки (3 восстановления). Одолей их 3 раза для Харакири и сундуков!",
        "Il Samurai evoca 2 torri Uramaki (3 ripristini). Sconfiggile 3 volte per il bottino di forzieri!",
        240, false, false
    );

    fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.IT) titleIt else title
    fun localizedSubtitle(lang: AppLanguage): String = if (lang == AppLanguage.IT) subtitleIt else subtitle
}

enum class ChaosRuleVariant(
    val titleRu: String,
    val titleIt: String,
    val descRu: String,
    val descIt: String
) {
    CLASSIC_CHAOS(
        "Классический ХАОС", "Caos Classico",
        "Усиления карт каждые 22 сек + x2 финал", "Scelte Caos ogni 22s + finale x2"
    ),
    SUDDEN_DEATH_CHAOS(
        "ХАОС: Внезапная смерть", "C.H.A.O.S.: Morte Improvvisa",
        "Первый снос башни = мгновенная победа + модификаторы!", "La prima torre abbattuta vince subito + modificatori!"
    ),
    INFINITE_ELIXIR_CHAOS(
        "ХАОС: Бесконечный dBm", "C.H.A.O.S.: Elisir Infinito",
        "Поток энергии x5 dBm с 0:00 + безумные модификаторы!", "Rigenerazione dBm x5 dall'inizio + modificatori folli!"
    );

    fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.IT) titleIt else titleRu
    fun localizedDesc(lang: AppLanguage): String = if (lang == AppLanguage.IT) descIt else descRu
}

enum class ChaosModifierId(
    val targetCard: CardId?,
    val titleRu: String,
    val titleIt: String,
    val descRu: String,
    val descIt: String,
    val badgeTag: String
) {
    BRUCE_DOUBLE_PACK(
        CardId.BRUCE,
        "Двойная стая Брюсов", "Branco Doppio di Bruce",
        "Пёс Брюс выходит вдвоём и заряжается +40% урона!",
        "Evoca 2 Cane Bruce insieme con +40% danno da carica!",
        "x2 BRUCE"
    ),
    UZK_BOMB_VEST(
        CardId.UZK_CREW,
        "Взрывные каски стажёров", "Elmetti Esplosivi",
        "Все стажёры УЗК/Толпы/Бочки взрываются при гибели (150 AoE)!",
        "Tutti gli stagisti esplodono alla morte infliggendo 150 danni!",
        "BOOM x3"
    ),
    WELDER_CHAIN_ARC(
        CardId.SUMITOMO_WELDER,
        "Цепная сварка 10 кВт", "Saldatura a Catena",
        "Сварщики и Электрики стреляют на +45% быстрее с гигантским сплешем!",
        "Giuntisti ed Elettricisti attaccano +45% più veloce con splash enorme!",
        "ARC +45%"
    ),
    BOSCH_TITAN(
        CardId.BOSCH_HAMMER,
        "Гидравлический Титан", "Titano Idraulico",
        "Танки Bosch, CAT и Экскаватор получают +55% HP и +35% скорости!",
        "Bosch, Mega Ruspa e Golem ottengono +55% HP e +35% velocità!",
        "+55% HP"
    ),
    DRONE_KAMIKAZE(
        CardId.DRONE_MINI,
        "Рой дронов-камикадзе", "Sciame Kamikaze",
        "Дроны спавнятся с бонусом +1 юнит и взрываются при падении!",
        "I droni arrivano con +1 unità extra ed esplodono all'impatto!",
        "+1 DRONE"
    ),
    OTDR_TOXIC_BLAST(
        CardId.OTDR_PULSE,
        "Радиоактивный OTDR", "OTDR Radioattivo",
        "Импульс OTDR и Ракета бьют +45% сильнее и оставляют облако яда!",
        "OTDR e Razzo infliggono +45% danni e lasciano nube tossica!",
        "+POISON"
    ),
    FREEZE_PERMAFROST(
        CardId.NITROGEN_FREEZE,
        "Абсолютный ноль °K", "Zero Assoluto °K",
        "Жидкий азот и Пена морозят +2.5 сек дольше и спавнят Дрона 4K!",
        "Azoto e Schiuma congelano +2.5s in più ed evocano un Drone 4K!",
        "ICE+DRONE"
    ),
    ESPRESSO_OVERDOSE(
        CardId.ESPRESSO_RAGE,
        "Смертельный Ристретто", "Overdose di Caffeina",
        "Эспрессо и Термос бьют шире на 50% и возвращают +1.5 dBm!",
        "Espresso e Thermos hanno raggio +50% e ridanno +1.5 dBm!",
        "+1.5 dBm"
    ),
    LOG_BOOMERANG(
        CardId.CABLE_DRUM_LOG,
        "Бешеный барабан 192", "Rullo Infernale",
        "Катушка-Бревно катится x1.6 быстрее, +70% урона и стан 1.2 сек!",
        "Il Rullo scatta x1.6 più veloce con +70% danni e stordimento 1.2s!",
        "+70% LOG"
    ),
    GRAVEYARD_SWARM(
        CardId.TRENCH_GRAVEYARD,
        "Ночная смена нежити", "Turno Notturno Infinito",
        "Кладбище и Бытовка призывают стажёров в 2 раза быстрее!",
        "Cimitero e Baracca evocano stagisti a velocità doppia!",
        "x2 SPAWN"
    ),
    HERO_OVERCHARGE(
        CardId.SHIELD_NIKO,
        "Броня Бригадиров", "Corazza Capi Squadra",
        "Все карточки героев получают +320 щита и +30% урона!",
        "Tutte le carte Eroe ottengono +320 scudo e +30% danno!",
        "+320 SHD"
    ),
    GLOBAL_VAMPIRISM(
        null,
        "Кража сигнала (Вампиризм)", "Furto di Segnale (Vampiro)",
        "ВСЯ ваша армия лечится на 30% от наносимого урона!",
        "TUTTE le tue truppe si curano del 30% dei danni inflitti!",
        "LIFESTEAL"
    ),
    GLOBAL_SPAWN_ZAP(
        null,
        "Разряд при десанте", "Scarica all'Arrivo",
        "Каждый ваш юнит при выходе бьёт молнией вокруг (115 DMG + стан)!",
        "Ogni tua unità scarica un fulmine all'atterraggio (115 danni + stun)!",
        "SPAWN ZAP"
    ),
    GLOBAL_CLONE_ON_DEATH(
        null,
        "Квантовый распад", "Scissione Quantistica",
        "Любой погибший ваш юнит оставляет после себя бойца УЗК!",
        "Ogni tua truppa caduta genera uno stagista sonda superstite!",
        "REBIRTH"
    ),
    GLOBAL_HYPER_HASTE(
        null,
        "Кофе в системе охлаждения", "Overclock Totale",
        "Постоянное ускорение +30% к бегу и атаке всей вашей команды!",
        "Velocità di movimento e attacco +30% permanente per tutto il mazzo!",
        "+30% SPD"
    ),
    GLOBAL_SHIELD_WALL(
        null,
        "Кевларовые каски", "Elmetti in Kevlar",
        "Каждый ваш юнит появляется со щитом +220 HP!",
        "Ogni tua truppa entra in campo con uno scudo extra da +220 HP!",
        "+220 SHD"
    ),
    GLOBAL_TOWER_SHREDDER(
        null,
        "Алмазный бур Sirti", "Trivella Diamantata",
        "Все ваши войска и заклинания наносят +45% урона башням!",
        "Tutte le tue truppe e magie infliggono +45% danni alle torri!",
        "+45% TWR"
    ),
    GLOBAL_MEGA_BARRAGE(
        null,
        "Артобстрел дюбелями", "Pioggia di Tasselli Auto",
        "Каждые 9 сек с неба падает бесплатный залп дюбелей по врагам!",
        "Ogni 9s una pioggia di tasselli gratis colpisce il fronte nemico!",
        "AUTO RAIN"
    );

    fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.IT) titleIt else titleRu
    fun localizedDesc(lang: AppLanguage): String = if (lang == AppLanguage.IT) descIt else descRu
}

object ChaosModifierCatalog {
    fun rollTwoChoices(
        deck: List<CardId>,
        alreadyActive: Set<ChaosModifierId>,
        rng: kotlin.random.Random
    ): Pair<ChaosModifierId, ChaosModifierId> {
        val available = ChaosModifierId.entries.filterNot { alreadyActive.contains(it) }
        val pool = available.ifEmpty { ChaosModifierId.entries.toList() }
        // Prioritize modifiers matching cards in player's deck, mixed with wild global modifiers
        val prioritized = pool.sortedByDescending { mod ->
            val cardHit = if (mod.targetCard != null && deck.contains(mod.targetCard)) 2 else 0
            cardHit + rng.nextInt(3)
        }
        val first = prioritized.first()
        val second = prioritized.drop(1).firstOrNull { it != first } ?: ChaosModifierId.entries.first { it != first }
        return first to second
    }
}

enum class ArenaId {
    TRAINING_TRENCH,
    MILAN_SUBURBS,
    UNDERGROUND_TUNNEL,
    ALPINE_FROST,
    NEON_DATACENTER,
    SIRTI_LEGEND_CASTLE
}

data class ArenaDefinition(
    val id: ArenaId,
    val number: Int,
    val requiredTrophies: Int,
    val nameRu: String,
    val nameIt: String,
    val subtitleRu: String,
    val subtitleIt: String,
    val turfLightHex: Long,
    val turfDarkHex: Long,
    val roadHex: Long,
    val trenchTopHex: Long,
    val trenchBottomHex: Long,
    val fiberLinePrimaryHex: Long,
    val fiberLineSecondaryHex: Long,
    val borderHex: Long,
    val accentGlowHex: Long
) {
    fun localizedName(lang: AppLanguage): String = if (lang == AppLanguage.IT) nameIt else nameRu
    fun localizedSubtitle(lang: AppLanguage): String = if (lang == AppLanguage.IT) subtitleIt else subtitleRu
}

object ArenaCatalog {
    val allArenas: List<ArenaDefinition> = listOf(
        ArenaDefinition(
            id = ArenaId.TRAINING_TRENCH,
            number = 1,
            requiredTrophies = 0,
            nameRu = "Учебный котлован",
            nameIt = "Scavo Scuola",
            subtitleRu = "Классический газон и грязная траншея",
            subtitleIt = "Prato classico e prima trincea FTTH",
            turfLightHex = 0xFF72B83E,
            turfDarkHex = 0xFF63A633,
            roadHex = 0xFFCBB17C,
            trenchTopHex = 0xFF2D1E14,
            trenchBottomHex = 0xFF1E130D,
            fiberLinePrimaryHex = 0xFFF97316,
            fiberLineSecondaryHex = 0xFF22D3EE,
            borderHex = 0xFF334155,
            accentGlowHex = 0xFF38BDF8
        ),
        ArenaDefinition(
            id = ArenaId.MILAN_SUBURBS,
            number = 2,
            requiredTrophies = 120,
            nameRu = "Окраина Милана",
            nameIt = "Periferia di Milano",
            subtitleRu = "Брусчатка, пробки и злые консьержки",
            subtitleIt = "Pavé lombardo e condomini ostili",
            turfLightHex = 0xFF84A94C,
            turfDarkHex = 0xFF6F913D,
            roadHex = 0xFFD9C096,
            trenchTopHex = 0xFF45281A,
            trenchBottomHex = 0xFF2B170E,
            fiberLinePrimaryHex = 0xFFFB923C,
            fiberLineSecondaryHex = 0xFFFACC15,
            borderHex = 0xFF78350F,
            accentGlowHex = 0xFFF59E0B
        ),
        ArenaDefinition(
            id = ArenaId.UNDERGROUND_TUNNEL,
            number = 3,
            requiredTrophies = 300,
            nameRu = "Подземный коллектор",
            nameIt = "Tunnel Cavi",
            subtitleRu = "Бетон, сырость и крысы размером с Брюса",
            subtitleIt = "Cemento umido e ratti giganti",
            turfLightHex = 0xFF475569,
            turfDarkHex = 0xFF3B4759,
            roadHex = 0xFF94A3B8,
            trenchTopHex = 0xFF0F172A,
            trenchBottomHex = 0xFF020617,
            fiberLinePrimaryHex = 0xFFFACC15,
            fiberLineSecondaryHex = 0xFF22D3EE,
            borderHex = 0xFF1E293B,
            accentGlowHex = 0xFF22D3EE
        ),
        ArenaDefinition(
            id = ArenaId.ALPINE_FROST,
            number = 4,
            requiredTrophies = 550,
            nameRu = "Морозная магистраль",
            nameIt = "Dorsale Alpina",
            subtitleRu = "Снег в траншее, сварка в рукавицах",
            subtitleIt = "Neve nello scavo e giunti ghiacciati",
            turfLightHex = 0xFF93C5FD,
            turfDarkHex = 0xFF7CB5F9,
            roadHex = 0xFFE2E8F0,
            trenchTopHex = 0xFF0C4A6E,
            trenchBottomHex = 0xFF082F49,
            fiberLinePrimaryHex = 0xFF67E8F9,
            fiberLineSecondaryHex = 0xFFE0F2FE,
            borderHex = 0xFF1E3A8A,
            accentGlowHex = 0xFF67E8F9
        ),
        ArenaDefinition(
            id = ArenaId.NEON_DATACENTER,
            number = 5,
            requiredTrophies = 850,
            nameRu = "Неоновый ЦОД",
            nameIt = "Data Center Neon",
            subtitleRu = "Фальшпол, серверные стойки и 100G лазеры",
            subtitleIt = "Rack server e dorsali laser 100G",
            turfLightHex = 0xFF1E1B4B,
            turfDarkHex = 0xFF17143B,
            roadHex = 0xFF312E81,
            trenchTopHex = 0xFF090D16,
            trenchBottomHex = 0xFF030712,
            fiberLinePrimaryHex = 0xFFE879F9,
            fiberLineSecondaryHex = 0xFF22D3EE,
            borderHex = 0xFF4C1D95,
            accentGlowHex = 0xFFE879F9
        ),
        ArenaDefinition(
            id = ArenaId.SIRTI_LEGEND_CASTLE,
            number = 6,
            requiredTrophies = 1250,
            nameRu = "Легендарная Арена Sirti",
            nameIt = "Arena Leggendaria Sirti",
            subtitleRu = "Золотой обсидиан, лавовая траншея и Король Сирти",
            subtitleIt = "Ossidiana d'oro, lava e il Re di Sirti",
            turfLightHex = 0xFF3B1D2E,
            turfDarkHex = 0xFF2D1522,
            roadHex = 0xFFB45309,
            trenchTopHex = 0xFF991B1B,
            trenchBottomHex = 0xFF450A0A,
            fiberLinePrimaryHex = 0xFFFACC15,
            fiberLineSecondaryHex = 0xFFF97316,
            borderHex = 0xFF78350F,
            accentGlowHex = 0xFFFACC15
        )
    )

    fun forTrophies(trophies: Int): ArenaDefinition =
        allArenas.lastOrNull { trophies >= it.requiredTrophies } ?: allArenas.first()

    fun byId(id: ArenaId): ArenaDefinition =
        allArenas.firstOrNull { it.id == id } ?: allArenas.first()
}

enum class DeckArchetype(val titleRu: String, val titleIt: String) {
    BALANCED("Баланс FTTH", "Bilanciato FTTH"),
    FAST_CYCLE("Быстрый цикл", "Ciclo Veloce"),
    BEATDOWN("Тяжёлый таран", "Beatdown Pesante"),
    SWARM_SPELL("Рой и заклинания", "Orda & Magie");

    fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.IT) titleIt else titleRu
}

object DeckBuilder {
    fun buildRecommendedDeck(unlockedCards: Set<CardId>, archetype: DeckArchetype): List<CardId> {
        val preferredOrder = when (archetype) {
            DeckArchetype.BALANCED -> listOf(
                CardId.BRUCE, CardId.SHOVEL_KNIGHT, CardId.SUMITOMO_WELDER, CardId.MUSKETEER_OTDR,
                CardId.UZK_CREW, CardId.OTDR_PULSE, CardId.ATTENUATION_SPELL, CardId.DEAD_END_CLOSURE,
                CardId.BOSCH_HAMMER, CardId.DRONE_MINI, CardId.VALKYRIE_SAW, CardId.NAIL_VOLLEY_ARROWS
            )
            DeckArchetype.FAST_CYCLE -> listOf(
                CardId.BRUCE, CardId.UZK_CREW, CardId.ARCHER_LASER, CardId.STRIPPER_NINJA,
                CardId.AIR_DRONES_PACK, CardId.ATTENUATION_SPELL, CardId.CABLE_DRUM_LOG, CardId.ESPRESSO_RAGE,
                CardId.SHOVEL_KNIGHT, CardId.DRONE_MINI, CardId.NAIL_VOLLEY_ARROWS, CardId.SHIELD_NIKO
            )
            DeckArchetype.BEATDOWN -> listOf(
                CardId.EXCAVATOR_GOLEM, CardId.DUCATO_VAN, CardId.BOSCH_HAMMER, CardId.GENERATOR_220V,
                CardId.LASER_DRAGON, CardId.PNEUMATIC_PRINCE, CardId.FOREMAN_WITCH, CardId.ARC_LIGHTNING,
                CardId.EPOXY_POISON, CardId.SUMITOMO_WELDER, CardId.VALKYRIE_SAW, CardId.NITROGEN_FREEZE
            )
            DeckArchetype.SWARM_SPELL -> listOf(
                CardId.CABLE_SWARM, CardId.TRENCH_GRAVEYARD, CardId.UZK_CREW, CardId.AIR_DRONES_PACK,
                CardId.VACUUM_TORNADO, CardId.EPOXY_POISON, CardId.NITROGEN_FREEZE, CardId.NAIL_VOLLEY_ARROWS,
                CardId.FOREMAN_WITCH, CardId.SNIPER_VIKTOR, CardId.BRUCE, CardId.OTDR_PULSE
            )
        }
        val pool = unlockedCards.ifEmpty { defaultCardProgress().filterValues { it.unlocked }.keys }
        val result = mutableListOf<CardId>()
        preferredOrder.filter { pool.contains(it) }.forEach { if (result.size < 8) result.add(it) }
        pool.filterNot { result.contains(it) }.forEach { if (result.size < 8) result.add(it) }
        while (result.size < 8) {
            CardId.entries.firstOrNull { !result.contains(it) }?.let { result.add(it) } ?: break
        }
        return result.take(8)
    }
}

enum class BottomTab(val title: String, val titleIt: String) {
    WAREHOUSE("Склад", "Magazzino"),
    COLLECTION("Коллекция", "Collezione"),
    BATTLE("Бой", "Battaglia"),
    CLAN("Друзья", "Amici"),
    TOURNAMENTS("Режимы", "Modalità"),
    SHOP("Магазин", "Shop");

    fun localizedTitle(lang: AppLanguage): String = if (lang == AppLanguage.IT) titleIt else title
}

fun defaultStarterDeck(): List<CardId> = listOf(
    CardId.BRUCE,
    CardId.UZK_CREW,
    CardId.SUMITOMO_WELDER,
    CardId.BOSCH_HAMMER,
    CardId.DRONE_MINI,
    CardId.OTDR_PULSE,
    CardId.ATTENUATION_SPELL,
    CardId.DEAD_END_CLOSURE
)

fun defaultSavedDecks(): List<List<CardId>> = listOf(
    defaultStarterDeck(),
    defaultStarterDeck(),
    defaultStarterDeck(),
    defaultStarterDeck()
)

data class PlayerProgress(
    val playerName: String = "",
    val clanName: String = "",
    val heroPhotoUri: String = "",
    val friendCode: String = "",
    val language: AppLanguage = AppLanguage.RU,
    val onboardingCompleted: Boolean = false,
    val tutorialCompleted: Boolean = false,
    val masterLevel: Int = 1,
    val xp: Int = 0,
    val xpMax: Int = 100,
    val euroBudget: Int = 0,
    val crystals: Int = 0,
    val trophies: Int = 0,
    val passCrowns: Int = 0,
    val passTier: Int = 1,
    val warMedals: Int = 0,
    val selectedBrigadier: BrigadierId = BrigadierId.NIKO,
    val partnerBrigadier: BrigadierId? = null,
    val unlockedHeroes: Set<BrigadierId> = setOf(BrigadierId.NIKO),
    val unlockedSuperpowers: Set<BrigadierId> = emptySet(),
    val completedMissions: Set<String> = emptySet(),
    val activeDeck: List<CardId> = defaultStarterDeck(),
    val savedDecks: List<List<CardId>> = defaultSavedDecks(),
    val selectedDeckIndex: Int = 0,
    val cards: Map<CardId, CardProgress> = defaultCardProgress(),
    val chestSlots: List<ChestSlot> = defaultChestSlots(),
    val claimedMilestones: Set<Int> = emptySet(),
    val battleHistory: List<BattleHistoryItem> = emptyList(),
    val chatMessages: List<ChatMessage> = emptyList(),
    val soundEnabled: Boolean = true,
    val musicVolume: Float = 0.85f,
    val sfxVolume: Float = 1.0f,
    val cheatSpeedActive: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val lastCardRequestTimeLabel: String = "",
    val ownedEmotes: Set<BattleEmote> = BattleEmote.entries.filter { it.price == 0 }.toSet()
)

fun defaultCardProgress(): Map<CardId, CardProgress> {
    val starterUnlocked = setOf(
        CardId.BRUCE,
        CardId.UZK_CREW,
        CardId.SUMITOMO_WELDER,
        CardId.BOSCH_HAMMER,
        CardId.DRONE_MINI,
        CardId.DEAD_END_CLOSURE,
        CardId.OTDR_PULSE,
        CardId.ATTENUATION_SPELL,
        CardId.VADIK_THUNDER_RIDER,
        CardId.ROMA_DEATH_SPLICER,
        CardId.VADIK_CRIMSON_PANDA,
        CardId.LESHA_PINK_PHANTOM
    )
    return CardId.entries.associateWith { id ->
        CardProgress(cardId = id, level = 1, shards = 0, unlocked = starterUnlocked.contains(id))
    }
}

fun defaultChestSlots(): List<ChestSlot> = listOf(
    ChestSlot(0, null, unlockEndEpochMs = 0L, isUnlocking = false),
    ChestSlot(1, null, unlockEndEpochMs = 0L, isUnlocking = false),
    ChestSlot(2, null, unlockEndEpochMs = 0L, isUnlocking = false),
    ChestSlot(3, null, unlockEndEpochMs = 0L, isUnlocking = false)
)

object TrophyRoadCatalog {
    val milestones: List<TrophyMilestone> = listOf(
        TrophyMilestone(30, "+150 € Стартовый бонус", rewardEuro = 150),
        TrophyMilestone(60, "Карты: Землекоп с лопатой x8", rewardCardId = CardId.SHOVEL_KNIGHT, rewardCardsCount = 8),
        TrophyMilestone(100, "Заклинание: Залп дюбелей x6", rewardCardId = CardId.NAIL_VOLLEY_ARROWS, rewardCardsCount = 6),
        TrophyMilestone(150, "Карты: Пёс Брюс x4", rewardCardId = CardId.BRUCE, rewardCardsCount = 4),
        TrophyMilestone(220, "Карты: Болгарка 360° x6", rewardCardId = CardId.VALKYRIE_SAW, rewardCardsCount = 6),
        TrophyMilestone(300, "Заклинание: Катушка-Бревно x2", rewardCardId = CardId.CABLE_DRUM_LOG, rewardCardsCount = 2),
        TrophyMilestone(450, "Карты: Герой Марко (Таран) x4", rewardCardId = CardId.PNEUMATIC_PRINCE, rewardCardsCount = 4),
        TrophyMilestone(650, "Заклинание: Жидкий азот x3", rewardCardId = CardId.NITROGEN_FREEZE, rewardCardsCount = 3),
        TrophyMilestone(850, "Карты: Экскаватор JCB x2", rewardCardId = CardId.EXCAVATOR_GOLEM, rewardCardsCount = 2),
        TrophyMilestone(1250, "Легендарное Кладбище стажёров x2", rewardCardId = CardId.TRENCH_GRAVEYARD, rewardCardsCount = 2)
    )
}
