package dev.sighmonk.summons;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

public final class ControlItemCheck {
    public static boolean canControl(ServerPlayer player) {
        return !SummonConfig.REQUIRE_CONTROL_ITEM.get() || hasBracelet(player);
    }

    public static boolean hasBracelet(ServerPlayer player) {
        Item bracelet = ModItems.CONTROL_BRACELET.get();
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(bracelet)) {
                return true;
            }
        }
        if (player.getOffhandItem().is(bracelet)) {
            return true;
        }
        return ModList.get().isLoaded("curios") && CuriosCompat.hasBracelet(player);
    }

    private ControlItemCheck() {
    }
}
