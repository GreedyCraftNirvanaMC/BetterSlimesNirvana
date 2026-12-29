package com.gctn.betterslimesnirvana;

import java.util.Locale;

public enum SlimeKind {
    // 两种颜色分别用于主体与斑点，随后是自然生成权重、每组登记上限和战斗倍率。
    BLUE(0x368DE4, 0xA2EEFF, 14, 6, 1.0),
    RED(0xDE4145, 0xFFAD7A, 7, 5, 1.5),
    YELLOW(0xF2BB22, 0xFFF99F, 4, 4, 2.0),
    PURPLE(0x9346C9, 0xF0A3FF, 2, 4, 2.5),
    BLACK(0x28283F, 0xAA9AE0, 80, 6, 3.0),
    JUNGLE(0x369947, 0xC5F75B, 20, 6, 2.5),
    ICE(0x7CE2E9, 0xEFFBFF, 8, 3, 2.0),
    SAND(0xD68842, 0xFFDE91, 20, 6, 3.0),
    SPECTRAL(0x365169, 0x5EFFDA, 12, 1, 4.0),
    HAUNTED(0x463553, 0xFF7458, 12, 1, 1.0),
    IRON(0xA29D99, 0xFDF2DD, 40, 2, 2.0),
    GOLD(0xE6941E, 0xFFF3A5, 20, 3, 3.0),
    KNIGHT(0x2758A8, 0xCAD8EF, 6, 7, 2.0),
    KING(0x1563B6, 0xFFD348, 0, 0, 1.0);

    public static final int KING_SIZE = 9;

    public final String id;
    public final int shellColor;
    public final int spotColor;
    public final int defaultWeight;
    public final int maxGroup;
    public final double power;

    SlimeKind(int shellColor, int spotColor, int defaultWeight, int maxGroup, double power) {
        this.id = name().toLowerCase(Locale.ROOT) + "_slime";
        this.shellColor = shellColor;
        this.spotColor = spotColor;
        this.defaultWeight = defaultWeight;
        this.maxGroup = maxGroup;
        this.power = power;
    }

    public boolean hasColoredBall() {
        return changesWithBiome() || this == BLACK;
    }

    public boolean changesWithBiome() {
        return switch (this) {
            case BLUE, RED, YELLOW, PURPLE -> true;
            default -> false;
        };
    }

    public boolean resistsKnockback() {
        return this == IRON || this == GOLD || this == KNIGHT;
    }
}
