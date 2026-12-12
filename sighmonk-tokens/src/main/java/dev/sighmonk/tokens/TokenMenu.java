package dev.sighmonk.tokens;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Slotless menu behind the token screen. The server keeps the used hand so offhand,
 * creative and stale-stack checks run against the stack the player actually opened.
 */
public final class TokenMenu extends AbstractContainerMenu {
    private final List<CategoryRow> rows;
    private final InteractionHand hand;
    private int heldCount;

    private TokenMenu(int containerId, Inventory inventory, InteractionHand hand,
                      List<CategoryRow> rows, int heldCount) {
        super(ModMenus.SKILL_TOKEN.get(), containerId);
        this.hand = hand;
        this.rows = rows;
        this.heldCount = heldCount;
    }

    public static void open(ServerPlayer player, InteractionHand hand) {
        TokenType type = TokenCategories.heldType(player, hand);
        if (type == null) {
            return;
        }
        List<CategoryRow> rows = new ArrayList<>(TokenCategories.rows(player, type));
        int held = TokenCategories.heldTokens(player, hand);
        player.openMenu(new SimpleMenuProvider(
                        (containerId, inventory, p) -> new TokenMenu(containerId, inventory, hand, rows, held),
                        Component.translatable("screen.sighmonk_tokens.title")),
                buf -> writeData(buf, rows, held));
    }

    public static TokenMenu createClient(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        int held = buf.readVarInt();
        int size = buf.readVarInt();
        List<CategoryRow> rows = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            rows.add(new CategoryRow(buf.readResourceLocation(), buf.readVarInt(), buf.readVarInt()));
        }
        return new TokenMenu(containerId, inventory, null, rows, held);
    }

    public List<CategoryRow> rows() {
        return List.copyOf(rows);
    }

    public int heldCount() {
        return heldCount;
    }

    public void applyData(List<CategoryRow> updatedRows, int updatedHeld) {
        this.rows.clear();
        this.rows.addAll(updatedRows);
        this.heldCount = updatedHeld;
    }

    /** Re-checks everything server side and refreshes the open screen on success. */
    boolean allocate(ServerPlayer player, ResourceLocation categoryId, int amount) {
        TokenType type = TokenCategories.heldType(player, hand);
        if (type == null || TokenCategories.allocate(player, hand, categoryId, amount) < 1) {
            return false;
        }
        List<CategoryRow> updated = new ArrayList<>(TokenCategories.rows(player, type));
        applyData(updated, TokenCategories.heldTokens(player, hand));
        PacketDistributor.sendToPlayer(player, new PointsUpdatedPayload(updated, heldCount));
        return true;
    }

    private static void writeData(FriendlyByteBuf buf, List<CategoryRow> rows, int heldCount) {
        buf.writeVarInt(heldCount);
        buf.writeVarInt(rows.size());
        for (CategoryRow row : rows) {
            buf.writeResourceLocation(row.id());
            buf.writeVarInt(row.pointsLeft());
            buf.writeVarInt(row.room());
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
