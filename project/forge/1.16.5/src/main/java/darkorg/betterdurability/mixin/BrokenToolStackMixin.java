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
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void betterdurability$preserveTool(int damage, Random random, ServerPlayerEntity player,
                                               CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        if (BrokenToolPolicy.isBrokenTool(stack)) cir.setReturnValue(false);
    }

    @Inject(method = "getHoverName", at = @At("RETURN"), cancellable = true)
    private void betterdurability$brokenName(CallbackInfoReturnable<ITextComponent> cir) {
        if (StackUtil.isBroken((ItemStack) (Object) this)) {
            cir.setReturnValue(cir.getReturnValue().copy().append(new StringTextComponent(" "))
                    .append(new TranslationTextComponent("tooltip.betterdurability.broken_suffix").withStyle(TextFormatting.RED)));
        }
    }
}
