package com.gctn.betterslimesnirvana;

import com.gctn.betterslimesnirvana.entity.HauntedSlime;
import com.gctn.betterslimesnirvana.entity.KingSlime;
import com.gctn.betterslimesnirvana.entity.NirvanaSlime;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SlimeContent {
    public static final TagKey<Item> COLORED_BALLS = TagKey.create(Registries.ITEM, BetterSlimesNirvana.id("colored_slime_balls"));
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, BetterSlimesNirvana.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(BetterSlimesNirvana.MOD_ID);
    private static final Map<SlimeKind, DeferredHolder<EntityType<?>, EntityType<NirvanaSlime>>> TYPES = new EnumMap<>(SlimeKind.class);
    private static final Map<SlimeKind, DeferredItem<DeferredSpawnEggItem>> EGGS = new EnumMap<>(SlimeKind.class);
    private static final Map<SlimeKind, DeferredItem<Item>> BALLS = new EnumMap<>(SlimeKind.class);

    private SlimeContent() {}

    static void register(IEventBus modBus) {
        for (SlimeKind kind : SlimeKind.values()) {
            var entity = ENTITIES.register(kind.id, id -> buildType(kind, id.toString()));
            TYPES.put(kind, entity);
            EGGS.put(kind, ITEMS.registerItem(kind.id + "_spawn_egg",
                    properties -> new DeferredSpawnEggItem(entity, kind.shellColor, kind.spotColor, properties)));
            if (kind.hasColoredBall()) {
                BALLS.put(kind, ITEMS.registerSimpleItem(kind.id));
            }
        }
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(SlimeContent::createAttributes);
        modBus.addListener(SlimeContent::fillCreativeTabs);
    }

    private static EntityType<NirvanaSlime> buildType(SlimeKind kind, String id) {
        EntityType.EntityFactory<NirvanaSlime> factory = switch (kind) {
            case KING -> KingSlime::new;
            case HAUNTED -> HauntedSlime::new;
            default -> (type, level) -> new NirvanaSlime(type, level, kind);
        };
        var builder = EntityType.Builder.of(factory, MobCategory.MONSTER)
                .sized(0.52F, 0.52F).eyeHeight(0.325F)
                .spawnDimensionsScale(kind == SlimeKind.KING ? SlimeKind.KING_SIZE : 4)
                .clientTrackingRange(10);
        if (kind == SlimeKind.HAUNTED) {
            builder.fireImmune();
        }
        return builder.build(id);
    }

    private static void createAttributes(EntityAttributeCreationEvent event) {
        for (SlimeKind kind : SlimeKind.values()) {
            var attributes = Monster.createMonsterAttributes();
            if (kind.isMetal()) {
                attributes.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
                attributes.add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0);
            }
            if (kind == SlimeKind.KNIGHT) {
                attributes.add(Attributes.ARMOR, 6.0);
            }
            if (kind == SlimeKind.HAUNTED || kind == SlimeKind.KING) {
                attributes.add(Attributes.FOLLOW_RANGE, 48.0);
            }
            event.put(type(kind), attributes.build());
        }
    }

    private static void fillCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            EGGS.values().forEach(egg -> event.accept(egg.get()));
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            BALLS.values().forEach(ball -> event.accept(ball.get()));
        }
    }

    public static EntityType<NirvanaSlime> type(SlimeKind kind) {
        return TYPES.get(kind).get();
    }

    public static Item egg(SlimeKind kind) {
        return EGGS.get(kind).get();
    }

    public static Item ball(SlimeKind kind) {
        return BALLS.get(kind).get();
    }
}
