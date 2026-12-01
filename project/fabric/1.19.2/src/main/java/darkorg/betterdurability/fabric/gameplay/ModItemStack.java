package darkorg.betterdurability.fabric.gameplay;

import darkorg.betterdurability.fabric.config.PolicyConfig;
import darkorg.betterdurability.util.StackUtil;
import net.minecraft.world.item.ItemStack;

/** Fabric-facing access to the Forge 1.19.2 broken-state thresholds. */
public final class ModItemStack {
    private ModItemStack() {}

    public static boolean isBroken(ItemStack stack) {
        return !stack.isEmpty()
                && !PolicyConfig.isBlacklisted(stack.getItem())
                && StackUtil.isBroken(stack);
    }
}
