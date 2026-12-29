package com.gctn.betterslimesnirvana.spawn;

import com.gctn.betterslimesnirvana.BetterSlimesNirvana;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

final class KingNightData extends SavedData {
    private static final Factory<KingNightData> FACTORY = new Factory<>(KingNightData::new, KingNightData::load);
    private long boundary = Long.MIN_VALUE;
    private int phases;

    static KingNightData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, BetterSlimesNirvana.MOD_ID + "_king");
    }

    static KingNightData load(CompoundTag tag, HolderLookup.Provider registries) {
        KingNightData data = new KingNightData();
        if (tag.contains("Boundary")) {
            data.boundary = tag.getLong("Boundary");
            data.phases = tag.getInt("Phases");
        } else if (tag.contains("LastNight")) {
            // 上一版只记录夜晚编号，已经抽过的这一晚对应当日黄昏的两次判定。
            data.boundary = tag.getLong("LastNight") * 24000L + 12000L;
            data.phases = 3;
        }
        return data;
    }

    boolean claim(long dayTime, boolean beforeTick) {
        if (boundary != dayTime) {
            boundary = dayTime;
            phases = 0;
        }
        // 正常流逝时先看到本刻结束，再看到下一刻开始。冻结在该时刻时每个阶段仍只允许一次。
        int phase = beforeTick ? 1 : 2;
        if ((phases & phase) != 0) {
            return false;
        }
        phases |= phase;
        setDirty();
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("Boundary", boundary);
        tag.putInt("Phases", phases);
        return tag;
    }
}
