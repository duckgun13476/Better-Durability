package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.gameplay.BrokenItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


/** Stops repeat wear after breakage and prevents the vanilla break/shrink path. */
@Mixin(ItemStack.class)
public abstract class BrokenItemDurabilityMixin {
    @Inject(method = "processDurabilityChange", at = @At("HEAD"), cancellable = true)
    private void betterdurability$stopWearAfterBroken(int amount, ServerLevel level, ServerPlayer player,
                                                       CallbackInfoReturnable<Integer> cir) {
        if (amount > 0 && BrokenItems.isBroken((ItemStack) (Object) this)) {
            cir.setReturnValue(0);
        }
    }

    @ModifyVariable(method = "applyDamage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int betterdurability$preserveAtBreakThreshold(int newDamage) {
        ItemStack stack = (ItemStack) (Object) this;
        if (newDamage < stack.getMaxDamage()) return newDamage;
        int protectValue = BrokenItems.getProtectValue(stack);
        if (protectValue == 0) return newDamage;
        return stack.getMaxDamage() - protectValue;
    }
}
