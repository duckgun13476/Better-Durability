package local.bdc;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="bdc_armor_regression", value=Dist.CLIENT)
public final class MenuProbe {
    private static int ticks;
    private static boolean checked;
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) throws Exception {
        if (!Boolean.getBoolean("bdc.menuProbe") || checked || event.phase != TickEvent.Phase.END) return;
        var client = Minecraft.getInstance();
        if (client.screen == null || client.getOverlay() != null) {
            if (++ticks >= 1800) { client.stop(); throw new AssertionError("Timeout loading client resources"); }
            return;
        }
        checked = true;
        try {
            String key = "tooltip.betterdurability.broken_suffix";
            ItemStack sword = new ItemStack(Items.WOODEN_SWORD);
            String healthy = sword.getHoverName().getString();
            sword.setDamageValue(sword.getMaxDamage()-2);
            var broken = sword.getHoverName();
            String suffix = I18n.get(key);
            if (suffix.equals(key) || suffix.isBlank() || !broken.getString().equals(healthy+" "+suffix)
                    || broken.getSiblings().stream().noneMatch(c -> c instanceof TranslatableComponent t
                    && key.equals(t.getKey()) && c.getStyle().getColor() != null
                    && c.getStyle().getColor().getValue() == ChatFormatting.RED.getColor()))
                throw new AssertionError("Unexpected broken sword: "+broken);
            sword.setDamageValue(0);
            if (!healthy.equals(sword.getHoverName().getString())) throw new AssertionError("Repair did not restore name");
            Files.writeString(Path.of("name-result.txt"), "BDC117_MENU_PASS "+healthy+" -> "+broken.getString()+" -> "+healthy+"\n");
        } finally { client.stop(); }
    }
}
