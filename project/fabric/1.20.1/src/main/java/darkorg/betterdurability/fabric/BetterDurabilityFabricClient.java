package darkorg.betterdurability.fabric;

import darkorg.betterdurability.fabric.config.PolicyConfigClient;
import darkorg.betterdurability.fabric.gameplay.GameplayClient;
import net.fabricmc.api.ClientModInitializer;

public final class BetterDurabilityFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PolicyConfigClient.init();
        GameplayClient.init();
    }
}
