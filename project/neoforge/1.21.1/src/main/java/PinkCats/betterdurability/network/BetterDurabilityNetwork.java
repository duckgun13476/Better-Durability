package PinkCats.betterdurability.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class BetterDurabilityNetwork {
    private static final String PROTOCOL_VERSION = "1";

    private BetterDurabilityNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToClient(PolicySyncPayload.TYPE, PolicySyncPayload.STREAM_CODEC, PolicySyncPayload::handle);
    }
}
