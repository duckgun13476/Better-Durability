package darkorg.betterdurability.mixin.compat.veinmining;

import darkorg.betterdurability.compat.veinmining.FirstBlockWear;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "top.theillusivec4.veinmining.veinmining.logic.VeinMiningLogic", remap = false)
abstract class DeferVeinMiningMixin {
    @Shadow public static void startVeinMining(ServerPlayer player, BlockPos pos, Block block) { throw new AssertionError(); }

    @Inject(method = "startVeinMining", at = @At("HEAD"), cancellable = true)
    private static void betterdurability$defer(ServerPlayer player, BlockPos pos, Block block, CallbackInfo ci) {
        if (((FirstBlockWear)player.gameMode).betterdurability$afterWear(pos, player.getMainHandItem(),
                () -> startVeinMining(player, pos, block))) ci.cancel();
    }
}
