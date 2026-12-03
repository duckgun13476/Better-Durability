package betterdurability.shared;

/** Dependency-free boundary checks for common durability arithmetic. */
public final class DurabilityThresholdRulesTest {
    private static void check(boolean expected, boolean actual, String label) {
        if (expected != actual) throw new AssertionError(label + ": expected " + expected + ", got " + actual);
    }

    private static void check(int expected, int actual, String label) {
        if (expected != actual) throw new AssertionError(label + ": expected " + expected + ", got " + actual);
    }

    public static void main(String[] args) {
        check(false, DurabilityThresholdRules.isAtOrBelow(100, 97, 2), "one above threshold");
        check(true, DurabilityThresholdRules.isAtOrBelow(100, 98, 2), "at threshold");
        check(true, DurabilityThresholdRules.isAtOrBelow(100, 99, 2), "below threshold");
        check(false, DurabilityThresholdRules.isAtOrBelow(100, 98, 0), "disabled threshold");

        check(false, DurabilityThresholdRules.willBeAtOrBelow(100, 97, 0, 2), "no incoming loss");
        check(true, DurabilityThresholdRules.willBeAtOrBelow(100, 97, 1, 2), "crossing threshold");
        check(true, DurabilityThresholdRules.willBeAtOrBelow(100, 97, 3, 2), "crossing below threshold");

        check(false, DurabilityThresholdRules.isBroken(1, 1, DurabilityThresholdRules.Family.TOOL),
                "protect threshold exceeds max durability");
        check(true, DurabilityThresholdRules.isBroken(2, 2, DurabilityThresholdRules.Family.TOOL),
                "broken at family threshold");
        check(false, DurabilityThresholdRules.isBroken(2, 3, DurabilityThresholdRules.Family.TOOL),
                "not broken above family threshold");
        check(0, DurabilityThresholdRules.protectedDurability(1, DurabilityThresholdRules.Family.TOOL),
                "no protection for short-lived item");
        check(1, DurabilityThresholdRules.protectedDurability(2, DurabilityThresholdRules.Family.TOOL),
                "family protected durability");
        check(true, DurabilityThresholdRules.isBroken(20, 9, DurabilityThresholdRules.Family.CROSSBOW),
                "crossbow threshold");
        check(9, DurabilityThresholdRules.MAX_BROKEN_THRESHOLD, "highest family threshold");
        System.out.println("DurabilityThresholdRules: 14 checks passed");
    }
}
