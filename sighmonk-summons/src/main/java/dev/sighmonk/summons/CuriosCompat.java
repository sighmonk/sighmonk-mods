package dev.sighmonk.summons;

import net.minecraft.server.level.ServerPlayer;
import top.theillusivec4.curios.api.CuriosApi;

/** Only loaded when Curios is present. */
public final class CuriosCompat {
    public static boolean hasBracelet(ServerPlayer player) {
        return CuriosApi.getCuriosInventory(player)
                .map(handler -> handler.isEquipped(ModItems.CONTROL_BRACELET.get()))
                .orElse(false);
    }

    private CuriosCompat() {
    }
}
