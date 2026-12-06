package dev.sighmonk.summons;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SummonSetRolePayload(UUID summon, String role) implements CustomPacketPayload {
    public static final Type<SummonSetRolePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "set_role"));

    public static final StreamCodec<FriendlyByteBuf, SummonSetRolePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.summon);
                buf.writeUtf(payload.role);
            },
            buf -> new SummonSetRolePayload(buf.readUUID(), buf.readUtf()));

    @Override
    public Type<SummonSetRolePayload> type() {
        return TYPE;
    }

    public static void handle(SummonSetRolePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SummonRosterService.setRole(player, payload.summon(), payload.role());
            }
        });
    }
}
