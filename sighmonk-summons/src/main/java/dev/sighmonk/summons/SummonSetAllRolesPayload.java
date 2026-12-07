package dev.sighmonk.summons;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SummonSetAllRolesPayload(String role) implements CustomPacketPayload {
    public static final Type<SummonSetAllRolesPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "set_all_roles"));

    public static final StreamCodec<FriendlyByteBuf, SummonSetAllRolesPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeUtf(payload.role()),
            buf -> new SummonSetAllRolesPayload(buf.readUtf()));

    @Override
    public Type<SummonSetAllRolesPayload> type() {
        return TYPE;
    }

    public static void handle(SummonSetAllRolesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SummonRosterService.setAllRoles(player, payload.role());
            }
        });
    }
}
