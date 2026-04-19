package com.markisidore.pokemonbar

/**
 * How a Pokémon moves across the progress bar.
 * Each motion affects both the horizontal animation AND the vertical offset
 * applied by [PokemonProgressBarUI] when painting.
 */
enum class MotionType {
    /** Wings flap; sine-wave vertical bob. Mid-height on the bar. */
    FLY,

    /** Leg-cycle frames; sits at the bottom of the bar. */
    RUN,

    /** Bob up/down; ripple drawn beneath. */
    SWIM,

    /** Slow vertical float; no ground. Ghost types. */
    FLOAT,

    /** Parabolic hop; squash-stretch frames. */
    HOP,

    /** Horizontal wiggle, stays at the bottom. Snake / train-like. */
    SLITHER,

    /** Minimal motion. Snorlax, Slowpoke. A subtle breathing bob. */
    IDLE
}

/**
 * Optional particle trail emitted behind the sprite.
 * Chosen per-Pokémon based on typing (electric → sparks, fire → embers, etc.).
 */
enum class TrailEffect {
    NONE,

    /** Yellow sparks. Electric types (Pikachu, Zapdos, Magnemite...). */
    SPARKS,

    /** Orange/red embers that rise. Fire types (Charizard, Moltres, Arcanine...). */
    EMBERS,

    /** Light-blue frost flakes. Ice types (Articuno, Lapras, Jynx...). */
    FROST,

    /** Purple bubbles. Poison types (Gengar, Muk, Ekans...). */
    POISON,

    /** Pink/white sparkles. Psychic & Fairy types (Mewtwo, Clefairy, Mew...). */
    SPARKLE,

    /** Blue water droplets. Water types (Squirtle, Lapras, Gyarados...). */
    WATER
}

/**
 * One catchable Pokémon.
 *
 * @param id National Dex number (used to locate sprite folder).
 * @param name Display name.
 * @param motion How this Pokémon animates.
 * @param trail Particle trail emitted behind the sprite.
 * @param frameCount Number of animation frames in the sprite folder.
 *                   Expected files: `pokemon/{id}_{name-lower}/frame1.png` ... `frameN.png`
 * @param speed Animation speed multiplier. 1.0 = default. Higher = faster wing flaps / leg cycles.
 */
data class Pokemon(
    val id: Int,
    val name: String,
    val motion: MotionType,
    val trail: TrailEffect = TrailEffect.NONE,
    val frameCount: Int = 2,
    val speed: Double = 1.0
) {
    /** Resource folder path, e.g. "pokemon/006_charizard". */
    val folder: String = "pokemon/%03d_%s".format(id, name.lowercase())

    /** Full resource path for a given 1-indexed frame. */
    fun framePath(frameIndex: Int): String = "/$folder/frame$frameIndex.png"
}
