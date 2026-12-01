package darkorg.betterdurability.fabric.gameplay.mixin;

import darkorg.betterdurability.fabric.gameplay.ModItemStack;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ThornsEnchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import java.util.Map;
import java.util.Map.Entry;

@Mixin(ThornsEnchantment.class)
public abstract class BrokenThornsMixin {
    @Redirect(method = "doPostHurt",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getRandomItemWith(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/Map$Entry;"))
    private Map.Entry<EquipmentSlot, ItemStack> betterdurability$ignoreBrokenThorns(Enchantment enchantment,
                                                                                   LivingEntity entity) {
        return EnchantmentHelper.getRandomItemWith(enchantment, entity,
                stack -> !ModItemStack.isBroken(stack));
    }

    @Inject(method = "doPostHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),
            cancellable = true, locals = LocalCapture.CAPTURE_FAILHARD)
    private void betterdurability$cancelWithoutUsableThorns(LivingEntity attacker, Entity target, int damage,
                                                             CallbackInfo ci, RandomSource random,
                                                             Entry<EquipmentSlot, ItemStack> selected) {
        if (selected == null || ModItemStack.isBroken(selected.getValue())) ci.cancel();
    }
}
