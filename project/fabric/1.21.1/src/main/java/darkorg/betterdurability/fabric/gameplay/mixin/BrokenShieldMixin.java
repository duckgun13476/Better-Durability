package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.gameplay.BrokenItems;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class BrokenShieldMixin {
    @Inject(method = "isBlocking", at = @At("RETURN"), cancellable = true)
    private void betterdurability$disableBrokenShield(CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValue() && BrokenItems.isBroken(((LivingEntity)(Object)this).getUseItem()))
            result.setReturnValue(false);
    }
}
