package dev.sighmonk.bosses;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Purple: cloaked summoner that raises undead minions to fight for it. */
public class PurpleBoss extends ApocalypseBoss {
    private static final int SUMMON_INTERVAL = 200;
    private int summonCooldown = 80;

    public PurpleBoss(EntityType<? extends PurpleBoss> type, Level level) {
        super(type, level);
    }

    @Override
    public BossArchetype archetype() {
        return BossArchetype.SUMMONER;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 0.9D, true));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 24.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (level().isClientSide || target == null) {
            return;
        }
        if (--summonCooldown > 0) {
            return;
        }
        summonCooldown = SUMMON_INTERVAL;
        if (distanceToSqr(target) > 400.0D) {
            return;
        }
        summonMinions(target);
    }

    private void summonMinions(LivingEntity target) {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        playAttackAnimation();
        playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.0F, 0.8F);
        for (int i = 0; i < 2; i++) {
            Zombie minion = EntityType.ZOMBIE.create(server);
            if (minion == null) {
                return;
            }
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double x = getX() + Math.cos(angle) * 3.0D;
            double z = getZ() + Math.sin(angle) * 3.0D;
            minion.moveTo(x, getY(), z, getYRot(), 0.0F);
            minion.setTarget(target);
            minion.setPersistenceRequired();
            minion.finalizeSpawn(server, server.getCurrentDifficultyAt(minion.blockPosition()),
                    MobSpawnType.MOB_SUMMONED, null);
            server.addFreshEntity(minion);
            server.sendParticles(ParticleTypes.SOUL, x, getY() + 1.0D, z, 12, 0.4D, 0.6D, 0.4D, 0.02D);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 180.0D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.ARMOR, 5.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }
}
