package darkorg.betterdurability.fabric.config;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.multiplayer.ClientPacketListener;

/** Client receiver for the server-authoritative policy snapshot. */
public final class ClientPolicyConfig {
    private ClientPolicyConfig() {}

    public static void init() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> PolicyConfig.resetClientMirror());
        ClientPlayNetworking.registerGlobalReceiver(PolicyConfig.syncType(), (payload, context) -> {
            byte[] snapshot = payload.utf8Json().clone();
            ClientPacketListener connection = context.client().getConnection();
            context.client().execute(() -> {
                if (context.client().getConnection() == connection) {
                    PolicyConfig.applyClientSnapshot(snapshot);
                }
            });
        });
    }
}
