package dev.sighmonk.spellsgear.gear.unlock;

import dev.sighmonk.spellsgear.SighmonkSpellsGear;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Per-player item grants from Pufferfish skill rewards. The state records which reward already
 * handed out which item, so a relog, a death or a config reload never grants a second book; a
 * respec removes the copy again and a re-pick restores it.
 */
public final class ItemUnlocks {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, SighmonkSpellsGear.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ItemUnlockState>> STATE =
            ATTACHMENT_TYPES.register("item_unlocks",
                    () -> AttachmentType.builder(() -> ItemUnlockState.EMPTY)
                            .serialize(new Serializer())
                            .copyOnDeath()
                            .build());

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }

    public static ItemUnlockState get(Player player) {
        return player.getData(STATE.get());
    }

    /**
     * Applies one reward's grant. {@code unlocked} is whether the node is currently taken; the item
     * is handed out only on the locked-to-unlocked transition and taken back on the reverse.
     */
    public static void apply(Player player, String source, Item item, int amount, boolean unlocked) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        ItemUnlockState current = get(player);
        ItemUnlockState next = current.withGrant(id, source, unlocked);
        if (next == current) {
            return;
        }
        player.setData(STATE.get(), next);
        boolean before = current.hasGrant(id);
        boolean after = next.hasGrant(id);
        if (after && !before) {
            give(player, item, amount);
        } else if (before && !after) {
            takeOne(player, item);
        }
    }

    /** Drops one reward's grants and removes the copies that no other reward still grants. */
    public static void removeSource(Player player, String source) {
        ItemUnlockState current = get(player);
        Set<ResourceLocation> lost = current.itemsLostBy(source);
        ItemUnlockState next = current.withoutSource(source);
        if (next == current) {
            return;
        }
        player.setData(STATE.get(), next);
        for (ResourceLocation id : lost) {
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item != Items.AIR) {
                takeOne(player, item);
            }
        }
    }

    private static void give(Player player, Item item, int amount) {
        ItemStack stack = new ItemStack(item, amount);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static boolean takeOne(Player player, Item item) {
        if (takeOneFromCurios(player, item)) {
            return true;
        }
        if (takeOneFromSlots(player.getInventory().items, item)
                || takeOneFromSlots(player.getInventory().offhand, item)
                || takeOneFromSlots(player.getInventory().armor, item)) {
            return true;
        }
        return false;
    }

    private static boolean takeOneFromSlots(List<ItemStack> slots, Item item) {
        for (ItemStack stack : slots) {
            if (shrinkOne(stack, item)) {
                return true;
            }
        }
        return false;
    }

    private static boolean takeOneFromCurios(Player player, Item item) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        var handler = CuriosApi.getCuriosInventory(serverPlayer);
        if (handler.isEmpty()) {
            return false;
        }
        IItemHandlerModifiable equipped = handler.get().getEquippedCurios();
        for (int slot = 0; slot < equipped.getSlots(); slot++) {
            ItemStack stack = equipped.getStackInSlot(slot);
            if (shrinkOne(stack, item)) {
                equipped.setStackInSlot(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
                return true;
            }
        }
        return false;
    }

    private static boolean shrinkOne(ItemStack stack, Item item) {
        if (!stack.isEmpty() && stack.is(item)) {
            stack.shrink(1);
            return true;
        }
        return false;
    }

    private static final class Serializer implements IAttachmentSerializer<CompoundTag, ItemUnlockState> {
        @Override
        public ItemUnlockState read(IAttachmentHolder holder, CompoundTag tag,
                                    net.minecraft.core.HolderLookup.Provider provider) {
            return ItemUnlockState.fromTag(tag);
        }

        @Override
        public CompoundTag write(ItemUnlockState state,
                                 net.minecraft.core.HolderLookup.Provider provider) {
            return state.toTag();
        }
    }

    private ItemUnlocks() {
    }
}
