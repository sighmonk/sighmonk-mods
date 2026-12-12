// Derived from alchemyyy/InteractiveAchievmentMessages (MIT, Copyright (c) 2026 Alchemyyy).
// Modified for Sighmonk Advancements. See LICENSE and THIRD-PARTY-NOTICES.md.

package dev.sighmonk.advancements;

import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Fires once per advancement, after the vanilla broadcast, so the decision here never duplicates
 * a line the player already has.
 */
public final class AdvancementChatHandler {
    private static final int MAX_LENGTH = 120;

    private AdvancementChatHandler() {
    }

    public static void onAdvancementEarned(AdvancementEvent.AdvancementEarnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.connection == null) {
            return;
        }

        AdvancementHolder advancement = event.getAdvancement();
        DisplayInfo display = advancement.value().display().orElse(null);
        if (display == null || display.isHidden() || isRecipeAdvancement(advancement)) {
            return;
        }

        PacketDistributor.sendToPlayer(player, new AdvancementEarnedPayload(advancement.id()));

        boolean vanillaBroadcast = display.shouldAnnounceChat()
                && player.level().getGameRules().getBoolean(GameRules.RULE_ANNOUNCE_ADVANCEMENTS);
        if (vanillaBroadcast) {
            return;
        }

        boolean toastOnly = AdvancementConfig.get().showAllInLocalChat()
                && advancement.value().parent().isPresent()
                && display.shouldShowToast();
        if (!toastOnly && !display.shouldAnnounceChat()) {
            return;
        }

        MutableComponent announcement = display.getType().createAnnouncement(advancement, player);
        if (announcement == null) {
            return;
        }

        MutableComponent line = announcement.copy();
        MutableComponent description = display.getDescription().copy()
                .withStyle(ChatFormatting.WHITE);
        int length = line.getString().length() + description.getString().length();
        if (length <= MAX_LENGTH) {
            player.displayClientMessage(line.append(Component.literal(" ")).append(description), false);
            return;
        }

        if (announcement.getString().length() <= MAX_LENGTH) {
            player.displayClientMessage(announcement, false);
        }
    }

    private static boolean isRecipeAdvancement(AdvancementHolder advancement) {
        return advancement.id().getPath().startsWith("recipes/");
    }
}
