package com.la3ert.singularitycore.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetworking {
    private static final String PROTOCOL_VERSION = "1";

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToServer(
                SideConfigActionPayload.TYPE,
                SideConfigActionPayload.STREAM_CODEC,
                SideConfigActionPayload::handleServer
        );
    }

    private ModNetworking() {}
}
