package darkorg.betterdurability.fabric.compat.veinmining;

import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Uses Vein Mining's own per-candidate stop path so its cleanup remains intact. */
@Pseudo
@Mixin(targets = "com.illusivesoulworks.veinmining.common.veinmining.logic.VeinMiningLogic", remap = false)
public abstract class VeinMiningLogicMixin {
    @Inject(method = "stopVeining", at = @At("HEAD"), cancellable = true, require = 1)
    private static void betterdurability$stopBrokenChain(
            ItemStack stack,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (BrokenToolPolicy.isBrokenTool(stack)) {
            cir.setReturnValue(true);
        }
    }
}
