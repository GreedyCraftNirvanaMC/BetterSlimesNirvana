package com.gctn.betterslimesnirvana.entity;

import com.gctn.betterslimesnirvana.SlimeConfig;
import com.gctn.betterslimesnirvana.SlimeContent;
import com.gctn.betterslimesnirvana.SlimeKind;
import com.gctn.betterslimesnirvana.spawn.KingSpawn;
import com.gctn.betterslimesnirvana.spawn.SlimeSpawns;
import java.time.MonthDay;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.living.MobSplitEvent;

public class NirvanaSlime extends Slime {
    private static final int FIRST_SPLIT = 202;
    private static final int SPLIT_PERIOD = 201;
    private final SlimeKind kind;
    private final boolean valentinesDay;
    private int splitDelay = FIRST_SPLIT;
    private boolean newArrival;
    private final ParticleOptions landingParticles;
    private boolean royalGuard;

    public NirvanaSlime(EntityType<? extends NirvanaSlime> type, Level level, SlimeKind kind) {
        super(type, level);
        this.kind = kind;
        this.landingParticles = particlesFor(kind);
        this.valentinesDay = level.isClientSide && MonthDay.now().equals(MonthDay.of(2, 14));
        setSize(1, true);
    }

    public SlimeKind kind() {
        return kind;
    }

    @Override
    public void setSize(int size, boolean resetHealth) {
        // 先用原版统一体型、碰撞箱、经验和移速。旧版真正生效的生命和攻击共用倍率，
        // 生命保留小数，接触伤害则在乘完以后截断，不能先把红、紫的半点倍率舍去。
        super.setSize(kind == SlimeKind.KING ? SlimeKind.KING_SIZE : size, false);
        int actual = getSize();
        if (kind.power != 1.0) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(actual * actual * kind.power);
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue((int) (actual * kind.power));
        }
        if (kind == SlimeKind.ICE) {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.2 + 0.25 * actual);
        }
        if (resetHealth) {
            setHealth(getMaxHealth());
        }
    }

    @Override
    protected boolean isDealsDamage() {
        // 与原版绿色史莱姆不同，最小的变种也有接触伤害。
        return isEffectiveAi();
    }

    public void markNewArrival() {
        newArrival = true;
    }

    @Override
    public void tick() {
        if (newArrival && level() instanceof ServerLevel level && isAlive()) {
            newArrival = false;
            if (this instanceof KingSlime king) {
                KingSpawn.announce(level, king);
            } else if (SlimeSpawns.adaptToBiome(this, level)) {
                return;
            }
        }
        super.tick();
        if (valentinesDay && random.nextInt(6) < getSize() * 2) {
            level().addParticle(ParticleTypes.HEART, getRandomX(0.5), getRandomY() + 0.25, getRandomZ(0.5), 0, 0.05, 0);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (--splitDelay > 0) {
            return;
        }
        splitDelay = SPLIT_PERIOD;
        if (getSize() <= 1 || !isAlive() || !shouldSplit(SlimeConfig.SPLIT_CHANCE.getAsInt(), random.nextInt(200))) {
            return;
        }
        // 活体分裂产生一个小个体，母体的血量、体型保持原样。与死亡分裂使用相同的物种选择。
        var child = SlimeContent.type(SlimeSpawns.offspring(this)).create(level());
        if (child != null) {
            child.moveTo(getX(), getY() + 0.5, getZ(), random.nextFloat() * 360.0F, 0.0F);
            level().addFreshEntity(child);
        }
    }

    public static boolean shouldSplit(int limit, int roll) {
        // 对上限 n≤100，旧版两次独立抽取中前者严格大于后者的组合数为 n(n-1)/2。
        // 化简为一次 200 等分抽签，且 n=0 时不会触发非法的随机数上限。
        return roll < limit - 1;
    }

    public static void onSplit(MobSplitEvent event) {
        if (!(event.getParent() instanceof NirvanaSlime parent)) {
            return;
        }
        SlimeKind kind = SlimeSpawns.offspring(parent);
        if (kind == parent.kind()) {
            return;
        }
        // 原版已经计算了分裂数量、位置和继承状态。仅替换不同品种的子代，尤其不能让王分裂出更多王。
        var children = event.getChildren().listIterator();
        while (children.hasNext()) {
            var original = children.next();
            if (original.getType() != parent.getType()) {
                continue;
            }
            var child = SlimeContent.type(kind).create(parent.level());
            if (child == null) {
                children.remove();
                continue;
            }
            child.setSize(parent.getSize() / 2, true);
            child.copyPosition(original);
            child.setCustomName(original.getCustomName());
            child.setNoAi(original.isNoAi());
            child.setInvulnerable(original.isInvulnerable());
            if (original.isPersistenceRequired()) {
                child.setPersistenceRequired();
            }
            children.set(child);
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
    public boolean checkSpawnObstruction(LevelReader level) {
        // 召唤是从王身边落下。普通刷怪的 isUnobstructed 还会排斥占位的生物，
        // 连续召唤时会把王和先到的骑士当成墙。允许生物彼此推开，保留方块和液体检查。
        return royalGuard ? level.noCollision(this) && !level.containsAnyLiquid(getBoundingBox())
                : super.checkSpawnObstruction(level);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SplitDelay", splitDelay);
        if (royalGuard) {
            tag.putBoolean("RoyalGuard", true);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SplitDelay", Tag.TAG_ANY_NUMERIC)) {
            splitDelay = Mth.clamp(tag.getInt("SplitDelay"), 1, FIRST_SPLIT);
        } else if (tag.hasUUID("UUID") && tag.contains("attributes", Tag.TAG_LIST)) {
            // 1.0.0 保存的属性会在原版读取体型之后覆盖新数值。迁移时只为原来满血的个体补满生命。
            boolean full = getHealth() >= getMaxHealth();
            setSize(getSize(), full);
            if (!full) {
                setHealth(Math.min(getHealth(), getMaxHealth()));
            }
            if (kind == SlimeKind.KNIGHT) {
                getAttribute(Attributes.ARMOR).setBaseValue(0);
                getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
                getAttribute(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE).setBaseValue(1);
            }
            if (kind == SlimeKind.KING || kind == SlimeKind.HAUNTED) {
                getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(16);
            }
        }
        // 带 NBT 的 /summon 会跳过 finalizeSpawn。只有未提供生命值时，才按指定体型补足生命。
        if (!tag.contains("Health", Tag.TAG_ANY_NUMERIC)) {
            setHealth(getMaxHealth());
        }
        royalGuard = kind == SlimeKind.KNIGHT && tag.getBoolean("RoyalGuard");
    }
}
