package darkorg.betterdurability.fabric.compat.ftbultimine;

import darkorg.betterdurability.fabric.gameplay.BrokenItems;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents FTB Ultimine from expanding a break operation with a broken tool.
 * A tool that crosses BDC's break threshold during a chain may finish the
 * current block, but must not process the next selected block.
 */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbultimine.FTBUltimine", remap = false)
public abstract class FTBUltimineMixin {
    @Inject(method = "handleBlockBreak", at = @At("HEAD"), cancellable = true, require = 1)
    private void betterdurability$rejectBrokenTool(
            LevelAccessor level,
            BlockPos originalPos,
            BlockState state,
            ServerPlayer player,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (BrokenItems.isBroken(player.getMainHandItem())) {
            // Returning false lets FTB's PlayerBlockBreakEvents callback fall
            // through to the normal single-block break path.
            cir.setReturnValue(false);
        }
    }

    @WrapOperation(
            method = "breakBlocksInShape",
            at = @At(
                    value = "INVOKE",
                    target = "Ldev/ftb/mods/ftbultimine/config/FTBUltimineServerConfig;isToolTooDamagedToContinue(Lnet/minecraft/world/item/ItemStack;)Z"
            ),
            require = 1
    )
    private static boolean betterdurability$stopAfterToolBreaks(ItemStack stack, Operation<Boolean> original) {
        return BrokenItems.isBroken(stack)
                || original.call(stack);
    }
}
