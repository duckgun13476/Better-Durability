package PinkCats.betterdurability.setup;

import com.google.common.collect.ImmutableList;
import PinkCats.betterdurability.BetterDurability;
import PinkCats.betterdurability.network.PolicySyncPayload;
import PinkCats.betterdurability.util.VanillaDamageableType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = BetterDurability.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ConfigurationHandler {
    public static final List<String> LEGACY_DEFAULT_DEPLOYER_CONSUMABLE_ITEM_IDS = List.of(
            "minecraft:wooden_sword", "minecraft:wooden_shovel", "minecraft:wooden_pickaxe", "minecraft:wooden_axe", "minecraft:wooden_hoe",
            "minecraft:stone_sword", "minecraft:stone_shovel", "minecraft:stone_pickaxe", "minecraft:stone_axe", "minecraft:stone_hoe",
            "minecraft:iron_sword", "minecraft:iron_shovel", "minecraft:iron_pickaxe", "minecraft:iron_axe", "minecraft:iron_hoe"
    );
    public static final List<String> DEFAULT_DEPLOYER_CONSUMABLE_ITEM_IDS = List.of(
            "minecraft:wooden_sword", "minecraft:wooden_shovel", "minecraft:wooden_pickaxe", "minecraft:wooden_axe", "minecraft:wooden_hoe",
            "minecraft:stone_sword", "minecraft:stone_shovel", "minecraft:stone_pickaxe", "minecraft:stone_axe", "minecraft:stone_hoe",
            "minecraft:iron_sword", "minecraft:iron_shovel", "minecraft:iron_pickaxe", "minecraft:iron_axe", "minecraft:iron_hoe",
            "ae2:fluix_sword", "ae2:fluix_shovel", "ae2:fluix_pickaxe", "ae2:fluix_axe", "ae2:fluix_hoe"
    );

    public static final String CATEGORY_BLACKLISTS = "blacklists";
    public static final ModConfigSpec SERVER_CONFIG;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_CATEGORY_NAMES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_TYPE_NAMES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLISTED_ITEM_IDS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> WHITELISTED_ITEM_IDS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DEPLOYER_CONSUMABLE_ITEM_IDS;
    public static final ModConfigSpec.BooleanValue PROTECT_ENCHANTED_ITEMS;

    private static volatile PolicySnapshot activePolicy = PolicySnapshot.defaults();

    static {
        ModConfigSpec.Builder serverBuilder = new ModConfigSpec.Builder();

        serverBuilder.comment("Blacklist things, loved by server owners ;)").push(CATEGORY_BLACKLISTS);
        DISABLED_CATEGORY_NAMES = serverBuilder.comment("List of disabled damage protection categories. Available: TOOL, ARMOR, SHIELD.")
                .defineList("disabledCategoryNames", ImmutableList.of(), obj -> true);
        DISABLED_TYPE_NAMES = serverBuilder.comment("List of disabled damage protection types. Available: AXE, PICKAXE, SHOVEL, HOE, SHEARS, SWORD, FISHING_ROD, FLINT_AND_STEEL, BOW, TRIDENT, CROSSBOW, HELMET, CHESTPLATE, LEGGINGS, BOOTS, SHIELD.")
                .defineList("disabledTypeNames", ImmutableList.of(), obj -> true);
        BLACKLISTED_ITEM_IDS = serverBuilder.comment("List of blacklisted items. Format is modId:itemId, modId can be omitted for vanilla.")
                .defineList("blacklistedItemIds", ImmutableList.of(), obj -> true);
        WHITELISTED_ITEM_IDS = serverBuilder
                .comment("EXPERIMENTAL: Whitelist is intended for items whose types are not included above, such as knives from Farmer's Delight.")
                .comment("Items here will be forcefully protected as long as they are not blacklisted. Their durability will be set to 2 when being about to break.")
                .comment("However, since only the click event is canceled, some illogical situations may occur.")
                .comment("Format is modId:itemId, modId can be omitted for vanilla.")
                .defineList("whitelistedItemIds", ImmutableList.of("lightingwand:wand"), obj -> true);
        serverBuilder.pop();

        serverBuilder.comment("Create Deployer settings").push("deployer");
        DEPLOYER_CONSUMABLE_ITEM_IDS = serverBuilder
                .comment("Tools that disappear when a Create Deployer exhausts them.")
                .comment("All other Deployer tools remain broken and stop the machine. Use fully qualified item IDs.")
                .defineList("consumableItemIds", DEFAULT_DEPLOYER_CONSUMABLE_ITEM_IDS, obj -> obj instanceof String);
        PROTECT_ENCHANTED_ITEMS = serverBuilder
                .comment("Protect enchanted tools even when they are listed as Deployer consumables.")
                .comment("Protected enchanted tools remain broken and stop the machine.")
                .define("protectEnchantedItems", true);
        serverBuilder.pop();

        SERVER_CONFIG = serverBuilder.build();
    }

    private ConfigurationHandler() {
    }

    @SubscribeEvent
    public static void onLoad(ModConfigEvent.Loading event) {
        if (isOurConfig(event)) {
            applyLocalConfig("Loaded", event.getConfig().getFullPath(), false);
        }
    }

    @SubscribeEvent
    public static void onReload(ModConfigEvent.Reloading event) {
        if (isOurConfig(event)) {
            applyLocalConfig("Reloaded", event.getConfig().getFullPath(), true);
        }
    }

    @SubscribeEvent
    public static void onUnload(ModConfigEvent.Unloading event) {
        if (isOurConfig(event)) {
            activePolicy = PolicySnapshot.defaults();
        }
    }

    public static PolicySnapshot activePolicy() {
        return activePolicy;
    }

    public static void applyRemotePolicy(PolicySnapshot policy) {
        if (ServerLifecycleHooks.getCurrentServer() == null) {
            activePolicy = policy;
            BetterDurability.LOGGER.info("Applied live server policy update");
        }
    }

    public static boolean isBlacklisted(Item item, VanillaDamageableType type) {
        PolicySnapshot policy = activePolicy;
        return policy.disabledCategories().contains(type.category)
                || policy.disabledTypes().contains(type)
                || policy.blacklistedItems().contains(BuiltInRegistries.ITEM.getKey(item));
    }

    public static boolean isWhitelisted(Item item) {
        PolicySnapshot policy = activePolicy;
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        return policy.whitelistedItems().contains(itemId) && !policy.blacklistedItems().contains(itemId);
    }

    private static boolean isOurConfig(ModConfigEvent event) {
        return event.getConfig().getSpec() == SERVER_CONFIG;
    }

    private static void applyLocalConfig(String action, Path configPath, boolean broadcast) {
        PolicySnapshot policy = readPolicy();
        activePolicy = policy;
        BetterDurability.LOGGER.info("{} config from {}", action, configPath == null ? "server sync" : configPath.toAbsolutePath());

        if (!broadcast || configPath == null) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            server.execute(() -> PacketDistributor.sendToAllPlayers(PolicySyncPayload.from(activePolicy)));
        }
    }

    private static PolicySnapshot readPolicy() {
        List<? extends String> configuredDeployerIds = DEPLOYER_CONSUMABLE_ITEM_IDS.get();
        List<? extends String> effectiveDeployerIds = configuredDeployerIds.equals(LEGACY_DEFAULT_DEPLOYER_CONSUMABLE_ITEM_IDS)
                ? DEFAULT_DEPLOYER_CONSUMABLE_ITEM_IDS
                : configuredDeployerIds;

        return new PolicySnapshot(
                parseEnums(VanillaDamageableType.Category.class, DISABLED_CATEGORY_NAMES.get()),
                parseEnums(VanillaDamageableType.class, DISABLED_TYPE_NAMES.get()),
                parseItemIds(BLACKLISTED_ITEM_IDS.get(), true),
                parseItemIds(WHITELISTED_ITEM_IDS.get(), true),
                parseItemIds(effectiveDeployerIds, false),
                PROTECT_ENCHANTED_ITEMS.get()
        );
    }

    private static Set<ResourceLocation> parseItemIds(List<? extends String> source, boolean requireRegisteredItem) {
        Set<ResourceLocation> result = new HashSet<>();
        for (String itemId : source) {
            ResourceLocation location = ResourceLocation.tryParse(itemId);
            if (location == null) {
                BetterDurability.LOGGER.error("Invalid ResourceLocation format for item {}", itemId);
                continue;
            }
            if (requireRegisteredItem && BuiltInRegistries.ITEM.get(location) == Items.AIR) {
                BetterDurability.LOGGER.error("Configured item {} does not exist", itemId);
                continue;
            }
            result.add(location);
        }
        return Set.copyOf(result);
    }

    private static <T extends Enum<T>> Set<T> parseEnums(Class<T> type, List<? extends String> source) {
        Set<T> result = new HashSet<>();
        for (String name : source) {
            try {
                result.add(Enum.valueOf(type, name));
            } catch (IllegalArgumentException exception) {
                BetterDurability.LOGGER.error("Configured enum {} in {} does not exist", name, type.getSimpleName());
            }
        }
        return Set.copyOf(result);
    }

    public record PolicySnapshot(
            Set<VanillaDamageableType.Category> disabledCategories,
            Set<VanillaDamageableType> disabledTypes,
            Set<ResourceLocation> blacklistedItems,
            Set<ResourceLocation> whitelistedItems,
            Set<ResourceLocation> deployerConsumableItems,
            boolean protectEnchantedItems
    ) {
        public PolicySnapshot {
            disabledCategories = Set.copyOf(disabledCategories);
            disabledTypes = Set.copyOf(disabledTypes);
            blacklistedItems = Set.copyOf(blacklistedItems);
            whitelistedItems = Set.copyOf(whitelistedItems);
            deployerConsumableItems = Set.copyOf(deployerConsumableItems);
        }

        public static PolicySnapshot defaults() {
            return new PolicySnapshot(Set.of(), Set.of(), Set.of(), Set.of(),
                    parseItemIds(DEFAULT_DEPLOYER_CONSUMABLE_ITEM_IDS, false), true);
        }
    }
}
