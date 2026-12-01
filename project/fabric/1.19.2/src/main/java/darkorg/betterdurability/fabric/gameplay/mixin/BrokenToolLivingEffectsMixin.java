package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.gameplay.ModItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.nbt.Tag;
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

    // getArmorValue() already floors getAttributeValue(ARMOR). Adjust the attribute
    // once, and only while a broken piece still has an installed equipment modifier.
    @Inject(method = "getAttributeValue(Lnet/minecraft/world/entity/ai/attributes/Attribute;)D",
            at = @At("RETURN"), cancellable = true)
    private void betterdurability$excludeStaleArmor(Attribute attribute, CallbackInfoReturnable<Double> cir) {
        if (attribute != Attributes.ARMOR && attribute != Attributes.ARMOR_TOUGHNESS) return;
        AttributeInstance installed = ((LivingEntity) (Object) this).getAttribute(attribute);
        if (installed == null) return;
        AttributeInstance withoutBroken = null;
        for (EquipmentSlot slot : BETTER_DURABILITY$ARMOR_SLOTS) {
            ItemStack worn = getItemBySlot(slot);
            if (!(worn.getItem() instanceof ArmorItem armor) || !ModItemStack.isBroken(worn)) continue;
            java.util.Collection<AttributeModifier> declared;
            if (worn.hasTag() && worn.getTag().contains("AttributeModifiers", Tag.TAG_LIST)) {
                // Ask the original stack API for its custom UUIDs without the broken-item filter.
                ItemStack intact = worn.copy();
                intact.setDamageValue(0);
                declared = intact.getAttributeModifiers(slot).get(attribute);
            } else {
                declared = armor.getDefaultAttributeModifiers(slot).get(attribute);
            }
            for (AttributeModifier modifier : declared) {
                if (installed.getModifier(modifier.getId()) == null) continue;
                if (withoutBroken == null) {
                    withoutBroken = new AttributeInstance(attribute, ignored -> {});
                    withoutBroken.replaceFrom(installed);
                }
                withoutBroken.removeModifier(modifier.getId());
            }
        }
        if (withoutBroken != null) {
            double staleContribution = installed.getValue() - withoutBroken.getValue();
            cir.setReturnValue(Math.max(0.0D, cir.getReturnValue() - staleContribution));
        }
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
