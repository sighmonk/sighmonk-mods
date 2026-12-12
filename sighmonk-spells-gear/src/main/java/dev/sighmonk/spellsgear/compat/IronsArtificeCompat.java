package dev.sighmonk.spellsgear.compat;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import io.redspace.irons_artifice.api.AmmoEvent;
import io.redspace.irons_artifice.data.ReloadResult;
import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.item.GunplayManager;
import io.redspace.irons_artifice.item.ReloadState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Loaded only when Iron's Arms 'n Artifice is present. */
public final class IronsArtificeCompat {

    @SubscribeEvent
    public static void onAmmoConsume(AmmoEvent.Consume event) {
        LivingEntity shooter = event.getEntity();
        if (shooter.hasEffect(SighmonkSpellsGear.UNENDING_POWDER_EFFECT)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !player.hasEffect(SighmonkSpellsGear.QUICK_HANDS_EFFECT)) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof GunItem) || !GunItem.isReloading(stack)) {
            return;
        }
        ReloadState state = ReloadState.get(stack);
        if (state == null) {
            return;
        }
        if (!player.hasInfiniteMaterials() && GunplayManager.countBullets(player) <= 0) {
            return;
        }
        if (GunplayManager.attemptFinishReload(player, stack, state.roundsToLoad())
                == ReloadResult.FINISHED_RELOAD) {
            ReloadState.remove(stack);
            GunplayManager.cancelGunAnimation(player, stack);
        }
    }

    private IronsArtificeCompat() {
    }
}
