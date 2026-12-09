package dev.sighmonk.gear.client;

import dev.sighmonk.gear.ModItems;
import dev.sighmonk.gear.SighmonkGear;
import dev.sighmonk.gear.SignatureSpellBook;
import io.redspace.ironsspellbooks.render.SpellBookCurioRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

@EventBusSubscriber(modid = SighmonkGear.MOD_ID, value = Dist.CLIENT)
public final class SighmonkGearClient {
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (DeferredItem<SignatureSpellBook> book : ModItems.BOOKS) {
                CuriosRendererRegistry.register(book.get(), SpellBookCurioRenderer::new);
            }
        });
    }

    private SighmonkGearClient() {
    }
}
