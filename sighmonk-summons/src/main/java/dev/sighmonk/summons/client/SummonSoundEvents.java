package dev.sighmonk.summons.client;

import dev.sighmonk.summons.SighmonkSummons;
import dev.sighmonk.summons.SummonConfig;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * Cancels idle and ambient sounds that come from the player's own summons. The client knows
 * which entities are owned summons from the state payload, so no extra sync is needed.
 */
@EventBusSubscriber(modid = SighmonkSummons.MOD_ID, value = Dist.CLIENT)
public final class SummonSoundEvents {
    private static final double MATCH_RADIUS = 4.0D;
    private static final Field ENTITY_FIELD = soundEntityField();

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        if (!SummonConfig.MUTE_SUMMON_IDLE_SOUNDS.get() || SummonClientState.summonIds().isEmpty()) {
            return;
        }
        SoundInstance sound = event.getSound();
        if (sound == null || !matches(sound.getLocation())) {
            return;
        }
        if (isBoundToSummon(sound) || isNearSummon(sound)) {
            event.setSound(null);
        }
    }

    private static boolean isBoundToSummon(SoundInstance sound) {
        if (ENTITY_FIELD == null || !(sound instanceof EntityBoundSoundInstance)) {
            return false;
        }
        try {
            return ENTITY_FIELD.get(sound) instanceof Entity entity
                    && SummonClientState.summonIds().contains(entity.getUUID());
        } catch (IllegalAccessException exception) {
            return false;
        }
    }

    private static boolean isNearSummon(SoundInstance sound) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return false;
        }
        Vec3 position = new Vec3(sound.getX(), sound.getY(), sound.getZ());
        AABB area = new AABB(position, position).inflate(MATCH_RADIUS);
        List<Mob> summons = minecraft.level.getEntitiesOfClass(Mob.class, area,
                mob -> SummonClientState.summonIds().contains(mob.getUUID()));
        return !summons.isEmpty();
    }

    private static Field soundEntityField() {
        try {
            Field field = EntityBoundSoundInstance.class.getDeclaredField("entity");
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException | RuntimeException exception) {
            return null;
        }
    }

    private static boolean matches(ResourceLocation location) {
        String id = location.toString().toLowerCase(Locale.ROOT);
        for (String pattern : SummonConfig.MUTED_SUMMON_SOUND_PATTERNS.get()) {
            if (glob(pattern.toLowerCase(Locale.ROOT), id)) {
                return true;
            }
        }
        return false;
    }

    private static boolean glob(String pattern, String value) {
        if (!pattern.contains("*")) {
            return value.equals(pattern);
        }
        int index = 0;
        for (String part : pattern.split("\\*", -1)) {
            if (part.isEmpty()) {
                continue;
            }
            int found = value.indexOf(part, index);
            if (found < 0) {
                return false;
            }
            index = found + part.length();
        }
        return true;
    }

    private SummonSoundEvents() {
    }
}
