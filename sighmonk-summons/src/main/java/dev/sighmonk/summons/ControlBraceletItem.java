package dev.sighmonk.summons;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class ControlBraceletItem extends Item {
    public ControlBraceletItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
            TooltipFlag flag) {
        tooltip.add(Component.translatable("item.sighmonk_summons.control_bracelet.desc")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.sighmonk_summons.control_bracelet.usage")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.sighmonk_summons.control_bracelet.slot")
                .withStyle(ChatFormatting.GRAY));
        if (SummonConfig.REQUIRE_CONTROL_ITEM.get()) {
            tooltip.add(Component.translatable("item.sighmonk_summons.control_bracelet.gate.on")
                    .withStyle(ChatFormatting.YELLOW));
        } else {
            tooltip.add(Component.translatable("item.sighmonk_summons.control_bracelet.gate.off")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
