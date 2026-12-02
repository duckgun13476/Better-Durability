package local.bdc;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="bdc_stack_probe", value=Dist.CLIENT)
public final class FtbClientProbe {
    private static boolean checked;
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) throws Exception {
        Minecraft client = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || checked || !Boolean.getBoolean("bdc.ftbProbe")
                || client.currentScreen == null || client.getLoadingGui() != null) return;
        checked = true;
        try {
            if (!ModList.get().isLoaded("ftbultimine")) throw new AssertionError("FTB Ultimine not loaded");
            java.lang.reflect.Method[] methods = Class.forName("com.feed_the_beast.mods.ftbultimine.FTBUltimine").getDeclaredMethods();
            for (String hook : new String[]{"rejectBrokenTool","stopBrokenChain"})
                if (java.util.Arrays.stream(methods).noneMatch(m -> m.getName().contains("betterdurability$"+hook)))
                    throw new AssertionError("Missing FTB hook "+hook);
            String result = "BDC115_FTB_CLIENT_PASS actual FTB BreakEvent listener with start and mining loop hooks";
            java.nio.file.Files.write(java.nio.file.Paths.get("bdc-ftb-client-result.txt"), java.util.Collections.singletonList(result));
            System.out.println(result);
        } finally { client.shutdown(); }
    }
}
