package darkorg.betterdurability.fabric.gameplay;

import darkorg.betterdurability.fabric.config.PolicyConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.ItemStack;

/** Create Deployer-only policy for configured consumable tools. */
public final class DeployerToolPolicy {
    private DeployerToolPolicy() {}

    public static boolean destroysWhenBroken(ItemStack stack) {
        return !(PolicyConfig.protectEnchantedItems() && stack.isEnchanted())
                && PolicyConfig.isDeployerConsumable(stack.getItem());
    }

    public static boolean shouldShowConsumableWarning(ItemStack stack) {
        return FabricLoader.getInstance().isModLoaded("create") && destroysWhenBroken(stack);
    }
}
