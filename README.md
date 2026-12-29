# BetterSlimesNirvana

[![Build](https://github.com/GreedyCraftNirvanaMC/BetterSlimesNirvana/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/GreedyCraftNirvanaMC/BetterSlimesNirvana/actions/workflows/build.yml)

BetterSlimesNirvana adds 14 slime variants, 14 spawn eggs and five colored slimeballs to Minecraft 1.21.1. Collect colored slimeballs and watch for the King Slime at dawn and dusk.

![The fourteen slime variants in the same in-game scene](docs/gallery.png)

This is an independent NeoForge implementation of [Better Slimes by Marston](https://www.curseforge.com/minecraft/mc-mods/better-slimes). Version 1.1.0 uses the observed behavior and numerical balance of the [1.12.2 release 1.2](https://www.curseforge.com/minecraft/mc-mods/better-slimes/files/2746061). The mod contains no code, art or data files taken from the original Forge mod.

## Install

Use Java 21, Minecraft **1.21.1** and NeoForge **21.1.268**. Put `betterslimesnirvana-1.1.0.jar` in the `mods` directory of each client and the server. There are no additional runtime mod dependencies. In the creative inventory, search for `betterslimesnirvana:` to see every item. English and Simplified Chinese are included.

The namespace is `betterslimesnirvana` and the base package is `com.gctn.betterslimesnirvana`. The new registry namespace and NeoForge TOML settings have no automatic conversion from the Forge 1.12.2 mod. Keep backups of existing worlds. Never open an original 1.12.2 save directly in this version.

### Upgrade from 1.0.0

Existing entity, egg and slimeball IDs are unchanged. Existing slimes receive the revised base stats on load. Injured slimes keep their health up to the new maximum. Loading a world does not reroll slime species, reset a boss fight or announce an old king again.

NeoForge keeps values from an existing `config/betterslimesnirvana-server.toml`. To use all the new defaults, back up that file and let NeoForge generate a fresh copy with the server stopped between changes. See [the upgrade notes](docs/behavior.md#differences-and-compatibility) for changed behavior.

## Find the slimes

Green slimes and the new variants spawn together by default. The table shows **relative spawn weights**, registered group sizes and the multiplier used for both health and contact damage. Normal mob caps, placement checks and cluster limits still apply. Y values are block coordinates, including both endpoints.

| Entity path | Habitat or placement | Weight | Group | Multiplier |
| --- | --- | ---: | ---: | ---: |
| `blue_slime` | Common pool | 14 | 1–6 | 1× |
| `red_slime` | Common pool | 7 | 1–5 | 1.5× |
| `yellow_slime` | Common pool | 4 | 1–4 | 2× |
| `purple_slime` | Common pool | 2 | 1–4 | 2.5× |
| `black_slime` | Y ≤ 29 | 80 | 1–6 | 3× |
| `iron_slime` | Y 3–57 | 40 | 1–2 | 2× |
| `gold_slime` | Y 5–28 | 20 | 1–3 | 3× |
| `knight_slime` | Common pool and royal reinforcements | 6 | 1–7 | 2× |
| `jungle_slime` | Jungles | 20 | 1–6 | 2.5× |
| `ice_slime` | Snowy biomes | 8 | 1–3 | 2× |
| `sand_slime` | Dry biomes | 20 | 1–6 | 3× |
| `haunted_slime` | Nether | 12 | 1 | 1× |
| `spectral_slime` | End | 12 | 1 | 4× |
| `king_slime` | Dawn or dusk event | — | 1 | 1× |

Blue, red, yellow and purple slimes can turn into a local variety when they first appear in a dry, jungle or snowy biome. Metal slimes need no nearby ore. Direct ice and sand spawns use vanilla slime placement rules. Other varieties can appear in daylight. See [spawn and combat details](docs/behavior.md) for the exact checks and drop weights.

For size `s` and multiplier `m`, maximum health is `s² × m` and contact damage is `floor(s × m)`. Even size 1 can hurt players. Ice slimes move faster. Iron, gold and knight slimes resist knockback. The flying Haunted Slime fires a wither skull after 20 ticks of sight and every 60 ticks thereafter while it can see its target.

Large slimes can produce a small offspring while alive. Death normally creates two to four children of half the parent's size. A king produces blue slimes. Its summoned knights can split like wild knights.

## Fight the king

After the world has run for more than 24,000 ticks, each dimension with an eligible player gets two independent rolls at sunrise and sunset. Each roll defaults to 6/101. The king attempts to appear five blocks above the chosen player's elevation with an independent horizontal offset of −150 to +149 blocks on each axis. Blocked or unloaded locations prevent a spawn. Freezing the clock cannot generate unlimited rolls.

The king has size 9, **81 health** and **9 contact damage**. While its AI is active it summons four size-2 knights every 241 ticks, even at full health. Watch the blue boss bar. There is no limit of three waves.

## Use the drops

The smallest slimes can drop balls, materials or both. The king has three colored-ball rolls and six treasure rolls. Each can yield zero items. Frogs can eat the smallest variants. Spawn egg paths append `_spawn_egg` to the entity path. Colored balls use their matching entity paths in the item registry.

Colored balls support sticky pistons, leads, magma cream, mixed nine-ball slime blocks and feeding frogs. A single colored ball crafts into a regular slimeball for recipes that check for the exact vanilla item. The items join `#c:slime_balls` through `#betterslimesnirvana:colored_slime_balls`.

## Configure a server

The first world load creates `config/betterslimesnirvana-server.toml`. The NeoForge configuration screen can edit settings in a running single-player world. A multiplayer server controls its own settings.

| Option | Default | Effect |
| --- | ---: | --- |
| `replaceVanillaSlimes` | `false` | Optionally remove natural green slime entries where variants are present. |
| `kingNightChance` | `6/101` | Probability per event roll from 0 to 1. The setting retains its 1.0.0 name. Zero disables the event. |
| `knightsPerWave` | `4` | From 0 to 4. Zero disables reinforcements. |
| `hauntedSkullInterval` | `60` | From 40 to 1200 ticks, including the charge. |
| `splitChance` | `50` | Legacy roll limit from 0 to 100. The default means 24.5% per attempt. Zero and one disable live splitting. |
| `[weights]` | See table | Relative weight from 0 to 1000 per entity. Zero removes the variant from natural lists. |

## Rendering

The client reads the active resource pack's vanilla slime texture, recolors its shading and combines it with the mod's own markings, eye highlights and translucent shell. The mod ships only its original artwork. It uses Minecraft's slime sounds and existing effects. See [editing the overlays](docs/behavior.md#editing-the-overlays) for the GIMP workflow.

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
- `runGameTestServer` runs the Minecraft tests from `src/gametest` in `build/gametest`. The suite covers registration, crafting, loot, frog interactions, knockback, size and health persistence, splitting, spawn filters, boss timing, upgrades and ranged combat.
- `runClient` uses the separate `run` directory. In a disposable creative world, try `/summon betterslimesnirvana:king_slime` or `/give @s betterslimesnirvana:blue_slime`.

The editable GIMP projects and Blockbench models live in `art-src`. The crown and helmet geometry is represented by `RegaliaModels.java`. The NeoForge MDK license is in [TEMPLATE_LICENSE.txt](TEMPLATE_LICENSE.txt). See the [Mojang mappings notice](https://github.com/NeoForged/NeoForm/blob/main/Mojang.md) for mapping terms.

## GitHub Actions

[Build](https://github.com/GreedyCraftNirvanaMC/BetterSlimesNirvana/actions/workflows/build.yml) checks generated resources, builds with Java 21, runs the Minecraft GameTests and checks the packaged mod ID and version. Each successful run retains its verified JAR as an artifact for seven days.

Use **Run workflow** in [CurseForge](https://github.com/GreedyCraftNirvanaMC/BetterSlimesNirvana/actions/workflows/curseforge.yml) to preview a tag such as `beta-1.1.0` against the selected ref. A preview builds the versioned JAR without creating a tag, reading the upload token or publishing a file.

To enable publishing, set the Actions variable `CURSEFORGE_PROJECT_ID` to this mod's numeric CurseForge project ID and provide the Actions secret `CURSEFORGE_TOKEN`. Update [CHANGELOG.md](CHANGELOG.md) before pushing a new `alpha-X.Y.Z`, `beta-X.Y.Z` or `release-X.Y.Z` tag. Only a new matching tag triggers publication of the verified client and server JAR.
