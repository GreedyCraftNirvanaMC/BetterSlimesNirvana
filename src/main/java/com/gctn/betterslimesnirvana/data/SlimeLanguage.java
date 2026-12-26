package com.gctn.betterslimesnirvana.data;

import com.gctn.betterslimesnirvana.BetterSlimesNirvana;
import com.gctn.betterslimesnirvana.SlimeContent;
import com.gctn.betterslimesnirvana.SlimeKind;
import java.util.Locale;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

final class SlimeLanguage extends LanguageProvider {
    private static final String CONFIG = BetterSlimesNirvana.MOD_ID + ".configuration.";
    private final boolean chinese;

    SlimeLanguage(PackOutput output, boolean chinese) {
        super(output, BetterSlimesNirvana.MOD_ID, chinese ? "zh_cn" : "en_us");
        this.chinese = chinese;
    }

    @Override
    protected void addTranslations() {
        for (SlimeKind kind : SlimeKind.values()) {
            String name = nameOf(kind);
            add(SlimeContent.type(kind), name);
            add(SlimeContent.egg(kind), name + (chinese ? "刷怪蛋" : " Spawn Egg"));
            if (kind.hasColoredBall()) {
                add(SlimeContent.ball(kind), chinese ? name.replace("史莱姆", "黏液球") : name + "ball");
            }
            if (kind != SlimeKind.KING) {
                add(CONFIG + kind.id, name);
                add(CONFIG + kind.id + ".tooltip", chinese ? "自然生成的相对权重。设为 0 可禁止自然生成。" :
                        "Relative spawn weight. Set to 0 to disable natural spawning.");
            }
        }
        add(SlimeContent.COLORED_BALLS, chinese ? "彩色黏液球" : "Colored Slimeballs");
        add("message.betterslimesnirvana.king_appears",
                chinese ? "地面在震动……史莱姆王出现在附近！" : "The ground trembles. A King Slime has appeared nearby!");
        add(CONFIG + "title", chinese ? "%s 设置" : "%s Settings");
        add(CONFIG + "section.betterslimesnirvana.server.toml", chinese ? "服务器设置" : "Server settings");
        add(CONFIG + "section.betterslimesnirvana.server.toml.title", chinese ? "%s 服务器设置" : "%s Server Settings");
        option("replaceVanillaSlimes", "Replace vanilla slimes", "替换原版史莱姆",
                "Replace natural Overworld slime spawns. Eggs, spawners and existing slimes are unaffected.",
                "只替换主世界自然生成的史莱姆。刷怪蛋、刷怪笼和已有史莱姆不受影响。");
        option("kingNightChance", "King Slime chance per night", "每晚生成史莱姆王的概率",
                "One roll each night in the Overworld. Set to 0 to disable or 1 to always attempt a spawn.",
                "主世界每晚判定一次。0 禁止自然生成，1 表示每晚尝试寻找合适的位置。");
        option("knightsPerWave", "Knights per wave", "每波骑士数",
                "Knights summoned at 75%, 50% and 25% health. Set to 0 to disable reinforcements.",
                "生命值降至 75%、50%、25% 时分别召唤的骑士数量。0 禁止召唤。");
        option("hauntedSkullInterval", "Wither skull interval", "凋灵之首发射间隔",
                "Ticks between Haunted Slime shots, including the warning.", "幽灵史莱姆两次射击相隔的游戏刻数，包含蓄力时间。");
        option("weights", "Natural spawn weights", "自然生成权重", "Change each variant's relative weight.",
                "单独调整各变种的自然生成权重。");
        add(CONFIG + "weights.button", chinese ? "编辑权重" : "Edit weights");
    }

    private void option(String key, String en, String zh, String enTip, String zhTip) {
        add(CONFIG + key, chinese ? zh : en);
        add(CONFIG + key + ".tooltip", chinese ? zhTip : enTip);
    }

    private String nameOf(SlimeKind kind) {
        if (!chinese) {
            String lower = kind.name().toLowerCase(Locale.ROOT);
            return Character.toUpperCase(lower.charAt(0)) + lower.substring(1) + " Slime";
        }
        return switch (kind) {
            case BLUE -> "蓝色史莱姆";
            case RED -> "红色史莱姆";
            case YELLOW -> "黄色史莱姆";
            case PURPLE -> "紫色史莱姆";
            case BLACK -> "黑色史莱姆";
            case JUNGLE -> "丛林史莱姆";
            case ICE -> "冰史莱姆";
            case SAND -> "沙史莱姆";
            case SPECTRAL -> "末影史莱姆";
            case HAUNTED -> "幽灵史莱姆";
            case IRON -> "铁史莱姆";
            case GOLD -> "金史莱姆";
            case KNIGHT -> "史莱姆骑士";
            case KING -> "史莱姆王";
        };
    }
}
