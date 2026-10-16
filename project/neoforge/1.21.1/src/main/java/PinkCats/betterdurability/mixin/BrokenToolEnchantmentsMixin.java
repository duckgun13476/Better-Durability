package PinkCats.betterdurability.mixin;

import PinkCats.betterdurability.durability.BrokenToolPolicy;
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
    private static void betterdurability$disableLevel(net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> enchantment, ItemStack stack,
                                                     CallbackInfoReturnable<Integer> cir) {
        if (BrokenToolPolicy.isBrokenTool(stack)) cir.setReturnValue(0);
    }

    @Inject(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentVisitor;)V",
            at = @At("HEAD"), cancellable = true)
    private static void betterdurability$disableEffects(ItemStack stack, @Coerce Object visitor, CallbackInfo ci) {
        if (BrokenToolPolicy.isBrokenTool(stack)) ci.cancel();
    }

    @Inject(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V",
            at = @At("HEAD"), cancellable = true)
    private static void betterdurability$disableEquippedEffects(ItemStack stack,
            net.minecraft.world.entity.EquipmentSlot slot, net.minecraft.world.entity.LivingEntity entity,
            @Coerce Object visitor, CallbackInfo ci) {
        if (BrokenToolPolicy.isBrokenTool(stack)) ci.cancel();
    }

}

