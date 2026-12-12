package dev.sighmonk.spellsgear.spell;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Keeps taunted enemies on the taunted summons for the duration of the Taunt effect. */
@EventBusSubscriber(modid = dev.sighmonk.spellsgear.SighmonkSpellsGear.MOD_ID)
public final class TauntTracker {
    private static final int RETARGET_INTERVAL = 10;
    private static final double PULL_RADIUS = 8.0D;
    private static final Map<UUID, Active> ACTIVE = new HashMap<>();

    private record Active(ServerLevel level, long expiresAt) {
    }

    public static void add(Mob summon, long expiresAt) {
        if (summon.level() instanceof ServerLevel level) {
            ACTIVE.put(summon.getUUID(), new Active(level, expiresAt));
        }
    }

    public static void remove(Mob summon) {
        ACTIVE.remove(summon.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        long now = event.getServer().getTickCount();
        Iterator<Map.Entry<UUID, Active>> iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Active> entry = iterator.next();
            Active active = entry.getValue();
            if (now >= active.expiresAt()) {
                iterator.remove();
                continue;
            }
            if (now % RETARGET_INTERVAL != 0) {
                continue;
            }
            if (!(active.level().getEntity(entry.getKey()) instanceof Mob summon) || !summon.isAlive()) {
                iterator.remove();
                continue;
            }
            for (Mob enemy : active.level().getEntitiesOfClass(Mob.class,
                    summon.getBoundingBox().inflate(PULL_RADIUS),
                    mob -> mob instanceof Enemy
                            && mob.canAttack(summon)
                            && !dev.sighmonk.spellsgear.SpellSummons.isFriendly(mob))) {
                if (enemy.getTarget() != summon) {
                    enemy.setTarget(summon);
                }
            }
        }
    }

    private TauntTracker() {
    }
}
