package dev.sighmonk.spellsgear;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Marks the summon under the caster's crosshair so it is obvious which one a spell will hit. */
@EventBusSubscriber(modid = SighmonkSpellsGear.MOD_ID)
public final class SpellTargetIndicator {
    private static final int INTERVAL = 5;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % INTERVAL != 0) {
            return;
        }
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            Mob target = SpellSummons.indicatorTarget(player);
            if (target == null) {
                continue;
            }
            ServerLevel level = player.serverLevel();
            level.sendParticles(player, ParticleTypes.END_ROD, true,
                    target.getX(), target.getY() + 0.1D, target.getZ(),
                    8, 0.35D, 0.02D, 0.35D, 0.0D);
            level.sendParticles(player, ParticleTypes.ENCHANT, true,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                    4, 0.3D, 0.4D, 0.3D, 0.02D);
        }
    }

    private SpellTargetIndicator() {
    }
}
