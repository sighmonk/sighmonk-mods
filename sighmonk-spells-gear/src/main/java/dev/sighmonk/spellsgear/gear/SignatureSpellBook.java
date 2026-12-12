package dev.sighmonk.spellsgear.gear;

import io.redspace.ironsspellbooks.item.SpellBook;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class SignatureSpellBook extends SpellBook {
    private final String flavourKey;

    public SignatureSpellBook(int maxSpellSlots, Item.Properties properties, String flavourKey,
                              AttributeContainer... attributes) {
        super(maxSpellSlots, properties);
        this.flavourKey = flavourKey;
        withSpellbookAttributes(attributes);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack itemStack, Item.TooltipContext context,
                                @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
        super.appendHoverText(itemStack, context, lines, flag);
        lines.add(Component.translatable(flavourKey).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
