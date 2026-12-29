package com.gctn.betterslimesnirvana.entity;

import com.gctn.betterslimesnirvana.SlimeConfig;
import com.gctn.betterslimesnirvana.SlimeKind;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class HauntedSlime extends NirvanaSlime {
    private static final int WARNING_TICKS = 20;
    private int charge;
    private int flightDelay;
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
    public boolean hurt(DamageSource source, float amount) {
        // 延续恶魂的反弹火球弱点，普通火焰和凋灵之首不触发该分支。
        if (source.getDirectEntity() instanceof LargeFireball && source.getEntity() instanceof Player) {
            return super.hurt(source, 1000.0F);
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();

        if (target == null || !target.isAlive() || !canAttack(target)) {
            charge = 0;
            wander();
            return;
        }

        Vec3 toTarget = target.getEyePosition().subtract(getEyePosition());
        destination = null;
        face(toTarget);
        // 在目标斜上方悬停，贴近时主动拉开距离，避免在自己脚下引爆凋灵之首。
        Vec3 away = new Vec3(-toTarget.x, 0, -toTarget.z).normalize().scale(12.0);
        steer(target.position().add(away).add(0, 4.0, 0));

        // 失去视线时蓄力逐刻退回，已经进入冷却的计时器则暂停。有效视线下首发需 20 刻。
        if (distanceToSqr(target) >= 64 * 64 || !hasLineOfSight(target)) {
            if (charge > 0) {
                charge--;
            }
            return;
        }
        charge++;
        if (charge == 10) {
            playSound(SoundEvents.GHAST_WARN, 0.8F, 1.2F);
        }
        ServerLevel level = (ServerLevel) level();
        if (charge > 10 && charge % 4 == 0) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getEyeY(), getZ(), 4, 0.25, 0.2, 0.25, 0.02);
        }
        if (charge >= WARNING_TICKS) {
            Vec3 look = getLookAngle();
            Vec3 origin = new Vec3(getX() + 4 * look.x, getY(0.5) + 0.5, getZ() + 4 * look.z);
            Vec3 direction = target.getBoundingBox().getCenter().subtract(origin).normalize();
            WitherSkull skull = new WitherSkull(level, this, direction);
            skull.setPos(origin);
            level.addFreshEntity(skull);
            playSound(SoundEvents.WITHER_SHOOT, 0.7F, 1.4F);
            charge = WARNING_TICKS - SlimeConfig.SKULL_INTERVAL.getAsInt();
        }
    }

    private void wander() {
        if (destination == null || distanceToSqr(destination) < 1.0 || distanceToSqr(destination) > 60 * 60) {
            // offsetRandom 的参数是立方体的边长，32 对应三个坐标各自偏移 ±16 格。
            destination = position().offsetRandom(random, 32.0F);
        }
        if (--flightDelay <= 0) {
            flightDelay = random.nextIntBetweenInclusive(2, 6);
            Vec3 path = destination.subtract(position());
            Vec3 step = path.normalize();
            // 飞行个体可能在下界岩壁旁出生，先按碰撞箱检查整条路径再施加推进力。
            for (int i = 1; i <= Mth.ceil(path.length()); i++) {
                Vec3 delta = step.scale(i);
                if (!level().isLoaded(BlockPos.containing(position().add(delta)))
                        || !level().noCollision(this, getBoundingBox().move(delta))) {
                    destination = null;
                    return;
                }
            }
            setDeltaMovement(getDeltaMovement().add(step.scale(0.1)));
        }
        face(getDeltaMovement());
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
