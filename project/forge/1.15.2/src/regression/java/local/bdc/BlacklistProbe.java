package local.bdc;

import darkorg.betterdurability.config.PolicyConfig;
import darkorg.betterdurability.util.StackUtil;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Random;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.GatherDataEvent;

@Mod.EventBusSubscriber(modid = "bdc_stack_probe", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BlacklistProbe {
    @SubscribeEvent
    public static void check(GatherDataEvent event) throws ReflectiveOperationException {
        Method apply = PolicyConfig.class.getDeclaredMethod("apply", String.class);
        apply.setAccessible(true);
        Field values = PolicyConfig.class.getDeclaredField("values");
        values.setAccessible(true);
        Object initial = values.get(null);
        try {
            ItemStack sword = new ItemStack(Items.WOODEN_SWORD);
            sword.addEnchantment(net.minecraft.enchantment.Enchantments.SHARPNESS, 3);
            sword.setDamage(sword.getMaxDamage() - 2);
            int damage = sword.getDamage();
            for (int phase = 0; phase < 5; phase++) {
                boolean protectedNow = phase != 1 && phase != 3;
                apply.invoke(null, "[gameplay]\nenabled=" + (phase != 3) + "\nblacklist=\"" +
                        (phase == 1 ? " minecraft:wooden_sword , minecraft:iron_sword " : "") + "\"");
                boolean suffix = ITextComponent.Serializer.toJson(sword.getDisplayName()).contains("tooltip.betterdurability.broken_suffix");
                if (suffix != protectedNow || StackUtil.isBroken(sword) != suffix || sword.getDamage() != damage
                        || darkorg.betterdurability.util.BrokenToolPolicy.isBrokenTool(sword) != protectedNow
                        || !sword.isEnchanted() || net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(
                                net.minecraft.enchantment.Enchantments.SHARPNESS, sword) != (protectedNow ? 0 : 3))
                    throw new AssertionError("same stack policy/display phase " + phase);
                ItemStack copy = sword.copy();
                if (copy.attemptDamageItem(4, new Random(12), null) == protectedNow)
                    throw new AssertionError("vanilla break vs reserve phase " + phase);
            }
            System.out.println("BDC_BLACKLIST_PASS same sword: protected/listed/protected/disabled/protected; suffix, emergency use, Sharpness and vanilla break agree");
        } finally {
            values.set(null, initial);
        }
    }
}
