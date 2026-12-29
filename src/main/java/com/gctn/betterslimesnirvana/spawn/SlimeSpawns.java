package com.gctn.betterslimesnirvana.spawn;

import com.gctn.betterslimesnirvana.SlimeConfig;
import com.gctn.betterslimesnirvana.SlimeContent;
import com.gctn.betterslimesnirvana.SlimeKind;
import com.gctn.betterslimesnirvana.entity.KingSlime;
import com.gctn.betterslimesnirvana.entity.NirvanaSlime;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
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
        // 原版在实际位置再次查询列表，并按对象身份确认选中的条目仍然有效。
        Map<SlimeKind, SpawnerData> updated = new EnumMap<>(SlimeKind.class);
        for (SlimeKind kind : SlimeKind.values()) {
            if (kind != SlimeKind.KING && SlimeConfig.weight(kind) > 0) {
                updated.put(kind, new SpawnerData(SlimeContent.type(kind), SlimeConfig.weight(kind), 1, kind.maxGroup));
            }
        }
        entries = updated;
    }

    public static void onPotentialSpawns(LevelEvent.PotentialSpawns event) {
        if (event.getMobCategory() != MobCategory.MONSTER || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        var initial = event.getSpawnerDataList();
        Holder<Biome> biome = level.getBiome(event.getPos());
        // 旧版把条目加入群系常规池，不能把女巫小屋等结构自己的列表当成群系池。
        // 深暗之域等新版禁刷群系保持空列表。旧版已有的蘑菇岛也登记了变种。
        if (initial.isEmpty() && !biome.is(Biomes.MUSHROOM_FIELDS)) {
            return;
        }
        boolean surface = !isNether(level, biome) && !isEnd(level, biome);
        if (surface && !initial.isEmpty()
                && initial.stream().noneMatch(entry -> entry.type == EntityType.SLIME || entry.type == EntityType.ZOMBIE)
                && !initial.equals(biome.value().getMobSettings().getMobs(MobCategory.MONSTER).unwrap())) {
            return;
        }
        // 高度只在选中后检查。预先剔除黑、金、铁会扭曲其它怪物在地表的相对生成机会。
        boolean added = false;
        for (var entry : entries.entrySet()) {
            if (matchesBiome(entry.getKey(), level, biome)) {
                event.addSpawnerData(entry.getValue());
                added = true;
            }
        }
        if (added && surface && SlimeConfig.REPLACE_VANILLA.getAsBoolean()) {
            // 其它监听器若已修改事件，列表就是可变数据的只读视图。逆序按下标移除，
            // 避免迭代器失效或漏掉相邻条目，也无需为每次生成尝试复制整个列表。
            var candidates = event.getSpawnerDataList();
            for (int index = candidates.size() - 1; index >= 0; index--) {
                var entry = candidates.get(index);
                if (entry.type == EntityType.SLIME) {
                    event.removeSpawnerData(entry);
                }
            }
        }
    }

    private static boolean isNether(ServerLevel level, Holder<Biome> biome) {
        return level.dimension() == Level.NETHER || biome.is(BiomeTags.IS_NETHER);
    }

    private static boolean isEnd(ServerLevel level, Holder<Biome> biome) {
        return level.dimension() == Level.END || biome.is(BiomeTags.IS_END);
    }

    static boolean matchesBiome(SlimeKind kind, ServerLevel level, Holder<Biome> biome) {
        if (isNether(level, biome)) {
            return kind == SlimeKind.HAUNTED;
        }
        if (isEnd(level, biome)) {
            return kind == SlimeKind.SPECTRAL;
        }
        return switch (kind) {
            case JUNGLE -> biome.is(BiomeTags.IS_JUNGLE);
            case ICE -> biome.is(Tags.Biomes.IS_SNOWY);
            case SAND -> isDry(biome);
            case SPECTRAL, HAUNTED, KING -> false;
            default -> true;
        };
    }

    private static boolean isDry(Holder<Biome> biome) {
        // 1.12.2 的 DRY 包括破碎的热带草原，但普通热带草原和高原不在其中。
        return biome.is(Biomes.WINDSWEPT_SAVANNA) || biome.is(BiomeTags.IS_BADLANDS) || biome.is(Tags.Biomes.IS_DESERT)
                || (biome.is(Tags.Biomes.IS_DRY_OVERWORLD) && !biome.is(BiomeTags.IS_SAVANNA));
    }

    static boolean matchesHeight(SlimeKind kind, int y) {
        return switch (kind) {
            case BLACK -> y < 30;
            case IRON -> y >= 3 && y <= 57;
            case GOLD -> y >= 5 && y <= 28;
            default -> true;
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
        if (!matchesBiome(kind, level, access.getBiome(pos)) || !matchesHeight(kind, pos.getY())) {
            return false;
        }
        if (level.isFlat() && random.nextInt(4) != 0) {
            return false;
        }
        // 冰和沙没有覆盖旧版史莱姆的自然生成判定。四种颜色在加入世界后发生的转换不走这一步。
        return (kind != SlimeKind.ICE && kind != SlimeKind.SAND)
                || Slime.checkSlimeSpawnRules(EntityType.SLIME, access, reason, pos, random);
    }

    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel)
                || !(event.getEntity() instanceof NirvanaSlime slime)) {
            return;
        }
        // 加入事件可能早于区块完成加载，查询群系和播放王的入场音效都推迟到首个实体刻。
        if (slime.kind().changesWithBiome() || slime instanceof KingSlime) {
            slime.markNewArrival();
        }
    }

    static SlimeKind localKind(SlimeKind kind, Holder<Biome> biome, boolean splitting) {
        if (!kind.changesWithBiome() || biome.is(BiomeTags.IS_END) || biome.is(BiomeTags.IS_NETHER)) {
            return kind;
        }
        // 黄、紫分裂时先由母体决定子代，优先级与新实体进世界时相反。
        if (splitting && (kind == SlimeKind.YELLOW || kind == SlimeKind.PURPLE)) {
            if (biome.is(Tags.Biomes.IS_SNOWY)) {
                return SlimeKind.ICE;
            }
            if (biome.is(BiomeTags.IS_JUNGLE)) {
                return SlimeKind.JUNGLE;
            }
            return isDry(biome) ? SlimeKind.SAND : kind;
        }
        if (isDry(biome)) {
            return SlimeKind.SAND;
        }
        if (biome.is(BiomeTags.IS_JUNGLE)) {
            return SlimeKind.JUNGLE;
        }
        return biome.is(Tags.Biomes.IS_SNOWY) ? SlimeKind.ICE : kind;
    }

    public static SlimeKind offspring(NirvanaSlime parent) {
        return switch (parent.kind()) {
            case KING -> SlimeKind.BLUE;
            case YELLOW, PURPLE -> localKind(parent.kind(), parent.level().getBiome(parent.blockPosition()), true);
            default -> parent.kind();
        };
    }

    public static boolean adaptToBiome(NirvanaSlime original, ServerLevel level) {
        BlockPos pos = original.blockPosition();
        Holder<Biome> biome = level.getBiome(pos);
        SlimeKind kind = localKind(original.kind(), biome, false);
        if (kind == original.kind() || isNether(level, biome) || isEnd(level, biome) || SlimeConfig.weight(kind) == 0) {
            return false;
        }
        // 旧版转换重新走自然体型抽取。保留命名、持久化、标签和命令指定的控制状态。
        var local = SlimeContent.type(kind).create(level, null, pos, MobSpawnType.CONVERSION, false, false);
        if (local == null) {
            return false;
        }
        local.copyPosition(original);
        local.setCustomName(original.getCustomName());
        local.setCustomNameVisible(original.isCustomNameVisible());
        local.setNoAi(original.isNoAi());
        local.setInvulnerable(original.isInvulnerable());
        original.getTags().forEach(local::addTag);
        if (original.isPersistenceRequired()) {
            local.setPersistenceRequired();
        }
        if (!level.addFreshEntity(local)) {
            return false;
        }
        original.discard();
        return true;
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
