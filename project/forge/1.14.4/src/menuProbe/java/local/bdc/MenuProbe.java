package local.bdc;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Collections;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="bdc_stack_probe", value=Dist.CLIENT)
public final class MenuProbe {
    private static boolean checked;
    private static int ticks;
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) throws Exception {
        Minecraft client = Minecraft.getInstance();
        if (checked || event.phase != TickEvent.Phase.END) return;
        if (client.currentScreen == null || client.getLoadingGui() != null) {
            if (++ticks >= 1800) {
                client.shutdown();
                throw new AssertionError("Timed out waiting for client resources");
            }
            return;
        }
        checked = true;
        try {
            String key = "tooltip.betterdurability.broken_suffix";
            ItemStack sword = new ItemStack(Items.WOODEN_SWORD);
            String healthy = sword.getDisplayName().getString();
            sword.setDamage(sword.getMaxDamage()-2);
            net.minecraft.util.text.ITextComponent broken = sword.getDisplayName();
            String suffix = new TranslationTextComponent(key).getString();
            if (key.equals(suffix) || suffix.isEmpty() || !broken.getString().equals(healthy + " " + suffix)
                    || broken.getSiblings().stream().noneMatch(c -> c.getString().equals(suffix)
                            && c.getStyle().getColor() == TextFormatting.RED))
                throw new AssertionError("Unexpected broken name: " + broken.getString());
            sword.setDamage(0);
            if (!healthy.equals(sword.getDisplayName().getString())) throw new AssertionError("Repair did not restore name");
            Files.write(Paths.get("name-result.txt"), Collections.singletonList(
                    "BDC_MENU_PASS " + net.minecraftforge.fml.ModList.get().getModContainerById("minecraft").get()
                            .getModInfo().getVersion() + " " + healthy + " -> " + broken.getString() + " -> " + healthy));
        } finally { client.shutdown(); }
    }
}
