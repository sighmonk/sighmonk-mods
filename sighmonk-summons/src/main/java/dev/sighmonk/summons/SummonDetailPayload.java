package dev.sighmonk.summons;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SummonDetailPayload(
        UUID summonId,
        String name,
        String source,
        String order,
        String role,
        String entityType,
        float health,
        float maxHealth,
        float attackDamage,
        float armor,
        double movementSpeed,
        boolean hasAttackDamage) implements CustomPacketPayload {

    public static final Type<SummonDetailPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "summon_detail"));

    public static final StreamCodec<FriendlyByteBuf, SummonDetailPayload> STREAM_CODEC = StreamCodec.of(
            SummonDetailPayload::encode,
            SummonDetailPayload::decode);

    @Override
    public Type<SummonDetailPayload> type() {
        return TYPE;
    }

    private static void encode(FriendlyByteBuf buf, SummonDetailPayload payload) {
        buf.writeUUID(payload.summonId());
        buf.writeUtf(payload.name());
        buf.writeUtf(payload.source());
        buf.writeUtf(payload.order());
        buf.writeUtf(payload.role());
        buf.writeUtf(payload.entityType());
        buf.writeFloat(payload.health());
        buf.writeFloat(payload.maxHealth());
        buf.writeFloat(payload.attackDamage());
        buf.writeFloat(payload.armor());
        buf.writeDouble(payload.movementSpeed());
        buf.writeBoolean(payload.hasAttackDamage());
    }

    private static SummonDetailPayload decode(FriendlyByteBuf buf) {
        return new SummonDetailPayload(
                buf.readUUID(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readUtf(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readDouble(),
                buf.readBoolean());
    }

    public static void handle(SummonDetailPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> SummonClientHooks.handleDetail(payload));
    }
}
