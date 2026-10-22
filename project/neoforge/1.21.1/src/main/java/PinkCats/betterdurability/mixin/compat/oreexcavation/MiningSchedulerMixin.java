package PinkCats.betterdurability.mixin.compat.oreexcavation;

import PinkCats.betterdurability.durability.BrokenToolPolicy;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "oreexcavation.handlers.MiningScheduler", remap = false)
public abstract class MiningSchedulerMixin {
    @Inject(method = "startMining", at = @At("HEAD"), cancellable = true, require = 1)
    private void betterdurability$rejectBrokenTool(ServerPlayer player,
            @Coerce Object pos, @Coerce Object state, @Coerce Object shape,
            @Coerce Object facing, @Coerce Object side, CallbackInfoReturnable<Object> cir) {
        if (BrokenToolPolicy.isBrokenTool(player.getMainHandItem())) {
            cir.setReturnValue(null);
        }
    }
}
