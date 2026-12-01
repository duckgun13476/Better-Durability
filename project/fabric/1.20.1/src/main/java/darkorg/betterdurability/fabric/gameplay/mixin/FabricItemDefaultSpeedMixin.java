package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.config.PolicyConfig;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(Item.class)
public abstract class FabricItemDefaultSpeedMixin {
    @ModifyConstant(method = "getDestroySpeed", constant = @Constant(floatValue = 1.0F))
    private float betterdurability$defaultDestroySpeed(float originalSpeed) {
        return (float) PolicyConfig.get("gameplay.defaultItemDestroySpeed", 1.0);
    }
}
