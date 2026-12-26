package com.gctn.betterslimesnirvana.entity;

import com.gctn.betterslimesnirvana.SlimeContent;
import com.gctn.betterslimesnirvana.SlimeKind;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class NirvanaSlime extends Slime {
    private final SlimeKind kind;
    private final ParticleOptions landingParticles;
    private boolean royalGuard;

    public NirvanaSlime(EntityType<? extends NirvanaSlime> type, Level level, SlimeKind kind) {
        super(type, level);
        this.kind = kind;
        this.landingParticles = particlesFor(kind);
        setSize(1, true);
    }

    public SlimeKind kind() {
        return kind;
    }

    @Override
    public void setSize(int size, boolean resetHealth) {
        // 原版在自然生成、分裂和读取存档时都会重设大小和基础属性。
        // 在同一入口按实际大小重新计算，避免加载时叠加倍率或治愈受伤的个体。
        super.setSize(kind == SlimeKind.KING ? SlimeKind.KING_SIZE : size, false);
        int actual = getSize();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.ceil(actual * actual * kind.healthMultiplier));
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(actual + kind.attackBonus);
        if (kind == SlimeKind.KING) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.58);
            xpReward = 40;
        }
        if (resetHealth) {
            setHealth(getMaxHealth());
        }
    }

    @Override
    protected ParticleOptions getParticleType() {
        return landingParticles;
    }

    private static ParticleOptions particlesFor(SlimeKind kind) {
        return switch (kind) {
            case SPECTRAL -> ParticleTypes.REVERSE_PORTAL;
            case HAUNTED -> ParticleTypes.SOUL_FIRE_FLAME;
            case ICE -> ParticleTypes.SNOWFLAKE;
            case JUNGLE -> blockParticles(Blocks.JUNGLE_LEAVES);
            case SAND -> blockParticles(Blocks.SAND);
            case IRON -> blockParticles(Blocks.IRON_BLOCK);
            case GOLD -> blockParticles(Blocks.GOLD_BLOCK);
            case KING, KNIGHT -> ballParticles(SlimeKind.BLUE);
            case BLUE, RED, YELLOW, PURPLE, BLACK -> ballParticles(kind);
        };
    }

    private static ParticleOptions blockParticles(Block block) {
        return new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState());
    }

    private static ParticleOptions ballParticles(SlimeKind kind) {
        return new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(SlimeContent.ball(kind)));
    }

    public void markRoyalGuard() {
        royalGuard = true;
    }

    public boolean isRoyalGuard() {
        return royalGuard;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (royalGuard) {
            tag.putBoolean("RoyalGuard", true);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // 带 NBT 的 /summon 会跳过 finalizeSpawn。只有未提供生命值时，才按指定体型补足生命。
        if (!tag.contains("Health", Tag.TAG_ANY_NUMERIC)) {
            setHealth(getMaxHealth());
        }
        royalGuard = kind == SlimeKind.KNIGHT && tag.getBoolean("RoyalGuard");
    }
}
