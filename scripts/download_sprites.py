#!/usr/bin/env python3
"""
Bulk-download Pokémon sprites for the Pokémon Progress Bar plugin.

Strategy:
  1. Try Pokémon Showdown's animated sprite (GIF) and extract 2 frames.
  2. Fall back to PokéAPI's static PNG (single frame, duplicated as frame1/frame2).

Usage:
    pip install requests Pillow
    python3 scripts/download_sprites.py                  # all 251
    python3 scripts/download_sprites.py --only 6,25,130  # just these dex IDs
    python3 scripts/download_sprites.py --range 1-151    # gen 1 only

Output: src/main/resources/pokemon/NNN_name/frameK.png
"""

from __future__ import annotations

import argparse
import io
import os
import re
import sys
import time
from dataclasses import dataclass

try:
    import requests
    from PIL import Image, ImageSequence
except ImportError:
    sys.stderr.write("Missing deps. Run: pip install requests Pillow\n")
    sys.exit(1)


SHOWDOWN_ANI_URL = "https://play.pokemonshowdown.com/sprites/ani/{slug}.gif"
POKEAPI_STATIC_URL = "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/{id}.png"

# Name sanitisation so folder naming matches PokemonRegistry.kt
# (lowercase, no punctuation, no spaces).
def plugin_folder_name(name: str) -> str:
    return re.sub(r"[^a-z0-9]", "", name.lower())


@dataclass(frozen=True)
class Species:
    id: int
    name: str  # registry-friendly name (no punctuation)
    showdown_slug: str  # lowercase key used by Pokémon Showdown URLs


