package darkorg.betterdurability.fabric.compat.create;

import darkorg.betterdurability.fabric.gameplay.DeployerToolPolicy;
import darkorg.betterdurability.fabric.gameplay.ModItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps Create Deployers from acting with broken tools. */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.deployer.DeployerHandler", remap = false)
public abstract class CreateDeployerHandlerMixin {
    @Inject(method = "activate", at = @At("HEAD"), cancellable = true, require = 1)
    private static void betterdurability$handleBrokenDeployerTool(
            @Coerce Object deployerPlayer,
            Vec3 position,
            BlockPos targetPos,
            Vec3 movement,
            @Coerce Object mode,
            CallbackInfo ci
    ) {
        if (!(deployerPlayer instanceof LivingEntity player)) {
            return;
        }

        ItemStack held = player.getMainHandItem();
        if (!ModItemStack.isBroken(held)) {
            return;
        }

        if (DeployerToolPolicy.destroysWhenBroken(held)) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        ci.cancel();
    }
}
