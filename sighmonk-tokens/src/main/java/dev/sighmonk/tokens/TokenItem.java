package dev.sighmonk.tokens;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Both token items share this class: the menu reads the token type from the held stack, so the
 * item only has to open it. The tooltip keys hang off the item's description id, so the stack's
 * token type picks the wording without a single English string in Java.
 */
public final class TokenItem extends Item {
    private static final String TOOLTIP_SUFFIX = ".tooltip";

    public TokenItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            TokenMenu.open(serverPlayer, hand);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
            TooltipFlag flag) {
        String base = stack.getItem().getDescriptionId() + TOOLTIP_SUFFIX;
        tooltip.add(Component.translatable(base).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(base + ".spend").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
