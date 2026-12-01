package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.gameplay.ModItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class BrokenToolLivingEffectsMixin {
    private static final EquipmentSlot[] BETTER_DURABILITY$ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    @Shadow protected ItemStack useItem;
    @Shadow public abstract ItemStack getItemBySlot(EquipmentSlot slot);
    @Shadow public abstract boolean isUsingItem();

    @ModifyVariable(method = "hurt", argsOnly = true,
            at = @At(value = "CONSTANT", args = "floatValue=0.75"))
    private float betterdurability$restoreHelmetDamage(float value) {
        return ModItemStack.isBroken(getItemBySlot(EquipmentSlot.HEAD)) ? value / 0.75F : value;
    }

    @Inject(method = "getAttributeValue(Lnet/minecraft/world/entity/ai/attributes/Attribute;)D", at = @At("TAIL"), cancellable = true)
    private void betterdurability$removeBrokenArmorToughness(Attribute attribute,
                                                              CallbackInfoReturnable<Double> cir) {
        if (attribute != Attributes.ARMOR_TOUGHNESS) return;
        double brokenToughness = 0.0D;
        for (EquipmentSlot slot : BETTER_DURABILITY$ARMOR_SLOTS) {
            ItemStack armor = getItemBySlot(slot);
            if (armor.getItem() instanceof ArmorItem armorItem && ModItemStack.isBroken(armor)) {
                brokenToughness += armorItem.getToughness();
            }
        }
        cir.setReturnValue(Math.max(0.0D, cir.getReturnValue() - brokenToughness));
    }

    @Inject(method = "getArmorValue()I", at = @At("TAIL"), cancellable = true)
    private void betterdurability$removeBrokenArmorDefense(CallbackInfoReturnable<Integer> cir) {
        int brokenDefense = 0;
        for (EquipmentSlot slot : BETTER_DURABILITY$ARMOR_SLOTS) {
            ItemStack armor = getItemBySlot(slot);
            if (armor.getItem() instanceof ArmorItem armorItem && ModItemStack.isBroken(armor)) {
                brokenDefense += armorItem.getDefense();
            }
        }
        cir.setReturnValue(Math.max(0, cir.getReturnValue() - brokenDefense));
    }

    @Inject(method = "isBlocking()Z", at = @At("HEAD"), cancellable = true)
    private void betterdurability$disableBrokenShield(CallbackInfoReturnable<Boolean> cir) {
        if (isUsingItem() && !useItem.isEmpty()
                && useItem.getItem().getUseAnimation(useItem) == UseAnim.BLOCK
                && ModItemStack.isBroken(useItem)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "tryAddSoulSpeed()V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;addTransientModifier(Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;)V"),
            cancellable = true)
    private void betterdurability$disableBrokenSoulSpeed(CallbackInfo ci) {
        if (ModItemStack.isBroken(getItemBySlot(EquipmentSlot.FEET))) ci.cancel();
    }
}
