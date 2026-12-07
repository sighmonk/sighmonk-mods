package dev.sighmonk.summons;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SummonRestoreModesPayload() implements CustomPacketPayload {
    public static final SummonRestoreModesPayload INSTANCE = new SummonRestoreModesPayload();

    public static final Type<SummonRestoreModesPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "restore_modes"));

    public static final StreamCodec<FriendlyByteBuf, SummonRestoreModesPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<SummonRestoreModesPayload> type() {
        return TYPE;
    }

    public static void handle(SummonRestoreModesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SummonRosterService.restoreModes(player);
            }
        });
    }
}
