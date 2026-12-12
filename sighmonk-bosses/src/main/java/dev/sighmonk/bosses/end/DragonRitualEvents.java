package dev.sighmonk.bosses.end;

import dev.sighmonk.bosses.SighmonkBosses;
import dev.sighmonk.bosses.end.phases.DragonEncounter;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = SighmonkBosses.MOD_ID)
public final class DragonRitualEvents {
    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getPlacedBlock().getBlock() instanceof DragonCrystalBlock)) {
            return;
        }

        Entity entity = event.getEntity();
        BlockPos pos = event.getPos().immutable();
        SighmonkBosses.LOGGER.info("Dragon ritual: place event for {} at {} by {}", event.getPlacedBlock().getBlock(),
                pos.toShortString(), entity == null ? "no entity" : entity.getName().getString());
        MinecraftServer server = level.getServer();
        server.tell(new TickTask(server.getTickCount() + 1, () -> settlePlacement(level, entity, pos)));
    }

    private static void settlePlacement(ServerLevel level, Entity entity, BlockPos pos) {
        if (level.dimension() != Level.END) {
            return;
        }

        boolean supported = DragonCrystalBlock.hasValidSupport(level, pos);
        if (!supported) {
            if (entity instanceof ServerPlayer player) {
                player.sendSystemMessage(Component.translatable("message.sighmonk_bosses.crystal_only_holds"));
            }
            if (level.getBlockState(pos).getBlock() instanceof DragonCrystalBlock) {
                level.destroyBlock(pos, true);
            }
            return;
        }

        if (entity instanceof ServerPlayer player
                && level.getBlockState(pos).getBlock() instanceof DragonCrystalBlock) {
            DragonRitual.handlePlacement(level, player, pos);
        } else if (level.getBlockState(pos).getBlock() instanceof DragonCrystalBlock) {
            SighmonkBosses.LOGGER.info("Dragon ritual: the crystal at {} has no player behind it, skipping the feedback",
                    pos.toShortString());
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) {
            return;
        }
        if (!(event.getState().getBlock() instanceof DragonCrystalBlock)) {
            return;
        }

        DragonRitualData data = DragonRitualData.get(level);
        if (data.isActive() && data.getCrystalBlocks().contains(event.getPos())) {
            DragonRitual.abort(level, data, "message.sighmonk_bosses.crystal_broken");
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel end = event.getServer().getLevel(Level.END);
        if (end == null) {
            return;
        }
        DragonRitualData data = DragonRitualData.get(end);
        DragonRitual.tick(end, data);
        DragonEncounter.tick(end);
        if (!data.isActive() && end.getGameTime() % 20L == 0L) {
            DragonRitual.poll(end);
        }
    }

    @SubscribeEvent
    public static void onLevelLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) {
            return;
        }
        MinecraftServer server = level.getServer();
        server.tell(new TickTask(server.getTickCount() + 20, () -> DragonRitual.onLevelLoaded(level)));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        Entity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || level.dimension() != Level.END) {
            return;
        }
        if (!RebornBossBridge.isReborn(entity)) {
            return;
        }
        DragonRitual.onBossDeath(level, entity);
    }

    private DragonRitualEvents() {
    }
}
