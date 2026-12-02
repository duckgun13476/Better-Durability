package darkorg.betterdurability.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.config.ModConfig;

import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.PacketDistributor;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;
import java.util.function.Supplier;

/** One immutable gameplay snapshot; the file watcher never mutates shared collections. */
public final class PolicyConfig {
    private static final Logger LOGGER = LogManager.getLogger("BetterDurabilityCommunity");
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("betterdurability", "policy_sync"), () -> "1", "1"::equals, "1"::equals);
    private static volatile Map<String, Object> values = Collections.emptyMap();
    private static ForgeConfigSpec spec;
    private static volatile ModConfig serverFile;

    private PolicyConfig() {}

    public static void bind(ForgeConfigSpec configSpec, IEventBus bus) {
        spec = configSpec;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.fml.event.server.FMLServerStartingEvent event) ->
                LegacyReload.register(event.getCommandDispatcher()));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.fml.event.server.FMLServerStoppedEvent event) ->
                serverFile = null);
        CHANNEL.registerMessage(0, Update.class, (message, buffer) -> buffer.writeString(message.toml, 1048576),
                buffer -> new Update(buffer.readString(1048576)), PolicyConfig::receive);
        bus.addListener((ModConfig.Loading event) -> refresh(event.getConfig(), false));
        bus.addListener((ModConfig.ConfigReloading event) -> refresh(event.getConfig(), true));
        
    }

    private static void refresh(ModConfig config, boolean broadcast) {
        if (config.getSpec() != spec) return;
        if (config.getConfigData() instanceof com.electronwill.nightconfig.core.file.CommentedFileConfig) serverFile = config;
        String toml = new TomlWriter().writeToString(config.getConfigData());
        apply(toml);
        LOGGER.info("[Better Durability] Applied config from {}",
                config.getConfigData() instanceof com.electronwill.nightconfig.core.file.CommentedFileConfig
                        ? config.getFullPath() : "server sync");
        if (broadcast && config.getConfigData() instanceof com.electronwill.nightconfig.core.file.CommentedFileConfig
                && ServerLifecycleHooks.getCurrentServer() != null) {
            ServerLifecycleHooks.getCurrentServer().execute(() ->
                    CHANNEL.send(PacketDistributor.ALL.noArg(), new Update(new TomlWriter().writeToString(config.getConfigData()))));
        }
    }

    static void reloadServerFile() throws java.io.IOException {
        ModConfig config = serverFile;
        if (config == null || ServerLifecycleHooks.getCurrentServer() == null) throw new java.io.IOException("No active server configuration");
        String raw = LegacyReload.read(config.getFullPath(), spec);
        apply(raw);
        CHANNEL.send(PacketDistributor.ALL.noArg(), new Update(raw));
    }

    private static void receive(Update update, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        if (context.getDirection() != NetworkDirection.PLAY_TO_CLIENT) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> {
            if (ServerLifecycleHooks.getCurrentServer() == null) {
                apply(update.toml);
                LOGGER.info("[Better Durability] Applied live server policy update");
            }
        });
        context.setPacketHandled(true);
    }

    private static void apply(String toml) {
        Map<String, Object> next = new HashMap<>();
        flatten("", new TomlParser().parse(toml), next);
        Object ids = next.get("gameplay.blacklist");
        next.put("#blacklistIds", LegacyBlacklist.parse(ids instanceof String ? (String) ids : LegacyBlacklist.DEFAULT_IDS));
        values = Collections.unmodifiableMap(next);
    }

    private static void flatten(String prefix, UnmodifiableConfig config, Map<String, Object> target) {
        config.valueMap().forEach((key, value) -> {
            String path = prefix.isEmpty() ? key : prefix + "." + key;
            if (value instanceof UnmodifiableConfig) {
                flatten(path, (UnmodifiableConfig) value, target);
            } else {
                target.put(path, value instanceof List
                        ? Collections.unmodifiableList(new ArrayList<>((List<?>) value)) : value);
            }
        });
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(String path, T fallback) {
        return (T) values.getOrDefault(path, fallback);
    }

    static boolean isBlacklisted(net.minecraft.item.Item item) {
        return get("#blacklistIds", LegacyBlacklist.DEFAULT).contains(item.getRegistryName());
    }

    private static final class Update {
        private final String toml;
        private Update(String toml) { this.toml = toml; }
    }
}
