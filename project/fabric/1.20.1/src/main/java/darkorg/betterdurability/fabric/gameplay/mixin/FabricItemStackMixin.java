package darkorg.betterdurability.fabric.gameplay.mixin;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import darkorg.betterdurability.common.api.UnbreakableItemStack;
import darkorg.betterdurability.fabric.config.PolicyConfig;
import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import darkorg.betterdurability.fabric.gameplay.ModItemStack;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

@Mixin(ItemStack.class)
public abstract class FabricItemStackMixin implements UnbreakableItemStack {
    @Override
    public boolean betterDurability$isBroken() {
        ItemStack stack = (ItemStack) (Object) this;
        return stack.isDamageableItem() && stack.isDamaged()
                && stack.getDamageValue() + 1 >= stack.getMaxDamage();
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void betterdurability$stopDamageAfterBroken(int amount, RandomSource random, ServerPlayer player,
                                                         CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (PolicyConfig.isBlacklisted(stack.getItem())) {
            return;
        }
        if (betterDurability$isBroken()) {
            cir.setReturnValue(false);
        }
    }

    @Redirect(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getMaxDamage()I"))
    private int betterdurability$breakAtLastPoint(ItemStack stack) {
        ItemStack self = (ItemStack) (Object) this;
        return PolicyConfig.isBlacklisted(self.getItem()) ? stack.getMaxDamage() : stack.getMaxDamage() - 1;
    }

    @Redirect(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;setDamageValue(I)V"))
    private void betterdurability$clampDamage(ItemStack stack, int amount) {
        ItemStack self = (ItemStack) (Object) this;
        int maximum = PolicyConfig.isBlacklisted(self.getItem()) ? stack.getMaxDamage() : stack.getMaxDamage() - 1;
        stack.setDamageValue(Math.min(maximum, amount));
    }

    @Redirect(method = "hurtAndBreak", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private void betterdurability$keepBrokenStack(ItemStack stack, int amount) {
        if (PolicyConfig.isBlacklisted(stack.getItem())) {
            stack.shrink(amount);
        }
    }

    @Redirect(method = "hurtAndBreak", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;setDamageValue(I)V"))
    private void betterdurability$doNotRepairOnBreak(ItemStack stack, int amount) {
        if (PolicyConfig.isBlacklisted(stack.getItem())) {
            stack.setDamageValue(amount);
        }
    }

    @Inject(method = "getHoverName", at = @At("RETURN"), cancellable = true)
    private void betterdurability$brokenName(CallbackInfoReturnable<Component> cir) {
        if (ModItemStack.isBroken((ItemStack) (Object) this)) {
            cir.setReturnValue(cir.getReturnValue().copy()
                    .append(Component.literal(" "))
                    .append(Component.translatable("tooltip.betterdurability.broken_suffix").withStyle(ChatFormatting.RED)));
        }
    }

    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void betterdurability$brokenMiningSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        if (ModItemStack.isBroken((ItemStack) (Object) this) && !BrokenToolPolicy.isBrokenTool((ItemStack) (Object) this)) {
            cir.setReturnValue((float) PolicyConfig.get("gameplay.defaultItemBrokenDestroySpeed", 1.0));
        }
    }

    @Inject(method = "isCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
    private void betterdurability$brokenHarvest(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (ModItemStack.isBroken((ItemStack) (Object) this) && !BrokenToolPolicy.isBrokenTool((ItemStack) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getAttributeModifiers", at = @At("RETURN"), cancellable = true)
    private void betterdurability$brokenAttributes(EquipmentSlot slot,
                                                   CallbackInfoReturnable<Multimap<Attribute, AttributeModifier>> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (!ModItemStack.isBroken(stack)) {
            return;
        }
        if (!BrokenToolPolicy.isBrokenTool(stack)) {
            cir.setReturnValue(ImmutableMultimap.of());
            return;
        }
        cir.setReturnValue(com.google.common.collect.Multimaps.filterKeys(cir.getReturnValue(), attribute ->
                attribute == net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE
                        || attribute == net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED));
    }
}
