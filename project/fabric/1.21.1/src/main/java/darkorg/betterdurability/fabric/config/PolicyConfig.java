package darkorg.betterdurability.fabric.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Server-authoritative gameplay settings. For a manual regression, keep one client connected,
 * change a speed value and blacklist entry in config/betterdurability-gameplay.json, then verify
 * the running server applies both without reconnecting; also verify /betterdurability reload,
 * reconnect delivery, and that disconnect resets the client mirror before joining another server.
 */
public final class PolicyConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("BetterDurabilityCommunity");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MAX_PACKET_BYTES = 1_048_576;
    private static final String DEFAULT_BLACKLIST =
            "minecraft:carrot_on_a_stick,minecraft:warped_fungus_on_a_stick";
    private static final AtomicBoolean INITIALIZED = new AtomicBoolean();
    private static final ResourceLocation SYNC_ID = ResourceLocation.fromNamespaceAndPath("betterdurability", "policy_sync");
    private static final CustomPacketPayload.Type<PolicySyncPayload> SYNC_TYPE =
            new CustomPacketPayload.Type<>(SYNC_ID);
    private static final StreamCodec<RegistryFriendlyByteBuf, PolicySyncPayload> SYNC_CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeByteArray(payload.utf8Json),
            buffer -> new PolicySyncPayload(buffer.readByteArray(MAX_PACKET_BYTES)));

    private static volatile Snapshot serverSnapshot = defaultsSnapshot();
    private static volatile Snapshot clientMirror = serverSnapshot;
    private static volatile Path configPath;
    private static volatile MinecraftServer activeServer;
    private static volatile ConfigWatcher watcher;

    private PolicyConfig() {}

    public static void init() {
        if (!INITIALIZED.compareAndSet(false, true)) return;

        PayloadTypeRegistry.playS2C().register(SYNC_TYPE, SYNC_CODEC);
        configPath = FabricLoader.getInstance().getConfigDir().resolve("betterdurability-gameplay.json");
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            activeServer = server;
            reload(server, false);
            startWatcher(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (activeServer == server) {
                stopWatcher();
                serverSnapshot = defaultsSnapshot();
                clientMirror = serverSnapshot;
                activeServer = null;
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendSnapshot(handler.player));
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("betterdurability")
                        .then(Commands.literal("reload")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> {
                                    boolean applied = reload(context.getSource().getServer(), true);
                                    context.getSource().sendSuccess(
                                            () -> net.minecraft.network.chat.Component.literal(applied
                                                    ? "Better Durability configuration reloaded"
                                                    : "Better Durability configuration reload failed"), true);
                                    return applied ? 1 : 0;
                                }))));
    }

    /** Returns the server-owned setting while hosting; otherwise returns the last server mirror. */
    public static double get(String path, double fallback) {
        Snapshot current = effectiveSnapshot();
        return switch (path) {
            case "gameplay.defaultItemDestroySpeed" -> current.defaultItemDestroySpeed;
            case "gameplay.defaultItemBrokenDestroySpeed" -> current.defaultItemBrokenDestroySpeed;
            default -> fallback;
        };
    }

    /** True when this stack's item is listed in gameplay.blacklist. */
    public static boolean isBlacklisted(ItemStack stack) {
        return stack != null && !stack.isEmpty() && effectiveSnapshot().blacklist.contains(stack.getItem());
    }

    static CustomPacketPayload.Type<PolicySyncPayload> syncType() {
        return SYNC_TYPE;
    }

    static void applyClientSnapshot(byte[] encodedJson) {
        try {
            if (encodedJson.length > MAX_PACKET_BYTES) {
                throw new IllegalArgumentException("Policy snapshot exceeds packet limit");
            }
            String json = new String(encodedJson, StandardCharsets.UTF_8);
            Snapshot next = parseAndValidate(json);
            if (next.serialized.getBytes(StandardCharsets.UTF_8).length > MAX_PACKET_BYTES) {
                throw new IllegalArgumentException("Policy snapshot exceeds packet limit");
            }
            clientMirror = next;
            LOGGER.info("[Better Durability] Applied live server policy update");
        } catch (RuntimeException exception) {
            LOGGER.error("[Better Durability] Rejected invalid server policy update", exception);
        }
    }

    static void resetClientMirror() {
        clientMirror = defaultsSnapshot();
    }

    private static Snapshot effectiveSnapshot() {
        // The integrated server is authoritative even if its client receives a delayed sync packet.
        return activeServer != null ? serverSnapshot : clientMirror;
    }

    private static boolean reload(MinecraftServer server, boolean broadcast) {
        if (server == null || activeServer != server) return false;
        try {
            Files.createDirectories(configPath.getParent());
            if (Files.notExists(configPath)) {
                Files.writeString(configPath, GSON.toJson(defaults()) + System.lineSeparator(),
                        StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            }
            String contents = Files.readString(configPath, StandardCharsets.UTF_8);
            if (contents.getBytes(StandardCharsets.UTF_8).length > MAX_PACKET_BYTES) {
                throw new IllegalArgumentException("Config exceeds 1 MiB");
            }
            Snapshot next = parseAndValidate(contents);
            if (next.serialized.getBytes(StandardCharsets.UTF_8).length > MAX_PACKET_BYTES) {
                throw new IllegalArgumentException("Policy snapshot exceeds packet limit");
            }

            // Every field and parsed set is replaced together only after complete validation.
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

        JsonObject merged = defaults();
        merge(merged, parsed.getAsJsonObject());
        validateNumber(merged, "defaultItemDestroySpeed", 1.0);
        validateNumber(merged, "defaultItemBrokenDestroySpeed", 0.0);
        validateString(merged, "blacklist");

        JsonObject gameplay = merged.getAsJsonObject("gameplay");
        double defaultSpeed = gameplay.get("defaultItemDestroySpeed").getAsDouble();
        double brokenSpeed = gameplay.get("defaultItemBrokenDestroySpeed").getAsDouble();
        String blacklistIds = gameplay.get("blacklist").getAsString();
        Set<Item> blacklist = parseItems(blacklistIds);

        // Normalize the payload to supported common settings. Optional-mod-specific legacy fields
        // are ignored and never become common defaults or compatibility behavior.
        JsonObject normalized = defaults();
        JsonObject normalizedGameplay = normalized.getAsJsonObject("gameplay");
        normalizedGameplay.addProperty("defaultItemDestroySpeed", defaultSpeed);
        normalizedGameplay.addProperty("defaultItemBrokenDestroySpeed", brokenSpeed);
        normalizedGameplay.addProperty("blacklist", blacklistIds);
        return new Snapshot(defaultSpeed, brokenSpeed, blacklist, GSON.toJson(normalized));
    }

    private static void validateNumber(JsonObject root, String key, double minimum) {
        JsonElement value = root.getAsJsonObject("gameplay").get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException(key + " must be numeric");
        }
        double number = value.getAsDouble();
        if (!Double.isFinite(number) || number < minimum) {
            throw new IllegalArgumentException(key + " is out of range");
        }
    }

    private static void validateString(JsonObject root, String key) {
        JsonElement value = root.getAsJsonObject("gameplay").get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException(key + " must be a string");
        }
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
        root.add("gameplay", gameplay);
        return root;
    }

    private static Snapshot defaultsSnapshot() {
        return parseAndValidate(GSON.toJson(defaults()));
    }

    private static Set<Item> parseItems(String raw) {
        Set<Item> items = new HashSet<>();
        int tokenStart = 0;
        for (int index = 0; index <= raw.length(); index++) {
            if (index != raw.length() && raw.charAt(index) != ',') continue;
            String token = trimWhitespace(raw, tokenStart, index);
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

    private static String trimWhitespace(String value, int start, int end) {
        while (start < end && Character.isWhitespace(value.charAt(start))) start++;
        while (end > start && Character.isWhitespace(value.charAt(end - 1))) end--;
        return value.substring(start, end);
    }

    private static void sendSnapshot(net.minecraft.server.level.ServerPlayer player) {
        byte[] json = serverSnapshot.serialized.getBytes(StandardCharsets.UTF_8);
        ServerPlayNetworking.send(player, new PolicySyncPayload(json));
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

    private record Snapshot(double defaultItemDestroySpeed, double defaultItemBrokenDestroySpeed,
                            Set<Item> blacklist, String serialized) {}

    record PolicySyncPayload(byte[] utf8Json) implements CustomPacketPayload {
        PolicySyncPayload {
            if (utf8Json.length > MAX_PACKET_BYTES) throw new IllegalArgumentException("Policy payload exceeds 1 MiB");
            utf8Json = utf8Json.clone();
        }

        @Override
        public Type<PolicySyncPayload> type() {
            return SYNC_TYPE;
        }

        @Override
        public byte[] utf8Json() {
            return utf8Json.clone();
        }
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
                file.getParent().register(watchService,
                        java.nio.file.StandardWatchEventKinds.ENTRY_CREATE,
                        java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY,
                        java.nio.file.StandardWatchEventKinds.ENTRY_DELETE);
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
                    if (changed && activeServer == server) {
                        Thread.sleep(100L);
                        if (activeServer != server) continue;
                        server.execute(() -> {
                            if (activeServer == server) reload(server, true);
                        });
                    }
                }
            } catch (InterruptedException ignored) {
                interrupt();
            } catch (java.nio.file.ClosedWatchServiceException ignored) {
                // Closing the watcher during server shutdown is expected.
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
}
