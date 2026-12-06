package dev.sighmonk.summons;

import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SummonStatePayload(
        int recallReadyTicks,
        String activeOrder,
        int summonCount,
        boolean smartActive,
        List<String> unlockedOrders,
        List<String> lockedOrders,
        boolean hasControlItem) implements CustomPacketPayload {

    public static final Type<SummonStatePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkSummons.MOD_ID, "state"));

    public static final StreamCodec<FriendlyByteBuf, SummonStatePayload> STREAM_CODEC = StreamCodec.of(
            SummonStatePayload::encode,
            SummonStatePayload::decode);

    @Override
    public Type<SummonStatePayload> type() {
        return TYPE;
    }

    private static void encode(FriendlyByteBuf buf, SummonStatePayload payload) {
        buf.writeVarInt(payload.recallReadyTicks);
        writeString(buf, payload.activeOrder);
        buf.writeVarInt(payload.summonCount);
        buf.writeBoolean(payload.smartActive);
        writeStrings(buf, payload.unlockedOrders);
        writeStrings(buf, payload.lockedOrders);
        buf.writeBoolean(payload.hasControlItem);
    }

    private static SummonStatePayload decode(FriendlyByteBuf buf) {
        int recallReadyTicks = buf.readVarInt();
        String activeOrder = readString(buf);
        int summonCount = buf.readVarInt();
        boolean smartActive = buf.readBoolean();
        List<String> unlocked = readStrings(buf);
        List<String> locked = readStrings(buf);
        boolean hasControlItem = buf.readBoolean();
        return new SummonStatePayload(recallReadyTicks, activeOrder, summonCount, smartActive,
                unlocked, locked, hasControlItem);
    }

    private static void writeString(FriendlyByteBuf buf, String value) {
        byte[] bytes = value.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        buf.writeVarInt(bytes.length);
        buf.writeBytes(bytes);
    }

    private static String readString(FriendlyByteBuf buf) {
        byte[] bytes = new byte[buf.readVarInt()];
        buf.readBytes(bytes);
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
    }

    private static void writeStrings(FriendlyByteBuf buf, List<String> values) {
        buf.writeVarInt(values.size());
        for (String value : values) {
            writeString(buf, value);
        }
    }

    private static List<String> readStrings(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        java.util.List<String> values = new java.util.ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            values.add(readString(buf));
        }
        return List.copyOf(values);
    }

    public static void handle(SummonStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> dev.sighmonk.summons.client.SummonClientState.update(payload));
    }
}
