package com.gctn.betterslimesnirvana.spawn;

import com.gctn.betterslimesnirvana.BetterSlimesNirvana;
import com.gctn.betterslimesnirvana.SlimeConfig;
import com.gctn.betterslimesnirvana.SlimeContent;
import com.gctn.betterslimesnirvana.SlimeKind;
import com.gctn.betterslimesnirvana.entity.KingSlime;
import com.gctn.betterslimesnirvana.entity.NirvanaSlime;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(BetterSlimesNirvana.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpawnGameTests {
    private static final String ARENA = "gametest/arena";
    private static final BlockPos CENTER = new BlockPos(9, 2, 9);

    @GameTest(template = ARENA)
    public static void spawnListAndPlacement(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos pos = test.absolutePos(CENTER);
        var zombie = new SpawnerData(EntityType.ZOMBIE, 100, 1, 4);
        var green = new SpawnerData(EntityType.SLIME, 100, 1, 4);
        var initial = WeightedRandomList.create(zombie, green);
        var first = EventHooks.getPotentialSpawns(level, MobCategory.MONSTER, pos, initial).unwrap();
        var second = EventHooks.getPotentialSpawns(level, MobCategory.MONSTER, pos, initial).unwrap();
        test.assertTrue(first.contains(zombie) && initial.unwrap().contains(green), "vanilla table mutated");
        test.assertValueEqual(first.contains(green), !SlimeConfig.REPLACE_VANILLA.getAsBoolean(), "replacement");
        for (SlimeKind kind : List.of(SlimeKind.BLUE, SlimeKind.RED, SlimeKind.YELLOW, SlimeKind.PURPLE, SlimeKind.KNIGHT)) {
            var candidates = first.stream().filter(entry -> entry.type == SlimeContent.type(kind)).toList();
            test.assertValueEqual(candidates.size(), 1, kind + " spawn entry count");
            test.assertTrue(second.contains(candidates.getFirst()), kind + " spawn selection lost its identity");
            test.assertValueEqual(candidates.getFirst().minCount, 1, kind + " minimum group size");
            test.assertValueEqual(candidates.getFirst().maxCount, kind.maxGroup, kind + " maximum group size");
            test.assertValueEqual(candidates.getFirst().getWeight().asInt(), SlimeConfig.weight(kind), kind + " configured weight");
        }
        for (SlimeKind kind : List.of(SlimeKind.KING, SlimeKind.HAUNTED, SlimeKind.SPECTRAL)) {
            test.assertTrue(first.stream().noneMatch(entry -> entry.type == SlimeContent.type(kind)), kind + " in Overworld list");
        }
        var special = WeightedRandomList.create(new SpawnerData(EntityType.WITCH, 1, 1, 1));
        test.assertTrue(EventHooks.getPotentialSpawns(level, MobCategory.MONSTER, pos, special) == special,
                "special structure list changed");
        test.assertTrue(EventHooks.getPotentialSpawns(level, MobCategory.CREATURE, pos, initial) == initial,
                "unrelated mob category changed");
        test.assertTrue(EventHooks.getPotentialSpawns(level, MobCategory.MONSTER, pos, WeightedRandomList.create())
                .unwrap().isEmpty(), "empty spawn table gained monsters");
        test.setBlock(CENTER.below(), Blocks.STONE);
        test.assertFalse(SpawnPlacements.checkSpawnRules(SlimeContent.type(SlimeKind.HAUNTED), level,
                MobSpawnType.NATURAL, pos, level.getRandom()), "haunted natural spawn outside the Nether");
        test.assertTrue(SpawnPlacements.checkSpawnRules(SlimeContent.type(SlimeKind.HAUNTED), level,
                MobSpawnType.SPAWNER, pos, level.getRandom()), "spawner blocked by natural habitat");
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void replacementAfterAnotherSpawnListener(GameTestHelper test) {
        var original = new SpawnerData(EntityType.SLIME, 100, 1, 4);
        var extra = new SpawnerData(EntityType.SLIME, 20, 2, 3);
        var skeleton = new SpawnerData(EntityType.SKELETON, 40, 2, 4);
        var initial = WeightedRandomList.create(original);
        var event = new LevelEvent.PotentialSpawns(test.getLevel(), MobCategory.MONSTER, test.absolutePos(CENTER), initial);
        // 其它模组先改过列表时，NeoForge 暴露的只读视图会随 add/remove 实时变化。
        event.addSpawnerData(extra);
        event.addSpawnerData(skeleton);
        boolean previous = SlimeConfig.REPLACE_VANILLA.getAsBoolean();
        try {
            SlimeConfig.REPLACE_VANILLA.set(true);
            SlimeSpawns.onPotentialSpawns(event);
        } finally {
            SlimeConfig.REPLACE_VANILLA.set(previous);
        }
        var result = event.getSpawnerDataList();
        test.assertTrue(result.stream().noneMatch(entry -> entry.type == EntityType.SLIME), "vanilla entries left behind");
        test.assertTrue(result.contains(skeleton), "lost a previous listener's entry");
        test.assertTrue(result.stream().anyMatch(entry -> entry.type == SlimeContent.type(SlimeKind.BLUE)), "no replacement");
        test.assertValueEqual(initial.unwrap(), List.of(original), "original biome table changed");
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void publishedSpawnDefaults(GameTestHelper test) {
        test.assertFalse(SlimeConfig.REPLACE_VANILLA.getAsBoolean(), "green slimes spawn alongside variants");
        test.assertValueEqual(SlimeConfig.KING_CHANCE.getAsDouble(), 6.0 / 101.0, "inclusive king roll");
        test.assertValueEqual(SlimeConfig.KNIGHTS_PER_WAVE.getAsInt(), 4, "knights per wave");
        test.assertValueEqual(SlimeConfig.SKULL_INTERVAL.getAsInt(), 60, "shot interval");
        for (SlimeKind kind : SlimeKind.values()) {
            int weight = switch (kind) {
                case BLUE -> 14;
                case RED -> 7;
                case YELLOW -> 4;
                case PURPLE -> 2;
                case BLACK -> 80;
                case JUNGLE, GOLD, SAND -> 20;
                case ICE -> 8;
                case SPECTRAL, HAUNTED -> 12;
                case IRON -> 40;
                case KNIGHT -> 6;
                case KING -> 0;
            };
            int group = switch (kind) {
                case BLUE, BLACK, JUNGLE, SAND -> 6;
                case RED -> 5;
                case YELLOW, PURPLE -> 4;
                case ICE, GOLD -> 3;
                case SPECTRAL, HAUNTED -> 1;
                case IRON -> 2;
                case KNIGHT -> 7;
                case KING -> 0;
            };
            test.assertValueEqual(kind.defaultWeight, weight, kind + " published weight");
            test.assertValueEqual(kind.maxGroup, group, kind + " published group");
            if (kind != SlimeKind.KING) {
                test.assertValueEqual(SlimeConfig.weight(kind), weight, kind + " configured weight");
            }
        }
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void otherDimensionsKeepTheirOwnVariants(GameTestHelper test) {
        for (var key : List.of(Level.NETHER, Level.END)) {
            var level = test.getLevel().getServer().getLevel(key);
            test.assertTrue(level != null, "Missing test dimension " + key.location());
            var expected = key == Level.NETHER ? SlimeKind.HAUNTED : SlimeKind.SPECTRAL;
            var original = new SpawnerData(EntityType.ENDERMAN, 10, 1, 4);
            var initial = WeightedRandomList.create(original);
            var entries = EventHooks.getPotentialSpawns(level, MobCategory.MONSTER, BlockPos.ZERO, initial).unwrap();
            test.assertTrue(entries.contains(original), "Lost the native spawn entry in " + key.location());
            test.assertValueEqual(entries.size(), 2, "unexpected additions in " + key.location());
            test.assertTrue(entries.stream().anyMatch(entry -> entry.type == SlimeContent.type(expected)
                    && entry.getWeight().asInt() == SlimeConfig.weight(expected)), "Missing " + expected);
        }
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void biomeAndCaveChecks(GameTestHelper test) {
        var level = test.getLevel();
        var registry = level.registryAccess().registryOrThrow(Registries.BIOME);
        var plains = registry.getHolderOrThrow(Biomes.PLAINS);
        for (var key : List.of(Biomes.JUNGLE, Biomes.SPARSE_JUNGLE, Biomes.BAMBOO_JUNGLE)) {
            test.assertTrue(SlimeSpawns.matchesBiome(SlimeKind.JUNGLE, level, registry.getHolderOrThrow(key)), "jungle " + key);
        }
        for (var key : List.of(Biomes.DESERT, Biomes.BADLANDS, Biomes.WINDSWEPT_SAVANNA)) {
            test.assertTrue(SlimeSpawns.matchesBiome(SlimeKind.SAND, level, registry.getHolderOrThrow(key)), "dry " + key);
        }
        for (var key : List.of(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU)) {
            test.assertFalse(SlimeSpawns.matchesBiome(SlimeKind.SAND, level, registry.getHolderOrThrow(key)), "savanna " + key);
        }
        test.assertTrue(SlimeSpawns.matchesBiome(SlimeKind.ICE, level, registry.getHolderOrThrow(Biomes.SNOWY_PLAINS)),
                "snowy habitat");
        for (SlimeKind kind : List.of(SlimeKind.SAND, SlimeKind.JUNGLE, SlimeKind.ICE)) {
            test.assertFalse(SlimeSpawns.matchesBiome(kind, level, plains), kind + " should not match temperate plains");
        }
        test.assertTrue(SlimeSpawns.matchesHeight(SlimeKind.BLACK, -64), "new lower world limit");
        test.assertTrue(SlimeSpawns.matchesHeight(SlimeKind.BLACK, 29), "upper black slime layer");
        test.setBlock(CENTER.above(5), Blocks.STONE);
        test.assertFalse(SlimeSpawns.matchesHeight(SlimeKind.BLACK, 30), "roof must not bypass height");
        test.assertFalse(SlimeSpawns.matchesHeight(SlimeKind.BLACK, 200), "surface cave slime");
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void metalHeightRulesIgnoreOres(GameTestHelper test) {
        // 在无矿、附近有矿、脚下有矿三种条件下检查所有合法高度，避免引入范围差一格的问题。
        for (var block : List.of(Blocks.STONE, Blocks.DEEPSLATE_IRON_ORE, Blocks.GOLD_ORE)) {
            test.setBlock(CENTER.east(4), block);
            test.setBlock(CENTER.below(), block);
            for (int y = -64; y < 320; y++) {
                test.assertValueEqual(SlimeSpawns.matchesHeight(SlimeKind.IRON, y), 2 < y && y < 58, "iron at " + y);
                test.assertValueEqual(SlimeSpawns.matchesHeight(SlimeKind.GOLD, y), 4 < y && y < 29, "gold at " + y);
            }
        }
        test.succeed();
    }

    @GameTest(template = ARENA, batch = "slime_biomes")
    public static void newArrivalsAdaptToTheirBiome(GameTestHelper test) {
        var level = test.getLevel();
        var entries = List.of(Biomes.DESERT, Biomes.JUNGLE, Biomes.SNOWY_PLAINS);
        var variants = List.of(SlimeKind.SAND, SlimeKind.JUNGLE, SlimeKind.ICE);
        for (int i = 0; i < entries.size(); i++) {
            test.setBiome(entries.get(i));
            var expected = variants.get(i);
            for (var kind : List.of(SlimeKind.BLUE, SlimeKind.RED, SlimeKind.YELLOW, SlimeKind.PURPLE)) {
                var source = test.spawn(SlimeContent.type(kind), CENTER);
                source.setNoAi(true);
                source.addTag("biome_test");
                source.setSize(3, true);
                source.tick();
                test.assertTrue(source.isRemoved(), kind + " should be converted in " + entries.get(i));
                var converted = test.findOneEntity(SlimeContent.type(expected));
                test.assertTrue(converted.isNoAi() && converted.getTags().contains("biome_test"), "control flags lost");
                test.assertTrue(List.of(1, 2, 4).contains(converted.getSize()), "conversion should reroll size");
                test.assertValueEqual(converted.getHealth(), converted.getMaxHealth(), "conversion health");
                converted.discard();
            }
            for (var type : List.of(EntityType.SLIME, SlimeContent.type(SlimeKind.BLACK), SlimeContent.type(SlimeKind.IRON))) {
                var unchanged = test.spawn(type, CENTER);
                unchanged.setNoAi(true);
                unchanged.tick();
                test.assertTrue(unchanged.isAlive(), "non-convertible slime changed in " + entries.get(i));
                unchanged.discard();
            }
            var candidate = WeightedRandomList.create(new SpawnerData(EntityType.ZOMBIE, 1, 1, 1));
            var list = EventHooks.getPotentialSpawns(level, MobCategory.MONSTER, test.absolutePos(CENTER), candidate).unwrap();
            test.assertTrue(list.stream().anyMatch(e -> e.type == SlimeContent.type(expected)
                    && e.getWeight().asInt() == expected.defaultWeight && e.minCount == 1 && e.maxCount == expected.maxGroup),
                    expected + " direct group entry");
        }
        test.setBiome(Biomes.PLAINS);
        test.succeed();
    }

    @GameTest(template = ARENA, batch = "slime_biomes")
    public static void placementUsesVanillaOnlyForSandAndIce(GameTestHelper test) {
        var level = test.getLevel();
        BlockPos pos = test.absolutePos(CENTER);
        test.setBlock(CENTER.below(), Blocks.STONE);
        test.setBlock(CENTER.east(), Blocks.SEA_LANTERN);
        for (var kind : List.of(SlimeKind.SAND, SlimeKind.ICE, SlimeKind.JUNGLE, SlimeKind.BLUE)) {
            test.setBiome(switch (kind) {
                case SAND -> Biomes.DESERT;
                case ICE -> Biomes.SNOWY_PLAINS;
                case JUNGLE -> Biomes.JUNGLE;
                default -> Biomes.PLAINS;
            });
            var actual = RandomSource.create(5127);
            var reference = RandomSource.create(5127);
            int successes = 0;
            for (int trial = 0; trial < 256; trial++) {
                boolean expected = !level.isFlat() || reference.nextInt(4) == 0;
                if (expected && (kind == SlimeKind.SAND || kind == SlimeKind.ICE)) {
                    expected = Slime.checkSlimeSpawnRules(
                            EntityType.SLIME, level, MobSpawnType.NATURAL, pos, reference);
                }
                boolean allowed = SpawnPlacements.checkSpawnRules(SlimeContent.type(kind), level, MobSpawnType.NATURAL, pos, actual);
                test.assertValueEqual(allowed, expected, kind + " light and flat-world filter " + trial);
                if (allowed) {
                    successes++;
                }
            }
            if (kind == SlimeKind.BLUE || kind == SlimeKind.JUNGLE) {
                test.assertTrue(successes > 0, "bright-ground spawns are permitted");
            }
        }
        test.setBiome(Biomes.PLAINS);
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void encounterOffsets(GameTestHelper test) {
        var source = new Vec3(7.25, -31.5, 9.75);
        for (int radius : List.of(5, 150)) {
            int height = radius == 5 ? 1 : 5;
            var random = RandomSource.create(587);
            boolean[] x = new boolean[2 * radius];
            boolean[] z = new boolean[2 * radius];
            for (int i = 0; i < 5000; i++) {
                var delta = KingSpawn.offset(source, random, radius, height).subtract(source);
                test.assertTrue(delta.x >= -radius && delta.x < radius && delta.z >= -radius && delta.z < radius,
                        "event coordinate bounds");
                test.assertTrue(delta.y == height && delta.x == (int) delta.x && delta.z == (int) delta.z,
                        "event offsets preserve fractional coordinates");
                x[(int) delta.x + radius] = true;
                z[(int) delta.z + radius] = true;
            }
            for (int i = 0; i < 2 * radius; i++) {
                test.assertTrue(x[i] && z[i], "both axes must reach offset " + (i - radius));
            }
        }
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void twoPhasesEachDawnAndDusk(GameTestHelper test) {
        test.assertFalse(KingSpawn.isBoundary(24000, 24000), "world must be older than one day");
        test.assertFalse(KingSpawn.isBoundary(200, 36000), "advancing the clock must not age the world");
        test.assertTrue(KingSpawn.isBoundary(24001, 0), "dawn");
        test.assertTrue(KingSpawn.isBoundary(36000, 12000), "dusk");
        test.assertFalse(KingSpawn.isBoundary(36001, 12001), "after dusk");
        test.assertFalse(KingSpawn.isBoundary(48000, 23999), "before dawn");
        test.assertTrue(KingSpawn.isBoundary(50000, 24000L * 250_000L), "long-running world");
        var data = new KingNightData();
        test.assertTrue(data.claim(12000, false), "first phase skipped");
        test.assertFalse(data.claim(12000, false), "frozen time repeated the first roll");
        var registries = test.getLevel().registryAccess();
        var restored = KingNightData.load(data.save(new CompoundTag(), registries), registries);
        test.assertFalse(restored.claim(12000, false), "restart repeated the roll");
        test.assertTrue(restored.claim(12000, true), "second phase skipped on restart");
        test.assertFalse(restored.claim(12000, true), "frozen time repeated the second roll");
        test.assertTrue(restored.claim(24000, false) && restored.claim(24000, true), "next dawn");
        var old = new CompoundTag();
        old.putLong("LastNight", 5);
        var migrated = KingNightData.load(old, registries);
        test.assertFalse(migrated.claim(132000, false) || migrated.claim(132000, true), "old night rolled again");
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void waveProgressSurvivesReload(GameTestHelper test) {
        var type = SlimeContent.type(SlimeKind.KING);
        var king = type.create(test.getLevel());
        var state = new CompoundTag();
        state.putInt("WavesUsed", 2);
        state.putInt("WaveCooldown", 27);
        state.putFloat("Health", 80.0F);
        king.load(state);
        var copy = type.create(test.getLevel());
        copy.load(king.saveWithoutId(new CompoundTag()));
        var saved = copy.saveWithoutId(new CompoundTag());
        test.assertFalse(saved.contains("WavesUsed"), "obsolete three-wave cap was preserved");
        test.assertValueEqual(saved.getInt("WaveCooldown"), 27, "remaining delay after reload");
        test.assertValueEqual(copy.getHealth(), 80.0F, "injured king");
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void guardsUseClearSpaceAndRepeat(GameTestHelper test) {
        var level = test.getLevel();
        var king = (KingSlime) test.spawn(SlimeContent.type(SlimeKind.KING), CENTER);
        king.setNoAi(true);
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "SlimeTester"));
        player.setPos(Vec3.atCenterOf(test.absolutePos(CENTER.east(8))));
        for (int x = 0; x < 19; x++) {
            for (int z = 0; z < 19; z++) {
                test.setBlock(x, 1, z, Blocks.STONE);
            }
        }
        king.setTarget(player);
        KingSpawn.summonKnights(level, king, 0);
        test.assertEntityNotPresent(SlimeContent.type(SlimeKind.KNIGHT));
        for (int i = 0; i < 4; i++) {
            KingSpawn.summonKnights(level, king, 4);
        }
        List<NirvanaSlime> guards = test.findEntities(SlimeContent.type(SlimeKind.KNIGHT), 9, 2, 9, 10);
        test.assertValueEqual(guards.size(), 16, "four waves of four guards");
        for (var guard : guards) {
            test.assertTrue(guard.isRoyalGuard() && guard.getSize() == 2 && guard.getTarget() == player, "guard state");
            test.assertTrue(level.noCollision(guard), "guard obstruction");
            Vec3 delta = guard.position().subtract(king.position());
            test.assertTrue(delta.x >= -5 && delta.x <= 4 && delta.z >= -5 && delta.z <= 4 && delta.y == 1,
                    "guard position");
        }
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void guardsCannotSpawnInWallsOrLiquids(GameTestHelper test) {
        var level = test.getLevel();
        var king = (KingSlime) test.spawn(SlimeContent.type(SlimeKind.KING), CENTER);
        king.setNoAi(true);
        for (var block : List.of(Blocks.STONE, Blocks.WATER)) {
            for (int x = 3; x <= 15; x++) {
                for (int z = 3; z <= 15; z++) {
                    test.setBlock(x, 3, z, block);
                }
            }
            KingSpawn.summonKnights(level, king, 4);
            test.assertEntityNotPresent(SlimeContent.type(SlimeKind.KNIGHT));
        }
        test.succeed();
    }

    @GameTest(template = ARENA, batch = "haunted_spacing")
    public static void hauntedSpawnsUseGroundWithoutSpacingCap(GameTestHelper test) {
        // 用同一位置的有效地面检查下界变种。附近已有同类时不附加上一版的 48 格禁刷范围。
        test.setBiome(Biomes.NETHER_WASTES);
        test.setBlock(CENTER.below(), Blocks.NETHERRACK);
        var level = test.getLevel();
        var center = test.absolutePos(CENTER);
        var type = SlimeContent.type(SlimeKind.HAUNTED);
        var haunted = test.spawn(type, CENTER.east(3));
        for (int trial = 0; trial < 2; trial++) {
            var random = RandomSource.create(5281);
            boolean allowed = false;
            for (int i = 0; i < 32; i++) {
                allowed |= SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.NATURAL, center, random);
            }
            test.assertTrue(allowed, "haunted placement with neighbor present " + (trial == 0));
            haunted.discard();
        }
        test.setBlock(CENTER.below(), Blocks.AIR);
        test.assertFalse(SpawnPlacements.isSpawnPositionOk(type, level, center), "unsupported air spawn");
        test.setBiome(Biomes.PLAINS);
        test.succeed();
    }

    @GameTest(template = ARENA, timeoutTicks = 90)
    public static void hauntedSlimeFliesAndFires(GameTestHelper test) {
        var haunted = test.spawn(SlimeContent.type(SlimeKind.HAUNTED), 3, 2, 9);
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(16, 2, 9))));
        haunted.setSize(1, true);
        haunted.setTarget(player);
        double initialY = haunted.getY();
        test.runAtTickTime(12, () -> {
            Vec3 aim = player.getEyePosition().subtract(haunted.getEyePosition()).normalize();
            test.assertTrue(haunted.getLookAngle().dot(aim) > 0.9, "haunted slime charging while facing away");
        });
        test.succeedWhen(() -> {
            var skull = test.findOneEntity(EntityType.WITHER_SKULL);
            test.assertTrue(skull.getOwner() == haunted, "wither skull owner");
            test.assertTrue(test.getTick() >= 18 && test.getTick() <= 22, "first shot at AI tick 20");
            test.assertTrue(haunted.getY() > initialY + 1.0, "haunted slime did not hover");
            Vec3 aim = player.getEyePosition().subtract(haunted.getEyePosition()).normalize();
            test.assertTrue(haunted.getLookAngle().dot(aim) > 0.9, "haunted slime fired while facing away");
            skull.discard();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 125)
    public static void hauntedSlimeRequiresLineOfSight(GameTestHelper test) {
        var haunted = test.spawn(SlimeContent.type(SlimeKind.HAUNTED), 3, 2, 9);
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(16, 2, 9))));
        haunted.setTarget(player);
        // 墙挡住第一个攻击窗口。移除后还需重新蓄力，不能隔墙完成蓄力后马上射击。
        for (int y = 1; y <= 10; y++) {
            test.setBlock(9, y, 9, Blocks.STONE);
        }
        test.runAtTickTime(70, () -> {
            test.assertFalse(haunted.hasLineOfSight(player), "test wall failed to block vision");
            for (int y = 1; y <= 10; y++) {
                test.setBlock(9, y, 9, Blocks.AIR);
            }
        });
        test.onEachTick(() -> {
            if (test.getTick() < 88) {
                test.assertEntityNotPresent(EntityType.WITHER_SKULL);
            }
        });
        test.succeedWhen(() -> {
            test.assertTrue(test.getTick() >= 88, "warning interval");
            var skull = test.findOneEntity(EntityType.WITHER_SKULL);
            test.assertTrue(skull.getOwner() == haunted, "unobstructed shot");
            skull.discard();
        });
    }
}
