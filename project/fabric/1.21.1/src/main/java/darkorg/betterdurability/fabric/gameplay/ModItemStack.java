package darkorg.betterdurability.fabric.gameplay;

import net.minecraft.world.item.ItemStack;

public final class ModItemStack {
    private ModItemStack() {}
    public static boolean isBroken(ItemStack stack) { return BrokenItems.isBroken(stack); }
}
