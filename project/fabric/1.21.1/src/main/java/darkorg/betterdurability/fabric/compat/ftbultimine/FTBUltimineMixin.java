package darkorg.betterdurability.fabric.compat.ftbultimine;

import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Iterator;

/** Optional FTB 1.21.1 adapter; never intercepts ordinary single-block breaking. */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbultimine.FTBUltimine", remap = false)
public abstract class FTBUltimineMixin {
    @Inject(method = "isValidTool", at = @At("HEAD"), cancellable = true, require = 1)
    private static void betterdurability$rejectBrokenTool(Player player, BlockPos pos, BlockState state,
                                                          CallbackInfoReturnable<Boolean> cir) {
        if (BrokenToolPolicy.isBrokenTool(player.getMainHandItem())) cir.setReturnValue(false);
    }

    // Restrictions are only checked at entry. Stop the loop itself when durability
    // reaches BDC's threshold, allowing FTB's normal drops/XP/state cleanup to run.
    @WrapOperation(method = "blockBroken",
            at = @At(value = "INVOKE", target = "Ljava/util/Iterator;hasNext()Z"), require = 1)
    private boolean betterdurability$stopBrokenChain(Iterator<?> iterator, Operation<Boolean> original,
                                                     @Local(argsOnly = true) ServerPlayer player) {
        return !BrokenToolPolicy.isBrokenTool(player.getMainHandItem()) && original.call(iterator);
    }
}
