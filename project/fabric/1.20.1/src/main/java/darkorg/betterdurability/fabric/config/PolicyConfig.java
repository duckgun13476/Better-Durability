package darkorg.betterdurability.fabric.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** Server-authoritative immutable gameplay configuration, mirrored to connected clients. */
public final class PolicyConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("BetterDurabilityCommunity");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final ResourceLocation CHANNEL = new ResourceLocation("betterdurability", "policy_sync");
    private static final int MAX_PACKET_BYTES = 1_048_576;
    private static final String DEFAULT_BLACKLIST = "minecraft:carrot_on_a_stick,minecraft:warped_fungus_on_a_stick";
    private static final String LEGACY_DEPLOYER_ITEMS = "minecraft:wooden_sword,minecraft:wooden_shovel,minecraft:wooden_pickaxe,minecraft:wooden_axe,minecraft:wooden_hoe,minecraft:stone_sword,minecraft:stone_shovel,minecraft:stone_pickaxe,minecraft:stone_axe,minecraft:stone_hoe,minecraft:iron_sword,minecraft:iron_shovel,minecraft:iron_pickaxe,minecraft:iron_axe,minecraft:iron_hoe";
    private static final String DEFAULT_DEPLOYER_ITEMS = LEGACY_DEPLOYER_ITEMS
            + ",ae2:fluix_sword,ae2:fluix_shovel,ae2:fluix_pickaxe,ae2:fluix_axe,ae2:fluix_hoe";
    private static final Set<String> AE2_FLUIX_TOOL_IDS = Set.of("ae2:fluix_sword", "ae2:fluix_shovel",
            "ae2:fluix_pickaxe", "ae2:fluix_axe", "ae2:fluix_hoe");
    private static final AtomicBoolean INITIALIZED = new AtomicBoolean();
    private static volatile Snapshot serverSnapshot = defaultSnapshot();
    private static volatile Snapshot clientMirror = serverSnapshot;
    private static volatile Path configPath;
    private static volatile MinecraftServer activeServer;
    private static volatile ConfigWatcher watcher;

    private PolicyConfig() {}

    public static void init() {
        if (!INITIALIZED.compareAndSet(false, true)) return;
        configPath = FabricLoader.getInstance().getConfigDir().resolve("betterdurability-gameplay.json");
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            activeServer = server;
            reload(server, false);
            startWatcher(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (activeServer == server) {
                stopWatcher();
                serverSnapshot = defaultSnapshot();
                clientMirror = serverSnapshot;
                activeServer = null;
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendSnapshot(handler.player));
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("betterdurability")
                        .then(Commands.literal("reload")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> reload(context.getSource().getServer(), true) ? 1 : 0))));
    }

    static ResourceLocation channelId() {
        return CHANNEL;
    }

    static int maxPacketBytes() {
        return MAX_PACKET_BYTES;
    }

    static void applyClientSnapshot(String json) {
        try {
            if (json.getBytes(StandardCharsets.UTF_8).length > MAX_PACKET_BYTES) {
                throw new IllegalArgumentException("Policy snapshot exceeds packet limit");
            }
            clientMirror = parseAndValidate(json);
            LOGGER.info("[Better Durability] Applied live server policy update");
        } catch (RuntimeException exception) {
            LOGGER.error("[Better Durability] Rejected invalid server policy update", exception);
        }
    }

    static void resetClientMirror() {
        clientMirror = defaultSnapshot();
    }

    private static Snapshot effectiveSnapshot() {
        // Singleplayer shares a JVM; a delayed network callback only owns the mirror.
        return activeServer != null ? serverSnapshot : clientMirror;
    }

    public static double get(String path, double fallback) {
        Snapshot current = effectiveSnapshot();
        return switch (path) {
            case "gameplay.defaultItemDestroySpeed" -> current.defaultItemDestroySpeed;
            case "gameplay.defaultItemBrokenDestroySpeed" -> current.defaultItemBrokenDestroySpeed;
            default -> fallback;
        };
    }

    public static boolean getBoolean(String path, boolean fallback) {
        Snapshot current = effectiveSnapshot();
        return "gameplay.protectEnchantedItems".equals(path) ? current.protectEnchantedItems : fallback;
    }

    public static String getString(String path, String fallback) {
        Snapshot current = effectiveSnapshot();
        return switch (path) {
            case "gameplay.blacklist" -> current.blacklistIds;
            case "gameplay.deployerConsumableItems" -> current.deployerConsumableIds;
            default -> fallback;
        };
    }

    public static boolean isBlacklisted(Item item) {
        return effectiveSnapshot().blacklist.contains(item);
    }

    public static boolean isDeployerConsumable(Item item) {
        return effectiveSnapshot().deployerConsumables.contains(item);
    }

    public static boolean protectEnchantedItems() {
        return effectiveSnapshot().protectEnchantedItems;
    }

    private static boolean reload(MinecraftServer server, boolean broadcast) {
        if (server == null || activeServer != server) return false;
        try {
            Files.createDirectories(configPath.getParent());
            if (Files.notExists(configPath)) {
                Files.writeString(configPath, GSON.toJson(defaults()) + System.lineSeparator(), StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            }
            String contents = Files.readString(configPath, StandardCharsets.UTF_8);
            if (contents.getBytes(StandardCharsets.UTF_8).length > MAX_PACKET_BYTES) {
                throw new IllegalArgumentException("Config exceeds 1 MiB");
            }
            Snapshot next = parseAndValidate(contents);
            if (next.serialized.getBytes(StandardCharsets.UTF_8).length > MAX_PACKET_BYTES) {
                throw new IllegalArgumentException("Policy snapshot exceeds packet limit");
            }
            serverSnapshot = next;
            LOGGER.info("[Better Durability] Applied config from {}", configPath.toAbsolutePath());
            if (broadcast) broadcastSnapshot(server);
            return true;
        } catch (IOException | RuntimeException exception) {
            LOGGER.error("[Better Durability] Could not reload config from {}", configPath.toAbsolutePath(), exception);
            return false;
        }
    }

    private static Snapshot parseAndValidate(String json) {
        JsonElement parsed = JsonParser.parseString(json);
        if (!parsed.isJsonObject()) throw new IllegalArgumentException("Configuration root must be an object");
        JsonObject next = defaults();
        merge(next, parsed.getAsJsonObject());
        validateNumber(next, "defaultItemDestroySpeed", 1.0, Double.MAX_VALUE);
        validateNumber(next, "defaultItemBrokenDestroySpeed", 0.0, Double.MAX_VALUE);
        validateString(next, "blacklist");
        validateString(next, "deployerConsumableItems");
        validateBoolean(next, "protectEnchantedItems");
        JsonObject gameplay = next.getAsJsonObject("gameplay");
        String blacklistIds = gameplay.get("blacklist").getAsString();
        String deployerIds = gameplay.get("deployerConsumableItems").getAsString();
        Set<Item> blacklist = parseItems(blacklistIds);
        Set<Item> deployerConsumables = parseItems(deployerIds);
        if (withoutWhitespace(deployerIds).equals(LEGACY_DEPLOYER_ITEMS)) {
            Set<Item> compatible = new HashSet<>(deployerConsumables);
            compatible.addAll(parseItems(String.join(",", AE2_FLUIX_TOOL_IDS)));
            deployerConsumables = Collections.unmodifiableSet(compatible);
        }
        return new Snapshot(gameplay.get("defaultItemDestroySpeed").getAsDouble(),
                gameplay.get("defaultItemBrokenDestroySpeed").getAsDouble(), blacklistIds, deployerIds,
                gameplay.get("protectEnchantedItems").getAsBoolean(), blacklist, deployerConsumables,
                GSON.toJson(next));
    }

    private static void validateNumber(JsonObject root, String key, double minimum, double maximum) {
        JsonElement value = root.getAsJsonObject("gameplay").get(key);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) throw new IllegalArgumentException(key + " must be numeric");
        double number = value.getAsDouble();
        if (!Double.isFinite(number) || number < minimum || number > maximum) throw new IllegalArgumentException(key + " is out of range");
    }

    private static void validateString(JsonObject root, String key) {
        JsonElement value = root.getAsJsonObject("gameplay").get(key);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) throw new IllegalArgumentException(key + " must be a string");
    }

    private static void validateBoolean(JsonObject root, String key) {
        JsonElement value = root.getAsJsonObject("gameplay").get(key);
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) throw new IllegalArgumentException(key + " must be a boolean");
    }

    private static void merge(JsonObject destination, JsonObject source) {
        for (var entry : source.entrySet()) {
            JsonElement current = destination.get(entry.getKey());
            JsonElement incoming = entry.getValue();
            if (current != null && current.isJsonObject() && incoming.isJsonObject()) {
                merge(current.getAsJsonObject(), incoming.getAsJsonObject());
            } else {
                destination.add(entry.getKey(), incoming.deepCopy());
            }
        }
    }

    private static JsonObject defaults() {
        JsonObject root = new JsonObject();
        JsonObject gameplay = new JsonObject();
        gameplay.addProperty("defaultItemDestroySpeed", 1.0);
        gameplay.addProperty("defaultItemBrokenDestroySpeed", 1.0);
        gameplay.addProperty("blacklist", DEFAULT_BLACKLIST);
        gameplay.addProperty("deployerConsumableItems", DEFAULT_DEPLOYER_ITEMS);
        gameplay.addProperty("protectEnchantedItems", true);
        root.add("gameplay", gameplay);
        return root;
    }

    private static Snapshot defaultSnapshot() {
        return parseAndValidate(GSON.toJson(defaults()));
    }

    private static Set<Item> parseItems(String raw) {
        Set<Item> items = new HashSet<>();
        int tokenStart = 0;
        for (int index = 0; index <= raw.length(); index++) {
            if (index != raw.length() && raw.charAt(index) != ',') continue;
            String token = withoutWhitespace(raw.substring(tokenStart, index));
            tokenStart = index + 1;
            if (token.isEmpty()) continue;
            ResourceLocation id = ResourceLocation.tryParse(token);
            if (id == null) {
                LOGGER.warn("[Better Durability] Ignoring malformed item id in config: {}", token);
                continue;
            }
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item == Items.AIR && !id.equals(BuiltInRegistries.ITEM.getKey(Items.AIR))) {
                LOGGER.warn("[Better Durability] Ignoring unknown item id in config: {}", token);
                continue;
            }
            items.add(item);
        }
        return Collections.unmodifiableSet(items);
    }

    private static String withoutWhitespace(String value) {
        StringBuilder compact = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (!Character.isWhitespace(character)) compact.append(character);
        }
        return compact.toString();
    }

    private static void sendSnapshot(net.minecraft.server.level.ServerPlayer player) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        buffer.writeByteArray(serverSnapshot.serialized.getBytes(StandardCharsets.UTF_8));
        ServerPlayNetworking.send(player, CHANNEL, buffer);
    }

    private static void broadcastSnapshot(MinecraftServer server) {
        server.execute(() -> {
            if (activeServer == server) {
                server.getPlayerList().getPlayers().forEach(PolicyConfig::sendSnapshot);
            }
        });
    }

    private static void startWatcher(MinecraftServer server) {
        stopWatcher();
        try {
            ConfigWatcher next = new ConfigWatcher(server, configPath);
            watcher = next;
            next.start();
        } catch (IllegalStateException exception) {
            LOGGER.error("[Better Durability] Config file watcher could not start", exception);
        }
    }

    private static void stopWatcher() {
        ConfigWatcher current = watcher;
        watcher = null;
        if (current != null) current.close();
    }

    private static final class ConfigWatcher extends Thread implements AutoCloseable {
        private final MinecraftServer server;
        private final Path file;
        private final java.nio.file.WatchService watchService;

        private ConfigWatcher(MinecraftServer server, Path file) {
            super("BetterDurability-ConfigWatcher");
            this.server = server;
            this.file = file;
            setDaemon(true);
            try {
                watchService = file.getParent().getFileSystem().newWatchService();
                file.getParent().register(watchService, java.nio.file.StandardWatchEventKinds.ENTRY_CREATE,
                        java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY, java.nio.file.StandardWatchEventKinds.ENTRY_DELETE);
            } catch (IOException exception) {
                throw new IllegalStateException("Could not watch BetterDurability config directory", exception);
            }
        }

        @Override
        public void run() {
            try {
                while (!isInterrupted()) {
                    java.nio.file.WatchKey key = watchService.take();
                    boolean changed = key.pollEvents().stream().anyMatch(event -> event.context() instanceof Path
                            && event.context().equals(file.getFileName()));
                    if (!key.reset()) return;
                    if (changed) {
                        Thread.sleep(100);
                        server.execute(() -> {
                            if (activeServer == server) reload(server, true);
                        });
                    }
                }
            } catch (InterruptedException ignored) {
                interrupt();
            } catch (java.nio.file.ClosedWatchServiceException ignored) {
                // Expected during server shutdown.
            } catch (RuntimeException exception) {
                LOGGER.error("[Better Durability] Config watcher stopped unexpectedly", exception);
            }
        }

        @Override
        public void close() {
            interrupt();
            try {
                watchService.close();
            } catch (IOException exception) {
                LOGGER.warn("Could not close BetterDurability config watcher", exception);
            }
        }
    }

    private static final class Snapshot {
        private final double defaultItemDestroySpeed;
        private final double defaultItemBrokenDestroySpeed;
        private final String blacklistIds;
        private final String deployerConsumableIds;
        private final boolean protectEnchantedItems;
        private final Set<Item> blacklist;
        private final Set<Item> deployerConsumables;
        private final String serialized;

        private Snapshot(double defaultItemDestroySpeed, double defaultItemBrokenDestroySpeed,
                         String blacklistIds, String deployerConsumableIds, boolean protectEnchantedItems,
                         Set<Item> blacklist, Set<Item> deployerConsumables, String serialized) {
            this.defaultItemDestroySpeed = defaultItemDestroySpeed;
            this.defaultItemBrokenDestroySpeed = defaultItemBrokenDestroySpeed;
            this.blacklistIds = blacklistIds;
            this.deployerConsumableIds = deployerConsumableIds;
            this.protectEnchantedItems = protectEnchantedItems;
            this.blacklist = blacklist;
            this.deployerConsumables = deployerConsumables;
            this.serialized = serialized;
        }
    }
}
