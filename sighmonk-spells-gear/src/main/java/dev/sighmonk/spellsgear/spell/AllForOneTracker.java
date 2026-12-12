package dev.sighmonk.spellsgear.spell;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Drives the All for One visuals: souls flying from the absorbed summons and the vessel aura. */
@EventBusSubscriber(modid = dev.sighmonk.spellsgear.SighmonkSpellsGear.MOD_ID)
public final class AllForOneTracker {
    private static final int TRAIL_TICKS = 12;
    private static final int AURA_INTERVAL = 5;
    private static final List<Trail> TRAILS = new ArrayList<>();
    private static final Map<UUID, Vessel> VESSELS = new HashMap<>();

    private record Trail(ServerLevel level, Vec3 from, Vec3 to, long startTick) {
    }

    private record Vessel(ServerLevel level, long expiresAt) {
    }

    public static void addTrail(ServerLevel level, Vec3 from, Vec3 to, long startTick) {
        TRAILS.add(new Trail(level, from, to, startTick));
    }

    public static void addVessel(Mob vessel, long expiresAt) {
        if (vessel.level() instanceof ServerLevel level) {
            VESSELS.put(vessel.getUUID(), new Vessel(level, expiresAt));
        }
    }

    public static void removeVessel(Mob vessel) {
        VESSELS.remove(vessel.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        long now = event.getServer().getTickCount();
        tickTrails(now);
        tickVessels(now);
    }

    private static void tickTrails(long now) {
        if (TRAILS.isEmpty()) {
            return;
        }
        Iterator<Trail> iterator = TRAILS.iterator();
        while (iterator.hasNext()) {
            Trail trail = iterator.next();
            double progress = (now - trail.startTick()) / (double) TRAIL_TICKS;
            if (progress >= 1.0D) {
                iterator.remove();
                continue;
            }
            for (int step = 0; step < 2; step++) {
                double t = Math.min(1.0D, progress + step * 0.04D);
                Vec3 point = trail.from().lerp(trail.to(), t);
                trail.level().sendParticles(ParticleTypes.SCULK_SOUL, point.x, point.y, point.z,
                        2, 0.05D, 0.05D, 0.05D, 0.0D);
                trail.level().sendParticles(ParticleTypes.SOUL, point.x, point.y, point.z,
                        1, 0.05D, 0.05D, 0.05D, 0.01D);
            }
        }
    }

    private static void tickVessels(long now) {
        if (VESSELS.isEmpty()) {
            return;
        }
        boolean spawnAura = now % AURA_INTERVAL == 0;
        Iterator<Map.Entry<UUID, Vessel>> iterator = VESSELS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Vessel> entry = iterator.next();
            Vessel vessel = entry.getValue();
            if (now >= vessel.expiresAt()
                    || !(vessel.level().getEntity(entry.getKey()) instanceof Mob mob)
                    || !mob.isAlive()) {
                iterator.remove();
                continue;
            }
            if (!spawnAura) {
                continue;
            }
            double radius = 0.7D + mob.getBbWidth() * 0.25D;
            for (int i = 0; i < 6; i++) {
                double angle = Math.PI * 2.0D * i / 6.0D + now * 0.15D;
                vessel.level().sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                        mob.getX() + Math.cos(angle) * radius,
                        mob.getY() + 0.15D,
                        mob.getZ() + Math.sin(angle) * radius,
                        1, 0.0D, 0.05D, 0.0D, 0.0D);
            }
            vessel.level().sendParticles(ParticleTypes.SOUL, mob.getX(),
                    mob.getY() + mob.getBbHeight() * 0.5D, mob.getZ(),
                    2, mob.getBbWidth() * 0.4D, mob.getBbHeight() * 0.3D, mob.getBbWidth() * 0.4D, 0.01D);
        }
    }

    private AllForOneTracker() {
    }
}
