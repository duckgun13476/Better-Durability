package darkorg.betterdurability.fabric.config;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

import java.nio.charset.StandardCharsets;

/** Client endpoint for the server-authoritative gameplay policy snapshot. */
public final class PolicyConfigClient {
    private PolicyConfigClient() {}

    public static void init() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                PolicyConfig.resetClientMirror());
        ClientPlayNetworking.registerGlobalReceiver(PolicyConfig.channelId(), (client, handler, buffer, responseSender) -> {
            String snapshot = new String(buffer.readByteArray(PolicyConfig.maxPacketBytes()), StandardCharsets.UTF_8);
            client.execute(() -> {
                if (client.getConnection() == handler) PolicyConfig.applyClientSnapshot(snapshot);
            });
        });
    }
}
