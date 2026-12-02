package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.gameplay.BrokenItems;
import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

@Mixin(ItemStack.class)
abstract class FabricItemStackMixin {
    @ModifyVariable(method = "addToTooltip", at = @At("HEAD"), argsOnly = true)
    private Consumer<Component> betterdurability$markInactiveEnchantments(Consumer<Component> original,
            DataComponentType<?> component, Item.TooltipContext context, Consumer<Component> output, TooltipFlag flags) {
        if (component != DataComponents.ENCHANTMENTS || !BrokenItems.isBroken((ItemStack)(Object)this)) return original;
        return line -> original.accept(line.copy().withStyle(ChatFormatting.RED));
    }

    private static final String WEAR = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V";

    @Inject(method = WEAR, at = @At("HEAD"), cancellable = true)
    private void betterdurability$stopWear(int amount, ServerLevel level, ServerPlayer player,
                                          Consumer<Item> onBreak, CallbackInfo ci) {
        if (amount > 0 && BrokenItems.isBroken((ItemStack)(Object)this)) ci.cancel();
    }

    // Vanilla uses this same accumulated damage for setDamageValue AND its destructive branch.
    @ModifyVariable(method = WEAR, at = @At("STORE"), index = 5)
    private int betterdurability$preserve(int damage) {
        ItemStack stack = (ItemStack)(Object)this;
        if (damage < stack.getMaxDamage()) return damage;
        int keep = BrokenItems.getProtectValue(stack);
        return keep > 0 ? stack.getMaxDamage() - keep : damage;
    }

    @Inject(method = "getHoverName", at = @At("RETURN"), cancellable = true)
    private void betterdurability$brokenSuffix(CallbackInfoReturnable<Component> result) {
        if (BrokenItems.isBroken((ItemStack)(Object)this))
            result.setReturnValue(result.getReturnValue().copy().append(" ").append(
                    Component.translatable("tooltip.betterdurability.broken_suffix").withStyle(ChatFormatting.RED)));
    }

    @ModifyVariable(method = {
            "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlotGroup;Ljava/util/function/BiConsumer;)V",
            "forEachModifier(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V"
    }, at = @At("HEAD"), argsOnly = true)
    private BiConsumer<Holder<Attribute>, AttributeModifier> betterdurability$filter(
            BiConsumer<Holder<Attribute>, AttributeModifier> action) {
        ItemStack stack = (ItemStack)(Object)this;
        if (!BrokenItems.isBroken(stack)) return action;
        if (!BrokenToolPolicy.isBrokenTool(stack)) return (attribute, modifier) -> {};
        return (attribute, modifier) -> { if (BrokenItems.isCombatAttribute(attribute)) action.accept(attribute, modifier); };
    }
}
