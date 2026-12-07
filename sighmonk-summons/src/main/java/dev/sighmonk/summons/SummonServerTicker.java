package dev.sighmonk.summons;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = SighmonkSummons.MOD_ID)
public final class SummonServerTicker {
    private static final int STATE_INTERVAL = 100;
    private static final int SCREEN_INTERVAL = 4;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int tick = server.getTickCount();
        if (tick % STATE_INTERVAL == 0) {
            SummonStateService.sendAll(server);
        }
        if (tick % SCREEN_INTERVAL == 0 && SummonConfig.GUARD_PROJECTILE_SCREENING.get()) {
            screenProjectiles(server);
        }
        reapplyAutoRoles(server, tick);
    }

    private static void reapplyAutoRoles(MinecraftServer server, int tick) {
        if (!SummonAutoRoles.isEnabled()) {
            return;
        }
        int seconds = SummonConfig.AUTO_ROLES_REAPPLY_SECONDS.get();
        if (seconds <= 0 || tick % (seconds * 20) != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!SummonAutoRoles.applyAll(player)) {
                continue;
            }
            if (SummonSmartMode.isActive(player)) {
                SummonSmartMode.applyAll(player);
            }
            SummonRosterService.send(player);
        }
    }

    private static void screenProjectiles(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            List<Mob> guards = SummonOrderService.ownedSummons(player).stream()
                    .filter(mob -> SummonOrderData.read(mob).order() == SummonOrder.GUARD)
                    .toList();
            if (guards.isEmpty()) {
                continue;
            }
            double radius = SummonConfig.GUARD_PROJECTILE_RADIUS.get();
            Vec3 eye = player.getEyePosition();
            List<Projectile> projectiles = player.serverLevel().getEntitiesOfClass(Projectile.class,
                    player.getBoundingBox().inflate(radius));
            for (Projectile projectile : projectiles) {
                if (!projectile.isAlive() || projectile.isRemoved()) {
                    continue;
                }
                Entity owner = projectile.getOwner();
                if (owner == player || SummonAllies.isAlly(owner, player)) {
                    continue;
                }
                Vec3 velocity = projectile.getDeltaMovement();
                if (velocity.lengthSqr() < 1.0E-4D) {
                    continue;
                }
                Vec3 toOwner = eye.subtract(projectile.position());
                double distance = toOwner.length();
                if (distance > radius || distance < 0.75D) {
                    continue;
                }
                if (velocity.normalize().dot(toOwner.scale(1.0D / distance)) < 0.92D) {
                    continue;
                }
                for (Mob guard : guards) {
                    Vec3 guardCenter = guard.getBoundingBox().getCenter();
                    Vec3 closest = closestPoint(projectile.position(), eye, guardCenter);
                    if (closest.distanceToSqr(guardCenter) <= 2.25D) {
                        projectile.discard();
                        player.serverLevel().sendParticles(ParticleTypes.CRIT,
                                projectile.getX(), projectile.getY(), projectile.getZ(),
                                6, 0.15D, 0.15D, 0.15D, 0.05D);
                        break;
                    }
                }
            }
        }
    }

    private static Vec3 closestPoint(Vec3 start, Vec3 end, Vec3 point) {
        Vec3 segment = end.subtract(start);
        double lengthSqr = segment.lengthSqr();
        if (lengthSqr < 1.0E-6D) {
            return start;
        }
        double t = point.subtract(start).dot(segment) / lengthSqr;
        t = Math.max(0.0D, Math.min(1.0D, t));
        return start.add(segment.scale(t));
    }

    private SummonServerTicker() {
    }
}
