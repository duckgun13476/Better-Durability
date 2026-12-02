package darkorg.betterdurability.mixin.compat.ftbultimine;

import darkorg.betterdurability.util.BrokenToolPolicy;
import net.minecraftforge.event.world.BlockEvent.BreakEvent;
import java.util.Iterator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Optional FTB adapter; ordinary single-block mining remains untouched. */
@Pseudo
@Mixin(targets = "com.feed_the_beast.mods.ftbultimine.FTBUltimine", remap = false)
public abstract class FTBUltimineMixin {
    @Inject(method = "blockBroken", at = @At("HEAD"), cancellable = true, require = 1)
    private void betterdurability$rejectBrokenTool(BreakEvent event, CallbackInfo ci) {
        // Skip only FTB's listener, not the vanilla break event.
        if (event.getPlayer() != null && BrokenToolPolicy.isBrokenTool(event.getPlayer().getHeldItemMainhand())) ci.cancel();
    }

    // Only the cached-blocks loop. Returning normally leaves the upstream drop/XP cleanup intact.
    @Redirect(method = "blockBroken",
            at = @At(value = "INVOKE", target = "Ljava/util/Iterator;hasNext()Z", ordinal = 0), require = 1, allow = 1)
    private boolean betterdurability$stopBrokenChain(Iterator<?> iterator, BreakEvent event) {
        return !BrokenToolPolicy.isBrokenTool(event.getPlayer().getHeldItemMainhand()) && iterator.hasNext();
    }
}
