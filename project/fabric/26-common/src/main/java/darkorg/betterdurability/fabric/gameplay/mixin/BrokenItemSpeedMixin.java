package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.config.PolicyConfig;
import darkorg.betterdurability.fabric.gameplay.BrokenItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class BrokenItemSpeedMixin {
    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void betterdurability$defaultBrokenSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (BrokenItems.isBroken(stack) && !BrokenItems.isTool(stack)) {
            cir.setReturnValue((float) PolicyConfig.get("gameplay.defaultItemBrokenDestroySpeed", 1.0));
        }
    }

    @Inject(method = "isCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
    private void betterdurability$disableNonToolHarvest(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (BrokenItems.isBroken(stack) && !BrokenItems.isTool(stack)) {
            cir.setReturnValue(false);
        }
    }
}
