package dev.sighmonk.summons;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class SummonNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(SummonStatePayload.TYPE, SummonStatePayload.STREAM_CODEC,
                SummonStatePayload::handle);
    }

    private SummonNetwork() {
    }
}
