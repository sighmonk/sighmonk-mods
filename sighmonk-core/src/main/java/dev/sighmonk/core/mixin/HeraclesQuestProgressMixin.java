package dev.sighmonk.core.mixin;

import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Heracles decodes quest progress only when the client already knows the quest:
 * {@code ClientQuests.get(id).ifPresent(entry -> map.put(id, new Progress(entry.value(), buf.readNbt())))}.
 * The join batch sends the progress before the client applied the quest list, so the NBT is
 * never read, the payload keeps the leftover bytes and the player is kicked with
 * {@code custom_payload was larger than I expected}, 78 bytes extra on Odyssey Quests 2.0.3.
 *
 * <p>This redirect consumes the NBT on both paths, so an unknown quest costs zero leftover
 * bytes. {@link HeraclesPinnedQuestsMixin} does the same for the pinned list, which carries
 * the identical shape.</p>
 */
@Mixin(targets = "earth.terrarium.heracles.common.network.packets.quests.SyncQuestProgressPacket$Type", remap = false)
public abstract class HeraclesQuestProgressMixin {
    @Redirect(
            method = "decode",
            at = @At(value = "INVOKE", target = "Ljava/util/Optional;ifPresent(Ljava/util/function/Consumer;)V"),
            remap = false)
    @SuppressWarnings("unchecked")
    private static void sighmonk$consumeProgress(
            Optional<Object> entry, Consumer<Object> consumer, RegistryFriendlyByteBuf buf) {
        if (entry.isPresent()) {
            consumer.accept(entry.get());
        } else {
            buf.readNbt();
        }
    }
}
