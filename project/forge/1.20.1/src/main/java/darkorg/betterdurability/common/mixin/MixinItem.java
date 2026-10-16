package darkorg.betterdurability.common.mixin;

import darkorg.betterdurability.common.config.BetterDurabilityConfig;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(Item.class)
public class MixinItem {
    @ModifyConstant(method = "getDestroySpeed", constant = @Constant(floatValue = 1.0F))
    private float BetterDurability$getDestroySpeed(float pOriginalSpeed) {
        return darkorg.betterdurability.common.config.PolicyConfig.get("gameplay.defaultItemDestroySpeed", 1.0).floatValue();
    }
}
