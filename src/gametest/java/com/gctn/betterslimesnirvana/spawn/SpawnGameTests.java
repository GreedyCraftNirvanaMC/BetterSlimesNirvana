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
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.EventHooks;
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
        var pos = test.absolutePos(CENTER);
        test.assertTrue(SlimeSpawns.matchesOverworld(SlimeKind.JUNGLE, level, pos, registry.getHolderOrThrow(Biomes.JUNGLE)),
                "jungle habitat");
        test.assertTrue(SlimeSpawns.matchesOverworld(SlimeKind.SAND, level, pos, registry.getHolderOrThrow(Biomes.DESERT)),
                "desert habitat");
        test.assertTrue(SlimeSpawns.matchesOverworld(SlimeKind.ICE, level, pos, registry.getHolderOrThrow(Biomes.SNOWY_PLAINS)),
                "snowy habitat");
        for (SlimeKind kind : List.of(SlimeKind.SAND, SlimeKind.JUNGLE, SlimeKind.ICE)) {
            test.assertFalse(SlimeSpawns.matchesOverworld(kind, level, pos, plains), kind + " should not match temperate plains");
        }
        test.setBlock(CENTER.above(5), Blocks.STONE);
        test.assertFalse(SlimeSpawns.matchesOverworld(SlimeKind.BLACK, level, pos.atY(200), plains), "surface cave slime");
        // 放置方块后光照引擎需要若干刻才能完成天空光更新。
        test.succeedWhen(() -> test.assertTrue(SlimeSpawns.matchesOverworld(SlimeKind.BLACK, level, pos, plains), "covered cave"));
    }

    @GameTest(template = ARENA)
    public static void localOreDetection(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(CENTER);
        test.assertFalse(SlimeSpawns.hasOre(level, pos, Tags.Blocks.ORES_GOLD), "gold before placement");
        test.setBlock(CENTER.east(4), Blocks.DEEPSLATE_IRON_ORE);
        test.setBlock(CENTER.west(5), Blocks.GOLD_ORE);
        test.assertTrue(SlimeSpawns.hasOre(level, pos, Tags.Blocks.ORES_IRON), "deepslate iron in radius");
        test.assertFalse(SlimeSpawns.hasOre(level, pos, Tags.Blocks.ORES_GOLD), "outside ore search radius");
        test.setBlock(CENTER.below(), Blocks.GOLD_ORE);
        test.assertTrue(SlimeSpawns.hasOre(level, pos, Tags.Blocks.ORES_GOLD), "nearby gold");
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void oneRollPerNight(GameTestHelper test) {
        test.assertFalse(KingSpawn.isNight(12999), "daytime");
        test.assertTrue(KingSpawn.isNight(13000) && KingSpawn.isNight(22999), "night boundaries");
        test.assertFalse(KingSpawn.isNight(23000), "dawn");
        test.assertTrue(KingSpawn.isNight(24000L * 250_000L + 15000), "long-running world");
        var data = new KingNightData();
        test.assertTrue(data.claim(0), "first night was skipped");
        test.assertFalse(data.claim(0), "frozen time repeated the roll");
        var registries = test.getLevel().registryAccess();
        var restored = KingNightData.load(data.save(new CompoundTag(), registries), registries);
        test.assertFalse(restored.claim(0), "restart repeated the roll");
        test.assertTrue(restored.claim(1), "no roll on the following night");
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
        test.assertValueEqual(saved.getInt("WavesUsed"), 2, "consumed waves after reload");
        test.assertValueEqual(saved.getInt("WaveCooldown"), 27, "remaining delay after reload");
        test.assertValueEqual(copy.getHealth(), 80.0F, "injured king");
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void guardsUseClearSpaceAndRespectCap(GameTestHelper test) {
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
        KingSpawn.summonKnights(level, king, player, 0);
        test.assertEntityNotPresent(SlimeContent.type(SlimeKind.KNIGHT));
        for (int i = 0; i < 4; i++) {
            KingSpawn.summonKnights(level, king, player, 4);
        }
        List<NirvanaSlime> guards = test.findEntities(SlimeContent.type(SlimeKind.KNIGHT), 9, 2, 9, 10);
        test.assertValueEqual(guards.size(), 6, "guard cap");
        for (var guard : guards) {
            test.assertTrue(guard.isRoyalGuard() && guard.getSize() == 2 && guard.getTarget() == player, "guard state");
            test.assertTrue(level.noCollision(guard), "guard obstruction");
        }
        test.succeed();
    }

    @GameTest(template = ARENA, batch = "haunted_spacing")
    public static void hauntedSpawnsAvoidCrowding(GameTestHelper test) {
        var level = test.getLevel();
        var center = test.absolutePos(CENTER);
        // 单独分批运行，防止另两个飞行测试里的目标恰好落在同一个搜索范围内。
        test.assertTrue(SlimeSpawns.hasRoomForHaunted(level, center), "empty area must allow a spawn");
        var haunted = test.spawn(SlimeContent.type(SlimeKind.HAUNTED), CENTER);
        test.assertFalse(SlimeSpawns.hasRoomForHaunted(level, center.east(40)), "overlapping ranged attackers");
        test.assertTrue(SlimeSpawns.hasRoomForHaunted(level, center.above(32)), "another cave level blocked");
        test.assertTrue(SlimeSpawns.hasRoomForHaunted(level, center.east(55)), "distant spawn blocked");
        haunted.discard();
        test.assertTrue(SlimeSpawns.hasRoomForHaunted(level, center), "discarded slime blocked a spawn");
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
        test.runAtTickTime(50, () -> {
            Vec3 aim = player.getEyePosition().subtract(haunted.getEyePosition()).normalize();
            test.assertTrue(haunted.getLookAngle().dot(aim) > 0.9, "haunted slime charging while facing away");
        });
        test.succeedWhen(() -> {
            var skull = test.findOneEntity(EntityType.WITHER_SKULL);
            test.assertTrue(skull.getOwner() == haunted, "wither skull owner");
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
