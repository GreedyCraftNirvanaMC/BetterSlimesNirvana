package com.gctn.betterslimesnirvana.spawn;

import com.gctn.betterslimesnirvana.SlimeConfig;
import com.gctn.betterslimesnirvana.SlimeContent;
import com.gctn.betterslimesnirvana.SlimeKind;
import com.gctn.betterslimesnirvana.entity.NirvanaSlime;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

public final class SlimeSpawns {
    private static volatile Map<SlimeKind, SpawnerData> entries = Map.of();

    private SlimeSpawns() {}

    public static void registerPlacements(RegisterSpawnPlacementsEvent event) {
        for (SlimeKind kind : SlimeKind.values()) {
            event.register(SlimeContent.type(kind), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, reason, pos, random) -> checkPlacement(kind, type, level, reason, pos, random),
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    public static void onConfig(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SlimeConfig.SPEC || event instanceof ModConfigEvent.Unloading) {
            return;
        }
        // 原版选中一个生成条目后会在实际位置再次查询列表，并按实例检查条目是否还在。
        // 仅在服务端配置更新时构建新表，不能每次触发事件都创建新的 SpawnerData。
        Map<SlimeKind, SpawnerData> updated = new EnumMap<>(SlimeKind.class);
        for (SlimeKind kind : SlimeKind.values()) {
            if (kind == SlimeKind.KING) {
                continue;
            }
            int weight = SlimeConfig.weight(kind);
            if (weight > 0) {
                int groupLimit = kind == SlimeKind.HAUNTED || kind == SlimeKind.KNIGHT ? 1 : 2;
                updated.put(kind, new SpawnerData(SlimeContent.type(kind), weight, 1, groupLimit));
            }
        }
        entries = updated;
    }

    public static void onPotentialSpawns(LevelEvent.PotentialSpawns event) {
        if (event.getMobCategory() != MobCategory.MONSTER || event.getSpawnerDataList().isEmpty()
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        Map<SlimeKind, SpawnerData> active = entries;
        if (level.dimension() == Level.NETHER) {
            add(event, active.get(SlimeKind.HAUNTED));
        } else if (level.dimension() == Level.END) {
            add(event, active.get(SlimeKind.SPECTRAL));
        } else if (level.dimension() == Level.OVERWORLD) {
            // 保留蘑菇岛、深暗之域及结构特有的刷怪规则，且不拦截已有实体、指令、刷怪蛋或分裂。
            var initial = event.getSpawnerDataList();
            if (initial.stream().noneMatch(entry -> entry.type == EntityType.SLIME || entry.type == EntityType.ZOMBIE)) {
                return;
            }
            BlockPos pos = event.getPos();
            Holder<Biome> biome = level.getBiome(pos);
            boolean added = false;
            for (var entry : active.entrySet()) {
                if (matchesOverworld(entry.getKey(), level, pos, biome)) {
                    event.addSpawnerData(entry.getValue());
                    added = true;
                }
            }
            if (added && SlimeConfig.REPLACE_VANILLA.getAsBoolean()) {
                for (int i = initial.size() - 1; i >= 0; i--) {
                    if (initial.get(i).type == EntityType.SLIME) {
                        event.removeSpawnerData(initial.get(i));
                    }
                }
            }
        }
    }

    private static void add(LevelEvent.PotentialSpawns event, SpawnerData data) {
        if (data != null) {
            event.addSpawnerData(data);
        }
    }

    static boolean matchesOverworld(SlimeKind kind, ServerLevel level, BlockPos pos, Holder<Biome> biome) {
        return switch (kind) {
            case BLUE, RED, YELLOW, PURPLE, KNIGHT, IRON, GOLD -> true;
            // 山体内部的洞穴可以高于海平面，超平坦世界的海平面则接近世界底部。
            // 直接量取上方遮蔽深度，排除树叶、低矮屋檐和露天位置。
            case BLACK -> level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) >= pos.getY() + 6
                    && !level.canSeeSky(pos);
            case JUNGLE -> biome.is(BiomeTags.IS_JUNGLE);
            case ICE -> biome.is(Tags.Biomes.IS_SNOWY) || biome.value().getPrecipitationAt(pos) == Biome.Precipitation.SNOW;
            case SAND -> biome.is(Tags.Biomes.IS_DRY_OVERWORLD) || biome.is(Tags.Biomes.IS_DESERT);
            case SPECTRAL, HAUNTED, KING -> false;
        };
    }

    private static boolean checkPlacement(SlimeKind kind, EntityType<NirvanaSlime> type, ServerLevelAccessor access,
            MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (access.getDifficulty() == Difficulty.PEACEFUL || !Mob.checkMobSpawnRules(type, access, reason, pos, random)) {
            return false;
        }
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) {
            return true;
        }

        ServerLevel level = access.getLevel();
        if (kind == SlimeKind.HAUNTED) {
            return level.dimension() == Level.NETHER && hasRoomForHaunted(level, pos);
        }
        if (kind == SlimeKind.SPECTRAL) {
            return level.dimension() == Level.END && Monster.isDarkEnoughToSpawn(access, pos, random);
        }
        if (level.dimension() != Level.OVERWORLD || !matchesOverworld(kind, level, pos, access.getBiome(pos))) {
            return false;
        }

        // 保留沼泽月相和史莱姆区块的额外机会。普通位置仍须满足当前维度的敌对生物光照条件。
        if (!Monster.isDarkEnoughToSpawn(access, pos, random)
                && !Slime.checkSlimeSpawnRules(EntityType.SLIME, access, reason, pos, random)) {
            return false;
        }
        // 只在真正抽中金属变种且光照合格后查矿，避免在每次查询候选列表时扫描方块。
        return switch (kind) {
            case IRON -> hasOre(level, pos, Tags.Blocks.ORES_IRON);
            case GOLD -> hasOre(level, pos, Tags.Blocks.ORES_GOLD);
            default -> true;
        };
    }

    static boolean hasRoomForHaunted(ServerLevel level, BlockPos pos) {
        // 诡异森林的原版敌对生成表只有权重 1 的末影人。仅靠相对权重会让远程攻击者挤满整片区域。
        // 选中自然生成点后再查附近实体。保留分裂、刷怪蛋和刷怪笼的行为，允许不同高度的洞穴各自生成。
        var area = new AABB(pos).inflate(48, 24, 48);
        return level.getEntities(SlimeContent.type(SlimeKind.HAUNTED), area, NirvanaSlime::isAlive).isEmpty();
    }

    static boolean hasOre(ServerLevel level, BlockPos center, TagKey<Block> tag) {
        if (!loadedAround(level, center.getX(), center.getZ(), 4)) {
            return false;
        }
        for (BlockPos pos : BlockPos.withinManhattan(center, 4, 3, 4)) {
            if (level.getBlockState(pos).is(tag)) {
                return true;
            }
        }
        return false;
    }

    static boolean loadedAround(ServerLevel level, int x, int z, int padding) {
        // 查询生成点不能触发同步区块加载，特别是在玩家刚传送或离开时。
        for (int cx = SectionPos.blockToSectionCoord(x - padding); cx <= SectionPos.blockToSectionCoord(x + padding); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(z - padding); cz <= SectionPos.blockToSectionCoord(z + padding); cz++) {
                if (level.getChunkSource().getChunkNow(cx, cz) == null) {
                    return false;
                }
            }
        }
        return true;
    }
}
