package darkorg.betterdurability.mixin;

import darkorg.betterdurability.util.DeployerToolPolicy;
import darkorg.betterdurability.util.StackUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;

@Mixin(ItemStack.class)
public abstract class MixinItemStack {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void betterDurability$applyDeployerPolicy(
            int damage,
            Random random,
            ServerPlayer player,
            CallbackInfoReturnable<Boolean> cir
    ) {
        ItemStack held = (ItemStack) (Object) this;
        if (!DeployerToolPolicy.isDeployer(player)) {
            if (darkorg.betterdurability.util.BrokenToolPolicy.isBrokenTool(held)) {
                held.setDamageValue(held.getMaxDamage() - StackUtil.getBrokenThreshold(held));
                cir.setReturnValue(false);
            }
            return;
        }

        ItemStack stack = (ItemStack) (Object) this;
        if (!StackUtil.wouldBreak(stack, damage) || DeployerToolPolicy.destroysWhenBroken(stack)) {
            return;
        }

        stack.setDamageValue(stack.getMaxDamage() - StackUtil.getBrokenThreshold(stack));
        cir.setReturnValue(false);
    }
    @Inject(method = "getHoverName", at = @At("RETURN"), cancellable = true)
    private void betterdurability$brokenName(CallbackInfoReturnable<net.minecraft.network.chat.Component> cir) {
        if (StackUtil.isBroken((ItemStack) (Object) this)) {
            cir.setReturnValue(cir.getReturnValue().copy()
                    .append(new net.minecraft.network.chat.TextComponent(" "))
                    .append(new net.minecraft.network.chat.TranslatableComponent("tooltip.betterdurability.broken_suffix")
                            .withStyle(net.minecraft.ChatFormatting.RED)));
        }
    }
}
