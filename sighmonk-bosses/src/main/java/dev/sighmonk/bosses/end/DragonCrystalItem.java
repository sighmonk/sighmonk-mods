package dev.sighmonk.bosses.end;

import dev.sighmonk.bosses.SighmonkBosses;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

public class DragonCrystalItem extends BlockItem {
    private final String descriptionKey;

    public DragonCrystalItem(Block block, DragonCrystalColor color, Properties properties) {
        super(block, properties);
        this.descriptionKey = "item." + SighmonkBosses.MOD_ID + "." + color.itemId() + ".desc";
    }

    @Override
    protected boolean mustSurvive() {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(descriptionKey)
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
