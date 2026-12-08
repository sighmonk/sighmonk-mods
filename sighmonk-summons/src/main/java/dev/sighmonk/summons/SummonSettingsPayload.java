package dev.sighmonk.summons;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Sends the player's current summon settings to the client. */
public record SummonSettingsPayload(SummonSettings settings) implements CustomPacketPayload {
    public static final Type<SummonSettingsPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "settings"));

    public static final StreamCodec<FriendlyByteBuf, SummonSettingsPayload> STREAM_CODEC =
            SummonSettings.STREAM_CODEC.map(SummonSettingsPayload::new, SummonSettingsPayload::settings);

    @Override
    public Type<SummonSettingsPayload> type() {
        return TYPE;
    }

    public static void handle(SummonSettingsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> SummonClientHooks.handleSettings(payload));
    }
}
