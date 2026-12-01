package darkorg.betterdurability.fabric.gameplay.mixin;

import betterdurability.shared.BrokenToolRules;
import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import darkorg.betterdurability.fabric.gameplay.ModItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(Player.class)
public abstract class BrokenToolPlayerMixin {
    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void betterdurability$emergencyMining(BlockState state, CallbackInfoReturnable<Float> cir) {
        Player player = (Player) (Object) this;
        ItemStack stack = player.getMainHandItem();
        if (!BrokenToolPolicy.isBrokenTool(stack)) {
            return;
        }
        float base = BrokenToolPolicy.baseMiningSpeed(stack, state);
        float stoneCap = Items.STONE_PICKAXE.getDestroySpeed(new ItemStack(Items.STONE_PICKAXE), state);
        cir.setReturnValue(BrokenToolRules.miningSpeed(base, stoneCap));
    }

    @Inject(method = "turtleHelmetTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;)Z"),
            cancellable = true, locals = LocalCapture.CAPTURE_FAILHARD)
    private void betterdurability$disableBrokenTurtleHelmet(CallbackInfo ci, ItemStack helmet) {
        if (ModItemStack.isBroken(helmet)) ci.cancel();
    }

}
