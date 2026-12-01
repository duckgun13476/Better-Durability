package darkorg.betterdurability.fabric.compat.ftbultimine;

import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import net.minecraft.world.entity.player.Player;
import java.util.Iterator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stops FTB Ultimine from starting or continuing a chain with a broken tool. */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbultimine.FTBUltimine", remap = false)
public abstract class FTBUltimineMixin {
    @Inject(method = "canUltimine", at = @At("HEAD"), cancellable = true, require = 1)
    private void betterdurability$rejectBrokenTool(
            @Coerce Object player,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (BrokenToolPolicy.isBrokenTool(((Player) player).getMainHandItem())) {
            cir.setReturnValue(false);
        }
    }

    // The false return exits the loop normally so FTB still performs drop/XP and guard cleanup.
    @Redirect(
            method = "blockBroken",
            at = @At(value = "INVOKE", target = "Ljava/util/Iterator;hasNext()Z"),
            require = 1
    )
    private boolean betterdurability$stopBrokenChain(
            Iterator<?> iterator,
            @Coerce Object world,
            @Coerce Object pos,
            @Coerce Object state,
            @Coerce Object player,
            @Coerce Object xp
    ) {
        return !BrokenToolPolicy.isBrokenTool(((Player) player).getMainHandItem()) && iterator.hasNext();
    }
}
