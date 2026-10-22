package darkorg.betterdurability.common.mixin.compat.oreexcavation;

import darkorg.betterdurability.common.impl.BrokenToolPolicy;
import net.minecraft.server.level.ServerPlayer;
import java.util.Deque;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optional adapter; true completion preserves scheduler drop/XP/history cleanup. */
@Pseudo
@Mixin(targets = "oreexcavation.handlers.MiningAgent", remap = false)
public abstract class MiningAgentMixin {
    @Shadow @Final public ServerPlayer player;

    @Inject(method = "tickMiner", at = @At("HEAD"), cancellable = true, require = 1)
    private void betterdurability$rejectBrokenPass(CallbackInfoReturnable<Boolean> cir) {
        if (player != null && BrokenToolPolicy.isBrokenTool(player.getMainHandItem())) {
            cir.setReturnValue(true);
        }
    }

    @Redirect(method = "tickMiner",
            at = @At(value = "INVOKE", target = "Ljava/util/Deque;isEmpty()Z"), require = 2)
    private boolean betterdurability$stopBrokenChain(Deque<?> queue) {
        return BrokenToolPolicy.isBrokenTool(player.getMainHandItem()) || queue.isEmpty();
    }

    // Legacy releases test queue.size() at the tail, not isEmpty(): mark completed
    // after the normal pass cleanup so the scheduler never requeues a broken tool.
    @Inject(method = "tickMiner", at = @At("RETURN"), cancellable = true, require = 1)
    private void betterdurability$finishBrokenChain(CallbackInfoReturnable<Boolean> cir) {
        if (player != null && BrokenToolPolicy.isBrokenTool(player.getMainHandItem())) {
            cir.setReturnValue(true);
        }
    }
}

