package com.gctn.betterslimesnirvana.data;

import com.gctn.betterslimesnirvana.SlimeContent;
import com.gctn.betterslimesnirvana.SlimeKind;
import java.util.Arrays;
import java.util.stream.Stream;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.SlimePredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.EntityLootSubProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

final class SlimeLoot extends EntityLootSubProvider {
    SlimeLoot(HolderLookup.Provider registries) {
        super(FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected Stream<EntityType<?>> getKnownEntityTypes() {
        return Arrays.stream(SlimeKind.values()).map(SlimeContent::type);
    }

    @Override
    public void generate() {
        for (SlimeKind kind : SlimeKind.values()) {
            if (kind == SlimeKind.KING) {
                add(SlimeContent.type(kind), kingLoot());
                continue;
            }
            // 大型个体先分裂。青蛙在 1.12.2 尚不存在，沿用移植版保证产出一颗黏液球的规则。
            var tiny = LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS,
                    EntityPredicate.Builder.entity().subPredicate(SlimePredicate.sized(MinMaxBounds.Ints.exactly(1))));
            Item frogBall = kind.hasColoredBall() ? SlimeContent.ball(kind)
                    : kind == SlimeKind.KNIGHT ? SlimeContent.ball(SlimeKind.BLUE) : Items.SLIME_BALL;
            add(SlimeContent.type(kind), LootTable.lootTable()
                    .withPool(tinyLoot(kind).when(tiny).when(killedByFrog().invert()))
                    .withPool(pool(1).add(LootItem.lootTableItem(frogBall)).when(tiny).when(killedByFrog())));
        }
    }

    private LootTable.Builder kingLoot() {
        // 两个独立奖池，每次抽中后再决定个数。0 也是合法结果，不能把各颜色改成保底掉落。
        return LootTable.lootTable()
                .withPool(pool(3).add(ball(SlimeKind.RED, 3, 2)).add(ball(SlimeKind.YELLOW, 2, 2))
                        .add(ball(SlimeKind.BLUE, 10, 2)))
                .withPool(pool(6).add(drop(Items.GOLD_INGOT, 6, 2)).add(drop(Items.IRON_INGOT, 5, 3))
                        .add(drop(Items.EMERALD, 3, 1)).add(drop(Items.DIAMOND, 2, 1)));
    }

    private LootPool.Builder tinyLoot(SlimeKind kind) {
        return switch (kind) {
            case BLUE, RED, YELLOW, PURPLE, BLACK -> pool(1).add(ball(kind, 1, 2));
            case HAUNTED -> pool(1).add(ball(SlimeKind.RED, 1, 2));
            case SPECTRAL -> pool(1).add(ball(SlimeKind.BLACK, 3, 2)).add(ball(SlimeKind.PURPLE, 2, 2))
                    .add(drop(Items.ENDER_PEARL, 1, 1));
            case GOLD -> pool(2).add(ball(SlimeKind.YELLOW, 10, 1)).add(drop(Items.GOLD_NUGGET, 4, 1))
                    .add(drop(Items.GOLD_INGOT, 2, 1));
            case ICE -> localLoot(SlimeContent.ball(SlimeKind.BLUE), Items.ICE, Items.PACKED_ICE);
            case SAND -> localLoot(SlimeContent.ball(SlimeKind.YELLOW), Items.SAND, Items.IRON_NUGGET);
            case JUNGLE -> localLoot(Items.SLIME_BALL, Items.VINE, Items.GOLD_NUGGET);
            case IRON -> localLoot(SlimeContent.ball(SlimeKind.RED), Items.IRON_NUGGET, Items.IRON_INGOT);
            case KNIGHT -> localLoot(SlimeContent.ball(SlimeKind.BLUE), Items.IRON_HELMET, Items.IRON_NUGGET);
            case KING -> throw new IllegalArgumentException("The king uses its own two loot pools");
        };
    }

    private LootPool.Builder localLoot(Item ball, Item common, Item uncommon) {
        // 旧物品 red_flower 的默认元数据 0 对应现在的虞美人。
        return pool(2).add(drop(ball, 8, 1)).add(drop(common, 4, 1)).add(drop(uncommon, 3, 1))
                .add(drop(Items.POPPY, 1, 1));
    }

    private static LootPool.Builder pool(int rolls) {
        return LootPool.lootPool().setRolls(ConstantValue.exactly(rolls));
    }

    private LootPoolEntryContainer.Builder<?> ball(SlimeKind kind, int weight, int max) {
        return drop(SlimeContent.ball(kind), weight, max);
    }

    private LootPoolEntryContainer.Builder<?> drop(Item item, int weight, int max) {
        return LootItem.lootTableItem(item).setWeight(weight)
                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0, max)))
                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0, 1)));
    }
}
