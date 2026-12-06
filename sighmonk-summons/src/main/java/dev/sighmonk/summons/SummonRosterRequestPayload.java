package dev.sighmonk.summons;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SummonRosterRequestPayload() implements CustomPacketPayload {
    public static final SummonRosterRequestPayload INSTANCE = new SummonRosterRequestPayload();

    public static final Type<SummonRosterRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "roster_request"));

    public static final StreamCodec<net.minecraft.network.FriendlyByteBuf, SummonRosterRequestPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<SummonRosterRequestPayload> type() {
        return TYPE;
    }

    public static void handle(SummonRosterRequestPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SummonRosterService.send(player);
            }
        });
    }
}
