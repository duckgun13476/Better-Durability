package darkorg.betterdurability.fabric.gameplay.mixin;

import betterdurability.shared.BrokenToolRules;
import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class BrokenToolPlayerMixin {
    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void betterdurability$emergencyMiningSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        Player player = (Player) (Object) this;
        ItemStack stack = player.getMainHandItem();
        if (!BrokenToolPolicy.isBrokenTool(stack)) return;

        float baseSpeed = BrokenToolPolicy.baseMiningSpeed(stack, state);
        float stonePickaxeSpeed = BrokenToolPolicy.stonePickaxeSpeed(state);
        cir.setReturnValue(BrokenToolRules.miningSpeed(baseSpeed, stonePickaxeSpeed));
    }
}