# Canonical Gen 1 + 2. Registry name is what PokemonRegistry.kt uses.
# Showdown slug uses the service's own conventions (e.g. "mr-mime" → "mrmime",
# "farfetch'd" → "farfetchd", "ho-oh" → "hooh").
GEN1: list[Species] = [
    Species(1,   "Bulbasaur",  "bulbasaur"),   Species(2,   "Ivysaur",    "ivysaur"),
    Species(3,   "Venusaur",   "venusaur"),    Species(4,   "Charmander", "charmander"),
    Species(5,   "Charmeleon", "charmeleon"),  Species(6,   "Charizard",  "charizard"),
    Species(7,   "Squirtle",   "squirtle"),    Species(8,   "Wartortle",  "wartortle"),
    Species(9,   "Blastoise",  "blastoise"),   Species(10,  "Caterpie",   "caterpie"),
    Species(11,  "Metapod",    "metapod"),     Species(12,  "Butterfree", "butterfree"),
    Species(13,  "Weedle",     "weedle"),      Species(14,  "Kakuna",     "kakuna"),
    Species(15,  "Beedrill",   "beedrill"),    Species(16,  "Pidgey",     "pidgey"),
    Species(17,  "Pidgeotto",  "pidgeotto"),   Species(18,  "Pidgeot",    "pidgeot"),
    Species(19,  "Rattata",    "rattata"),     Species(20,  "Raticate",   "raticate"),
    Species(21,  "Spearow",    "spearow"),     Species(22,  "Fearow",     "fearow"),
    Species(23,  "Ekans",      "ekans"),       Species(24,  "Arbok",      "arbok"),
    Species(25,  "Pikachu",    "pikachu"),     Species(26,  "Raichu",     "raichu"),
    Species(27,  "Sandshrew",  "sandshrew"),   Species(28,  "Sandslash",  "sandslash"),
    Species(29,  "Nidoranf",   "nidoranf"),    Species(30,  "Nidorina",   "nidorina"),
    Species(31,  "Nidoqueen",  "nidoqueen"),   Species(32,  "Nidoranm",   "nidoranm"),
    Species(33,  "Nidorino",   "nidorino"),    Species(34,  "Nidoking",   "nidoking"),
    Species(35,  "Clefairy",   "clefairy"),    Species(36,  "Clefable",   "clefable"),
    Species(37,  "Vulpix",     "vulpix"),      Species(38,  "Ninetales",  "ninetales"),
    Species(39,  "Jigglypuff", "jigglypuff"),  Species(40,  "Wigglytuff", "wigglytuff"),
    Species(41,  "Zubat",      "zubat"),       Species(42,  "Golbat",     "golbat"),
    Species(43,  "Oddish",     "oddish"),      Species(44,  "Gloom",      "gloom"),
    Species(45,  "Vileplume",  "vileplume"),   Species(46,  "Paras",      "paras"),
    Species(47,  "Parasect",   "parasect"),    Species(48,  "Venonat",    "venonat"),
    Species(49,  "Venomoth",   "venomoth"),    Species(50,  "Diglett",    "diglett"),
    Species(51,  "Dugtrio",    "dugtrio"),     Species(52,  "Meowth",     "meowth"),
    Species(53,  "Persian",    "persian"),     Species(54,  "Psyduck",    "psyduck"),
    Species(55,  "Golduck",    "golduck"),     Species(56,  "Mankey",     "mankey"),
    Species(57,  "Primeape",   "primeape"),    Species(58,  "Growlithe",  "growlithe"),
    Species(59,  "Arcanine",   "arcanine"),    Species(60,  "Poliwag",    "poliwag"),
    Species(61,  "Poliwhirl",  "poliwhirl"),   Species(62,  "Poliwrath",  "poliwrath"),
    Species(63,  "Abra",       "abra"),        Species(64,  "Kadabra",    "kadabra"),
    Species(65,  "Alakazam",   "alakazam"),    Species(66,  "Machop",     "machop"),
    Species(67,  "Machoke",    "machoke"),     Species(68,  "Machamp",    "machamp"),
    Species(69,  "Bellsprout", "bellsprout"),  Species(70,  "Weepinbell", "weepinbell"),
    Species(71,  "Victreebel", "victreebel"),  Species(72,  "Tentacool",  "tentacool"),
    Species(73,  "Tentacruel", "tentacruel"),  Species(74,  "Geodude",    "geodude"),
    Species(75,  "Graveler",   "graveler"),    Species(76,  "Golem",      "golem"),
    Species(77,  "Ponyta",     "ponyta"),      Species(78,  "Rapidash",   "rapidash"),
    Species(79,  "Slowpoke",   "slowpoke"),    Species(80,  "Slowbro",    "slowbro"),
    Species(81,  "Magnemite",  "magnemite"),   Species(82,  "Magneton",   "magneton"),
    Species(83,  "Farfetchd",  "farfetchd"),   Species(84,  "Doduo",      "doduo"),
    Species(85,  "Dodrio",     "dodrio"),      Species(86,  "Seel",       "seel"),
    Species(87,  "Dewgong",    "dewgong"),     Species(88,  "Grimer",     "grimer"),
    Species(89,  "Muk",        "muk"),         Species(90,  "Shellder",   "shellder"),
    Species(91,  "Cloyster",   "cloyster"),    Species(92,  "Gastly",     "gastly"),
    Species(93,  "Haunter",    "haunter"),     Species(94,  "Gengar",     "gengar"),
    Species(95,  "Onix",       "onix"),        Species(96,  "Drowzee",    "drowzee"),
    Species(97,  "Hypno",      "hypno"),       Species(98,  "Krabby",     "krabby"),
    Species(99,  "Kingler",    "kingler"),     Species(100, "Voltorb",    "voltorb"),
    Species(101, "Electrode",  "electrode"),   Species(102, "Exeggcute",  "exeggcute"),
    Species(103, "Exeggutor",  "exeggutor"),   Species(104, "Cubone",     "cubone"),
    Species(105, "Marowak",    "marowak"),     Species(106, "Hitmonlee",  "hitmonlee"),
    Species(107, "Hitmonchan", "hitmonchan"),  Species(108, "Lickitung",  "lickitung"),
    Species(109, "Koffing",    "koffing"),     Species(110, "Weezing",    "weezing"),
    Species(111, "Rhyhorn",    "rhyhorn"),     Species(112, "Rhydon",     "rhydon"),
    Species(113, "Chansey",    "chansey"),     Species(114, "Tangela",    "tangela"),
    Species(115, "Kangaskhan", "kangaskhan"),  Species(116, "Horsea",     "horsea"),
    Species(117, "Seadra",     "seadra"),      Species(118, "Goldeen",    "goldeen"),
    Species(119, "Seaking",    "seaking"),     Species(120, "Staryu",     "staryu"),
    Species(121, "Starmie",    "starmie"),     Species(122, "Mrmime",     "mrmime"),
    Species(123, "Scyther",    "scyther"),     Species(124, "Jynx",       "jynx"),
    Species(125, "Electabuzz", "electabuzz"),  Species(126, "Magmar",     "magmar"),
    Species(127, "Pinsir",     "pinsir"),      Species(128, "Tauros",     "tauros"),
    Species(129, "Magikarp",   "magikarp"),    Species(130, "Gyarados",   "gyarados"),
    Species(131, "Lapras",     "lapras"),      Species(132, "Ditto",      "ditto"),
    Species(133, "Eevee",      "eevee"),       Species(134, "Vaporeon",   "vaporeon"),
    Species(135, "Jolteon",    "jolteon"),     Species(136, "Flareon",    "flareon"),
    Species(137, "Porygon",    "porygon"),     Species(138, "Omanyte",    "omanyte"),
    Species(139, "Omastar",    "omastar"),     Species(140, "Kabuto",     "kabuto"),
    Species(141, "Kabutops",   "kabutops"),    Species(142, "Aerodactyl", "aerodactyl"),
    Species(143, "Snorlax",    "snorlax"),     Species(144, "Articuno",   "articuno"),
    Species(145, "Zapdos",     "zapdos"),      Species(146, "Moltres",    "moltres"),
    Species(147, "Dratini",    "dratini"),     Species(148, "Dragonair",  "dragonair"),
    Species(149, "Dragonite",  "dragonite"),   Species(150, "Mewtwo",     "mewtwo"),
    Species(151, "Mew",        "mew"),
]

