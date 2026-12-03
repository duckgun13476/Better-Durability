package darkorg.betterdurability.config;

import betterdurability.shared.DeployerToolRules;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.server.ServerLifecycleHooks;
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

    private PolicyConfig() {}

    public static void bind(ForgeConfigSpec configSpec, IEventBus bus) {
        spec = configSpec;
        CHANNEL.registerMessage(0, Update.class, (message, buffer) -> buffer.writeUtf(message.toml, 1048576),
                buffer -> new Update(buffer.readUtf(1048576)), PolicyConfig::receive,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        bus.addListener((ModConfigEvent.Loading event) -> refresh(event.getConfig(), false));
        bus.addListener((ModConfigEvent.Reloading event) -> refresh(event.getConfig(), true));
    }

    private static void refresh(ModConfig config, boolean broadcast) {
        if (config.getSpec() != spec) return;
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

    private static void receive(Update update, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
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
        // Both local reload and remote sync publish through this snapshot.
        String consumables = "deployer.consumableItemIds";
        if (DeployerToolRules.isLegacyDefaultList(next.get(consumables))) {
            next.put(consumables, DeployerToolRules.DEFAULT_CONSUMABLE_ITEM_IDS);
        }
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

    private static final class Update {
        private final String toml;
        private Update(String toml) { this.toml = toml; }
    }
}
