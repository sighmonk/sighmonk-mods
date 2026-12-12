package dev.sighmonk.advancements;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class AdvancementNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(AdvancementEarnedPayload.TYPE, AdvancementEarnedPayload.STREAM_CODEC,
                AdvancementEarnedPayload::handle);
    }

    private AdvancementNetwork() {
    }
}
