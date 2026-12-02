package darkorg.betterdurability.mixin.compat.veinmining;

import darkorg.betterdurability.compat.veinmining.FirstBlockWear;
import darkorg.betterdurability.util.BrokenToolPolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
abstract class FirstBlockWearMixin implements FirstBlockWear {
    @Shadow @Final protected ServerPlayer player;
    @Unique private BlockPos betterdurability$origin;
    @Unique private ItemStack betterdurability$tool;
    @Unique private Runnable betterdurability$chain;

    @Inject(method = "destroyBlock", at = @At("HEAD"))
    private void betterdurability$begin(BlockPos pos, CallbackInfoReturnable<Boolean> ci) {
        betterdurability$clear();
        betterdurability$origin = pos;
    }

    public boolean betterdurability$afterWear(BlockPos pos, ItemStack tool, Runnable chain) {
        if (!pos.equals(betterdurability$origin) || betterdurability$chain != null) return false;
        betterdurability$tool = tool;
        betterdurability$chain = chain;
        return true;
    }

    @Inject(method = "destroyBlock", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/item/ItemStack;mineBlock(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;)V"))
    private void betterdurability$settled(BlockPos pos, CallbackInfoReturnable<Boolean> ci) {
        Runnable chain = betterdurability$chain;
        ItemStack tool = betterdurability$tool;
        betterdurability$clear(); // replay bypasses deferral
        if (chain != null && tool == player.getMainHandItem() && !tool.isEmpty() && !BrokenToolPolicy.isBrokenTool(tool)) chain.run();
    }

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void betterdurability$end(BlockPos pos, CallbackInfoReturnable<Boolean> ci) { betterdurability$clear(); }
    @Unique private void betterdurability$clear() {
        betterdurability$origin = null; betterdurability$tool = null; betterdurability$chain = null;
    }
}
