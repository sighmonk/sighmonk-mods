package dev.sighmonk.tokens;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client-proposed allocation. Every field is re-checked on the server before it takes effect. */
public record AllocatePointsPayload(ResourceLocation categoryId, int amount)
        implements CustomPacketPayload {

    public static final Type<AllocatePointsPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkTokens.MOD_ID, "allocate"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AllocatePointsPayload> STREAM_CODEC =
            StreamCodec.of(AllocatePointsPayload::encode, AllocatePointsPayload::decode);

    @Override
    public Type<AllocatePointsPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buf, AllocatePointsPayload payload) {
        buf.writeResourceLocation(payload.categoryId);
        buf.writeVarInt(payload.amount);
    }

    private static AllocatePointsPayload decode(RegistryFriendlyByteBuf buf) {
        return new AllocatePointsPayload(buf.readResourceLocation(), buf.readVarInt());
    }

    public static void handle(AllocatePointsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof TokenMenu menu)) {
                return;
            }
            menu.allocate(player, payload.categoryId, payload.amount);
        });
    }
}
