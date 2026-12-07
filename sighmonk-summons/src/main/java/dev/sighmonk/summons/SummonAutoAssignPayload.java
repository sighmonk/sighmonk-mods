package dev.sighmonk.summons;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SummonAutoAssignPayload() implements CustomPacketPayload {
    public static final SummonAutoAssignPayload INSTANCE = new SummonAutoAssignPayload();

    public static final Type<SummonAutoAssignPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "auto_assign"));

    public static final StreamCodec<FriendlyByteBuf, SummonAutoAssignPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<SummonAutoAssignPayload> type() {
        return TYPE;
    }

    public static void handle(SummonAutoAssignPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SummonRosterService.autoAssign(player);
            }
        });
    }
}
