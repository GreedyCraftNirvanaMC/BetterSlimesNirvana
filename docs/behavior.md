# BetterSlimesNirvana 1.1.0 behavior

The numerical reference is [Better Slimes 1.2 for Minecraft 1.12.2](https://www.curseforge.com/minecraft/mc-mods/better-slimes/files/2746061), file 2746061, SHA-256 `cdf3bc696dcc6040b33ae48b5dd22e659700aea2d3bca8370ed31f555f39423a`. This is an independent implementation for Minecraft 1.21.1 and NeoForge 21.1.268. The [variant table](../README.md#find-the-slimes) lists every weight, registered group size, height boundary and multiplier.

## Spawn selection

- Choose an entry from the monster pool before checking the Y coordinate. For example, a gold slime candidate at Y 29 fails that attempt. Removing high-weight entries before selection would artificially increase other spawn rates.
- All natural variants need valid ground, space and non-peaceful difficulty. Superflat worlds give each candidate a one-in-four pass. Vanilla cluster limits can reduce the final number of mobs in a group.
- Most variants do not check darkness, slime chunks, shelter or nearby ores. Directly selected ice and sand slimes use the vanilla slime rules in addition to their biome requirement.
- A newly added blue, red, yellow or purple slime can convert to sand, jungle or ice, in that priority order. This applies to eggs and commands too. The converted slime draws a fresh vanilla size. It does not run another placement check. A loaded save does not trigger conversion.
- Jungle uses the Minecraft jungle tag. Snow uses the common snowy tag. Dry includes deserts, badlands and windswept savannas. Ordinary savannas and savanna plateaus are excluded.
- The Nether and End use haunted and spectral slimes, respectively. Both start at weight 12 and group size 1. The two settings can be adjusted separately.
- A new king triggers an announcement and a cave sound for players in that dimension. Each horizontal coordinate is sampled independently. The king starts at the chosen player's Y + 5, so it can take fall damage. The 81 HP value is its maximum.

## Combat and splitting

The server uses the effective multiplier on the health and attack paths. A separate health modifier in the reference never contributes to the size calculation. The king settles at size 9 when it enters the world. The size used earlier during construction does not determine its final stats.

| Property | Behavior |
| --- | --- |
| Maximum health | Size squared times the multiplier, preserving fractions and subject to the game attribute cap |
| Contact damage | Size times the multiplier, rounded down |
| Movement attribute | Vanilla slime speed of 0.2 + 0.1 × size. Ice uses 0.2 + 0.25 × size |
| Base experience | Size |
| Armor | No bonus armor. Metal and knight slimes resist knockback |
| Haunted | Fire and fall immunity. A player-reflected large fireball deals 1,000 damage |
| Wither skull | Target must be visible and closer than 64 blocks. First shot at 20 ticks. Default interval 60 ticks. The muzzle is four blocks forward, half a block above the body's midpoint |
| King | Size 9, 81 maximum health, 9 attack, 1.1 movement, 9 base experience |
| Royal guards | Every 241 AI ticks, four size-2 knights appear at the king's Y + 1. Each horizontal offset ranges from −5 to +4 |

The first live split attempt occurs at AI tick 202 and subsequent attempts occur 201 ticks apart. An eligible parent of size greater than 1 produces one size-1 child and keeps its own size and health. With a roll limit of `n` between 1 and 100, the legacy comparison has `n(n−1)/2` winning pairs out of `100n`. The equivalent probability is `(n−1)/200`. The default of 50 wins 49 of 200 rolls.

On death, the normal slime split produces two to four children of half the parent's size, rounded down. Kings produce blue children. Knights produce knights. Yellow and purple parents select snowy, jungle and dry variants in that order when splitting. Ordinary colored offspring still pass through the arrival rules.

## Drops

Except for the king, ordinary loot requires size 1. Each roll picks one weighted entry, then chooses a count from zero to the indicated maximum. Looting adds the standard 0–1 multiplier per level. In the table, parentheses contain the selection weight. Color names denote the mod's slimeballs.

| Mob or pool | Rolls | Choices and weights | Maximum per roll before Looting |
| --- | ---: | --- | --- |
| Blue, red, yellow, purple, black | 1 | Corresponding ball (1) | 2 |
| Haunted | 1 | Red (1) | 2 |
| Spectral | 1 | Black (3), purple (2), ender pearl (1) | 2 for balls, 1 for pearls |
| Jungle | 2 | Vanilla slimeball (8), vine (4), gold nugget (3), poppy (1) | 1 |
| Ice | 2 | Blue (8), ice (4), packed ice (3), poppy (1) | 1 |
| Sand | 2 | Yellow (8), sand (4), iron nugget (3), poppy (1) | 1 |
| Iron | 2 | Red (8), iron nugget (4), iron ingot (3), poppy (1) | 1 |
| Gold | 2 | Yellow (10), gold nugget (4), gold ingot (2) | 1 |
| Knight | 2 | Blue (8), iron helmet (4), iron nugget (3), poppy (1) | 1 |
| King, ball pool | 3 | Red (3), yellow (2), blue (10) | 2 |
| King, treasure pool | 6 | Gold ingot (6), iron ingot (5), emerald (3), diamond (2) | 2 gold, 3 iron, 1 emerald or diamond |

Frogs use a separate 1.21.1 interaction. A frog eating a small colored slime gets its matching ball, a small knight yields blue and other variants yield a vanilla slimeball.

## Differences and compatibility

- The legacy mod's registry namespace and configuration cannot be imported directly. This release preserves the 1.0.0 Nirvana IDs, injured health up to the new maximum, custom names, guard markers and remaining wave delay. It removes the three-wave lifetime limit. New split timers survive save and reload.
- Existing server TOML entries override the new defaults. The old `kingNightChance` key now controls each dawn or dusk roll. A zero king probability or live split limit safely disables that feature. The reference could still roll a king at zero or try to draw a random number with an invalid upper bound.
- The reference checked both phases of the world tick. The port preserves both chances but records each phase once per boundary, even across restarts. Frozen daylight cannot trigger an unlimited stream of kings. The encounter respects monster spawning, the mob spawning game rule and live non-spectator players. It avoids loading remote chunks or spawning inside solid blocks, fluids or beyond the world border.
- Modern dimension and biome tags stand in for the Forge 1.12.2 biome dictionary. New empty monster lists such as the Deep Dark remain empty. The mushroom fields retain the original mod's ordinary variants. Server weights apply on config reload. A disabled local variant cannot replace a newly arrived general color.
- The Haunted Slime uses a 1.21.1 flight controller with idle movement over a 32-block cube and a controlled hover in combat. The original numerical firing window is preserved. Off-target movement, particles, audio and collision behavior may differ across game versions.
- Slimeballs, tags, recipes, frog interactions, the configuration screen and English and Simplified Chinese translations are Nirvana features. Neither original 1.12.2 code nor game textures are distributed.

## Editing the overlays

The client uses the active `minecraft:textures/entity/slime/slime.png` as its input. The original model UVs are shared by the body and shell. The renderer combines the recolored shading and the locally drawn overlay in memory at resource load, then uses the normal slime renderer for both passes.

The 128×64 GIMP sources live under [art-src/entities](../art-src/entities). Keep the reference body and expression layers hidden when exporting. The visible layers contain the expression accents, translucent mantle, refraction and markings. Five variants also carry inner streaks, ridges or bands. Export the visible layers as a transparent RGBA PNG to `src/main/resources/assets/betterslimesnirvana/textures/entity`. Do not bake in a green base texture. The crown and helmet use separate Blockbench geometry.

## Verification

`./gradlew runGameTestServer` exercises the spawn pools, boundaries, biome conversion, exact combat stats, live and death splits, both boss phases, repeated guard waves, skull charging, drop tables and save upgrades. The client gallery uses a mixture of sizes 3 and 4 with the size-9 king. Size 3 is available through commands. Natural size selection uses 1, 2 or 4.
