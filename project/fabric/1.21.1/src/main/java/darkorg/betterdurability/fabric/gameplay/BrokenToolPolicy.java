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
        return ModItemStack.isBroken(stack) && !PolicyConfig.isBlacklisted(stack);
    }

    public static float baseMiningSpeed(ItemStack stack, BlockState state) {
        ItemStack unenchanted = stack.copy();
        unenchanted.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        return stack.getItem().getDestroySpeed(unenchanted, state);
    }
}
