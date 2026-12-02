package darkorg.betterdurability.mixin.compat.oreexcavation;

import darkorg.betterdurability.util.BrokenToolPolicy;
import net.minecraft.entity.player.ServerPlayerEntity;
import java.util.ArrayDeque;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optional adapter; true completion preserves scheduler drop/XP/history cleanup. */
@Pseudo
@Mixin(targets = "oreexcavation.handlers.MiningAgent", remap = false)
public abstract class MiningAgentMixin {
    @Shadow @Final public ServerPlayerEntity player;

    @Inject(method = "tickMiner", at = @At("HEAD"), cancellable = true, require = 1)
    private void betterdurability$rejectBrokenPass(CallbackInfoReturnable<Boolean> cir) {
        if (player != null && BrokenToolPolicy.isBrokenTool(player.getHeldItemMainhand())) {
            cir.setReturnValue(true);
        }
    }

    @Redirect(method = "tickMiner",
            at = @At(value = "INVOKE", target = "Ljava/util/ArrayDeque;isEmpty()Z"), require = 1)
    private boolean betterdurability$stopBrokenChain(ArrayDeque<?> queue) {
        return BrokenToolPolicy.isBrokenTool(player.getHeldItemMainhand()) || queue.isEmpty();
    }

    // Legacy releases test queue.size() at the tail, not isEmpty(): mark completed
    // after the normal pass cleanup so the scheduler never requeues a broken tool.
    @Inject(method = "tickMiner", at = @At("RETURN"), cancellable = true, require = 1)
    private void betterdurability$finishBrokenChain(CallbackInfoReturnable<Boolean> cir) {
        if (player != null && BrokenToolPolicy.isBrokenTool(player.getHeldItemMainhand())) {
            cir.setReturnValue(true);
        }
    }
}
