package darkorg.betterdurability.common.mixin;

import darkorg.betterdurability.common.impl.BrokenToolPolicy;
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
public abstract class BrokenToolEnchantmentsMixin {
    @Inject(method = "getItemEnchantmentLevel", at = @At("HEAD"), cancellable = true)
    private static void betterdurability$disableLevel(Enchantment enchantment, ItemStack stack,
                                                     CallbackInfoReturnable<Integer> cir) {
        if (BrokenToolPolicy.isBrokenTool(stack)) cir.setReturnValue(0);
    }

    @Inject(method = "runIterationOnItem",
            at = @At("HEAD"), cancellable = true)
    private static void betterdurability$disableEffects(@Coerce Object visitor, ItemStack stack, CallbackInfo ci) {
        if (BrokenToolPolicy.isBrokenTool(stack)) ci.cancel();
    }

}

