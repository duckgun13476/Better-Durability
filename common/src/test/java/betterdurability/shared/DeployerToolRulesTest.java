package betterdurability.shared;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Dependency-free regression for legacy configuration migration and protection short-circuiting. */
public final class DeployerToolRulesTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        List<String> legacy = DeployerToolRules.LEGACY_DEFAULT_CONSUMABLE_ITEM_IDS;
        List<String> current = DeployerToolRules.DEFAULT_CONSUMABLE_ITEM_IDS;
        check(legacy.size() == 15, "legacy defaults changed");
        check(current.size() == 20, "current defaults changed");
        check(DeployerToolRules.isConsumable(legacy, "minecraft:wooden_pickaxe"), "legacy item was removed");
        check(DeployerToolRules.isConsumable(legacy, "ae2:fluix_pickaxe"), "legacy defaults must receive AE2 compatibility");
        check(!DeployerToolRules.isConsumable(Collections.singletonList("minecraft:wooden_pickaxe"), "ae2:fluix_pickaxe"),
                "custom list must not receive defaults");
        check(DeployerToolRules.isConsumable(current, "ae2:fluix_pickaxe"), "current list matching changed");
        List<String> reordered = new ArrayList<>(legacy);
        Collections.swap(reordered, 0, 1);
        check(DeployerToolRules.effectiveConsumableItemIds(reordered) == reordered,
                "reordered custom list must not be migrated");

        AtomicInteger probes = new AtomicInteger();
        check(!DeployerToolRules.protectsEnchantedItem(false, () -> { probes.incrementAndGet(); return true; }),
                "disabled protection changed");
        check(probes.get() == 0, "protection-first path lost short-circuit");
        check(DeployerToolRules.protectsEnchantedItem(true, () -> true), "enchanted item should be protected");
        check(!DeployerToolRules.protectsEnchantedItem(true, () -> false), "unenchanted item should remain consumable");

        probes.set(0);
        check(!DeployerToolRules.protectsEnchantedItem(() -> { probes.incrementAndGet(); return false; },
                () -> { probes.addAndGet(10); return true; }), "unenchantable item should remain consumable");
        check(probes.get() == 1, "enchantment-first path lost short-circuit");
        check(DeployerToolRules.protectsEnchantedItem(() -> true, () -> true), "legacy order should protect enchanted item");
        System.out.println("DeployerToolRules: 14 checks passed");
    }
}
