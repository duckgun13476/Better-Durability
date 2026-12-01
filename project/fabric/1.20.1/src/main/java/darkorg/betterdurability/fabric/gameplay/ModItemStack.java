package darkorg.betterdurability.fabric.gameplay;

import darkorg.betterdurability.common.api.UnbreakableItemStack;
import darkorg.betterdurability.fabric.config.PolicyConfig;
import net.minecraft.world.item.ItemStack;

public final class ModItemStack {
    private ModItemStack() {}

    public static boolean isBroken(ItemStack stack) {
        return !stack.isEmpty()
                && !PolicyConfig.isBlacklisted(stack.getItem())
                && stack.isDamaged()
                && (Object) stack instanceof UnbreakableItemStack broken
                && broken.betterDurability$isBroken();
    }
}
