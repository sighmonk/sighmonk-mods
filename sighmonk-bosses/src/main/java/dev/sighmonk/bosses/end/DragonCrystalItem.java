package dev.sighmonk.bosses.end;

import dev.sighmonk.bosses.SighmonkBosses;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public class DragonCrystalItem extends BlockItem {
    private final String descriptionKey;

    public DragonCrystalItem(Block block, DragonCrystalColor color, Properties properties) {
        super(block, properties);
        this.descriptionKey = "item." + SighmonkBosses.MOD_ID + "." + color.itemId() + ".desc";
    }

    /** Like an end crystal: the block only exists on bedrock or obsidian. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        BlockPos pos = level.getBlockState(clicked).canBeReplaced()
                ? clicked
                : clicked.relative(context.getClickedFace());
        if (!DragonCrystalBlock.hasValidSupport(level, pos)) {
            if (!level.isClientSide && context.getPlayer() instanceof ServerPlayer player) {
                player.sendSystemMessage(Component
                        .translatable("message.sighmonk_bosses.crystal_only_holds"));
            }
            return InteractionResult.FAIL;
        }
        return super.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(descriptionKey)
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
