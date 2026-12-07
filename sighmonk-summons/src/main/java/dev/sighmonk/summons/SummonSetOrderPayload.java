package dev.sighmonk.summons;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SummonSetOrderPayload(UUID summon, String order) implements CustomPacketPayload {
    public static final Type<SummonSetOrderPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "set_order"));

    public static final StreamCodec<FriendlyByteBuf, SummonSetOrderPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.summon());
                buf.writeUtf(payload.order());
            },
            buf -> new SummonSetOrderPayload(buf.readUUID(), buf.readUtf()));

    @Override
    public Type<SummonSetOrderPayload> type() {
        return TYPE;
    }

    public static void handle(SummonSetOrderPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SummonRosterService.setOrder(player, payload.summon(), payload.order());
            }
        });
    }
}
