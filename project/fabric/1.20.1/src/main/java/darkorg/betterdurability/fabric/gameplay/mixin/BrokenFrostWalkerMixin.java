package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.gameplay.ModItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.FrostWalkerEnchantment;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FrostWalkerEnchantment.class)
public abstract class BrokenFrostWalkerMixin {
    @Inject(method = "onEntityMoved", at = @At("HEAD"), cancellable = true)
    private static void betterdurability$disableBrokenBoots(LivingEntity entity, Level level,
                                                             BlockPos pos, int levelNumber,
                                                             CallbackInfo ci) {
        if (ModItemStack.isBroken(entity.getItemBySlot(EquipmentSlot.FEET))) ci.cancel();
    }
}
