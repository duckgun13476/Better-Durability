package darkorg.betterdurability.util;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;
import betterdurability.shared.DeployerToolRules;

import java.util.List;

/**
 * Deployer-only durability policy. Create remains an optional dependency and
 * is recognized through its fake-player class name.
 */
public final class DeployerToolPolicy {
    private static final List<String> DEFAULT_CONSUMABLE_ITEM_IDS = DeployerToolRules.DEFAULT_CONSUMABLE_ITEM_IDS;
    private static final String MODERN_DEPLOYER_FAKE_PLAYER =
            "com.simibubi.create.content.kinetics.deployer.DeployerFakePlayer";
    private static final String LEGACY_DEPLOYER_FAKE_PLAYER =
            "com.simibubi.create.content.contraptions.components.deployer.DeployerFakePlayer";
    public static final ForgeConfigSpec SERVER_CONFIG;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> CONSUMABLE_ITEM_IDS;
    private static final ForgeConfigSpec.BooleanValue PROTECT_ENCHANTED_ITEMS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("Create Deployer settings").push("deployer");
        CONSUMABLE_ITEM_IDS = builder
                .comment("Tools that disappear when a Create Deployer exhausts them.")
                .comment("All other Deployer tools remain broken and stop the machine. Use fully qualified item IDs.")
                .defineList("consumableItemIds", defaultConsumableItemIds(), value -> value instanceof String);
        PROTECT_ENCHANTED_ITEMS = builder
                .comment("Protect enchanted tools even when they are listed as Deployer consumables.")
                .comment("Protected enchanted tools remain broken and stop the machine.")
                .define("protectEnchantedItems", true);
        builder.pop();
        builder.push("gameplay").define("blacklist", darkorg.betterdurability.config.PolicyConfig.DEFAULT_BLACKLIST);
        builder.pop();
        SERVER_CONFIG = builder.build();
    }

    private DeployerToolPolicy() {
    }

    public static boolean isDeployer(LivingEntity entity) {
        if (entity == null) {
            return false;
        }

        String className = entity.getClass().getName();
        return MODERN_DEPLOYER_FAKE_PLAYER.equals(className) || LEGACY_DEPLOYER_FAKE_PLAYER.equals(className);
    }

    public static boolean destroysWhenBroken(ItemStack stack) {
        if (DeployerToolRules.protectsEnchantedItem(
                darkorg.betterdurability.config.PolicyConfig.get("deployer.protectEnchantedItems", true), stack::isEnchanted)) {
            return false;
        }

        Item item = stack.getItem();
        List<? extends String> configuredIds = darkorg.betterdurability.config.PolicyConfig.get("deployer.consumableItemIds", DEFAULT_CONSUMABLE_ITEM_IDS);
        return DeployerToolRules.isConsumable(configuredIds, item.getRegistryName().toString());
    }

    public static boolean shouldShowConsumableWarning(ItemStack stack) {
        return ModList.get().isLoaded("create") && destroysWhenBroken(stack);
    }

    private static List<String> defaultConsumableItemIds() {
        return DEFAULT_CONSUMABLE_ITEM_IDS;
    }
}
