package dev.sighmonk.summons;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class SummonNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(SummonStatePayload.TYPE, SummonStatePayload.STREAM_CODEC,
                SummonStatePayload::handle);
        registrar.playToClient(SummonRosterPayload.TYPE, SummonRosterPayload.STREAM_CODEC,
                SummonRosterPayload::handle);
        registrar.playToClient(SummonDetailPayload.TYPE, SummonDetailPayload.STREAM_CODEC,
                SummonDetailPayload::handle);
        registrar.playToServer(SummonRosterRequestPayload.TYPE, SummonRosterRequestPayload.STREAM_CODEC,
                SummonRosterRequestPayload::handle);
        registrar.playToServer(SummonDetailRequestPayload.TYPE, SummonDetailRequestPayload.STREAM_CODEC,
                SummonDetailRequestPayload::handle);
        registrar.playToServer(SummonSetRolePayload.TYPE, SummonSetRolePayload.STREAM_CODEC,
                SummonSetRolePayload::handle);
        registrar.playToServer(SummonSetAllRolesPayload.TYPE, SummonSetAllRolesPayload.STREAM_CODEC,
                SummonSetAllRolesPayload::handle);
    }

    private SummonNetwork() {
    }
}
