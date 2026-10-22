package darkorg.betterdurability.common.mixin.compat.oreexcavation;

import darkorg.betterdurability.common.impl.BrokenToolPolicy;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "oreexcavation.handlers.MiningScheduler", remap = false)
public abstract class MiningSchedulerMixin {
    // Legacy 3/4-argument overloads delegate to this six-argument implementation.
    @Inject(method = "startMining(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Loreexcavation/shapes/ExcavateShape;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;)Loreexcavation/handlers/MiningAgent;",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void betterdurability$rejectBrokenTool(@Coerce Object player,
            @Coerce Object pos, @Coerce Object state, @Coerce Object shape,
            @Coerce Object facing, @Coerce Object side, CallbackInfoReturnable<Object> cir) {
        if (BrokenToolPolicy.isBrokenTool(((ServerPlayer) player).getMainHandItem())) {
            cir.setReturnValue(null);
        }
    }
}

