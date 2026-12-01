package darkorg.betterdurability.fabric.compat.create;

import darkorg.betterdurability.fabric.gameplay.DeployerToolPolicy;
import darkorg.betterdurability.util.StackUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/** Consumes configured disposable tools when Create's actual broken threshold is reached. */
@Mixin(ItemStack.class)
public abstract class CreateDeployerToolBreakMixin {
    @Inject(method = "hurtAndBreak", at = @At("HEAD"), cancellable = true, require = 1)
    private void betterdurability$consumeBrokenDeployerTool(
            int damage,
            LivingEntity entity,
            Consumer<LivingEntity> onBreak,
            CallbackInfo ci
    ) {
        if (entity == null || !"com.simibubi.create.content.kinetics.deployer.DeployerFakePlayer"
                .equals(entity.getClass().getName())) {
            return;
        }

        ItemStack self = (ItemStack) (Object) this;
        if (!StackUtil.wouldBreak(self, damage) || !DeployerToolPolicy.destroysWhenBroken(self)) {
            return;
        }

        onBreak.accept(entity);
        self.shrink(1);
        ci.cancel();
    }
}
