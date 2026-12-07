package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SighmonkSummons;
import dev.sighmonk.summons.SummonClientConfig;
import dev.sighmonk.summons.SummonSoundFilter;
import dev.sighmonk.summons.mixin.AbstractSoundInstanceVolumeAccessor;
import dev.sighmonk.summons.mixin.EntityBoundSoundInstanceAccessor;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * Scales the sounds of the local player's summons by the roster volume slider. The synced
 * summon ids cover sitting pets and owned mobs outside the order allowlist.
 */
@EventBusSubscriber(modid = SighmonkSummons.MOD_ID, value = Dist.CLIENT)
public final class SummonSoundEvents {
    private static final double MATCH_RADIUS = 16.0D;

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (sound == null || !SummonClientConfig.SPEC.isLoaded()) {
            return;
        }
        SummonSoundFilter.Category category = SummonSoundFilter.categoryOf(sound.getLocation());
        if (!SummonSoundFilter.scales(category) || !isFromOwnedSummon(sound)) {
            return;
        }
        float volume = SummonSoundFilter.volume();
        if (volume <= 0.0F) {
            event.setSound(null);
            return;
        }
        if (volume >= 1.0F || !(sound instanceof AbstractSoundInstance instance)) {
            return;
        }
        AbstractSoundInstanceVolumeAccessor accessor = (AbstractSoundInstanceVolumeAccessor) instance;
        accessor.sighmonk$setVolume(accessor.sighmonk$getVolume() * volume);
    }

    private static boolean isFromOwnedSummon(SoundInstance sound) {
        return isBoundToOwnedSummon(sound) || isNearestMobOwned(sound);
    }

    private static boolean isBoundToOwnedSummon(SoundInstance sound) {
        if (!(sound instanceof EntityBoundSoundInstance bound)) {
            return false;
        }
        Entity entity = ((EntityBoundSoundInstanceAccessor) bound).sighmonk$entity();
        return entity instanceof Mob mob && SummonClientState.isSummon(mob.getUUID());
    }

    /**
     * Sound packets only carry a position, so the emitter is resolved as the nearest mob.
     * A wild mob standing next to a summon therefore keeps its own sounds.
     */
    private static boolean isNearestMobOwned(SoundInstance sound) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return false;
        }
        Set<UUID> summonIds = SummonClientState.summonIds();
        if (summonIds.isEmpty()) {
            return false;
        }
        Vec3 position = new Vec3(sound.getX(), sound.getY(), sound.getZ());
        AABB area = new AABB(position, position).inflate(MATCH_RADIUS);
        Mob nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Mob mob : minecraft.level.getEntitiesOfClass(Mob.class, area)) {
            double distance = mob.distanceToSqr(position);
            if (distance < nearestDistance) {
                nearest = mob;
                nearestDistance = distance;
            }
        }
        return nearest != null && summonIds.contains(nearest.getUUID());
    }

    private SummonSoundEvents() {
    }
}
