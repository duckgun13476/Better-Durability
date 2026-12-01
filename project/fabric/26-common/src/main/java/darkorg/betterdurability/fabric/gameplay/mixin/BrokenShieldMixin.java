package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.gameplay.BrokenItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class BrokenShieldMixin {
    @Inject(method = "getItemBlockingWith()Lnet/minecraft/world/item/ItemStack;", at = @At("RETURN"), cancellable = true)
    private void betterdurability$disableBrokenShield(CallbackInfoReturnable<ItemStack> result) {
        ItemStack shield = result.getReturnValue();
        if (shield != null && BrokenItems.isBroken(shield)) {
            result.setReturnValue(null);
        }
    }
}
