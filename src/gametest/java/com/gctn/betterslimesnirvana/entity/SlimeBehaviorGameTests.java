package com.gctn.betterslimesnirvana.entity;

import com.gctn.betterslimesnirvana.BetterSlimesNirvana;
import com.gctn.betterslimesnirvana.SlimeConfig;
import com.gctn.betterslimesnirvana.SlimeContent;
import com.gctn.betterslimesnirvana.SlimeKind;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(BetterSlimesNirvana.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SlimeBehaviorGameTests {
    private static final String ARENA = "gametest/arena";
    private static final BlockPos CENTER = new BlockPos(9, 2, 9);

    @GameTest(template = ARENA)
    public static void splitOddsMatchLegacyRolls(GameTestHelper test) {
        test.assertValueEqual(SlimeConfig.SPLIT_CHANCE.getAsInt(), 50, "default split roll limit");
        for (int limit = 0; limit <= 100; limit++) {
            int successes = 0;
            for (int roll = 0; roll < 200; roll++) {
                if (NirvanaSlime.shouldSplit(limit, roll)) {
                    successes++;
                }
            }
            test.assertValueEqual(successes, Math.max(0, limit - 1), "winning rolls out of 200 at " + limit);
        }
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void liveSplitTimingAndReload(GameTestHelper test) {
        var type = SlimeContent.type(SlimeKind.RED);
        var parent = type.create(test.getLevel());
        parent.setPos(test.absolutePos(CENTER).getBottomCenter());
        parent.setSize(4, true);
        parent.setHealth(12);
        // 只推进实体 AI，排除随机跳跃对随机序列和计时边界的影响。母体未加入世界，查询只会返回子代。
        long seed = 0;
        while (RandomSource.create(seed).nextInt(200) >= 49) {
            seed++;
        }
        for (int tick = 1; tick <= 201; tick++) {
            parent.getRandom().setSeed(seed);
            parent.customServerAiStep();
        }
        test.assertEntityNotPresent(type);
        var restored = type.create(test.getLevel());
        restored.load(parent.saveWithoutId(new CompoundTag()));
        for (int cycle = 1; cycle <= 2; cycle++) {
            restored.getRandom().setSeed(seed);
            restored.customServerAiStep();
            var child = test.findOneEntity(type);
            test.assertValueEqual(child.getSize(), 1, "live child size");
            test.assertValueEqual(child.getHealth(), 1.5F, "live child health");
            test.assertValueEqual(restored.getSize(), 4, "parent size");
            test.assertValueEqual(restored.getHealth(), 12.0F, "parent health");
            child.discard();
            for (int tick = 0; tick < 200; tick++) {
                restored.getRandom().setSeed(seed);
                restored.customServerAiStep();
            }
            test.assertEntityNotPresent(type);
        }
        restored.setSize(1, true);
        restored.getRandom().setSeed(seed);
        restored.customServerAiStep();
        test.assertEntityNotPresent(type);
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void timedKnightsAtFullHealthWithoutTarget(GameTestHelper test) {
        var type = SlimeContent.type(SlimeKind.KNIGHT);
        var king = (KingSlime) test.spawn(SlimeContent.type(SlimeKind.KING), CENTER);
        test.assertTrue(king.getTarget() == null && king.getHealth() == 81, "king initial state");
        for (int i = 0; i < 240; i++) {
            king.customServerAiStep();
        }
        test.assertEntityNotPresent(type);
        test.assertValueEqual(king.saveWithoutId(new CompoundTag()).getInt("WaveCooldown"), 1, "one tick left");
        king.customServerAiStep();
        var guards = test.findEntities(type, 9, 2, 9, 10);
        test.assertValueEqual(guards.size(), 4, "first wave at AI tick 241");
        test.assertValueEqual(king.saveWithoutId(new CompoundTag()).getInt("WaveCooldown"), 241, "reset delay");
        for (var guard : guards) {
            test.assertTrue(guard.isRoyalGuard() && guard.getTarget() == null, "untargeted royal guard");
            test.assertValueEqual(guard.getHealth(), 8.0F, "guard HP");
        }
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void hauntedSkullCadence(GameTestHelper test) {
        var haunted = (HauntedSlime) test.spawn(SlimeContent.type(SlimeKind.HAUNTED), 3, 2, 9);
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(16, 2, 9))));
        haunted.setTarget(player);
        for (int tick = 1; tick <= 80; tick++) {
            haunted.customServerAiStep();
            if (tick == 20 || tick == 80) {
                var skull = test.findOneEntity(EntityType.WITHER_SKULL);
                test.assertTrue(skull.getOwner() == haunted, "projectile owner");
                test.assertTrue(Math.abs(skull.getX() - haunted.getX() - 4) < 0.01, "four-block muzzle offset");
                test.assertTrue(Math.abs(skull.getY() - haunted.getY(0.5) - 0.5) < 0.01, "projectile height");
                skull.discard();
            } else {
                test.assertEntityNotPresent(EntityType.WITHER_SKULL);
            }
        }
        // 视线阻断时，负值冷却计时器不应推进。
        test.setBlock(9, 2, 9, Blocks.STONE);
        test.setBlock(9, 3, 9, Blocks.STONE);
        for (int i = 0; i < 61; i++) {
            haunted.customServerAiStep();
        }
        test.assertEntityNotPresent(EntityType.WITHER_SKULL);
        test.setBlock(9, 2, 9, Blocks.AIR);
        test.setBlock(9, 3, 9, Blocks.AIR);
        for (int i = 0; i < 59; i++) {
            haunted.customServerAiStep();
        }
        test.assertEntityNotPresent(EntityType.WITHER_SKULL);
        haunted.customServerAiStep();
        test.assertEntityPresent(EntityType.WITHER_SKULL);
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void migratePreviousBalanceOnce(GameTestHelper test) {
        for (var kind : List.of(SlimeKind.BLACK, SlimeKind.KING, SlimeKind.KNIGHT, SlimeKind.HAUNTED)) {
            var type = SlimeContent.type(kind);
            var old = type.create(test.getLevel());
            boolean king = kind == SlimeKind.KING;
            old.setSize(4, true);
            old.getAttribute(Attributes.MAX_HEALTH).setBaseValue(king ? 192 : 24);
            old.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(king ? 10 : 5);
            old.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(king || kind == SlimeKind.HAUNTED ? 48 : 16);
            old.getAttribute(Attributes.ARMOR).setBaseValue(kind == SlimeKind.KNIGHT ? 6 : 0);
            old.setHealth(king ? 42 : old.getMaxHealth());
            var saved = old.saveWithoutId(new CompoundTag());
            saved.remove("SplitDelay");
            saved.putInt("Size", king ? 7 : 3);
            var migrated = type.create(test.getLevel());
            migrated.load(saved);
            int expectedSize = king ? 9 : 4;
            test.assertValueEqual(migrated.getSize(), expectedSize, "migrated size");
            test.assertValueEqual(migrated.getMaxHealth(), (float) (expectedSize * expectedSize * kind.power), "migrated HP");
            test.assertValueEqual(migrated.getHealth(), king ? 42.0F : migrated.getMaxHealth(), "migrated injury");
            test.assertValueEqual(migrated.getArmorValue(), 0, "migrated armor");
            test.assertValueEqual(migrated.getAttributeBaseValue(Attributes.FOLLOW_RANGE), 16.0, "migrated range");
            // 在新版本手动修改过的属性不得在下次读档时再次被迁移覆盖。
            migrated.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(13);
            var copy = type.create(test.getLevel());
            copy.load(migrated.saveWithoutId(new CompoundTag()));
            test.assertValueEqual(copy.getAttributeValue(Attributes.ATTACK_DAMAGE), 13.0, "custom damage after migration");
        }
        test.succeed();
    }
}
