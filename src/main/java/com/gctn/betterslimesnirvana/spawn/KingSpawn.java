package com.gctn.betterslimesnirvana.spawn;

import com.gctn.betterslimesnirvana.SlimeConfig;
import com.gctn.betterslimesnirvana.SlimeContent;
import com.gctn.betterslimesnirvana.SlimeKind;
import com.gctn.betterslimesnirvana.entity.KingSlime;
import com.gctn.betterslimesnirvana.entity.NirvanaSlime;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

public final class KingSpawn {
    private static final int DAY_LENGTH = 24000;
    private static final int SEARCH_ATTEMPTS = 32;
    private static final int GUARD_LIMIT = 6;

    private KingSpawn() {}

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD
                || level.getGameTime() % 20 != 0 || !isNight(level.getDayTime())
                || !allowsMonsters(level)) {
            return;
        }

        double chance = SlimeConfig.KING_CHANCE.getAsDouble();
        if (chance <= 0 || level.players().isEmpty()) {
            return;
        }

        List<ServerPlayer> players = level.getPlayers(KingSpawn::eligible);
        if (players.isEmpty() || !KingNightData.get(level).claim(Math.floorDiv(level.getDayTime(), DAY_LENGTH))) {
            return;
        }

        RandomSource random = level.getRandom();
        if (random.nextDouble() >= chance || !level.getEntities(SlimeContent.type(SlimeKind.KING), NirvanaSlime::isAlive).isEmpty()) {
            return;
        }

        ServerPlayer player = players.get(random.nextInt(players.size()));
        for (int attempt = 0; attempt < SEARCH_ATTEMPTS; attempt++) {
            BlockPos column = offset(player.blockPosition(), random, 24, 40);
            if (!SlimeSpawns.loadedAround(level, column.getX(), column.getZ(), 4)) {
                continue;
            }
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            // 避免将地面上的王刷在深井中玩家的头顶，也避免虚空世界和世界边缘。
            if (Math.abs(pos.getY() - player.getY()) > 16 || !level.isNaturalSpawningAllowed(pos)
                    || level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 16)) {
                continue;
            }
            if (spawn(level, pos, SlimeKind.KING, player)) {
                player.sendSystemMessage(Component.translatable("message.betterslimesnirvana.king_appears"));
                return;
            }
        }
    }

    static boolean isNight(long time) {
        int tick = Math.floorMod(time, DAY_LENGTH);
        return tick >= 13000 && tick < 23000;
    }

    public static boolean allowsMonsters(ServerLevel level) {
        // 事件生成不经过原版的自然刷怪循环，需主动遵守和平难度、专服 spawn-monsters 和游戏规则。
        return level.getServer().isSpawningMonsters() && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
    }

    public static boolean eligible(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative() && !player.hasDisconnected();
    }

    public static void summonKnights(ServerLevel level, KingSlime king, ServerPlayer target, int count) {
        if (count <= 0) {
            return;
        }
        int existing = level.getEntitiesOfClass(NirvanaSlime.class, king.getBoundingBox().inflate(32),
                slime -> slime.isAlive() && slime.isRoyalGuard()).size();
        int needed = Math.min(count, GUARD_LIMIT - existing);
        for (int attempt = 0; attempt < 16 && needed > 0; attempt++) {
            BlockPos column = offset(king.blockPosition(), level.getRandom(), 4, 7);
            if (!SlimeSpawns.loadedAround(level, column.getX(), column.getZ(), 3)) {
                continue;
            }
            // 骑士在王所在的楼层寻找地面，不能因为头顶有屋顶就瞬移到屋顶上。
            for (int dy = 2; dy >= -3; dy--) {
                if (spawn(level, column.above(dy), SlimeKind.KNIGHT, target)) {
                    needed--;
                    break;
                }
            }
        }
    }

    private static BlockPos offset(BlockPos center, RandomSource random, int min, int max) {
        float angle = random.nextFloat() * Mth.TWO_PI;
        int radius = random.nextIntBetweenInclusive(min, max);
        return center.offset(Math.round(Mth.cos(angle) * radius), 0, Math.round(Mth.sin(angle) * radius));
    }

    private static boolean spawn(ServerLevel level, BlockPos pos, SlimeKind kind, ServerPlayer target) {
        var type = SlimeContent.type(kind);
        var reason = kind == SlimeKind.KING ? MobSpawnType.EVENT : MobSpawnType.REINFORCEMENT;
        if (!level.isInWorldBounds(pos) || !SpawnPlacements.isSpawnPositionOk(type, level, pos)
                || !SpawnPlacements.checkSpawnRules(type, level, reason, pos, level.getRandom())) {
            return false;
        }

        NirvanaSlime slime = type.create(level, null, pos, reason, false, false);
        if (slime == null) {
            return false;
        }
        if (kind == SlimeKind.KNIGHT) {
            slime.setSize(2, true);
            slime.markRoyalGuard();
        }
        var box = slime.getBoundingBox();
        if (box.maxY > level.getMaxBuildHeight() || !level.getWorldBorder().isWithinBounds(box)
                || !level.noCollision(slime) || !EventHooks.checkSpawnPosition(slime, level, reason)) {
            return false;
        }
        slime.setTarget(target);
        return level.addFreshEntity(slime);
    }
}
