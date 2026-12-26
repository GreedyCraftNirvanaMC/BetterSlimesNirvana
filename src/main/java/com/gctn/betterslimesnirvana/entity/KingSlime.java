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
import net.neoforged.neoforge.event.entity.living.MobSplitEvent;

public final class KingSlime extends NirvanaSlime {
    private static final int WAVE_COUNT = 3;
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.BLUE,
            BossEvent.BossBarOverlay.NOTCHED_10);
    private int wavesUsed;
    private int waveCooldown;

    public KingSlime(EntityType<? extends NirvanaSlime> type, Level level) {
        super(type, level, SlimeKind.KING);
    }

    public static void onSplit(MobSplitEvent event) {
        // 原版用父实体的类型创建子代。阻止王分裂出更多王，且召来的骑士不能继续扩大战斗规模。
        if (event.getParent() instanceof KingSlime || event.getParent() instanceof NirvanaSlime slime && slime.isRoyalGuard()) {
            event.setCanceled(true);
        }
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
        if (waveCooldown > 0) {
            waveCooldown--;
            return;
        }
        if (wavesUsed >= WAVE_COUNT || getHealth() > getMaxHealth() * (3 - wavesUsed) / 4.0F) {
            return;
        }

        ServerLevel level = (ServerLevel) level();
        if (!KingSpawn.allowsMonsters(level)
                || !(getTarget() instanceof ServerPlayer player) || !KingSpawn.eligible(player)
                || distanceToSqr(player) > 48 * 48 || !hasLineOfSight(player)) {
            return;
        }

        // 先记下波次，位置全部被堵时也不会每刻重试。存档往返或回复生命值都不能重新获得已消耗的波次。
        wavesUsed++;
        waveCooldown = 60;
        KingSpawn.summonKnights(level, this, player, SlimeConfig.KNIGHTS_PER_WAVE.getAsInt());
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
        tag.putInt("WavesUsed", wavesUsed);
        tag.putInt("WaveCooldown", waveCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        wavesUsed = Mth.clamp(tag.getInt("WavesUsed"), 0, WAVE_COUNT);
        waveCooldown = Mth.clamp(tag.getInt("WaveCooldown"), 0, 60);
        bar.setName(getDisplayName());
    }
}
