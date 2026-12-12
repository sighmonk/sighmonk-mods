package dev.sighmonk.spellsgear.spell;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import dev.sighmonk.spellsgear.SpellSummons;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Chess-style castling with a summon, with absorption and a taunt so the swap is a reset. */
public final class CastleSpell extends AbstractSpell {
    private static final int ABSORPTION_TICKS = 200;
    private static final int ABSORPTION_AMPLIFIER = 1;
    private static final double TAUNT_RADIUS = 10.0D;
    private static final DefaultConfig CONFIG = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(SchoolRegistry.HOLY_RESOURCE)
            .setMaxLevel(3)
            .setCooldownSeconds(20.0D)
            .setAllowCrafting(true)
            .build();

    public CastleSpell() {
        this.baseManaCost = 40;
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 10;
        this.spellPowerPerLevel = 5;
        this.castTime = 10;
    }

    @Override
    public ResourceLocation getSpellResource() {
        return ResourceLocation.fromNamespaceAndPath(SighmonkSpellsGear.MOD_ID, "castle");
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return CONFIG;
    }

    @Override
    public CastType getCastType() {
        return CastType.LONG;
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return SpellAnimations.SELF_CAST_ANIMATION;
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return SpellAnimations.ANIMATION_LONG_CAST_FINISH;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity,
            MagicData playerMagicData) {
        return entity instanceof ServerPlayer player && SpellSummons.findTarget(player, null) != null;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity entity, CastSource castSource,
            MagicData playerMagicData) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)) {
            return;
        }
        Mob summon = SpellSummons.findTarget(player, null);
        if (summon == null) {
            return;
        }

        Vec3 casterPos = player.position();
        Vec3 summonPos = summon.position();
        teleportSafe(serverLevel, summon, casterPos);
        teleportSafe(serverLevel, player, summonPos);
        player.resetFallDistance();
        summon.resetFallDistance();

        absorb(player);
        absorb(summon);
        taunt(serverLevel, player, summon);

        serverLevel.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D,
                player.getZ(), 24, 0.4D, 0.6D, 0.4D, 0.05D);
        serverLevel.sendParticles(ParticleTypes.ENCHANT, summon.getX(), summon.getY() + 0.6D,
                summon.getZ(), 18, 0.5D, 0.4D, 0.5D, 0.1D);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 1.1F);
        serverLevel.playSound(null, summon.getX(), summon.getY(), summon.getZ(),
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.7F, 1.2F);
    }

    private static void absorb(LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ABSORPTION_TICKS,
                ABSORPTION_AMPLIFIER));
    }

    private static void taunt(ServerLevel level, ServerPlayer player, Mob summon) {
        double radius = TAUNT_RADIUS * TAUNT_RADIUS;
        List<Mob> enemies = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(TAUNT_RADIUS),
                mob -> mob != summon && mob instanceof Enemy && mob.canAttack(summon)
                        && !SpellSummons.isFriendly(mob));
        for (Mob enemy : enemies) {
            enemy.setTarget(summon);
        }
        for (Mob own : SpellSummons.owned(player)) {
            if (own.distanceToSqr(player) <= radius) {
                absorb(own);
            }
        }
    }

    private static void teleportSafe(ServerLevel level, Entity entity, Vec3 desired) {
        Vec3 destination = findSafeSpot(level, entity, desired);
        if (entity instanceof ServerPlayer player) {
            player.teleportTo(level, destination.x, destination.y, destination.z, Set.of(),
                    player.getYRot(), player.getXRot());
        } else {
            entity.teleportTo(destination.x, destination.y, destination.z);
        }
    }

    private static Vec3 findSafeSpot(ServerLevel level, Entity entity, Vec3 desired) {
        BlockPos base = BlockPos.containing(desired);
        for (int dy = 0; dy >= -2; dy--) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Vec3 candidate = new Vec3(base.getX() + 0.5D + dx, base.getY() + dy,
                            base.getZ() + 0.5D + dz);
                    if (level.noCollision(entity,
                            entity.getBoundingBox().move(candidate.subtract(entity.position())))) {
                        return candidate;
                    }
                }
            }
        }
        return desired;
    }
}
