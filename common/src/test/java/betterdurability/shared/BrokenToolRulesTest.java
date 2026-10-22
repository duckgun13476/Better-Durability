package betterdurability.shared;

/** Dependency-free arithmetic regression; run its main method with assertions independent of JVM flags. */
public final class BrokenToolRulesTest {
    private static void check(float base, float cap, float expected) {
        float actual = BrokenToolRules.miningSpeed(base, cap);
        if (actual != expected) throw new AssertionError(base + ", " + cap + ": " + actual);
    }
    public static void main(String[] args) {
        check(2F, 4F, 0.5F);  // Weak tools must not get faster.
        check(8F, 4F, 2F);    // Ordinary quarter-speed penalty.
        check(16F, 4F, 4F);   // Exact cap.
        check(1000F, 4F, 4F); // High-stat modded tools.
        check(1000F, 1F, 1F); // Stone pickaxe ineffective on this block.
        check(0F, 4F, 0F);
        if (BrokenToolRules.reduced(20F) != 5F) throw new AssertionError("Melee changed");
        System.out.println("BrokenToolRules: 7 checks passed");
    }
}
