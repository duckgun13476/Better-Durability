package darkorg.betterdurability.fabric.gameplay;

import darkorg.betterdurability.fabric.config.PolicyConfig;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.block.state.BlockState;

public final class BrokenToolPolicy {
    private BrokenToolPolicy() {}

    public static boolean isBrokenTool(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof ArmorItem || stack.getItem() instanceof ShieldItem) {
            return false;
        }
        return ModItemStack.isBroken(stack) && !PolicyConfig.isBlacklisted(stack.getItem());
    }

    public static float baseMiningSpeed(ItemStack stack, BlockState state) {
        ItemStack unenchanted = stack.copy();
        if (unenchanted.hasTag()) {
            unenchanted.getTag().remove("Enchantments");
        }
        return stack.getItem().getDestroySpeed(unenchanted, state);
    }
}
