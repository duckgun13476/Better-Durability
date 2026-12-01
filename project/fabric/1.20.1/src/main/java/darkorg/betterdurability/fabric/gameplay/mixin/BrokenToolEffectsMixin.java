package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentHelper.class)
public abstract class BrokenToolEffectsMixin {
    @Inject(method = "getItemEnchantmentLevel", at = @At("HEAD"), cancellable = true)
    private static void betterdurability$disableEnchantmentLevel(Enchantment enchantment, ItemStack stack,
                                                                  CallbackInfoReturnable<Integer> cir) {
        if (BrokenToolPolicy.isBrokenTool(stack)) {
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "runIterationOnItem", at = @At("HEAD"), cancellable = true)
    private static void betterdurability$disableEnchantmentEffects(@Coerce Object visitor, ItemStack stack,
                                                                   CallbackInfo ci) {
        if (BrokenToolPolicy.isBrokenTool(stack)) {
            ci.cancel();
        }
    }
}
