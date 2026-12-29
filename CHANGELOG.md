# Changelog

## 1.1.0

- Recolor the active vanilla slime texture at runtime and keep the 14 custom translucent shells, expressions, highlights, patterns, crown and helmet.
- Match Better Slimes 1.2 spawn weights, registered group sizes, height checks, biome conversions and superflat reduction. Green slimes coexist by default.
- Restore size-based health, damage, movement, experience, knockback resistance and live splitting. Small slimes can hurt players.
- Restore dawn and dusk king encounters, size 9, 81 health, four timed knights, blue offspring and two weighted reward pools. Guard against repeated rolls when daylight is frozen.
- Restore Haunted Slime charge timing, the reflected fireball weakness and weighted small-slime drops. Keep the frog interaction.
- Migrate existing Nirvana slime stats without resetting injuries. Existing server TOML values still override new defaults. See [behavior and compatibility](docs/behavior.md).

## 1.0.0

- Add 14 slime variants and their spawn eggs for NeoForge 1.21.1, with independent textures and models.
- Introduce the King Slime encounter, three waves of armored knights and a server-configurable nightly spawn chance.
- Add five colored slimeballs, vanilla crafting and frog interactions, and English and Simplified Chinese translations.
- Include server controls for spawn weights, vanilla slime replacement, reinforcements and Haunted Slime attacks.

This version uses the `betterslimesnirvana` namespace. Legacy Forge 1.12.2 worlds and configuration files have no automatic migration path.