GEN2: list[Species] = [
    Species(152, "Chikorita",  "chikorita"),   Species(153, "Bayleef",    "bayleef"),
    Species(154, "Meganium",   "meganium"),    Species(155, "Cyndaquil",  "cyndaquil"),
    Species(156, "Quilava",    "quilava"),     Species(157, "Typhlosion", "typhlosion"),
    Species(158, "Totodile",   "totodile"),    Species(159, "Croconaw",   "croconaw"),
    Species(160, "Feraligatr", "feraligatr"),  Species(161, "Sentret",    "sentret"),
    Species(162, "Furret",     "furret"),      Species(163, "Hoothoot",   "hoothoot"),
    Species(164, "Noctowl",    "noctowl"),     Species(165, "Ledyba",     "ledyba"),
    Species(166, "Ledian",     "ledian"),      Species(167, "Spinarak",   "spinarak"),
    Species(168, "Ariados",    "ariados"),     Species(169, "Crobat",     "crobat"),
    Species(170, "Chinchou",   "chinchou"),    Species(171, "Lanturn",    "lanturn"),
    Species(172, "Pichu",      "pichu"),       Species(173, "Cleffa",     "cleffa"),
    Species(174, "Igglybuff",  "igglybuff"),   Species(175, "Togepi",     "togepi"),
    Species(176, "Togetic",    "togetic"),     Species(177, "Natu",       "natu"),
    Species(178, "Xatu",       "xatu"),        Species(179, "Mareep",     "mareep"),
    Species(180, "Flaaffy",    "flaaffy"),     Species(181, "Ampharos",   "ampharos"),
    Species(182, "Bellossom",  "bellossom"),   Species(183, "Marill",     "marill"),
    Species(184, "Azumarill",  "azumarill"),   Species(185, "Sudowoodo",  "sudowoodo"),
    Species(186, "Politoed",   "politoed"),    Species(187, "Hoppip",     "hoppip"),
    Species(188, "Skiploom",   "skiploom"),    Species(189, "Jumpluff",   "jumpluff"),
    Species(190, "Aipom",      "aipom"),       Species(191, "Sunkern",    "sunkern"),
    Species(192, "Sunflora",   "sunflora"),    Species(193, "Yanma",      "yanma"),
    Species(194, "Wooper",     "wooper"),      Species(195, "Quagsire",   "quagsire"),
    Species(196, "Espeon",     "espeon"),      Species(197, "Umbreon",    "umbreon"),
    Species(198, "Murkrow",    "murkrow"),     Species(199, "Slowking",   "slowking"),
    Species(200, "Misdreavus", "misdreavus"),  Species(201, "Unown",      "unown"),
    Species(202, "Wobbuffet",  "wobbuffet"),   Species(203, "Girafarig",  "girafarig"),
    Species(204, "Pineco",     "pineco"),      Species(205, "Forretress", "forretress"),
    Species(206, "Dunsparce",  "dunsparce"),   Species(207, "Gligar",     "gligar"),
    Species(208, "Steelix",    "steelix"),     Species(209, "Snubbull",   "snubbull"),
    Species(210, "Granbull",   "granbull"),    Species(211, "Qwilfish",   "qwilfish"),
    Species(212, "Scizor",     "scizor"),      Species(213, "Shuckle",    "shuckle"),
    Species(214, "Heracross",  "heracross"),   Species(215, "Sneasel",    "sneasel"),
    Species(216, "Teddiursa",  "teddiursa"),   Species(217, "Ursaring",   "ursaring"),
    Species(218, "Slugma",     "slugma"),      Species(219, "Magcargo",   "magcargo"),
    Species(220, "Swinub",     "swinub"),      Species(221, "Piloswine",  "piloswine"),
    Species(222, "Corsola",    "corsola"),     Species(223, "Remoraid",   "remoraid"),
    Species(224, "Octillery",  "octillery"),   Species(225, "Delibird",   "delibird"),
    Species(226, "Mantine",    "mantine"),     Species(227, "Skarmory",   "skarmory"),
    Species(228, "Houndour",   "houndour"),    Species(229, "Houndoom",   "houndoom"),
    Species(230, "Kingdra",    "kingdra"),     Species(231, "Phanpy",     "phanpy"),
    Species(232, "Donphan",    "donphan"),     Species(233, "Porygon2",   "porygon2"),
    Species(234, "Stantler",   "stantler"),    Species(235, "Smeargle",   "smeargle"),
    Species(236, "Tyrogue",    "tyrogue"),     Species(237, "Hitmontop",  "hitmontop"),
    Species(238, "Smoochum",   "smoochum"),    Species(239, "Elekid",     "elekid"),
    Species(240, "Magby",      "magby"),       Species(241, "Miltank",    "miltank"),
    Species(242, "Blissey",    "blissey"),     Species(243, "Raikou",     "raikou"),
    Species(244, "Entei",      "entei"),       Species(245, "Suicune",    "suicune"),
    Species(246, "Larvitar",   "larvitar"),    Species(247, "Pupitar",    "pupitar"),
    Species(248, "Tyranitar",  "tyranitar"),   Species(249, "Lugia",      "lugia"),
    Species(250, "HoOh",       "hooh"),        Species(251, "Celebi",     "celebi"),
]

