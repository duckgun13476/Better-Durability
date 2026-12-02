package darkorg.betterdurability.mixin.compat.create;

import darkorg.betterdurability.util.DeployerPolicy;
import darkorg.betterdurability.util.StackUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.contraptions.components.deployer.DeployerHandler", remap = false)
public abstract class CreateDeployerHandlerMixin {
    @Inject(method = "activate", at = @At("HEAD"), cancellable = true, require = 1)
    private static void betterdurability$checkTool(@Coerce Object actor, Vec3d position, BlockPos target,
            Vec3d movement, @Coerce Object mode, CallbackInfo ci) {
        LivingEntity player = (LivingEntity) actor;
        ItemStack stack = player.getHeldItemMainhand();
        if (!StackUtil.isBroken(stack)) return;
        if (DeployerPolicy.consumes(stack)) player.setHeldItem(Hand.MAIN_HAND, ItemStack.EMPTY);
        ci.cancel();
    }
}
