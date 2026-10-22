package PinkCats.betterdurability.mixin.compat.oreexcavation;

import PinkCats.betterdurability.durability.BrokenToolPolicy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Deque;

/** Stops queued excavation without bypassing the scheduler's normal drop/XP cleanup. */
@Pseudo
@Mixin(targets = "oreexcavation.handlers.MiningAgent", remap = false)
public abstract class MiningAgentMixin {
    @Shadow @Final public ServerPlayer player;

    @Inject(method = "tickMiner", at = @At("HEAD"), cancellable = true, require = 1)
    private void betterdurability$stopBrokenPass(CallbackInfoReturnable<Boolean> cir) {
        if (player != null && BrokenToolPolicy.isBrokenTool(player.getMainHandItem())) {
            cir.setReturnValue(true);
        }
    }

    // Includes the loop condition and final completion check, so a mid-pass break
    // finishes this agent immediately rather than rescheduling its remaining queue.
    @WrapOperation(method = "tickMiner", at = @At(value = "INVOKE",
            target = "Ljava/util/Deque;isEmpty()Z"), require = 2)
    private boolean betterdurability$stopBrokenChain(Deque<?> queue, Operation<Boolean> original) {
        return BrokenToolPolicy.isBrokenTool(player.getMainHandItem()) || original.call(queue);
    }
}
