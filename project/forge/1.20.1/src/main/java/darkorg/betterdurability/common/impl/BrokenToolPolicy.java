package darkorg.betterdurability.common.impl;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ShieldItem;

/** Broken hand-held items keep emergency mining/melee use; armor and shields do not. */
public final class BrokenToolPolicy {
    private BrokenToolPolicy() {}
    public static boolean isBrokenTool(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof ArmorItem || stack.getItem() instanceof ShieldItem) return false;
        return ModItemStack.isBroken(stack)
                && !darkorg.betterdurability.common.config.BetterDurabilityConfig.isBlacklisted(stack.getItem());
    }
    public static float baseMiningSpeed(ItemStack stack, net.minecraft.world.level.block.state.BlockState state) {
        ItemStack plain = stack.copy();
        if (plain.hasTag()) plain.getTag().remove("Enchantments");
        return stack.getItem().getDestroySpeed(plain, state);
    }
}
