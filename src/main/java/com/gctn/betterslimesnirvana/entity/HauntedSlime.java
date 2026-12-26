package com.gctn.betterslimesnirvana.entity;

import com.gctn.betterslimesnirvana.SlimeConfig;
import com.gctn.betterslimesnirvana.SlimeKind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class HauntedSlime extends NirvanaSlime {
    private static final int WARNING_TICKS = 20;
    private int cooldown = 40;
    private int charge;
    private Vec3 destination;

    public HauntedSlime(EntityType<? extends NirvanaSlime> type, Level level) {
        super(type, level, SlimeKind.HAUNTED);
        // 原版的跳跃控制器在 AI 之后执行，会把飞行时设定的朝向重新转回地面跳跃方向。
        moveControl = new MoveControl(this);
    }

    @Override
    protected void registerGoals() {
        // 飞行变种不应继承地面史莱姆的跳跃目标或四格高度差限制。
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (cooldown > 0) {
            cooldown--;
        }

        if (target == null || !target.isAlive() || !canAttack(target)) {
            charge = 0;
            wander();
            return;
        }

        Vec3 toTarget = target.getEyePosition().subtract(getEyePosition());
        face(toTarget);
        // 在目标斜上方悬停，贴近时主动拉开距离，避免在自己脚下引爆凋灵之首。
        Vec3 away = new Vec3(-toTarget.x, 0, -toTarget.z).normalize().scale(12.0);
        steer(target.position().add(away).add(0, 4.0, 0));

        if (cooldown > 0 || toTarget.lengthSqr() < 16.0 || toTarget.lengthSqr() > 1600.0 || !hasLineOfSight(target)) {
            charge = 0;
            return;
        }

        if (charge++ == 0) {
            playSound(SoundEvents.GHAST_WARN, 0.8F, 1.2F);
        }
        ServerLevel level = (ServerLevel) level();
        if (charge % 4 == 0) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getEyeY(), getZ(), 4, 0.25, 0.2, 0.25, 0.02);
        }
        if (charge >= WARNING_TICKS) {
            Vec3 direction = toTarget.normalize();
            WitherSkull skull = new WitherSkull(level, this, direction);
            skull.setPos(getEyePosition().add(direction.scale(getBbWidth() * 0.55)));
            level.addFreshEntity(skull);
            playSound(SoundEvents.WITHER_SHOOT, 0.7F, 1.4F);
            charge = 0;
            cooldown = SlimeConfig.SKULL_INTERVAL.getAsInt() - WARNING_TICKS;
        }
    }

    private void wander() {
        if (destination == null || tickCount % 50 == 0 || distanceToSqr(destination) < 1.0 || horizontalCollision || verticalCollision) {
            destination = position().add(random.nextInt(17) - 8, random.nextInt(9) - 4, random.nextInt(17) - 8);
        }
        face(destination.subtract(position()));
        steer(destination);
    }

    private void face(Vec3 direction) {
        float yaw = (float) (-Mth.atan2(direction.x, direction.z) * Mth.RAD_TO_DEG);
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    private void steer(Vec3 goal) {
        Vec3 offset = goal.subtract(position());
        Vec3 velocity = offset.normalize().scale(Math.min(0.24, offset.length() * 0.15));
        setDeltaMovement(getDeltaMovement().lerp(velocity, 0.23));
    }
}
