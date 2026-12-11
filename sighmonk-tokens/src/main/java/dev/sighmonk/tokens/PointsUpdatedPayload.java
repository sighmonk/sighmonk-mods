package dev.sighmonk.tokens;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Refreshed rows after a successful allocation so the open screen stays truthful. */
public record PointsUpdatedPayload(List<CategoryRow> rows, int heldCount)
        implements CustomPacketPayload {

    public static final Type<PointsUpdatedPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SighmonkTokens.MOD_ID, "points_updated"));

    public static final StreamCodec<FriendlyByteBuf, PointsUpdatedPayload> STREAM_CODEC =
            StreamCodec.of(PointsUpdatedPayload::encode, PointsUpdatedPayload::decode);

    @Override
    public Type<PointsUpdatedPayload> type() {
        return TYPE;
    }

    private static void encode(FriendlyByteBuf buf, PointsUpdatedPayload payload) {
        buf.writeVarInt(payload.heldCount);
        buf.writeVarInt(payload.rows.size());
        for (CategoryRow row : payload.rows) {
            buf.writeResourceLocation(row.id());
            buf.writeVarInt(row.pointsLeft());
            buf.writeVarInt(row.room());
        }
    }

    private static PointsUpdatedPayload decode(FriendlyByteBuf buf) {
        int held = buf.readVarInt();
        int size = buf.readVarInt();
        List<CategoryRow> rows = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            rows.add(new CategoryRow(buf.readResourceLocation(), buf.readVarInt(), buf.readVarInt()));
        }
        return new PointsUpdatedPayload(List.copyOf(rows), held);
    }

    public static void handle(PointsUpdatedPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> TokenClientHooks.handleUpdate(payload));
    }
}
