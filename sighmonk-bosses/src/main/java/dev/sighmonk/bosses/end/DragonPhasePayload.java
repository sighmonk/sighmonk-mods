package dev.sighmonk.bosses.end;

import dev.sighmonk.bosses.SighmonkBosses;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Carries the reborn dragon's phase state to the client so it can draw a phase-aware boss bar.
 * {@code phases} is ordered from full health down, matching {@code dragon_phases.json}: index 0 is
 * the phase entered at 100% health, and each entry carries the health threshold it starts at.
 */
public record DragonPhasePayload(int entityId, int activePhaseIndex, List<Phase> phases)
        implements CustomPacketPayload {

    public static final Type<DragonPhasePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkBosses.MOD_ID, "dragon_phase"));

    public static final StreamCodec<FriendlyByteBuf, DragonPhasePayload> STREAM_CODEC = StreamCodec.of(
            DragonPhasePayload::encode,
            DragonPhasePayload::decode);

    public record Phase(double startsAt, String nameKey) {
    }

    @Override
    public Type<DragonPhasePayload> type() {
        return TYPE;
    }

    private static void encode(FriendlyByteBuf buf, DragonPhasePayload payload) {
        buf.writeVarInt(payload.entityId);
        buf.writeVarInt(payload.activePhaseIndex);
        buf.writeVarInt(payload.phases.size());
        for (Phase phase : payload.phases) {
            buf.writeDouble(phase.startsAt);
            writeString(buf, phase.nameKey);
        }
    }

    private static DragonPhasePayload decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        int activePhaseIndex = buf.readVarInt();
        int size = buf.readVarInt();
        List<Phase> phases = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            phases.add(new Phase(buf.readDouble(), readString(buf)));
        }
        return new DragonPhasePayload(entityId, activePhaseIndex, List.copyOf(phases));
    }

    private static void writeString(FriendlyByteBuf buf, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        buf.writeVarInt(bytes.length);
        buf.writeBytes(bytes);
    }

    private static String readString(FriendlyByteBuf buf) {
        byte[] bytes = new byte[buf.readVarInt()];
        buf.readBytes(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    public static void handle(DragonPhasePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> DragonPhaseClientHooks.handle(payload));
    }
}
