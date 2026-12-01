package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.gameplay.BrokenItems;
import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.apache.commons.lang3.function.TriConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;


/** Broken items lose modifiers; emergency tools keep only attack damage and speed. */
@Mixin(ItemStack.class)
public abstract class BrokenItemAttributeMixin {
    @ModifyVariable(method = "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlotGroup;Lorg/apache/commons/lang3/function/TriConsumer;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private TriConsumer<Holder<Attribute>, AttributeModifier, ItemAttributeModifiers.Display>
    betterdurability$filterGroupedAttributes(
            TriConsumer<Holder<Attribute>, AttributeModifier, ItemAttributeModifiers.Display> original) {
        ItemStack stack = (ItemStack) (Object) this;
        if (!BrokenItems.isBroken(stack)) return original;
        if (!BrokenToolPolicy.isBrokenTool(stack)) return (attribute, modifier, display) -> {};
        return (attribute, modifier, display) -> {
            if (BrokenItems.isCombatAttribute(attribute)) original.accept(attribute, modifier, display);
        };
    }

}
