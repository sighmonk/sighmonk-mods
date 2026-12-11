package dev.sighmonk.tokens;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class TokenNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(AllocatePointsPayload.TYPE, AllocatePointsPayload.STREAM_CODEC,
                AllocatePointsPayload::handle);
        registrar.playToClient(PointsUpdatedPayload.TYPE, PointsUpdatedPayload.STREAM_CODEC,
                PointsUpdatedPayload::handle);
    }

    private TokenNetwork() {
    }
}
