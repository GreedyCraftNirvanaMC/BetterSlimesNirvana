package com.gctn.betterslimesnirvana;

import com.gctn.betterslimesnirvana.data.SlimeData;
import com.gctn.betterslimesnirvana.entity.NirvanaSlime;
import com.gctn.betterslimesnirvana.spawn.KingSpawn;
import com.gctn.betterslimesnirvana.spawn.SlimeSpawns;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(BetterSlimesNirvana.MOD_ID)
public final class BetterSlimesNirvana {
    public static final String MOD_ID = "betterslimesnirvana";

    public BetterSlimesNirvana(IEventBus modBus, ModContainer container) {
        SlimeContent.register(modBus);
        modBus.addListener(SlimeSpawns::registerPlacements);
        modBus.addListener(SlimeSpawns::onConfig);
        modBus.addListener(SlimeData::gather);
        container.registerConfig(ModConfig.Type.SERVER, SlimeConfig.SPEC);

        NeoForge.EVENT_BUS.addListener(SlimeSpawns::onPotentialSpawns);
        NeoForge.EVENT_BUS.addListener(SlimeSpawns::onJoin);
        NeoForge.EVENT_BUS.addListener(KingSpawn::beforeLevelTick);
        NeoForge.EVENT_BUS.addListener(KingSpawn::afterLevelTick);
        NeoForge.EVENT_BUS.addListener(NirvanaSlime::onSplit);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
