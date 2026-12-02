package darkorg.betterdurability.mixin;

import darkorg.betterdurability.util.BrokenToolPolicy;
import darkorg.betterdurability.util.StackUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.text.TextFormatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Random;

@Mixin(ItemStack.class)
public abstract class BrokenToolStackMixin {
    @org.spongepowered.asm.mixin.injection.Redirect(method = "getTooltip", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;addEnchantmentTooltips(Ljava/util/List;Lnet/minecraft/nbt/ListNBT;)V"))
    private void betterdurability$styleVisibleEnchantments(java.util.List<ITextComponent> lines, net.minecraft.nbt.ListNBT tags) {
        int first = lines.size();
        ItemStack.addEnchantmentTooltips(lines, tags);
        if (StackUtil.isBroken((ItemStack)(Object)this)) {
            for (int i = first; i < lines.size(); i++) lines.get(i).applyTextStyle(TextFormatting.RED);
        }
    }

    @Inject(method = "attemptDamageItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;setDamage(I)V"), cancellable = true)
    private void betterdurability$preserveTool(int damage, Random random, ServerPlayerEntity player,
                                               CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        int reserve = StackUtil.getReserve(stack);
        if (damage > 0 && reserve > 0 && stack.getMaxDamage() - stack.getDamage() - damage <= reserve) {
            stack.setDamage(stack.getMaxDamage() - reserve);
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getAttributeModifiers", at = @At("RETURN"), cancellable = true)
    private void betterdurability$filterAttributes(net.minecraft.inventory.EquipmentSlotType slot,
            CallbackInfoReturnable<com.google.common.collect.Multimap<String, net.minecraft.entity.ai.attributes.AttributeModifier>> cir) {
        ItemStack stack = (ItemStack)(Object)this;
        if (!StackUtil.isBroken(stack)) return;
        cir.setReturnValue(BrokenToolPolicy.isBrokenTool(stack)
                ? com.google.common.collect.ImmutableMultimap.copyOf(com.google.common.collect.Multimaps.filterKeys(
                        cir.getReturnValue(), key -> net.minecraft.entity.SharedMonsterAttributes.ATTACK_DAMAGE.getName().equals(key)
                                || net.minecraft.entity.SharedMonsterAttributes.ATTACK_SPEED.getName().equals(key)))
                : com.google.common.collect.ImmutableMultimap.of());
    }

    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void betterdurability$brokenName(CallbackInfoReturnable<ITextComponent> cir) {
        if (StackUtil.isBroken((ItemStack) (Object) this)) {
            cir.setReturnValue(cir.getReturnValue().deepCopy().appendSibling(new StringTextComponent(" "))
                    .appendSibling(new TranslationTextComponent("tooltip.betterdurability.broken_suffix").applyTextStyle(TextFormatting.RED)));
        }
    }
}
