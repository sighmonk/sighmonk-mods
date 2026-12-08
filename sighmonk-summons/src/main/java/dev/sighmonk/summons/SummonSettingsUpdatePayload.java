package dev.sighmonk.summons;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Receives the player's edited summon settings from the client. */
public record SummonSettingsUpdatePayload(SummonSettings settings) implements CustomPacketPayload {
    public static final Type<SummonSettingsUpdatePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "update_settings"));

    public static final StreamCodec<FriendlyByteBuf, SummonSettingsUpdatePayload> STREAM_CODEC =
            SummonSettings.STREAM_CODEC.map(SummonSettingsUpdatePayload::new,
                    SummonSettingsUpdatePayload::settings);

    @Override
    public Type<SummonSettingsUpdatePayload> type() {
        return TYPE;
    }

    public static void handle(SummonSettingsUpdatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SummonSettingsService.apply(player, payload.settings());
            }
        });
    }
}
