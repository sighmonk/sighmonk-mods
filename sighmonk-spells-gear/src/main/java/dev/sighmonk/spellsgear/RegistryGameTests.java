package dev.sighmonk.spellsgear;

import dev.sighmonk.spellsgear.gear.ModItems;
import dev.sighmonk.spellsgear.gear.unlock.ItemUnlocks;
import dev.sighmonk.spellsgear.unlock.SpellUnlocks;
import dev.sighmonk.spellsgear.upgrade.SpellUpgrades;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@GameTestHolder(SighmonkSpellsGear.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = SighmonkSpellsGear.MOD_ID)
public final class RegistryGameTests {
    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        event.register(RegistryGameTests.class);
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void registriesAreLoaded(GameTestHelper helper) {
        List<DeferredHolder<AbstractSpell, ?>> spells = List.<DeferredHolder<AbstractSpell, ?>>of(
                SighmonkSpellsGear.CASTLE,
                SighmonkSpellsGear.ALL_FOR_ONE,
                SighmonkSpellsGear.TAUNT,
                SighmonkSpellsGear.MARKSMANS_FOCUS,
                SighmonkSpellsGear.STEADY_AIM,
                SighmonkSpellsGear.PIERCING_VOLLEY,
                SighmonkSpellsGear.QUICK_HANDS,
                SighmonkSpellsGear.UNENDING_POWDER,
                SighmonkSpellsGear.TRUE_SHOT);
        for (DeferredHolder<AbstractSpell, ?> holder : spells) {
            helper.assertTrue(holder.getId() != null, "a spell has no id");
            helper.assertTrue(SpellRegistry.getSpell(holder.getId()) != SpellRegistry.none(),
                    "spell is not registered in Iron's Spellbooks: " + holder.getId());
        }

        List<DeferredHolder<MobEffect, ?>> effects = List.<DeferredHolder<MobEffect, ?>>of(
                SighmonkSpellsGear.ALL_FOR_ONE_EFFECT,
                SighmonkSpellsGear.TAUNT_EFFECT,
                SighmonkSpellsGear.MARKSMANS_FOCUS_EFFECT,
                SighmonkSpellsGear.STEADY_AIM_EFFECT,
                SighmonkSpellsGear.PIERCING_VOLLEY_EFFECT,
                SighmonkSpellsGear.QUICK_HANDS_EFFECT,
                SighmonkSpellsGear.UNENDING_POWDER_EFFECT,
                SighmonkSpellsGear.TRUE_SHOT_EFFECT);
        for (DeferredHolder<MobEffect, ?> holder : effects) {
            helper.assertTrue(holder.getId() != null && BuiltInRegistries.MOB_EFFECT.containsKey(holder.getId()),
                    "mob effect is not registered: " + holder.getId());
        }

        for (var book : ModItems.BOOKS) {
            helper.assertTrue(book.getId() != null && BuiltInRegistries.ITEM.containsKey(book.getId()),
                    "grimoire is not registered: " + book.getId());
        }

        List<DeferredHolder<AttachmentType<?>, ?>> attachments = List.<DeferredHolder<AttachmentType<?>, ?>>of(
                SpellUpgrades.STATE, SpellUnlocks.STATE, ItemUnlocks.STATE);
        for (DeferredHolder<AttachmentType<?>, ?> holder : attachments) {
            helper.assertTrue(holder.getId() != null
                            && NeoForgeRegistries.ATTACHMENT_TYPES.containsKey(holder.getId()),
                    "attachment type is not registered: " + holder.getId());
        }
        helper.succeed();
    }

    private RegistryGameTests() {
    }
}
