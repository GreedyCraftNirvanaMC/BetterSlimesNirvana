# BetterSlimesNirvana

[![Build](https://github.com/GreedyCraftNirvanaMC/BetterSlimesNirvana/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/GreedyCraftNirvanaMC/BetterSlimesNirvana/actions/workflows/build.yml)

BetterSlimesNirvana adds 14 slime variants, 14 spawn eggs and five colored slimeballs to Minecraft 1.21.1. Find local varieties from underground caves to the End, collect ingredients and challenge the King Slime at night.

This project independently implements the public gameplay described by Marston in [Better Slimes](https://www.curseforge.com/minecraft/mc-mods/better-slimes). All mod code, textures and accessory models were created for this project. The original Forge mod is not required.

## Install

Use Java 21, Minecraft **1.21.1** and NeoForge **21.1.268**. Put `betterslimesnirvana-1.0.0.jar` in the `mods` directory of each client and the server. There are no additional runtime mod dependencies. In the creative inventory, search for `betterslimesnirvana:` to see every item. English and Simplified Chinese are included.

The namespace is `betterslimesnirvana` and the base package is `com.gctn.betterslimesnirvana`. The new registry namespace and NeoForge TOML settings have no automatic conversion from the Forge 1.12.2 mod. Keep backups of existing worlds. Never open an original 1.12.2 save directly in this version.

## Find the slimes

| Entity path | Habitat or behavior | Default weight |
| --- | --- | ---: |
| `blue_slime` | Common Overworld variety | 35 |
| `red_slime` | Stronger than blue | 22 |
| `yellow_slime` | Stronger than red | 13 |
| `purple_slime` | Strongest of the four general varieties | 6 |
| `black_slime` | Sheltered caves | 18 |
| `jungle_slime` | Jungles | 24 |
| `ice_slime` | Snowy biomes and places cold enough for snow | 24 |
| `sand_slime` | Dry Overworld biomes and deserts | 24 |
| `iron_slime` | Near iron ore, immune to knockback | 15 |
| `gold_slime` | Near gold ore, immune to knockback | 12 |
| `knight_slime` | Rare armored Overworld slime and royal guard | 2 |
| `haunted_slime` | Flies in the Nether and fires wither skulls | 3 |
| `spectral_slime` | The End | 3 |
| `king_slime` | Nightly Overworld encounter | Separate roll |

Natural Overworld spawns use normal monster darkness rules with extra opportunities in slime chunks and swamps. Spawn lists without vanilla zombies or slimes are left alone. Cave checks require no sky exposure and at least six blocks of height difference to the non-leaf surface. Metal slimes look for the relevant ore tag within four blocks along X and Z and three along Y in loaded chunks.

Haunted Slimes telegraph shots for one second. They need a clear line of sight and can fire even after splitting to the smallest size. A new natural spawn needs space clear of other Haunted Slimes within 48 blocks along X and Z and 24 along Y. This avoids excessive ranged attackers in Nether biomes with very small spawn tables. Splitting, eggs and spawners work independently of this spacing rule.

## Fight the king

The server makes one roll per Overworld night between ticks 13000 and 22999 when an eligible survival or adventure player is present. On success it looks for a clear, loaded surface about 24–40 blocks away. An existing loaded King Slime, unsuitable ground, disabled monster spawning or peaceful difficulty can prevent the encounter. The night number persists across saves, including failed rolls.

The king has 192 health, a visible boss bar and up to three waves of reinforcements at 75%, 50% and 25% health. Waves require a visible eligible target and have a three-second cooldown. Nearby royal guards are capped at six. The king and its royal guards cannot split. A wild knight can. Defeating the king awards all five colors of slimeball.

## Use the drops

The small blue, red, yellow, purple and black slimes drop matching slimeballs. Wild knights drop blue slimeballs. Other small variants drop normal slimeballs, with a chance of nuggets from metal slimes. Frogs can eat the smallest variants. Spawn egg paths append `_spawn_egg` to the entity path. Colored slimeball items use the matching entity path in the item registry.

Colored balls support sticky pistons, leads, magma cream, mixed nine-ball slime blocks and feeding frogs. A single colored ball crafts into a regular slimeball for recipes that check for the exact vanilla item. The items join `#c:slime_balls` through `#betterslimesnirvana:colored_slime_balls`.

## Configure a server

The first world load creates `config/betterslimesnirvana-server.toml`. The NeoForge configuration screen can edit the settings in an active single-player world. A multiplayer server controls its own settings.

| Option | Default | Effect |
| --- | --- | --- |
| `replaceVanillaSlimes` | `true` | Replace green slimes in eligible natural Overworld lists when a variant is available. Set to `false` to allow both. Existing entities, spawners, eggs and commands are unaffected. |
| `kingNightChance` | `0.05` | Probability of a nightly spawn attempt, from 0 to 1. Zero disables the event. |
| `knightsPerWave` | `2` | Between 0 and 4. Zero disables reinforcements. |
| `hauntedSkullInterval` | `100` | Between 40 and 1200 game ticks per shot, including the warning. |
| `[weights]` | See table | Relative weights from 0 to 1000 per entity path. Zero disables its natural spawns. |

Health, damage, spawn weights, cave and ore checks, drops and reinforcement limits are balance choices for this implementation. The project uses Minecraft's slime sounds and existing effects. It does not bundle the original mod's code, textures or sound files.

## Build and test

Use the checked-in Gradle wrapper with a local Java 21 JDK. Automatic JDK provisioning is disabled. On Windows, use `.\gradlew.bat` in place of `./gradlew`. The project keeps the MDK's NeoForge and Parchment versions.

```sh
./gradlew runData
./gradlew build
./gradlew runGameTestServer
./gradlew runClient
```

- `runData` regenerates models, loot, recipes, unlocks, tags, translations and the test structure. Check changes under `src/generated/resources` into version control.
- `build` writes the mod JAR to `build/libs`. Only the mod's runtime assets and code go into the distribution. The test classes and arena are excluded.
- `runGameTestServer` runs the Minecraft tests from `src/gametest` in `build/gametest`. The suite covers registration, crafting, loot, frog interactions, knockback, size and health persistence, splitting, spawn filters, boss limits and ranged combat.
- `runClient` uses the separate `run` directory. In a disposable creative world, try `/summon betterslimesnirvana:king_slime` or `/give @s betterslimesnirvana:blue_slime`.

The editable GIMP projects and Blockbench models live in `art-src`. The crown and helmet geometry is represented by `RegaliaModels.java`. The NeoForge MDK license is in [TEMPLATE_LICENSE.txt](TEMPLATE_LICENSE.txt). See the [Mojang mappings notice](https://github.com/NeoForged/NeoForm/blob/main/Mojang.md) for mapping terms.

## GitHub Actions

[Build](https://github.com/GreedyCraftNirvanaMC/BetterSlimesNirvana/actions/workflows/build.yml) checks generated resources, builds with Java 21, runs the Minecraft GameTests and checks the packaged mod ID and version. Each successful run retains its verified JAR as an artifact for seven days.

Use **Run workflow** in [CurseForge](https://github.com/GreedyCraftNirvanaMC/BetterSlimesNirvana/actions/workflows/curseforge.yml) to preview a tag such as `beta-1.0.1` against the selected ref. A preview builds the versioned JAR without creating a tag, reading the upload token or publishing a file.

To enable publishing, set the Actions variable `CURSEFORGE_PROJECT_ID` to this mod's numeric CurseForge project ID and provide the Actions secret `CURSEFORGE_TOKEN`. Update [CHANGELOG.md](CHANGELOG.md) before pushing a new `alpha-X.Y.Z`, `beta-X.Y.Z` or `release-X.Y.Z` tag. Only a new matching tag triggers publication of the verified client and server JAR.
