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
import net.minecraftforge.fmllegacy.network.NetworkDirection;
import net.minecraftforge.fmllegacy.network.NetworkEvent;
import net.minecraftforge.fmllegacy.network.NetworkRegistry;
import net.minecraftforge.fmllegacy.network.PacketDistributor;
import net.minecraftforge.fmllegacy.network.simple.SimpleChannel;
import net.minecraftforge.fmllegacy.server.ServerLifecycleHooks;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;
import java.util.function.Supplier;

/** One immutable gameplay snapshot; the file watcher never mutates shared collections. */
public final class PolicyConfig {
    public static final String DEFAULT_BLACKLIST = "minecraft:carrot_on_a_stick,minecraft:warped_fungus_on_a_stick";
    private static final Set<ResourceLocation> DEFAULT_IDS = parseIds(DEFAULT_BLACKLIST);
    private static Set<ResourceLocation> parseIds(String raw) {
        Set<ResourceLocation> ids = new HashSet<>();
        for (String part : raw.split(",")) {
            String token = part.replaceAll("\\s+", "");
            if (!token.isEmpty()) {
                ResourceLocation key = ResourceLocation.tryParse(token);
                if (key != null) ids.add(key);
            }
        }
        return Set.copyOf(ids);
    }
    public static boolean isBlacklisted(net.minecraft.world.item.Item item) {
        return get("#blacklistIds", DEFAULT_IDS).contains(item.getRegistryName());
    }
    private static final Logger LOGGER = LogManager.getLogger("BetterDurabilityCommunity");
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("betterdurability", "policy_sync"), () -> "1", "1"::equals, "1"::equals);
    private static volatile Map<String, Object> values = Collections.emptyMap();
    private static ForgeConfigSpec spec;

    private PolicyConfig() {}

    public static void bind(ForgeConfigSpec configSpec, IEventBus bus) {
        spec = configSpec;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(PolicyConfig::registerCommands);
        CHANNEL.registerMessage(0, Update.class, (message, buffer) -> buffer.writeUtf(message.toml, 1048576),
                buffer -> new Update(buffer.readUtf(1048576)), PolicyConfig::receive,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        bus.addListener((ModConfigEvent.Loading event) -> refresh(event.getConfig(), false));
        bus.addListener((ModConfigEvent.Reloading event) -> refresh(event.getConfig(), true));
    }

    private static void registerCommands(net.minecraftforge.event.RegisterCommandsEvent event) {
        event.getDispatcher().register(net.minecraft.commands.Commands.literal("betterdurability")
                .then(net.minecraft.commands.Commands.literal("reload").requires(source -> source.hasPermission(2))
                        .executes(context -> {
                            var source = context.getSource();
                            for (ModConfig config : net.minecraftforge.fml.config.ConfigTracker.INSTANCE.configSets().get(ModConfig.Type.SERVER)) {
                                if (config.getSpec() != spec || !(config.getConfigData() instanceof com.electronwill.nightconfig.core.file.CommentedFileConfig)) continue;
                                try {
                                    String toml = readPolicyFile(config.getFullPath());
                                    apply(toml);
                                    CHANNEL.send(PacketDistributor.ALL.noArg(), new Update(toml));
                                } catch (java.io.IOException | RuntimeException ex) {
                                    source.sendFailure(new net.minecraft.network.chat.TextComponent("Better Durability reload failed: " + ex.getMessage()));
                                    return 0;
                                }
                                source.sendSuccess(new net.minecraft.network.chat.TextComponent("Better Durability configuration reloaded."), true);
                                return 1;
                            }
                            source.sendFailure(new net.minecraft.network.chat.TextComponent("Better Durability server configuration is not loaded."));
                            return 0;
                        })));
    }

    private static String readPolicyFile(java.nio.file.Path path) throws java.io.IOException {
        final int limit = 1048576;
        try (var input = java.nio.file.Files.newInputStream(path)) {
            byte[] data = input.readNBytes(limit + 1);
            if (data.length > limit) throw new java.io.IOException("Configuration exceeds policy packet limit");
            String toml = new String(data, java.nio.charset.StandardCharsets.UTF_8);
            // Forge validates generated comments too. Only data corrections invalidate a user's file.
            boolean[] badValue = {false};
            spec.correct(new TomlParser().parse(toml), (action, keys, previous, corrected) -> badValue[0] = true,
                    (action, keys, previous, corrected) -> {});
            if (badValue[0]) throw new java.io.IOException("Invalid configuration values");
            return toml;
        }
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
        Object blacklist = next.get("gameplay.blacklist");
        next.put("#blacklistIds", blacklist instanceof String ? parseIds((String) blacklist) : DEFAULT_IDS);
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
