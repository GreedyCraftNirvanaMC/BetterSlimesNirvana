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
            var table = LootTable.lootTable();
            if (kind == SlimeKind.KING) {
                for (SlimeKind color : SlimeKind.values()) {
                    if (color.hasColoredBall()) {
                        table.withPool(reward(SlimeContent.ball(color), 2, 4));
                    }
                }
            } else {
                Item ball = switch (kind) {
                    case KNIGHT -> SlimeContent.ball(SlimeKind.BLUE);
                    default -> kind.hasColoredBall() ? SlimeContent.ball(kind) : Items.SLIME_BALL;
                };
                // 大型个体仍会分裂，奖励留给最小个体。青蛙吞食时保证掉落一颗。
                var tiny = LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS,
                        EntityPredicate.Builder.entity().subPredicate(SlimePredicate.sized(MinMaxBounds.Ints.exactly(1))));
                table.withPool(reward(ball, 0, 2).when(tiny).when(killedByFrog().invert()));
                table.withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(ball)).when(tiny).when(killedByFrog()));
                if (kind.isMetal()) {
                    table.withPool(reward(kind == SlimeKind.IRON ? Items.IRON_NUGGET : Items.GOLD_NUGGET, 0, 1).when(tiny));
                }
            }
            add(SlimeContent.type(kind), table);
        }
    }

    private LootPool.Builder reward(Item item, int min, int max) {
        return LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(item)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max)))
                        .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0, 1))));
    }
}
