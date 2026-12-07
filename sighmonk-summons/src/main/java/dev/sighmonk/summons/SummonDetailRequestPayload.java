package dev.sighmonk.summons;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SummonDetailRequestPayload(UUID summonId) implements CustomPacketPayload {
    public static final Type<SummonDetailRequestPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "summon_detail_request"));

    public static final StreamCodec<FriendlyByteBuf, SummonDetailRequestPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeUUID(payload.summonId()),
            buf -> new SummonDetailRequestPayload(buf.readUUID()));

    @Override
    public Type<SummonDetailRequestPayload> type() {
        return TYPE;
    }

    public static void handle(SummonDetailRequestPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SummonRosterService.sendDetail(player, payload.summonId());
            }
        });
    }
}
