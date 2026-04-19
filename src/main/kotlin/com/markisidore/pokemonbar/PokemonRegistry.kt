package com.markisidore.pokemonbar

import kotlin.random.Random

/**
 * The full Pokédex of Gen 1 + Gen 2 (251 entries).
 *
 * Each entry must have matching sprite files in `src/main/resources/pokemon/{folder}/`.
 * Missing sprites are filtered out on startup by [available], so the plugin
 * still works if you only supply sprites for a subset.
 *
 * Convention for asset layout:
 *   `resources/pokemon/{3-digit-id}_{lowercase-name}/frame1.png`
 *   `resources/pokemon/{3-digit-id}_{lowercase-name}/frame2.png`
 *
 * Use `scripts/download_sprites.py` to bulk-fetch sprites from Pokémon Showdown.
 */
object PokemonRegistry {

    // ─── Type-lookup sets ──────────────────────────────────────────────
    // Declared BEFORE `ALL` because `ALL`'s initializer calls `p()` which
    // calls `trailFor()` which reads these sets. Kotlin objects init fields
    // in declaration order — reversing this would NPE on first class load.

    private val ELECTRIC = setOf(
        "pikachu", "raichu", "magnemite", "magneton", "voltorb", "electrode",
        "jolteon", "zapdos", "mareep", "flaaffy", "ampharos", "pichu",
        "chinchou", "lanturn", "raikou", "elekid", "electabuzz"
    )
    private val FIRE = setOf(
        "charmander", "charmeleon", "charizard", "vulpix", "ninetales",
        "growlithe", "arcanine", "ponyta", "rapidash", "magmar", "moltres",
        "cyndaquil", "quilava", "typhlosion", "slugma", "magcargo",
        "houndour", "houndoom", "entei", "magby", "hooh", "flareon"
    )
    private val ICE = setOf(
        "articuno", "jynx", "swinub", "piloswine", "delibird", "smoochum",
        "lapras", "dewgong", "seel", "cloyster"
    )
    private val POISON = setOf(
        "ekans", "arbok", "zubat", "golbat", "crobat", "tentacool", "tentacruel",
        "grimer", "muk", "gastly", "haunter", "gengar", "koffing", "weezing",
        "nidoranf", "nidorina", "nidoqueen", "nidoranm", "nidorino", "nidoking",
        "spinarak", "ariados", "qwilfish", "venonat", "venomoth", "beedrill",
        "weedle", "kakuna"
    )
    private val PSYCHIC_FAIRY = setOf(
        "abra", "kadabra", "alakazam", "drowzee", "hypno", "mrmime",
        "mewtwo", "mew", "espeon", "natu", "xatu", "slowking", "celebi",
        "clefairy", "clefable", "cleffa", "jigglypuff", "wigglytuff",
        "igglybuff", "togepi", "togetic", "misdreavus", "unown", "wobbuffet",
        "exeggcute", "exeggutor"
    )
    private val WATER = setOf(
        "squirtle", "wartortle", "blastoise", "psyduck", "golduck",
        "poliwag", "poliwhirl", "poliwrath", "seel", "dewgong",
        "shellder", "cloyster", "krabby", "kingler",
        "horsea", "seadra", "kingdra", "goldeen", "seaking", "staryu", "starmie",
        "magikarp", "gyarados", "lapras", "vaporeon", "omanyte", "omastar",
        "kabuto", "kabutops", "totodile", "croconaw", "feraligatr",
        "chinchou", "lanturn", "marill", "azumarill", "wooper", "quagsire",
        "qwilfish", "corsola", "remoraid", "octillery", "mantine", "politoed"
    )

    /**
     * Picks a trail effect based on a Pokémon's name.
     * Priority: Electric > Fire > Ice > Poison > Psychic/Fairy > Water > NONE.
     * Water trail is skipped for swimmers (the SWIM ripple ground effect replaces it).
     */
    private fun trailFor(name: String, motion: MotionType): TrailEffect {
        val n = name.lowercase()
        if (n in ELECTRIC) return TrailEffect.SPARKS
        if (n in FIRE) return TrailEffect.EMBERS
        if (n in ICE) return TrailEffect.FROST
        if (n in POISON) return TrailEffect.POISON
        if (n in PSYCHIC_FAIRY) return TrailEffect.SPARKLE
        if (n in WATER && motion != MotionType.SWIM) return TrailEffect.WATER
        return TrailEffect.NONE
    }

