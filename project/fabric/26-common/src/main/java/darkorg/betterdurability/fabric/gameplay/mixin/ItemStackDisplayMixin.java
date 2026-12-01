package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.gameplay.BrokenItems;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
abstract class ItemStackDisplayMixin {
    @Inject(method = "getHoverName", at = @At("RETURN"), cancellable = true)
    private void betterdurability$appendBrokenSuffix(CallbackInfoReturnable<Component> result) {
        if (BrokenItems.isBroken((ItemStack) (Object) this)) {
            result.setReturnValue(result.getReturnValue().copy().append(" ").append(
                    Component.translatable("tooltip.betterdurability.broken_suffix").withStyle(ChatFormatting.RED)));
        }
    }

    // Decorate only lines emitted by vanilla's visible enchantment component. Custom lore
    // with identical text is left alone, and hidden enchantments remain hidden.
    @ModifyVariable(method = "addToTooltip(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/item/component/TooltipDisplay;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V",
            at = @At("HEAD"), argsOnly = true)
    private Consumer<Component> betterdurability$markInactiveEnchantments(Consumer<Component> original,
            DataComponentType<?> component, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> output, TooltipFlag flag) {
        if (component != DataComponents.ENCHANTMENTS || !BrokenItems.isBroken((ItemStack) (Object) this)) {
            return original;
        }
        return line -> original.accept(line.copy().withStyle(ChatFormatting.RED));
    }

    @Inject(method = "addDetailsToTooltip", at = @At("TAIL"))
    private void betterdurability$showDurability(Item.TooltipContext context, TooltipDisplay display,
            Player player, TooltipFlag flag, Consumer<Component> lines, CallbackInfo ci) {
        ItemStack stack = (ItemStack) (Object) this;
        if (!flag.isAdvanced() && !display.hideTooltip() && display.shows(DataComponents.DAMAGE)
                && stack.isDamageableItem()) {
            lines.accept(Component.translatable("item.durability",
                    stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage()));
        }
    }
}
