package darkorg.betterdurability.mixin.compat.oreexcavation;

import darkorg.betterdurability.util.BrokenToolPolicy;
import net.minecraft.entity.player.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "oreexcavation.handlers.MiningScheduler", remap = false)
public abstract class MiningSchedulerMixin {
    // Legacy 3/4-argument overloads delegate to this six-argument implementation.
    @Inject(method = "startMining(Lnet/minecraft/entity/player/ServerPlayerEntity;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;Loreexcavation/shapes/ExcavateShape;Lnet/minecraft/util/Direction;Lnet/minecraft/util/Direction;)Loreexcavation/handlers/MiningAgent;",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void betterdurability$rejectBrokenTool(@Coerce Object player,
            @Coerce Object pos, @Coerce Object state, @Coerce Object shape,
            @Coerce Object facing, @Coerce Object side, CallbackInfoReturnable<Object> cir) {
        if (BrokenToolPolicy.isBrokenTool(((ServerPlayerEntity) player).getMainHandItem())) {
            cir.setReturnValue(null);
        }
    }
}

