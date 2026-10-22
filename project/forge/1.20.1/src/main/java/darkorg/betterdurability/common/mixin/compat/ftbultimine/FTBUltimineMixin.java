package darkorg.betterdurability.common.mixin.compat.ftbultimine;

import darkorg.betterdurability.common.impl.BrokenToolPolicy;
import net.minecraft.world.entity.player.Player;
import java.util.Iterator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optional FTB adapter; ordinary single-block mining remains untouched. */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbultimine.FTBUltimine", remap = false)
public abstract class FTBUltimineMixin {
    @Inject(method = "canUltimine", at = @At("HEAD"), cancellable = true, require = 1)
    private void betterdurability$rejectBrokenTool(@Coerce Object player,
                                                  CallbackInfoReturnable<Boolean> cir) {
        if (BrokenToolPolicy.isBrokenTool(((Player) player).getMainHandItem())) {
            cir.setReturnValue(false);
        }
    }

    // Coerced enclosing arguments avoid a hard dependency on Architectury's versioned IntValue.
    // Returning false exits through FTB's normal drop/XP and recursion-guard cleanup.
    @Redirect(method = "blockBroken",
            at = @At(value = "INVOKE", target = "Ljava/util/Iterator;hasNext()Z"), require = 1)
    private boolean betterdurability$stopBrokenChain(Iterator<?> iterator,
            @Coerce Object world, @Coerce Object pos, @Coerce Object state,
            @Coerce Object player, @Coerce Object xp) {
        return !BrokenToolPolicy.isBrokenTool(((Player) player).getMainHandItem()) && iterator.hasNext();
    }
}

