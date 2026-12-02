package local.bdc;

import darkorg.betterdurability.util.DeployerPolicy;
import java.util.Arrays;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.GatherDataEvent;

@Mod.EventBusSubscriber(modid = "bdc_stack_probe", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CreatePolicyProbe {
    @SubscribeEvent
    public static void check(GatherDataEvent event) throws ClassNotFoundException {
        if (!ModList.get().isLoaded("create")) return;
        String version = net.minecraftforge.versions.mcp.MCPVersion.getMCVersion();
        String root = "1.14.4".equals(version) ? "modules" : "content";
        Class<?> handler = Class.forName("com.simibubi.create." + root + ".contraptions.components.deployer.DeployerHandler");
        if (Arrays.stream(handler.getDeclaredMethods()).noneMatch(method -> method.getName().contains("betterdurability$checkTool")))
            throw new AssertionError("BDC was not mixed into the real DeployerHandler");
        ItemStack iron = new ItemStack(Items.IRON_SWORD);
        if (!DeployerPolicy.consumes(iron) || !DeployerPolicy.consumes(new ItemStack(Items.WOODEN_AXE))
                || !DeployerPolicy.consumes(new ItemStack(Items.STONE_PICKAXE))
                || DeployerPolicy.consumes(new ItemStack(Items.DIAMOND_PICKAXE))) throw new AssertionError("tiers");
        iron.addEnchantment(Enchantments.SHARPNESS, 1);
        if (DeployerPolicy.consumes(iron)) throw new AssertionError("enchanted override");
        System.out.println("BDC_CREATE_PROBE_PASS " + version + " real handler transformed; wood/stone/iron, diamond and enchanted override");
    }
}
