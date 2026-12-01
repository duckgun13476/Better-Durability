package darkorg.betterdurability.fabric.gameplay.mixin;

import betterdurability.shared.BrokenToolRules;
import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

@Mixin(LivingEntity.class)
public abstract class BrokenToolLivingEntityMixin {
    @Shadow public abstract ItemStack getItemBySlot(EquipmentSlot slot);

    @ModifyConstant(method = "hurtServer", constant = @Constant(floatValue = 0.75F))
    private float betterdurability$removeBrokenHelmetDamageReduction(float value) {
        return darkorg.betterdurability.fabric.gameplay.BrokenItems.isBroken(getItemBySlot(EquipmentSlot.HEAD))
                ? value / 0.75F : value;
    }

    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float betterdurability$emergencyMeleeDamage(float amount, ServerLevel level, DamageSource source) {
        if (source.getDirectEntity() instanceof Player attacker
                && BrokenToolPolicy.isBrokenTool(attacker.getMainHandItem())) {
            return BrokenToolRules.reduced(amount);
        }
        return amount;
    }
}
