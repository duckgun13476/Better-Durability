package darkorg.betterdurability.fabric.gameplay;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.state.BlockState;

/** Broken tools retain limited emergency mining and melee use. */
public final class BrokenToolPolicy {
    private BrokenToolPolicy() {}

    public static boolean isBrokenTool(ItemStack stack) {
        return BrokenItems.isBroken(stack) && BrokenItems.isTool(stack);
    }

    public static float baseMiningSpeed(ItemStack stack, BlockState state) {
        ItemStack unenchanted = stack.copy();
        unenchanted.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        return stack.getItem().getDestroySpeed(unenchanted, state);
    }

    public static float stonePickaxeSpeed(BlockState state) {
        ItemStack stonePickaxe = new ItemStack(Items.STONE_PICKAXE);
        return Items.STONE_PICKAXE.getDestroySpeed(stonePickaxe, state);
    }
}
