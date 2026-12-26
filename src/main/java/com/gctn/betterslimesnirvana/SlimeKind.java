package com.gctn.betterslimesnirvana;

import java.util.Locale;

public enum SlimeKind {
    BLUE(0x368DE4, 0xA2EEFF, 35, 1.0, 0),
    RED(0xDE4145, 0xFFAD7A, 22, 1.5, 1),
    YELLOW(0xF2BB22, 0xFFF99F, 13, 2.0, 2),
    PURPLE(0x9346C9, 0xF0A3FF, 6, 2.5, 3),
    BLACK(0x28283F, 0xAA9AE0, 18, 1.5, 1),
    JUNGLE(0x369947, 0xC5F75B, 24, 1.5, 1),
    ICE(0x7CE2E9, 0xEFFBFF, 24, 1.5, 1),
    SAND(0xD68842, 0xFFDE91, 24, 1.5, 1),
    SPECTRAL(0x365169, 0x5EFFDA, 3, 2.0, 2),
    HAUNTED(0x463553, 0xFF7458, 3, 1.5, 0),
    IRON(0xA29D99, 0xFDF2DD, 15, 2.0, 1),
    GOLD(0xE6941E, 0xFFF3A5, 12, 2.0, 2),
    KNIGHT(0x2758A8, 0xCAD8EF, 2, 2.5, 2),
    KING(0x1563B6, 0xFFD348, 0, 3.0, 2);

    public static final int KING_SIZE = 8;

    public final String id;
    public final int shellColor;
    public final int spotColor;
    public final int defaultWeight;
    public final double healthMultiplier;
    public final int attackBonus;

    SlimeKind(int shellColor, int spotColor, int defaultWeight, double healthMultiplier, int attackBonus) {
        this.id = name().toLowerCase(Locale.ROOT) + "_slime";
        this.shellColor = shellColor;
        this.spotColor = spotColor;
        this.defaultWeight = defaultWeight;
        this.healthMultiplier = healthMultiplier;
        this.attackBonus = attackBonus;
    }

    public boolean hasColoredBall() {
        return switch (this) {
            case BLUE, RED, YELLOW, PURPLE, BLACK -> true;
            default -> false;
        };
    }

    public boolean isMetal() {
        return this == IRON || this == GOLD;
    }
}
