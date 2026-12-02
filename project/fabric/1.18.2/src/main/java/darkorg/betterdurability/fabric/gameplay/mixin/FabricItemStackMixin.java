package darkorg.betterdurability.fabric.gameplay.mixin;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import darkorg.betterdurability.fabric.config.PolicyConfig;
import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import darkorg.betterdurability.fabric.gameplay.ModItemStack;
import darkorg.betterdurability.util.StackUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import java.util.Random;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class FabricItemStackMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void betterdurability$preserveBrokenThreshold(int damage, Random random, ServerPlayer player,
                                                           CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (PolicyConfig.isBlacklisted(stack.getItem()) || !StackUtil.wouldBreak(stack, damage)) {
            return;
        }
        stack.setDamageValue(Math.max(0, stack.getMaxDamage() - StackUtil.getBrokenThreshold(stack)));
        cir.setReturnValue(false);
    }

    @Inject(method = "getHoverName", at = @At("RETURN"), cancellable = true)
    private void betterdurability$brokenName(CallbackInfoReturnable<Component> cir) {
        if (ModItemStack.isBroken((ItemStack) (Object) this)) {
            cir.setReturnValue(cir.getReturnValue().copy()
                    .append(new net.minecraft.network.chat.TextComponent(" "))
                    .append(new net.minecraft.network.chat.TranslatableComponent("tooltip.betterdurability.broken_suffix")
                            .withStyle(ChatFormatting.RED)));
        }
    }

    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void betterdurability$brokenMiningSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (ModItemStack.isBroken(stack) && !BrokenToolPolicy.isBrokenTool(stack)) {
            cir.setReturnValue((float) PolicyConfig.get("gameplay.defaultItemBrokenDestroySpeed", 1.0));
        }
    }

    @Inject(method = "isCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
    private void betterdurability$brokenHarvest(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (ModItemStack.isBroken(stack) && !BrokenToolPolicy.isBrokenTool(stack)) {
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
                attribute == Attributes.ATTACK_DAMAGE || attribute == Attributes.ATTACK_SPEED));
    }
}
