package com.gctn.betterslimesnirvana;

import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class SlimeConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue REPLACE_VANILLA;
    public static final ModConfigSpec.DoubleValue KING_CHANCE;
    public static final ModConfigSpec.IntValue KNIGHTS_PER_WAVE;
    public static final ModConfigSpec.IntValue SKULL_INTERVAL;
    public static final ModConfigSpec.IntValue SPLIT_CHANCE;
    private static final Map<SlimeKind, ModConfigSpec.IntValue> WEIGHTS = new EnumMap<>(SlimeKind.class);

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        REPLACE_VANILLA = builder.comment("在主世界自然生成列表中替换原版史莱姆。刷怪笼、命令和已有实体不受影响。")
                .define("replaceVanillaSlimes", false);
        KING_CHANCE = builder.comment("沿用旧配置键。世界运行超过一天后，每次日出和日落各有两次独立判定。0 禁止事件。")
                .defineInRange("kingNightChance", 6.0 / 101.0, 0.0, 1.0);
        KNIGHTS_PER_WAVE = builder.comment("史莱姆王每 241 个 AI 刻召唤的骑士数。0 禁止召唤。")
                .defineInRange("knightsPerWave", 4, 0, 4);
        SKULL_INTERVAL = builder.comment("幽灵史莱姆发射凋灵之首的间隔，单位为游戏刻。")
                .defineInRange("hauntedSkullInterval", 60, 40, 1200);
        SPLIT_CHANCE = builder.comment("活体分裂的旧版随机上限。0 或 1 禁用，正数的实际概率为 (上限 - 1) / 200。")
                .defineInRange("splitChance", 50, 0, 100);
        builder.comment("自然生成的相对权重。0 禁用该变种的自然生成，不影响召唤、刷怪蛋或分裂。")
                .push("weights");
        for (SlimeKind kind : SlimeKind.values()) {
            if (kind != SlimeKind.KING) {
                WEIGHTS.put(kind, builder.defineInRange(kind.id, kind.defaultWeight, 0, 1000));
            }
        }
        builder.pop();
        SPEC = builder.build();
    }

    private SlimeConfig() {}

    public static int weight(SlimeKind kind) {
        return WEIGHTS.get(kind).getAsInt();
    }
}
