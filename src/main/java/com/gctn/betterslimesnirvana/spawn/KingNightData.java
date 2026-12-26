package com.gctn.betterslimesnirvana.spawn;

import com.gctn.betterslimesnirvana.BetterSlimesNirvana;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

final class KingNightData extends SavedData {
    private static final Factory<KingNightData> FACTORY = new Factory<>(KingNightData::new, KingNightData::load);
    private long lastNight = Long.MIN_VALUE;

    static KingNightData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, BetterSlimesNirvana.MOD_ID + "_king");
    }

    static KingNightData load(CompoundTag tag, HolderLookup.Provider registries) {
        KingNightData data = new KingNightData();
        if (tag.contains("LastNight")) {
            data.lastNight = tag.getLong("LastNight");
        }
        return data;
    }

    boolean claim(long night) {
        if (lastNight == night) {
            return false;
        }
        // 抽签失败也消耗本晚机会，避免冻结时间、玩家重连或重启服务器时重复判定。
        lastNight = night;
        setDirty();
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("LastNight", lastNight);
        return tag;
    }
}