ALL_SPECIES = GEN1 + GEN2


def pick_frames_from_gif(raw_bytes: bytes) -> list[Image.Image]:
    """Extract 2 visually distinct frames from a GIF for looping animation."""
    gif = Image.open(io.BytesIO(raw_bytes))
    frames = [f.convert("RGBA").copy() for f in ImageSequence.Iterator(gif)]
    if not frames:
        return []
    if len(frames) == 1:
        return [frames[0], frames[0]]
    # Take the first frame and the middle frame — gives a good "rest + midpoint" pair.
    return [frames[0], frames[len(frames) // 2]]


def fetch(url: str, timeout: int = 15) -> bytes | None:
    try:
        r = requests.get(url, timeout=timeout)
        if r.status_code == 200 and r.content:
            return r.content
    except requests.RequestException:
        pass
    return None


def save_frame(img: Image.Image, path: str) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, format="PNG")


def process(species: Species, out_root: str, overwrite: bool = False) -> str:
    """Returns a status string: 'ok', 'skip', 'fallback', or 'fail'."""
    folder = os.path.join(out_root, f"{species.id:03d}_{species.name.lower()}")
    f1 = os.path.join(folder, "frame1.png")
    f2 = os.path.join(folder, "frame2.png")
    if not overwrite and os.path.exists(f1) and os.path.exists(f2):
        return "skip"

    # Try animated first
    gif_bytes = fetch(SHOWDOWN_ANI_URL.format(slug=species.showdown_slug))
    if gif_bytes:
        frames = pick_frames_from_gif(gif_bytes)
        if len(frames) >= 2:
            save_frame(frames[0], f1)
            save_frame(frames[1], f2)
            return "ok"

    # Fallback: PokéAPI static PNG (same image for both frames)
    png_bytes = fetch(POKEAPI_STATIC_URL.format(id=species.id))
    if png_bytes:
        img = Image.open(io.BytesIO(png_bytes)).convert("RGBA")
        save_frame(img, f1)
        save_frame(img, f2)
        return "fallback"

    return "fail"


def parse_filter(args: argparse.Namespace) -> list[Species]:
    if args.only:
        ids = {int(x) for x in args.only.split(",") if x.strip()}
        return [s for s in ALL_SPECIES if s.id in ids]
    if args.range:
        a, b = args.range.split("-", 1)
        lo, hi = int(a), int(b)
        return [s for s in ALL_SPECIES if lo <= s.id <= hi]
    return ALL_SPECIES


def main() -> int:
    ap = argparse.ArgumentParser(description="Download Pokémon sprites.")
    ap.add_argument("--out", default="src/main/resources/pokemon",
                    help="Output root (default: src/main/resources/pokemon).")
    ap.add_argument("--only", help="Comma-separated dex IDs (e.g. 6,25,150).")
    ap.add_argument("--range", help="Dex ID range, e.g. 1-151.")
    ap.add_argument("--overwrite", action="store_true", help="Re-download existing frames.")
    ap.add_argument("--delay", type=float, default=0.15,
                    help="Delay between requests in seconds (be nice to the CDN).")
    args = ap.parse_args()

    out_root = os.path.abspath(args.out)
    targets = parse_filter(args)
    print(f"Target folder: {out_root}")
    print(f"Processing {len(targets)} Pokémon...\n")

    counters = {"ok": 0, "skip": 0, "fallback": 0, "fail": 0}
    failures: list[Species] = []

    for s in targets:
        status = process(s, out_root, overwrite=args.overwrite)
        counters[status] += 1
        flag = {"ok": "✓", "skip": "·", "fallback": "⚠", "fail": "✗"}[status]
        print(f"  {flag} {s.id:03d} {s.name} ({status})")
        if status == "fail":
            failures.append(s)
        if status in ("ok", "fallback"):
            time.sleep(args.delay)

    print()
    print(f"Downloaded : {counters['ok']}")
    print(f"Fallback   : {counters['fallback']} (static PNG, no animation)")
    print(f"Skipped    : {counters['skip']} (already present; use --overwrite to redo)")
    print(f"Failed     : {counters['fail']}")
    if failures:
        print("\nFailed IDs:", ",".join(str(s.id) for s in failures))
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
