package dev.sighmonk.summons;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Asks the server to resend the player's summon settings. */
public record SummonSettingsRequestPayload() implements CustomPacketPayload {
    public static final SummonSettingsRequestPayload INSTANCE = new SummonSettingsRequestPayload();

    public static final Type<SummonSettingsRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "settings_request"));

    public static final StreamCodec<FriendlyByteBuf, SummonSettingsRequestPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<SummonSettingsRequestPayload> type() {
        return TYPE;
    }

    public static void handle(SummonSettingsRequestPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SummonSettingsService.send(player);
            }
        });
    }
}
