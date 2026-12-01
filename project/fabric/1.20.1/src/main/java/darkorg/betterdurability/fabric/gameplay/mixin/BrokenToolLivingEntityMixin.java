package darkorg.betterdurability.fabric.gameplay.mixin;

import betterdurability.shared.BrokenToolRules;
import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class BrokenToolLivingEntityMixin {
    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float betterdurability$emergencyMelee(float amount, DamageSource source) {
        if (source.getDirectEntity() instanceof Player attacker
                && BrokenToolPolicy.isBrokenTool(attacker.getMainHandItem())) {
            return BrokenToolRules.reduced(amount);
        }
        return amount;
    }
}
