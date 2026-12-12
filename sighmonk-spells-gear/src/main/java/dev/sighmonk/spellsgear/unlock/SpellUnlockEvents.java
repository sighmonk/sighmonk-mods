package dev.sighmonk.spellsgear.unlock;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = SighmonkSpellsGear.MOD_ID)
public final class SpellUnlockEvents {
    private static final String PUFFISH_MOD_ID = "puffish_skills";

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ModList.get().isLoaded(PUFFISH_MOD_ID)) {
            SpellUnlockReward.refresh(player);
        }
    }

    private SpellUnlockEvents() {
    }
}
