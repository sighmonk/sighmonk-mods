package dev.sighmonk.core.mixin;

import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Same defect as {@link HeraclesQuestProgressMixin}, for {@code sync_pinned_quests}: a pin
 * saved in a world is sent in the same batch as the quest list, the client decodes it first
 * and skips the progress NBT of every quest it does not know yet, and the leftover bytes
 * disconnect the player. Consuming the NBT unconditionally makes a pin harmless.
 */
@Mixin(targets = "earth.terrarium.heracles.common.network.packets.pinned.SyncPinnedQuestsPacket$Type", remap = false)
public abstract class HeraclesPinnedQuestsMixin {
    @Redirect(
            method = "decode",
            at = @At(value = "INVOKE", target = "Ljava/util/Optional;ifPresent(Ljava/util/function/Consumer;)V"),
            remap = false)
    @SuppressWarnings("unchecked")
    private static void sighmonk$consumePinnedProgress(
            Optional<Object> entry, Consumer<Object> consumer, RegistryFriendlyByteBuf buf) {
        if (entry.isPresent()) {
            consumer.accept(entry.get());
        } else {
            buf.readNbt();
        }
    }
}
