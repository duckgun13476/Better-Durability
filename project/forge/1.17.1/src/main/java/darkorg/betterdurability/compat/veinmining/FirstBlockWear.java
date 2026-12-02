package darkorg.betterdurability.compat.veinmining;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;

/** Per-game-mode rendezvous for Vein Mining 0.14's pre-wear callback. */
public interface FirstBlockWear {
    boolean betterdurability$afterWear(BlockPos origin, ItemStack held, Runnable chain);
}
