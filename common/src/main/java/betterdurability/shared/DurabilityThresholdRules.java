package betterdurability.shared;

/** Loader-neutral durability thresholds and arithmetic shared by game-version adapters. */
public final class DurabilityThresholdRules {
    /** Item families whose broken and protected-durability behavior is supported by current Fabric adapters. */
    public enum Family {
        TOOL(2, 1),
        SHORT_LIVED_TOOL(1, 1),
        FISHING_ROD(5, 2),
        CROSSBOW(9, 4),
        ARMOR(2, 1),
        SHIELD(4, 2),
        OTHER(1, 1);

        private final int brokenThreshold;
        private final int protectedDurability;

        Family(int brokenThreshold, int protectedDurability) {
            this.brokenThreshold = brokenThreshold;
            this.protectedDurability = protectedDurability;
        }

        public int brokenThreshold() {
            return brokenThreshold;
        }

        public int protectedDurability() {
            return protectedDurability;
        }
    }

    public static final int MAX_BROKEN_THRESHOLD = maxBrokenThreshold();

    private static int maxBrokenThreshold() {
        int max = 0;
        for (Family family : Family.values()) max = Math.max(max, family.brokenThreshold());
        return max;
    }

    private DurabilityThresholdRules() { }

    /** Keeps classification and blacklist checks in the caller; only shared threshold arithmetic lives here. */
    public static boolean isBroken(int maxDamage, int remainingDurability, Family family) {
        return maxDamage > family.protectedDurability()
                && remainingDurability <= family.brokenThreshold();
    }

    public static int protectedDurability(int maxDamage, Family family) {
        return maxDamage > family.protectedDurability() ? family.protectedDurability() : 0;
    }

    /** Checks current state without taking ownership of item classification or damageability. */
    public static boolean isAtOrBelow(int maxDamage, int currentDamage, int threshold) {
        return threshold > 0 && maxDamage - currentDamage <= threshold;
    }

    /** Predicts the same threshold check after applying an incoming durability loss. */
    public static boolean willBeAtOrBelow(int maxDamage, int currentDamage, int incomingDamage, int threshold) {
        return threshold > 0 && maxDamage - currentDamage - incomingDamage <= threshold;
    }
}
