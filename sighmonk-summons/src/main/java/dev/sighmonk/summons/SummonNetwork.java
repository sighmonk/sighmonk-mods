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
        registrar.playToClient(SummonSettingsPayload.TYPE, SummonSettingsPayload.STREAM_CODEC,
                SummonSettingsPayload::handle);
        registrar.playToServer(SummonRosterRequestPayload.TYPE, SummonRosterRequestPayload.STREAM_CODEC,
                SummonRosterRequestPayload::handle);
        registrar.playToServer(SummonDetailRequestPayload.TYPE, SummonDetailRequestPayload.STREAM_CODEC,
                SummonDetailRequestPayload::handle);
        registrar.playToServer(SummonSetOrderPayload.TYPE, SummonSetOrderPayload.STREAM_CODEC,
                SummonSetOrderPayload::handle);
        registrar.playToServer(SummonAutoAssignPayload.TYPE, SummonAutoAssignPayload.STREAM_CODEC,
                SummonAutoAssignPayload::handle);
        registrar.playToServer(SummonRestoreModesPayload.TYPE, SummonRestoreModesPayload.STREAM_CODEC,
                SummonRestoreModesPayload::handle);
        registrar.playToServer(SummonSettingsRequestPayload.TYPE, SummonSettingsRequestPayload.STREAM_CODEC,
                SummonSettingsRequestPayload::handle);
        registrar.playToServer(SummonSettingsUpdatePayload.TYPE, SummonSettingsUpdatePayload.STREAM_CODEC,
                SummonSettingsUpdatePayload::handle);
    }

    private SummonNetwork() {
    }
}
