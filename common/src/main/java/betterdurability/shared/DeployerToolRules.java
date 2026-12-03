package betterdurability.shared;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Loader-neutral defaults and decisions for Create Deployer tool consumption. */
public final class DeployerToolRules {
    public static final List<String> LEGACY_DEFAULT_CONSUMABLE_ITEM_IDS;
    public static final List<String> DEFAULT_CONSUMABLE_ITEM_IDS;
    public static final List<String> AE2_FLUIX_ITEM_IDS;
    public static final String LEGACY_DEFAULT_CONSUMABLE_ITEM_IDS_CSV;
    public static final String DEFAULT_CONSUMABLE_ITEM_IDS_CSV;

    static {
        List<String> legacy = new ArrayList<String>();
        List<String> expanded = new ArrayList<String>();
        for (String material : Arrays.asList("wooden", "stone", "iron")) {
            for (String tool : Arrays.asList("sword", "shovel", "pickaxe", "axe", "hoe")) {
                String id = "minecraft:" + material + "_" + tool;
                legacy.add(id);
                expanded.add(id);
            }
        }
        LEGACY_DEFAULT_CONSUMABLE_ITEM_IDS = Collections.unmodifiableList(legacy);
        List<String> ae2 = Arrays.asList("ae2:fluix_sword", "ae2:fluix_shovel", "ae2:fluix_pickaxe",
                "ae2:fluix_axe", "ae2:fluix_hoe");
        AE2_FLUIX_ITEM_IDS = Collections.unmodifiableList(ae2);
        expanded.addAll(ae2);
        DEFAULT_CONSUMABLE_ITEM_IDS = Collections.unmodifiableList(expanded);
        LEGACY_DEFAULT_CONSUMABLE_ITEM_IDS_CSV = String.join(",", LEGACY_DEFAULT_CONSUMABLE_ITEM_IDS);
        DEFAULT_CONSUMABLE_ITEM_IDS_CSV = String.join(",", DEFAULT_CONSUMABLE_ITEM_IDS);
    }

    private DeployerToolRules() {}

    /** Retain the existing migration: only an unchanged legacy default expands to the current defaults. */
    public static List<? extends String> effectiveConsumableItemIds(List<? extends String> configuredIds) {
        return isLegacyDefaultList(configuredIds)
                ? DEFAULT_CONSUMABLE_ITEM_IDS : configuredIds;
    }

    /** Match the old TOML default exactly, including item order. */
    public static boolean isLegacyDefaultList(Object configuredIds) {
        return LEGACY_DEFAULT_CONSUMABLE_ITEM_IDS.equals(configuredIds);
    }

    public static boolean isConsumable(List<? extends String> configuredIds, String itemId) {
        return effectiveConsumableItemIds(configuredIds).contains(itemId);
    }

    /** Compare a whitespace-normalized serialized config while preserving strict list migration semantics. */
    public static boolean isLegacyDefaultConfiguration(String normalizedIds) {
        return LEGACY_DEFAULT_CONSUMABLE_ITEM_IDS_CSV.equals(normalizedIds);
    }

    public static boolean isAe2FluixTool(String itemId) {
        return AE2_FLUIX_ITEM_IDS.contains(itemId);
    }

    /** Preserve protection short-circuiting: do not inspect the stack unless protection is enabled. */
    public static boolean protectsEnchantedItem(boolean protectEnchantedItems, BooleanSupplier isEnchanted) {
        return protectEnchantedItems && isEnchanted.getAsBoolean();
    }

    /** Preserve callers whose historical order checks enchantment before reading the config value. */
    public static boolean protectsEnchantedItem(BooleanSupplier isEnchanted, BooleanSupplier protectEnchantedItems) {
        return isEnchanted.getAsBoolean() && protectEnchantedItems.getAsBoolean();
    }
}