    /** Construct a Pokémon with an auto-derived trail effect. */
    private fun p(
        id: Int,
        name: String,
        motion: MotionType,
        frameCount: Int = 2,
        speed: Double = 1.0
    ): Pokemon = Pokemon(
        id = id,
        name = name,
        motion = motion,
        trail = trailFor(name, motion),
        frameCount = frameCount,
        speed = speed
    )

    // ─── The Pokédex ──────────────────────────────────────────────────
    // MUST come AFTER the type sets + helpers above (they're used during init).

    /** Raw list of all 251 Pokémon. Trails are auto-assigned from name/motion. */
    val ALL: List<Pokemon> = listOf(
        // ─── Gen 1 (1–151) ────────────────────────────────────────────
        p(1,   "Bulbasaur",  MotionType.RUN),
        p(2,   "Ivysaur",    MotionType.RUN),
        p(3,   "Venusaur",   MotionType.RUN),
        p(4,   "Charmander", MotionType.RUN),
        p(5,   "Charmeleon", MotionType.RUN),
        p(6,   "Charizard",  MotionType.FLY,     speed = 1.1),
        p(7,   "Squirtle",   MotionType.SWIM),
        p(8,   "Wartortle",  MotionType.SWIM),
        p(9,   "Blastoise",  MotionType.SWIM,    speed = 0.9),
        p(10,  "Caterpie",   MotionType.SLITHER, speed = 1.3),
        p(11,  "Metapod",    MotionType.IDLE,    speed = 0.4),
        p(12,  "Butterfree", MotionType.FLY,     speed = 1.5),
        p(13,  "Weedle",     MotionType.SLITHER, speed = 1.3),
        p(14,  "Kakuna",     MotionType.IDLE,    speed = 0.4),
        p(15,  "Beedrill",   MotionType.FLY,     speed = 1.6),
        p(16,  "Pidgey",     MotionType.FLY,     speed = 1.2),
        p(17,  "Pidgeotto",  MotionType.FLY,     speed = 1.2),
        p(18,  "Pidgeot",    MotionType.FLY,     speed = 1.2),
        p(19,  "Rattata",    MotionType.RUN,     speed = 1.6),
        p(20,  "Raticate",   MotionType.RUN,     speed = 1.5),
        p(21,  "Spearow",    MotionType.FLY,     speed = 1.3),
        p(22,  "Fearow",     MotionType.FLY,     speed = 1.3),
        p(23,  "Ekans",      MotionType.SLITHER),
        p(24,  "Arbok",      MotionType.SLITHER, speed = 0.9),
        p(25,  "Pikachu",    MotionType.RUN,     speed = 1.3),
        p(26,  "Raichu",     MotionType.RUN,     speed = 1.3),
        p(27,  "Sandshrew",  MotionType.RUN),
        p(28,  "Sandslash",  MotionType.RUN),
        p(29,  "Nidoranf",   MotionType.RUN),
        p(30,  "Nidorina",   MotionType.RUN),
        p(31,  "Nidoqueen",  MotionType.RUN,     speed = 0.9),
        p(32,  "Nidoranm",   MotionType.RUN),
        p(33,  "Nidorino",   MotionType.RUN),
        p(34,  "Nidoking",   MotionType.RUN,     speed = 0.9),
        p(35,  "Clefairy",   MotionType.HOP,     speed = 1.1),
        p(36,  "Clefable",   MotionType.HOP),
        p(37,  "Vulpix",     MotionType.RUN,     speed = 1.2),
        p(38,  "Ninetales",  MotionType.RUN,     speed = 1.2),
        p(39,  "Jigglypuff", MotionType.HOP),
        p(40,  "Wigglytuff", MotionType.HOP),
        p(41,  "Zubat",      MotionType.FLY,     speed = 1.4),
        p(42,  "Golbat",     MotionType.FLY,     speed = 1.3),
        p(43,  "Oddish",     MotionType.HOP,     speed = 0.9),
        p(44,  "Gloom",      MotionType.HOP,     speed = 0.8),
        p(45,  "Vileplume",  MotionType.RUN,     speed = 0.9),
        p(46,  "Paras",      MotionType.RUN),
        p(47,  "Parasect",   MotionType.RUN,     speed = 0.9),
        p(48,  "Venonat",    MotionType.HOP),
        p(49,  "Venomoth",   MotionType.FLY,     speed = 1.3),
        p(50,  "Diglett",    MotionType.IDLE,    speed = 0.9),
        p(51,  "Dugtrio",    MotionType.IDLE,    speed = 0.9),
        p(52,  "Meowth",     MotionType.RUN,     speed = 1.2),
        p(53,  "Persian",    MotionType.RUN,     speed = 1.3),
        p(54,  "Psyduck",    MotionType.IDLE,    speed = 0.8),
        p(55,  "Golduck",    MotionType.SWIM),
        p(56,  "Mankey",     MotionType.RUN,     speed = 1.3),
        p(57,  "Primeape",   MotionType.RUN,     speed = 1.3),
        p(58,  "Growlithe",  MotionType.RUN,     speed = 1.3),
        p(59,  "Arcanine",   MotionType.RUN,     speed = 1.5),
        p(60,  "Poliwag",    MotionType.SWIM),
        p(61,  "Poliwhirl",  MotionType.SWIM),
        p(62,  "Poliwrath",  MotionType.SWIM),
        p(63,  "Abra",       MotionType.FLOAT,   speed = 0.8),
        p(64,  "Kadabra",    MotionType.FLOAT,   speed = 0.9),
        p(65,  "Alakazam",   MotionType.FLOAT),
        p(66,  "Machop",     MotionType.RUN),
        p(67,  "Machoke",    MotionType.RUN),
        p(68,  "Machamp",    MotionType.RUN,     speed = 0.9),
        p(69,  "Bellsprout", MotionType.HOP,     speed = 0.9),
        p(70,  "Weepinbell", MotionType.FLOAT,   speed = 0.8),
        p(71,  "Victreebel", MotionType.HOP,     speed = 0.9),
        p(72,  "Tentacool",  MotionType.SWIM,    speed = 0.9),
        p(73,  "Tentacruel", MotionType.SWIM,    speed = 0.9),
        p(74,  "Geodude",    MotionType.FLOAT,   speed = 0.7),
        p(75,  "Graveler",   MotionType.RUN,     speed = 0.8),
        p(76,  "Golem",      MotionType.RUN,     speed = 0.7),
        p(77,  "Ponyta",     MotionType.RUN,     speed = 1.5),
        p(78,  "Rapidash",   MotionType.RUN,     speed = 1.6),
        p(79,  "Slowpoke",   MotionType.IDLE,    speed = 0.6),
        p(80,  "Slowbro",    MotionType.IDLE,    speed = 0.6),
        p(81,  "Magnemite",  MotionType.FLOAT,   speed = 1.0),
        p(82,  "Magneton",   MotionType.FLOAT,   speed = 1.0),
        p(83,  "Farfetchd",  MotionType.RUN,     speed = 1.1),
        p(84,  "Doduo",      MotionType.RUN,     speed = 1.4),
        p(85,  "Dodrio",     MotionType.RUN,     speed = 1.5),
        p(86,  "Seel",       MotionType.SWIM),
        p(87,  "Dewgong",    MotionType.SWIM,    speed = 0.9),
        p(88,  "Grimer",     MotionType.SLITHER, speed = 0.7),
        p(89,  "Muk",        MotionType.SLITHER, speed = 0.7),
        p(90,  "Shellder",   MotionType.HOP,     speed = 0.9),
        p(91,  "Cloyster",   MotionType.IDLE,    speed = 0.6),
        p(92,  "Gastly",     MotionType.FLOAT,   speed = 1.0),
        p(93,  "Haunter",    MotionType.FLOAT,   speed = 0.9),
        p(94,  "Gengar",     MotionType.FLOAT,   speed = 0.9),
        p(95,  "Onix",       MotionType.SLITHER, speed = 0.6),
        p(96,  "Drowzee",    MotionType.RUN,     speed = 0.9),
        p(97,  "Hypno",      MotionType.RUN,     speed = 0.9),
        p(98,  "Krabby",     MotionType.RUN,     speed = 1.2),
        p(99,  "Kingler",    MotionType.RUN,     speed = 1.1),
        p(100, "Voltorb",    MotionType.HOP,     speed = 1.4),
        p(101, "Electrode",  MotionType.HOP,     speed = 1.5),
        p(102, "Exeggcute",  MotionType.FLOAT,   speed = 0.9),
        p(103, "Exeggutor",  MotionType.IDLE,    speed = 0.6),
        p(104, "Cubone",     MotionType.RUN),
        p(105, "Marowak",    MotionType.RUN),
        p(106, "Hitmonlee",  MotionType.RUN,     speed = 1.4),
        p(107, "Hitmonchan", MotionType.RUN,     speed = 1.3),
        p(108, "Lickitung",  MotionType.RUN,     speed = 0.9),
        p(109, "Koffing",    MotionType.FLOAT,   speed = 0.8),
        p(110, "Weezing",    MotionType.FLOAT,   speed = 0.8),
        p(111, "Rhyhorn",    MotionType.RUN,     speed = 0.9),
        p(112, "Rhydon",     MotionType.RUN,     speed = 0.9),
        p(113, "Chansey",    MotionType.HOP,     speed = 1.0),
        p(114, "Tangela",    MotionType.HOP,     speed = 0.8),
        p(115, "Kangaskhan", MotionType.RUN,     speed = 1.0),
        p(116, "Horsea",     MotionType.SWIM,    speed = 1.1),
        p(117, "Seadra",     MotionType.SWIM,    speed = 1.1),
        p(118, "Goldeen",    MotionType.SWIM,    speed = 1.2),
        p(119, "Seaking",    MotionType.SWIM,    speed = 1.1),
        p(120, "Staryu",     MotionType.FLOAT,   speed = 1.0),
        p(121, "Starmie",    MotionType.FLOAT,   speed = 1.1),
        p(122, "Mrmime",     MotionType.HOP,     speed = 0.9),
        p(123, "Scyther",    MotionType.FLY,     speed = 1.5),
        p(124, "Jynx",       MotionType.RUN,     speed = 0.9),
        p(125, "Electabuzz", MotionType.RUN,     speed = 1.3),
        p(126, "Magmar",     MotionType.RUN,     speed = 1.2),
        p(127, "Pinsir",     MotionType.RUN,     speed = 1.1),
        p(128, "Tauros",     MotionType.RUN,     speed = 1.4),
        p(129, "Magikarp",   MotionType.SWIM,    speed = 0.8),
        p(130, "Gyarados",   MotionType.SWIM,    speed = 1.0),
        p(131, "Lapras",     MotionType.SWIM,    speed = 0.7),
        p(132, "Ditto",      MotionType.HOP,     speed = 1.0),
        p(133, "Eevee",      MotionType.RUN,     speed = 1.2),
        p(134, "Vaporeon",   MotionType.SWIM,    speed = 1.1),
        p(135, "Jolteon",    MotionType.RUN,     speed = 1.5),
        p(136, "Flareon",    MotionType.RUN,     speed = 1.3),
        p(137, "Porygon",    MotionType.FLOAT,   speed = 1.0),
        p(138, "Omanyte",    MotionType.SWIM,    speed = 0.9),
        p(139, "Omastar",    MotionType.SWIM,    speed = 0.9),
        p(140, "Kabuto",     MotionType.SWIM,    speed = 0.9),
        p(141, "Kabutops",   MotionType.RUN,     speed = 1.2),
        p(142, "Aerodactyl", MotionType.FLY,     speed = 1.3),
        p(143, "Snorlax",    MotionType.IDLE,    speed = 0.5),
        p(144, "Articuno",   MotionType.FLY,     speed = 1.0),
        p(145, "Zapdos",     MotionType.FLY,     speed = 1.4),
        p(146, "Moltres",    MotionType.FLY,     speed = 1.2),
        p(147, "Dratini",    MotionType.SLITHER, speed = 1.0),
        p(148, "Dragonair",  MotionType.FLOAT,   speed = 0.9),
        p(149, "Dragonite",  MotionType.FLY,     speed = 0.9),
        p(150, "Mewtwo",     MotionType.FLOAT,   speed = 1.0),
        p(151, "Mew",        MotionType.FLOAT,   speed = 1.2),

        // ─── Gen 2 (152–251) ──────────────────────────────────────────
        p(152, "Chikorita",  MotionType.RUN),
        p(153, "Bayleef",    MotionType.RUN),
        p(154, "Meganium",   MotionType.RUN,     speed = 0.9),
        p(155, "Cyndaquil",  MotionType.RUN,     speed = 1.2),
        p(156, "Quilava",    MotionType.RUN,     speed = 1.3),
        p(157, "Typhlosion", MotionType.RUN,     speed = 1.3),
        p(158, "Totodile",   MotionType.RUN,     speed = 1.1),
        p(159, "Croconaw",   MotionType.SWIM),
        p(160, "Feraligatr", MotionType.RUN,     speed = 1.1),
        p(161, "Sentret",    MotionType.RUN,     speed = 1.4),
        p(162, "Furret",     MotionType.RUN,     speed = 1.4),
        p(163, "Hoothoot",   MotionType.FLY,     speed = 1.0),
        p(164, "Noctowl",    MotionType.FLY,     speed = 1.0),
        p(165, "Ledyba",     MotionType.FLY,     speed = 1.3),
        p(166, "Ledian",     MotionType.FLY,     speed = 1.3),
        p(167, "Spinarak",   MotionType.RUN),
        p(168, "Ariados",    MotionType.RUN),
        p(169, "Crobat",     MotionType.FLY,     speed = 1.5),
        p(170, "Chinchou",   MotionType.SWIM),
        p(171, "Lanturn",    MotionType.SWIM,    speed = 0.9),
        p(172, "Pichu",      MotionType.RUN,     speed = 1.3),
        p(173, "Cleffa",     MotionType.HOP,     speed = 1.2),
        p(174, "Igglybuff",  MotionType.HOP,     speed = 1.1),
        p(175, "Togepi",     MotionType.HOP,     speed = 1.0),
        p(176, "Togetic",    MotionType.FLY,     speed = 1.1),
        p(177, "Natu",       MotionType.HOP,     speed = 1.0),
        p(178, "Xatu",       MotionType.IDLE,    speed = 0.7),
        p(179, "Mareep",     MotionType.RUN),
        p(180, "Flaaffy",    MotionType.RUN),
        p(181, "Ampharos",   MotionType.RUN,     speed = 1.1),
        p(182, "Bellossom",  MotionType.HOP,     speed = 0.9),
        p(183, "Marill",     MotionType.HOP,     speed = 1.1),
        p(184, "Azumarill",  MotionType.RUN),
        p(185, "Sudowoodo",  MotionType.IDLE,    speed = 0.5),
        p(186, "Politoed",   MotionType.HOP),
        p(187, "Hoppip",     MotionType.FLOAT,   speed = 1.0),
        p(188, "Skiploom",   MotionType.FLOAT,   speed = 1.0),
        p(189, "Jumpluff",   MotionType.FLOAT,   speed = 1.0),
        p(190, "Aipom",      MotionType.RUN,     speed = 1.3),
        p(191, "Sunkern",    MotionType.IDLE,    speed = 0.6),
        p(192, "Sunflora",   MotionType.IDLE,    speed = 0.7),
        p(193, "Yanma",      MotionType.FLY,     speed = 1.5),
        p(194, "Wooper",     MotionType.RUN,     speed = 0.9),
        p(195, "Quagsire",   MotionType.RUN,     speed = 0.9),
        p(196, "Espeon",     MotionType.RUN,     speed = 1.2),
        p(197, "Umbreon",    MotionType.RUN,     speed = 1.2),
        p(198, "Murkrow",    MotionType.FLY,     speed = 1.2),
        p(199, "Slowking",   MotionType.IDLE,    speed = 0.6),
        p(200, "Misdreavus", MotionType.FLOAT,   speed = 1.1),
        p(201, "Unown",      MotionType.FLOAT,   speed = 1.0),
        p(202, "Wobbuffet",  MotionType.IDLE,    speed = 0.7),
        p(203, "Girafarig",  MotionType.RUN,     speed = 1.1),
        p(204, "Pineco",     MotionType.IDLE,    speed = 0.5),
        p(205, "Forretress", MotionType.IDLE,    speed = 0.5),
        p(206, "Dunsparce",  MotionType.SLITHER),
        p(207, "Gligar",     MotionType.FLY,     speed = 1.2),
        p(208, "Steelix",    MotionType.SLITHER, speed = 0.7),
        p(209, "Snubbull",   MotionType.RUN,     speed = 1.1),
        p(210, "Granbull",   MotionType.RUN,     speed = 1.1),
        p(211, "Qwilfish",   MotionType.SWIM),
        p(212, "Scizor",     MotionType.FLY,     speed = 1.4),
        p(213, "Shuckle",    MotionType.IDLE,    speed = 0.4),
        p(214, "Heracross",  MotionType.RUN,     speed = 1.2),
        p(215, "Sneasel",    MotionType.RUN,     speed = 1.5),
        p(216, "Teddiursa",  MotionType.RUN),
        p(217, "Ursaring",   MotionType.RUN,     speed = 1.0),
        p(218, "Slugma",     MotionType.SLITHER, speed = 0.7),
        p(219, "Magcargo",   MotionType.SLITHER, speed = 0.7),
        p(220, "Swinub",     MotionType.RUN,     speed = 1.1),
        p(221, "Piloswine",  MotionType.RUN,     speed = 1.0),
        p(222, "Corsola",    MotionType.IDLE,    speed = 0.6),
        p(223, "Remoraid",   MotionType.SWIM),
        p(224, "Octillery",  MotionType.SWIM,    speed = 0.9),
        p(225, "Delibird",   MotionType.FLY,     speed = 1.2),
        p(226, "Mantine",    MotionType.SWIM,    speed = 0.9),
        p(227, "Skarmory",   MotionType.FLY,     speed = 1.2),
        p(228, "Houndour",   MotionType.RUN,     speed = 1.3),
        p(229, "Houndoom",   MotionType.RUN,     speed = 1.3),
        p(230, "Kingdra",    MotionType.SWIM,    speed = 1.1),
        p(231, "Phanpy",     MotionType.RUN),
        p(232, "Donphan",    MotionType.RUN),
        p(233, "Porygon2",   MotionType.FLOAT,   speed = 1.0),
        p(234, "Stantler",   MotionType.RUN,     speed = 1.3),
        p(235, "Smeargle",   MotionType.RUN),
        p(236, "Tyrogue",    MotionType.RUN,     speed = 1.2),
        p(237, "Hitmontop",  MotionType.RUN,     speed = 1.2),
        p(238, "Smoochum",   MotionType.RUN),
        p(239, "Elekid",     MotionType.RUN,     speed = 1.3),
        p(240, "Magby",      MotionType.RUN,     speed = 1.2),
        p(241, "Miltank",    MotionType.RUN,     speed = 1.0),
        p(242, "Blissey",    MotionType.HOP,     speed = 1.0),
        p(243, "Raikou",     MotionType.RUN,     speed = 1.6),
        p(244, "Entei",      MotionType.RUN,     speed = 1.6),
        p(245, "Suicune",    MotionType.RUN,     speed = 1.4),
        p(246, "Larvitar",   MotionType.RUN),
        p(247, "Pupitar",    MotionType.IDLE,    speed = 0.5),
        p(248, "Tyranitar",  MotionType.RUN,     speed = 0.9),
        p(249, "Lugia",      MotionType.FLY,     speed = 0.8),
        p(250, "HoOh",       MotionType.FLY,     speed = 0.9),
        p(251, "Celebi",     MotionType.FLOAT,   speed = 1.3)
    )

    /**
     * Only the Pokémon whose sprite frames are actually on the classpath.
     * Lazily computed once on first use — safe because resources don't change at runtime.
     * Falls back to [ALL] if no assets are bundled yet (so the UI can still pick a name).
     */
    val available: List<Pokemon> by lazy {
        val pool = ALL.filter { hasFrames(it) }
        if (pool.isEmpty()) ALL else pool
    }

    /** Returns a random Pokémon that has its sprite assets available. */
    fun random(): Pokemon = available[Random.nextInt(available.size)]

    /** True if at least one frame PNG exists for this Pokémon in resources. */
    private fun hasFrames(pkm: Pokemon): Boolean {
        val cl = PokemonRegistry::class.java
        for (i in 1..pkm.frameCount) {
            if (cl.getResource(pkm.framePath(i)) != null) return true
        }
        return false
    }
}
