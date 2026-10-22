package betterdurability.shared;

/** Shared, Java 8-compatible arithmetic for every loader adapter. */
public final class BrokenToolRules {
    public static final float FACTOR = 0.25F;
    private BrokenToolRules() {}
    public static float reduced(float value) { return value * FACTOR; }
    public static float miningSpeed(float baseSpeed, float stonePickaxeSpeed) {
        return Math.min(reduced(baseSpeed), stonePickaxeSpeed);
    }
}
