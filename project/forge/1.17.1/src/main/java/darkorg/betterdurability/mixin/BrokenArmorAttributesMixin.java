package darkorg.betterdurability.mixin;

import darkorg.betterdurability.util.StackUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class BrokenArmorAttributesMixin {
    @Shadow public abstract ItemStack getItemBySlot(EquipmentSlot slot);
    @Shadow public abstract AttributeMap getAttributes();

    // Damage can change on the equipped stack before vanilla refreshes its cached modifiers.
    @Inject(method = "getAttributeValue", at = @At("RETURN"), cancellable = true)
    private void betterdurability$excludeStaleArmor(Attribute attr, CallbackInfoReturnable<Double> result) {
        if ((attr != Attributes.ARMOR && attr != Attributes.ARMOR_TOUGHNESS)
                || ((LivingEntity)(Object)this).tickCount == 0) return;
        AttributeInstance actual = getAttributes().getInstance(attr);
        if (actual == null) return;
        AttributeInstance filtered = null;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.ARMOR) continue;
            ItemStack stack = getItemBySlot(slot);
            if (!(stack.getItem() instanceof ArmorItem) || !StackUtil.isBroken(stack)) continue;
            ItemStack usable = stack.copy();
            usable.setDamageValue(0);
            for (AttributeModifier modifier : usable.getAttributeModifiers(slot).get(attr)) {
                if (actual.getModifier(modifier.getId()) == null) continue;
                if (filtered == null) {
                    filtered = new AttributeInstance(attr, ignored -> {});
                    filtered.replaceFrom(actual);
                }
                filtered.removeModifier(modifier.getId());
            }
        }
        if (filtered != null) result.setReturnValue(filtered.getValue());
    }
}
