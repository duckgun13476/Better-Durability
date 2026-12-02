package darkorg.betterdurability.mixin;

import darkorg.betterdurability.util.StackUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class BrokenShieldMixin {
    @Shadow public abstract ItemStack getUseItem();

    @Inject(method = "isBlocking", at = @At("RETURN"), cancellable = true)
    private void betterdurability$disableBrokenBlock(CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && StackUtil.isBroken(getUseItem())) result.setReturnValue(false);
    }
}
