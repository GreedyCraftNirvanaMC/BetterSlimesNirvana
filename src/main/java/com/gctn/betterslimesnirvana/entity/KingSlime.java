package com.gctn.betterslimesnirvana.entity;

import com.gctn.betterslimesnirvana.SlimeConfig;
import com.gctn.betterslimesnirvana.SlimeKind;
import com.gctn.betterslimesnirvana.spawn.KingSpawn;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public final class KingSlime extends NirvanaSlime {
    private static final int WAVE_INTERVAL = 241;
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.PROGRESS);
    private int waveCooldown = WAVE_INTERVAL;

    public KingSlime(EntityType<? extends NirvanaSlime> type, Level level) {
        super(type, level, SlimeKind.KING);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel) {
            bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // 定时器随服务端 AI 一起暂停。召唤与剩余血量、仇恨目标和视线无关。
        if (--waveCooldown == 0) {
            waveCooldown = WAVE_INTERVAL;
            int count = SlimeConfig.KNIGHTS_PER_WAVE.getAsInt();
            if (count > 0 && isAlive()) {
                var level = (ServerLevel) level();
                playSound(getSquishSound(), getSoundVolume() * 1.2F, 1.0F);
                level.sendParticles(getParticleType(), getX(), getY(), getZ(), 10, 0.8, 0.1, 0.8, 0.05);
                KingSpawn.summonKnights(level, this, count);
            }
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("WaveCooldown", waveCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int remaining = tag.getInt("WaveCooldown");
        waveCooldown = remaining <= 0 ? WAVE_INTERVAL : Math.min(remaining, WAVE_INTERVAL);
        bar.setName(getDisplayName());
    }
}
