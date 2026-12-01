package darkorg.betterdurability.fabric;

import darkorg.betterdurability.fabric.config.PolicyConfig;
import darkorg.betterdurability.fabric.gameplay.Gameplay;
import net.fabricmc.api.ModInitializer;

public final class BetterDurabilityFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        PolicyConfig.init();
        Gameplay.init();
    }
}
