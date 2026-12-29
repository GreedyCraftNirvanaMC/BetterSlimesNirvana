package com.gctn.betterslimesnirvana.spawn;

import com.gctn.betterslimesnirvana.SlimeConfig;
import com.gctn.betterslimesnirvana.SlimeContent;
import com.gctn.betterslimesnirvana.SlimeKind;
import com.gctn.betterslimesnirvana.entity.KingSlime;
import com.gctn.betterslimesnirvana.entity.NirvanaSlime;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

public final class KingSpawn {
    private KingSpawn() {}

    public static void beforeLevelTick(LevelTickEvent.Pre event) {
        tryEncounter(event.getLevel(), true);
    }

    public static void afterLevelTick(LevelTickEvent.Post event) {
        tryEncounter(event.getLevel(), false);
    }

    static boolean isBoundary(long gameTime, long dayTime) {
        // 第一个条件看世界实际运行时间，第二个看能被睡觉或指令改变的昼夜钟。
        return gameTime > 24000L && dayTime % 12000L == 0;
    }

    private static void tryEncounter(Level world, boolean beforeTick) {
        if (!(world instanceof ServerLevel level) || !isBoundary(level.getGameTime(), level.getDayTime())
                || level.players().isEmpty() || !level.getServer().isSpawningMonsters()
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        double chance = SlimeConfig.KING_CHANCE.getAsDouble();
        if (chance <= 0 || !KingNightData.get(level).claim(level.getDayTime(), beforeTick)) {
            return;
        }
        RandomSource random = level.getRandom();
        if (random.nextDouble() >= chance) {
            return;
        }
        var players = level.getPlayers(player -> player.isAlive() && !player.isSpectator() && !player.hasDisconnected());
        if (players.isEmpty()) {
            return;
        }
        ServerPlayer player = players.get(random.nextInt(players.size()));
        var king = SlimeContent.type(SlimeKind.KING).create(level);
        if (king != null) {
            place(level, king, player, offset(player.position(), random, 150, 5), MobSpawnType.EVENT);
        }
    }

    public static void announce(ServerLevel level, KingSlime king) {
        var text = Component.translatable("message.betterslimesnirvana.king_appears").withStyle(ChatFormatting.GREEN);
        for (ServerPlayer player : level.players()) {
            player.sendSystemMessage(text);
            if (!king.isSilent()) {
                player.playNotifySound(SoundEvents.AMBIENT_CAVE.value(), SoundSource.HOSTILE, 2.5F, 1.0F);
            }
        }
    }

    public static void summonKnights(ServerLevel level, KingSlime king, int count) {
        for (int i = 0; i < count; i++) {
            var guard = SlimeContent.type(SlimeKind.KNIGHT).create(level);
            if (guard != null) {
                guard.setSize(2, true);
                guard.markRoyalGuard();
                guard.setTarget(king.getTarget());
                place(level, guard, king, offset(king.position(), level.getRandom(), 5, 1), MobSpawnType.REINFORCEMENT);
            }
        }
    }

    static Vec3 offset(Vec3 origin, RandomSource random, int radius, int height) {
        // 两轴独立的半开区间，保留玩家或王在方块内的小数坐标。原事件从空中落下，不搜索地表。
        return origin.add(random.nextInt(2 * radius) - radius, height, random.nextInt(2 * radius) - radius);
    }

    private static void place(ServerLevel level, NirvanaSlime slime, Entity source, Vec3 pos, MobSpawnType reason) {
        slime.moveTo(pos.x, pos.y, pos.z, source.getYRot(), source.getXRot());
        var box = slime.getBoundingBox();
        // 不为一次抽签强行加载远处区块，也不把实体埋进实体方块或放到世界边界外。
        if (level.isInWorldBounds(slime.blockPosition()) && box.maxY <= level.getMaxBuildHeight()
                && level.getWorldBorder().isWithinBounds(box)
                && SlimeSpawns.loadedAround(level, slime.getBlockX(), slime.getBlockZ(), 3)
                && level.noCollision(slime) && EventHooks.checkSpawnPosition(slime, level, reason)) {
            level.addFreshEntity(slime);
        }
    }
}
