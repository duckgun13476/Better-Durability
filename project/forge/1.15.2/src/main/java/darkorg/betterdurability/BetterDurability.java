package darkorg.betterdurability;

import net.minecraftforge.fml.common.Mod;

@Mod(BetterDurability.MOD_ID)
public class BetterDurability {
    public static final String MOD_ID = "betterdurability";
    public BetterDurability() {
        net.minecraftforge.common.ForgeConfigSpec.Builder builder = new net.minecraftforge.common.ForgeConfigSpec.Builder();
        builder.push("gameplay").define("enabled", true);
        builder.define("blacklist", darkorg.betterdurability.config.LegacyBlacklist.DEFAULT_IDS);
        builder.pop();
        darkorg.betterdurability.util.DeployerPolicy.configure(builder);
        net.minecraftforge.common.ForgeConfigSpec spec = builder.build();
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(
                net.minecraftforge.fml.config.ModConfig.Type.SERVER, spec);
        darkorg.betterdurability.config.PolicyConfig.bind(spec,
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
    }
}
