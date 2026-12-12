package dev.sighmonk.advancements;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Tells the client which advancement was just earned so the next screen can focus it. */
public record AdvancementEarnedPayload(ResourceLocation id) implements CustomPacketPayload {
    public static final Type<AdvancementEarnedPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkAdvancements.MOD_ID, "advancement_earned"));

    public static final StreamCodec<FriendlyByteBuf, AdvancementEarnedPayload> STREAM_CODEC =
            StreamCodec.of(AdvancementEarnedPayload::encode, AdvancementEarnedPayload::decode);

    @Override
    public Type<AdvancementEarnedPayload> type() {
        return TYPE;
    }

    private static void encode(FriendlyByteBuf buf, AdvancementEarnedPayload payload) {
        buf.writeResourceLocation(payload.id);
    }

    private static AdvancementEarnedPayload decode(FriendlyByteBuf buf) {
        return new AdvancementEarnedPayload(buf.readResourceLocation());
    }

    public static void handle(AdvancementEarnedPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> AdvancementClientHooks.handleEarned(payload.id()));
    }
}
