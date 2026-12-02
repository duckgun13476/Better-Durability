package darkorg.betterdurability.mixin;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import darkorg.betterdurability.util.StackUtil;
import darkorg.betterdurability.util.DeployerToolPolicy;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import java.util.Random;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class MixinItemStack {
    @org.spongepowered.asm.mixin.injection.Redirect(method = "getTooltipLines", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;appendEnchantmentNames(Ljava/util/List;Lnet/minecraft/nbt/ListTag;)V"))
    private void betterDurability$styleVisibleEnchantments(java.util.List<Component> lines, net.minecraft.nbt.ListTag tags) {
        int first = lines.size();
        ItemStack.appendEnchantmentNames(lines, tags);
        if (StackUtil.isBroken((ItemStack)(Object)this)) {
            for (int i = first; i < lines.size(); i++) lines.set(i, lines.get(i).copy().withStyle(ChatFormatting.RED));
        }
    }
    @Inject(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;setDamageValue(I)V"), cancellable = true)
    private void betterDurability$preserveBrokenItem(int damage, Random random, ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        // Here vanilla has already discounted Unbreaking rolls from the damage argument.
        if (damage > 0 && StackUtil.wouldBreak(stack, damage)) {
            if (DeployerToolPolicy.isDeployer(player)) {
                if (DeployerToolPolicy.destroysWhenBroken(stack)) {
                    // Let vanilla complete the normal break, which removes the
                    // tool from the Deployer's held-item inventory.
                    return;
                }
                // Preserve Better Durability's normal broken state. Create sees
                // the damaged tool and stops instead of silently repairing it.
            }
            stack.setDamageValue(stack.getMaxDamage() - StackUtil.getBrokenThreshold(stack));
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getHoverName", at = @At("RETURN"), cancellable = true)
    private void betterDurability$appendBrokenSuffix(CallbackInfoReturnable<Component> cir) {
        if (StackUtil.isBroken((ItemStack) (Object) this)) {
            cir.setReturnValue(cir.getReturnValue().copy()
                    .append(new net.minecraft.network.chat.TextComponent(" "))
                    .append(new net.minecraft.network.chat.TranslatableComponent("tooltip.betterdurability.broken_suffix").withStyle(ChatFormatting.RED)));
        }
    }

    @Inject(method = "getAttributeModifiers", at = @At("RETURN"), cancellable = true)
    private void betterDurability$discardBrokenAttributes(EquipmentSlot slot, CallbackInfoReturnable<Multimap<Attribute, AttributeModifier>> cir) {
        if (StackUtil.isBroken((ItemStack) (Object) this)) {
            cir.setReturnValue(darkorg.betterdurability.util.BrokenToolPolicy.isBrokenTool((ItemStack) (Object) this)
                    ? com.google.common.collect.ImmutableMultimap.copyOf(
                        com.google.common.collect.Multimaps.filterKeys(cir.getReturnValue(),
                            attribute -> attribute == net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE
                                || attribute == net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED))
                    : ImmutableMultimap.of());
        }
    }
}
