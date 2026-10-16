package PinkCats.betterdurability.durability;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ShieldItem;

/** Broken hand-held items keep emergency mining/melee use; armor and shields do not. */
public final class BrokenToolPolicy {
    private BrokenToolPolicy() {}
    public static boolean isBrokenTool(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof ArmorItem || stack.getItem() instanceof ShieldItem) return false;
        PinkCats.betterdurability.util.VanillaDamageableType type =
                PinkCats.betterdurability.util.VanillaDamageableType.getTypeByItem(stack.getItem());
        return (type != null && type.isItemBroken(stack)
                && !DurabilityPolicy.isBlacklisted(stack.getItem(), type))
                || PinkCats.betterdurability.util.VanillaDamageableType.isWhitelistedItemKnownBroken(stack);
    }
    public static float baseMiningSpeed(ItemStack stack, net.minecraft.world.level.block.state.BlockState state) {
        ItemStack plain = stack.copy();
        plain.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        return stack.getItem().getDestroySpeed(plain, state);
    }
}
