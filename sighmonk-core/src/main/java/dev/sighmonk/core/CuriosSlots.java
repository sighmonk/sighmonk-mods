package dev.sighmonk.core;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

final class CuriosSlots {
    private static final String SLOT_NAMESPACE = "curios";
    private static final String MODIFIER_NAMESPACE = "sighmonk";
    private static final String MODIFIER_PATH_PREFIX = "tree/";

    static String normalizeSlot(String raw) {
        String slot = raw.toLowerCase(Locale.ROOT);
        String prefix = SLOT_NAMESPACE + ":";
        return slot.startsWith(prefix) ? slot.substring(prefix.length()) : slot;
    }

    static List<String> knownSlots(ServerPlayer player) {
        return handler(player)
                .map(handler -> handler.getCurios().keySet().stream().sorted().toList())
                .orElseGet(List::of);
    }

    static boolean isKnown(ServerPlayer player, String slot) {
        return handler(player).map(handler -> handler.getCurios().containsKey(slot)).orElse(false);
    }

    static void grant(ServerPlayer player, String slot, int amount) {
        handler(player).ifPresent(handler -> {
            ResourceLocation id = modifierId(slot);
            handler.removeSlotModifier(slot, id);
            handler.addPermanentSlotModifier(slot, id, amount, AttributeModifier.Operation.ADD_VALUE);
        });
    }

    static int removeTreeModifiers(ServerPlayer player) {
        return handler(player).map(handler -> {
            Set<SlotModifier> ours = new LinkedHashSet<>();
            for (var entry : handler.getModifiers().entries()) {
                if (isTreeModifier(entry.getValue().id())) {
                    ours.add(new SlotModifier(entry.getKey(), entry.getValue().id()));
                }
            }
            ours.forEach(modifier -> handler.removeSlotModifier(modifier.slot(), modifier.id()));
            return ours.size();
        }).orElse(0);
    }

    private static Optional<ICuriosItemHandler> handler(ServerPlayer player) {
        return CuriosApi.getCuriosInventory(player);
    }

    private static boolean isTreeModifier(ResourceLocation id) {
        return MODIFIER_NAMESPACE.equals(id.getNamespace()) && id.getPath().startsWith(MODIFIER_PATH_PREFIX);
    }

    private static ResourceLocation modifierId(String slot) {
        return ResourceLocation.fromNamespaceAndPath(MODIFIER_NAMESPACE, MODIFIER_PATH_PREFIX + slot);
    }

    private record SlotModifier(String slot, ResourceLocation id) {
    }

    private CuriosSlots() {
    }
}
