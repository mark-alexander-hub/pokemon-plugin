# Pokémon Progress Bar

A PhpStorm / IntelliJ / WebStorm / PyCharm plugin that replaces the progress bar with a
**random animated Pokémon** from Gen 1 & Gen 2. Charizard flies, Pikachu runs,
Squirtle swims, Gengar floats, Snorlax naps.

## Build & Run

Requires **JDK 17+** and **Gradle 8.13+** (use the Gradle wrapper once generated).

```bash
# Run plugin in a sandbox IDE
./gradlew runIde

# Build distributable zip
./gradlew buildPlugin
# Output: build/distributions/pokemon-progress-bar-1.0.0.zip
```

Install the zip manually via **Settings → Plugins → ⚙️ → Install Plugin from Disk…**
(You can't publish to JetBrains Marketplace because Pokémon is Nintendo IP.)

## Sprites

Each Pokémon lives in `src/main/resources/pokemon/{NNN_name}/`:

```
pokemon/006_charizard/
  ├── frame1.png
  └── frame2.png
pokemon/025_pikachu/
  ├── frame1.png
  └── frame2.png
```

- **Size**: square PNG with transparent background. ~56×56 or 96×96 (PokéAPI default)
  both look good — they scale down.
- **Frames**: 2 is enough for most (flap up / flap down, leg out / leg in). Use 3 for
  smoother animation.
- **Source**: PokéAPI hosts all official sprites at predictable URLs, e.g.
  `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/6.png`.
  For animated sprites, Showdown's animated gen-5 sprites (`ani/` folder in their repo)
  are the gold standard — extract individual frames.

## Adding a New Pokémon

1. Drop frames into `src/main/resources/pokemon/NNN_name/`
2. Append a line to `PokemonRegistry.ALL`:
   ```kotlin
   Pokemon(id = 6, name = "Charizard", motion = MotionType.FLY, frameCount = 2, speed = 1.1)
   ```
3. Rebuild.

## Motion Types

| Motion     | Use for                                    |
|------------|--------------------------------------------|
| `FLY`      | Charizard, Pidgeot, Dragonite, Aerodactyl  |
| `RUN`      | Pikachu, Eevee, Growlithe, Arcanine        |
| `SWIM`     | Squirtle, Lapras, Gyarados, Magikarp       |
| `FLOAT`    | Gengar, Haunter, Koffing (ghost/gas types) |
| `HOP`      | Jigglypuff, Clefairy                       |
| `SLITHER`  | Ekans, Arbok, Onix                         |
| `IDLE`     | Snorlax, Slowpoke, Psyduck                 |

## Legal

Pokémon and all related trademarks, characters, names, and sprites are © Nintendo /
Game Freak / The Pokémon Company. This is an unofficial, non-commercial fan project.
Do not distribute on public marketplaces.
