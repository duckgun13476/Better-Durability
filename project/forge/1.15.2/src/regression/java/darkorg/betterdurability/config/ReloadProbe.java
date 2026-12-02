package darkorg.betterdurability.config;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.command.CommandSource;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.GatherDataEvent;
import java.io.IOException;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;

@Mod.EventBusSubscriber(modid = "bdc_stack_probe", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ReloadProbe {
    @SubscribeEvent
    public static void check(GatherDataEvent event) throws Exception {
        CommandDispatcher<CommandSource> dispatcher = new CommandDispatcher<>();
        LegacyReload.register(dispatcher);
        for (int level = 0; level <= 4; level++) {
            CommandSource source = new CommandSource(null, null, null, null, level, "fixture", new StringTextComponent("fixture"), null, null);
            if (dispatcher.getRoot().getChild("betterdurability").getChild("reload").canUse(source) != (level >= 2))
                throw new AssertionError("reload permission " + level);
        }
        java.lang.reflect.Field field = PolicyConfig.class.getDeclaredField("spec");
        field.setAccessible(true);
        ForgeConfigSpec spec = (ForgeConfigSpec) field.get(null);
        Path path = Files.createTempFile(Paths.get("."), "bdc-policy-", ".toml");
        try {
            String valid = "[deployer]\nprotectEnchantedItems=true\nconsumableItemIds=[\"minecraft:iron_axe\"]\n[gameplay]\nenabled=true\nblacklist=\"minecraft:wooden_sword\"\n";
            Files.write(path, valid.getBytes(StandardCharsets.UTF_8));
            if (!valid.equals(LegacyReload.read(path, spec))) throw new AssertionError("disk read");
            for (String invalid : new String[]{valid.replace("enabled=true","enabled=7"), "["}) {
                Files.write(path, invalid.getBytes(StandardCharsets.UTF_8));
                try { LegacyReload.read(path, spec); throw new AssertionError("invalid TOML accepted"); }
                catch (IOException | com.electronwill.nightconfig.core.io.ParsingException expected) {}
            }
            System.out.println("BDC_LEGACY_RELOAD_PASS " + net.minecraftforge.versions.mcp.MCPVersion.getMCVersion()
                    + " valid TOML accepted; type and syntax rejected; command levels 0/1 denied, 2-4 admitted");
        } finally { Files.deleteIfExists(path); }
    }
}
