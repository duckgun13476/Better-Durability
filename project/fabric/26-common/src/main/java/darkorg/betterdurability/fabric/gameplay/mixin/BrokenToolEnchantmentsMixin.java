package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.gameplay.BrokenItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(EnchantmentHelper.class)
public abstract class BrokenToolEnchantmentsMixin {
    @Inject(method = "stopLocationBasedEffects(Lnet/minecraft/world/entity/LivingEntity;)V", at = @At("HEAD"))
    private static void betterdurability$stopBrokenEquipmentEffects(LivingEntity entity, CallbackInfo ci) {
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (BrokenItems.isBroken(stack)) betterdurability$stopBrokenStackEffects(stack, entity, slot);
        }
    }

    @Inject(method = "stopLocationBasedEffects(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V",
            at = @At("HEAD"), cancellable = true)
    private static void betterdurability$stopBrokenItemEffects(ItemStack stack, LivingEntity entity,
                                                                EquipmentSlot slot, CallbackInfo ci) {
        if (!BrokenItems.isBroken(stack)) return;
        betterdurability$stopBrokenStackEffects(stack, entity, slot);
        ci.cancel();
    }

    private static void betterdurability$stopBrokenStackEffects(ItemStack stack, LivingEntity entity,
                                                                  EquipmentSlot slot) {
        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        EnchantedItemInUse itemInUse = new EnchantedItemInUse(stack, slot, entity);
        for (var entry : enchantments.entrySet()) {
            Holder<Enchantment> holder = entry.getKey();
            Enchantment enchantment = holder.value();
            if (enchantment.matchingSlot(slot)) {
                enchantment.stopLocationBasedEffects(entry.getIntValue(), itemInUse, entity);
            }
        }
    }

    @Inject(method = "getItemEnchantmentLevel", at = @At("HEAD"), cancellable = true)
    private static void betterdurability$disableBrokenItemLevel(Holder<Enchantment> enchantment,
                                                                 ItemInstance item,
                                                                 CallbackInfoReturnable<Integer> cir) {
        if (item instanceof ItemStack stack && BrokenItems.isBroken(stack)) cir.setReturnValue(0);
    }

    @Inject(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentVisitor;)V",
            at = @At("HEAD"), cancellable = true)
    private static void betterdurability$disableBrokenItemEffects(ItemStack stack, @Coerce Object visitor,
                                                                   CallbackInfo ci) {
        if (BrokenItems.isBroken(stack)) ci.cancel();
    }

    @Inject(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V",
            at = @At("HEAD"), cancellable = true)
    private static void betterdurability$disableBrokenEquippedEffects(ItemStack stack, EquipmentSlot slot,
                                                                        LivingEntity entity, @Coerce Object visitor,
                                                                        CallbackInfo ci) {
        if (BrokenItems.isBroken(stack)) ci.cancel();
    }

    @ModifyVariable(method = "getRandomItemWith(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)Ljava/util/Optional;",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static Predicate<ItemStack> betterdurability$excludeBrokenItemsFromEnchantmentEffects(
            Predicate<ItemStack> original) {
        return stack -> !BrokenItems.isBroken(stack) && original.test(stack);
    }
}
