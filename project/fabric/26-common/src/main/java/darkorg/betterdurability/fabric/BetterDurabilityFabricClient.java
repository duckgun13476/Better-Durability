package darkorg.betterdurability.fabric;

import darkorg.betterdurability.fabric.config.ClientPolicyConfig;
import net.fabricmc.api.ClientModInitializer;

public final class BetterDurabilityFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPolicyConfig.init();
    }
}
