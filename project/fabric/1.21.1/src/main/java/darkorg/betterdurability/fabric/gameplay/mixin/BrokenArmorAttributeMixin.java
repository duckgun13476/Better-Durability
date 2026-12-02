package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.gameplay.BrokenItems;
import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.Set;

/** Recomputes attributes without modifiers from broken equipment already worn. */
@Mixin(LivingEntity.class)
public abstract class BrokenArmorAttributeMixin {
    @Shadow public abstract ItemStack getItemBySlot(EquipmentSlot slot);
    @Shadow public abstract net.minecraft.world.entity.ai.attributes.AttributeMap getAttributes();

    @Inject(method = "getAttributeValue(Lnet/minecraft/core/Holder;)D", at = @At("TAIL"), cancellable = true)
    private void betterdurability$excludeBrokenEquipment(Holder<Attribute> attribute,
                                                         CallbackInfoReturnable<Double> cir) {
        // Vanilla reads attributes during construction, before the equipment field is assigned.
        if (((LivingEntity)(Object)this).tickCount == 0) return;
        Set<ResourceLocation> excludedModifierIds = null;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = getItemBySlot(slot);
            if (!BrokenItems.isBroken(stack)) continue;
            boolean keepCombatModifiers = BrokenToolPolicy.isBrokenTool(stack);
            ItemAttributeModifiers modifiers = stack.getOrDefault(
                    DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
            for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
                if (!entry.slot().test(slot) || !entry.attribute().equals(attribute)) continue;
                if (keepCombatModifiers && BrokenItems.isCombatAttribute(attribute)) continue;
                if (excludedModifierIds == null) excludedModifierIds = new HashSet<>();
                excludedModifierIds.add(entry.modifier().id());
            }
        }
        if (excludedModifierIds == null || excludedModifierIds.isEmpty()) return;

        AttributeInstance instance = getAttributes().getInstance(attribute);
        if (instance == null) return;

        double value = instance.getBaseValue();
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (!excludedModifierIds.contains(modifier.id())
                    && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                value += modifier.amount();
            }
        }
        double baseValue = value;
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (!excludedModifierIds.contains(modifier.id())
                    && modifier.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_BASE) {
                value += baseValue * modifier.amount();
            }
        }
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (!excludedModifierIds.contains(modifier.id())
                    && modifier.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) {
                value *= 1.0D + modifier.amount();
            }
        }
        cir.setReturnValue(attribute.value().sanitizeValue(value));
    }
}
