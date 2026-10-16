package darkorg.betterdurability.util;

import net.minecraft.item.ItemStack;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ShieldItem;

/** Broken hand-held items keep emergency mining/melee use; armor and shields do not. */
public final class BrokenToolPolicy {
    private BrokenToolPolicy() {}
    public static boolean isBrokenTool(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof ArmorItem || stack.getItem() instanceof ShieldItem) return false;
        return StackUtil.isBroken(stack);
    }
    public static float baseMiningSpeed(ItemStack stack, net.minecraft.block.BlockState state) {
        ItemStack plain = stack.copy();
        if (plain.hasTag()) plain.getTag().remove("Enchantments");
        return stack.getItem().getDestroySpeed(plain, state);
    }
}
