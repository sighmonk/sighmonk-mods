package dev.sighmonk.summons;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SummonRosterPayload(List<Entry> entries, int activeSummons, int maxSummons)
        implements CustomPacketPayload {
    public record Entry(UUID id, String name, String source, String order) {
    }

    public static final Type<SummonRosterPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "roster"));

    public static final StreamCodec<FriendlyByteBuf, SummonRosterPayload> STREAM_CODEC = StreamCodec.of(
            SummonRosterPayload::encode,
            SummonRosterPayload::decode);

    @Override
    public Type<SummonRosterPayload> type() {
        return TYPE;
    }

    private static void encode(FriendlyByteBuf buf, SummonRosterPayload payload) {
        buf.writeVarInt(payload.entries.size());
        for (Entry entry : payload.entries) {
            buf.writeUUID(entry.id());
            buf.writeUtf(entry.name());
            buf.writeUtf(entry.source());
            buf.writeUtf(entry.order());
        }
        buf.writeVarInt(payload.activeSummons);
        buf.writeVarInt(payload.maxSummons);
    }

    private static SummonRosterPayload decode(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<Entry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            entries.add(new Entry(buf.readUUID(), buf.readUtf(), buf.readUtf(), buf.readUtf()));
        }
        return new SummonRosterPayload(List.copyOf(entries), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(SummonRosterPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> SummonClientHooks.handleRoster(payload));
    }
}
