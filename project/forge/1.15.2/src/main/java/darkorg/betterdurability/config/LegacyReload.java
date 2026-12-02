package darkorg.betterdurability.config;

import com.electronwill.nightconfig.toml.TomlParser;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.common.ForgeConfigSpec;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

final class LegacyReload {
    static void register(CommandDispatcher<CommandSource> dispatcher) {
        dispatcher.register(Commands.literal("betterdurability")
                .then(Commands.literal("reload").requires(source -> source.hasPermissionLevel(2))
                        .executes(context -> {
                            try {
                                PolicyConfig.reloadServerFile();
                            } catch (IOException | RuntimeException ex) {
                                context.getSource().sendErrorMessage(new StringTextComponent("Better Durability reload failed: " + ex.getMessage()));
                                return 0;
                            }
                            context.getSource().sendFeedback(new StringTextComponent("Better Durability configuration reloaded."), true);
                            return 1;
                        })));
    }

    static String read(Path path, ForgeConfigSpec spec) throws IOException {
        try (InputStream input = Files.newInputStream(path)) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            for (int n; (n = input.read(chunk)) != -1; ) {
                if (bytes.size() + n > 1048576) throw new IOException("Configuration exceeds policy packet limit");
                bytes.write(chunk, 0, n);
            }
            String raw = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
            boolean[] changed = {false};
            spec.correct(new TomlParser().parse(raw), (action, keys, previous, corrected) -> changed[0] = true);
            if (changed[0]) throw new IOException("Invalid configuration values");
            return raw;
        }
    }
}
