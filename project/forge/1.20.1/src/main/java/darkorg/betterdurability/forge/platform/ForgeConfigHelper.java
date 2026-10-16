package darkorg.betterdurability.forge.platform;

import darkorg.betterdurability.common.BetterDurability;
import darkorg.betterdurability.common.config.BetterDurabilityConfig;
import darkorg.betterdurability.common.platform.services.IConfigHelper;
import darkorg.betterdurability.forge.BetterDurabilityForge;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;

public final class ForgeConfigHelper implements IConfigHelper {
    @Override
    public void initClientConfigs() {
        //registerClientConfig(BetterDurabilityConfig.CLIENT_SPEC, BetterDurabilityConfig.CLIENT_CONFIG_FILE_NAME);
    }

    @Override
    public void initServerConfigs() {
        registerServerConfig(BetterDurabilityConfig.GAMEPLAY_SPEC, BetterDurabilityConfig.GAMEPLAY_CONFIG_FILE_NAME);
    }

    @Override
    public void registerClientConfig(ForgeConfigSpec pConfigSpec, String pFileName) {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, pConfigSpec, pFileName);
    }

    @Override
    public void registerServerConfig(ForgeConfigSpec pConfigSpec, String pFileName) {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, pConfigSpec, pFileName);
    }

    @Override
    public void initListeners() {
        darkorg.betterdurability.common.config.PolicyConfig.bind(
                BetterDurabilityConfig.GAMEPLAY_SPEC, BetterDurabilityForge.MOD_EVENT_BUS);
    }
}
