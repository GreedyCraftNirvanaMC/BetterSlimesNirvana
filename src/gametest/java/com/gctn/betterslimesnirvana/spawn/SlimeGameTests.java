package com.gctn.betterslimesnirvana.spawn;

import com.gctn.betterslimesnirvana.BetterSlimesNirvana;
import com.gctn.betterslimesnirvana.SlimeContent;
import com.gctn.betterslimesnirvana.SlimeKind;
import com.gctn.betterslimesnirvana.entity.NirvanaSlime;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(BetterSlimesNirvana.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SlimeGameTests {
    private static final String ARENA = "gametest/arena";
    private static final BlockPos CENTER = new BlockPos(9, 2, 9);

    @GameTest(template = ARENA)
    public static void eggsAndAttributes(GameTestHelper test) {
        float previousHealth = 0;
        double previousDamage = 0;
        int ballCount = 0;
        test.assertValueEqual(SlimeKind.values().length, 14, "variant count");
        for (SlimeKind kind : SlimeKind.values()) {
            var type = SlimeContent.type(kind);
            SpawnEggItem egg = (SpawnEggItem) SlimeContent.egg(kind);
            test.assertTrue(egg.spawnsEntity(egg.getDefaultInstance(), type), kind + " egg mismatch");
            var slime = type.create(test.getLevel());
            test.assertTrue(slime != null && slime.kind() == kind, kind + " factory mismatch");
            slime.setSize(4, true);
            test.assertValueEqual(slime.getHealth(), slime.getMaxHealth(), kind + " spawn health");
            if (kind == SlimeKind.KING) {
                test.assertValueEqual(slime.getSize(), 8, "king size");
            }
            if (kind.hasColoredBall()) {
                ballCount++;
                var ball = SlimeContent.ball(kind).getDefaultInstance();
                test.assertTrue(ball.is(Tags.Items.SLIME_BALLS) && ball.is(ItemTags.FROG_FOOD), kind + " item tags");
            }
            if (kind.isMetal()) {
                test.assertValueEqual(slime.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 1.0, "metal knockback");
                test.assertValueEqual(slime.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE), 1.0, "blast knockback");
            }
            if (kind == SlimeKind.HAUNTED) {
                test.assertTrue(slime.fireImmune() && slime.getGravity() == 0, "haunted flight and fire immunity");
            }
        }
        test.assertValueEqual(ballCount, 5, "colored ball count");
        for (var color : List.of(SlimeKind.BLUE, SlimeKind.RED, SlimeKind.YELLOW, SlimeKind.PURPLE)) {
            var slime = SlimeContent.type(color).create(test.getLevel());
            slime.setSize(4, true);
            test.assertTrue(slime.getMaxHealth() > previousHealth, color + " health progression");
            test.assertTrue(slime.getAttributeValue(Attributes.ATTACK_DAMAGE) > previousDamage, color + " damage progression");
            previousHealth = slime.getMaxHealth();
            previousDamage = slime.getAttributeValue(Attributes.ATTACK_DAMAGE);
        }
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void metalSlimesResistHits(GameTestHelper test) {
        for (SlimeKind kind : List.of(SlimeKind.IRON, SlimeKind.GOLD, SlimeKind.BLUE)) {
            var slime = SlimeContent.type(kind).create(test.getLevel());
            slime.setSize(2, true);
            var before = slime.getDeltaMovement();
            slime.knockback(0.5, 1.0, 0.0);
            test.assertValueEqual(slime.getDeltaMovement().equals(before), kind.isMetal(), kind + " knockback response");
        }
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void savedSizeAndHealth(GameTestHelper test) {
        for (SlimeKind kind : SlimeKind.values()) {
            var type = SlimeContent.type(kind);
            var original = type.create(test.getLevel());
            original.setSize(4, true);
            original.setCustomName(Component.literal(kind.id));
            original.setHealth(7.5F);
            if (kind == SlimeKind.KNIGHT) {
                original.markRoyalGuard();
            }
            CompoundTag data = original.saveWithoutId(new CompoundTag());
            test.assertValueEqual(data.getInt("Size"), original.getSize() - 1, "stored size");
            var copy = type.create(test.getLevel());
            copy.load(data);
            test.assertValueEqual(copy.getHealth(), 7.5F, kind + " saved health");
            test.assertValueEqual(copy.getMaxHealth(), original.getMaxHealth(), kind + " maximum health");
            test.assertValueEqual(copy.getSize(), original.getSize(), kind + " size");
            test.assertValueEqual(copy.getName().getString(), kind.id, kind + " name");
            test.assertValueEqual(copy.isRoyalGuard(), kind == SlimeKind.KNIGHT, "guard marker");
        }
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void sizeOnlySummon(GameTestHelper test) {
        for (SlimeKind kind : SlimeKind.values()) {
            var slime = SlimeContent.type(kind).create(test.getLevel());
            var data = new CompoundTag();
            data.putInt("Size", 3);
            slime.load(data);
            test.assertValueEqual(slime.getHealth(), slime.getMaxHealth(), kind + " size-only summon");
            data.putFloat("Health", 2.0F);
            slime.load(data);
            test.assertValueEqual(slime.getHealth(), 2.0F, kind + " explicit health");
        }
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void naturalVariantSplits(GameTestHelper test) {
        for (SlimeKind kind : SlimeKind.values()) {
            if (kind == SlimeKind.KING) {
                continue;
            }
            var type = SlimeContent.type(kind);
            var slime = test.spawn(type, CENTER);
            slime.setSize(4, true);
            slime.setNoAi(true);
            slime.setHealth(0);
            slime.remove(Entity.RemovalReason.KILLED);
            List<NirvanaSlime> children = test.findEntities(type, 9, 2, 9, 5);
            test.assertTrue(children.size() >= 2 && children.size() <= 4, kind + " split count");
            for (var child : children) {
                test.assertTrue(child.kind() == kind && child.getSize() == 2 && child.isNoAi(), kind + " split inheritance");
                test.assertValueEqual(child.getHealth(), child.getMaxHealth(), kind + " child health");
                child.discard();
            }
        }
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void bossAndGuardsNeverMultiply(GameTestHelper test) {
        for (SlimeKind kind : List.of(SlimeKind.KING, SlimeKind.KNIGHT)) {
            var type = SlimeContent.type(kind);
            var slime = test.spawn(type, CENTER);
            if (kind == SlimeKind.KNIGHT) {
                slime.setSize(2, true);
                slime.markRoyalGuard();
            }
            slime.setHealth(0);
            slime.remove(Entity.RemovalReason.KILLED);
            test.assertEntityNotPresent(type);
        }
        test.succeed();
    }

    @GameTest(template = ARENA)
    public static void craftingWithEveryColor(GameTestHelper test) {
        for (SlimeKind kind : SlimeKind.values()) {
            if (!kind.hasColoredBall()) {
                continue;
            }
            var ball = SlimeContent.ball(kind);
            craft(test, Items.SLIME_BALL, 1, 1, ball);
            craft(test, Items.STICKY_PISTON, 1, 1, ball, Items.PISTON);
            craft(test, Items.MAGMA_CREAM, 1, 2, Items.BLAZE_POWDER, ball);
            craft(test, Items.LEAD, 2, 3, Items.STRING, Items.STRING, Items.AIR,
                    Items.STRING, ball, Items.AIR, Items.AIR, Items.AIR, Items.STRING);
            craft(test, Items.SLIME_BLOCK, 1, 3, ball, ball, ball, ball, ball, ball, ball, ball, ball);
            var plain = Items.SLIME_BALL;
            craft(test, Items.SLIME_BLOCK, 1, 3, plain, plain, plain, plain, plain, plain, plain, plain, ball);
        }
        craft(test, Items.STICKY_PISTON, 1, 1, Items.SLIME_BALL, Items.PISTON);
        test.succeed();
    }

    private static void craft(GameTestHelper test, ItemLike result, int count, int width, ItemLike... inputs) {
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemLike input : inputs) {
            stacks.add(input == Items.AIR ? ItemStack.EMPTY : new ItemStack(input));
        }
        var grid = CraftingInput.of(width, inputs.length / width, stacks);
        var match = test.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, test.getLevel());
        test.assertTrue(match.isPresent(), "No crafting recipe for " + stacks);
        ItemStack output = match.orElseThrow().value().assemble(grid, test.getLevel().registryAccess());
        test.assertTrue(output.is(result.asItem()) && output.getCount() == count, "Incorrect result for " + stacks);
    }

    @GameTest(template = ARENA)
    public static void lootBySizeAndFrog(GameTestHelper test) {
        var level = test.getLevel();
        var frog = EntityType.FROG.create(level);
        for (SlimeKind kind : SlimeKind.values()) {
            var slime = SlimeContent.type(kind).create(level);
            var table = level.getServer().reloadableRegistries().getLootTable(slime.getLootTable());
            var params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.THIS_ENTITY, slime)
                    .withParameter(LootContextParams.ORIGIN, slime.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic());
            slime.setSize(4, true);
            var largeDrops = table.getRandomItems(params.create(LootContextParamSets.ENTITY), 137L);
            test.assertFalse(Frog.canEat(slime), "Frog accepted a large slime");
            if (kind == SlimeKind.KING) {
                test.assertValueEqual(largeDrops.size(), 5, "king rewards");
                for (SlimeKind color : SlimeKind.values()) {
                    if (color.hasColoredBall()) {
                        test.assertTrue(largeDrops.stream().anyMatch(drop -> drop.is(SlimeContent.ball(color))
                                && drop.getCount() >= 2 && drop.getCount() <= 4), color + " king reward");
                    }
                }
                continue;
            }
            test.assertTrue(largeDrops.isEmpty(), kind + " large slime must split before dropping items");
            slime.setSize(1, true);
            test.assertTrue(Frog.canEat(slime), kind + " missing frog food tag");
            var expected = kind.hasColoredBall() ? SlimeContent.ball(kind) :
                    kind == SlimeKind.KNIGHT ? SlimeContent.ball(SlimeKind.BLUE) : Items.SLIME_BALL;
            // 原版的青蛙谓词检查伤害来源中的攻击者，不能只填写掉落上下文的攻击实体。
            var drops = table.getRandomItems(params.withParameter(LootContextParams.ATTACKING_ENTITY, frog)
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().mobAttack(frog))
                    .create(LootContextParamSets.ENTITY), 871L);
            test.assertTrue(drops.stream().anyMatch(stack -> stack.is(expected) && stack.getCount() == 1),
                    kind + " frog drop must include one matching ball");
        }
        test.succeed();
    }
}
