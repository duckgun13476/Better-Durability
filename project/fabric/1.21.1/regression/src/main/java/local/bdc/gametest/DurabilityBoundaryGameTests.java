package local.bdc.gametest;

import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class DurabilityBoundaryGameTests implements FabricGameTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void singleOversizedHitReservesDurabilityOnlyOnProtectedItems(GameTestHelper helper) {
        // Entity-independent wear (e.g. automation). GameTest's mock ServerPlayer is
        // permanently creative and vanilla intentionally ignores all its wear.
        var brokenEvents = new AtomicInteger();
        var crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.hurtAndBreak(crossbow.getMaxDamage() + 20, helper.getLevel(), null,
                ignored -> brokenEvents.incrementAndGet());
        helper.assertTrue(crossbow.getCount() == 1 && crossbow.getMaxDamage() - crossbow.getDamageValue() == 4,
                "a single hit across both thresholds retains the crossbow at its four-point reserve");
        helper.assertTrue(brokenEvents.get() == 0, "protected crossing emits no destruction event");
        var bait = new ItemStack(Items.CARROT_ON_A_STICK);
        bait.hurtAndBreak(bait.getMaxDamage() + 20, helper.getLevel(), null,
                ignored -> brokenEvents.incrementAndGet());
        helper.assertTrue(bait.isEmpty() && brokenEvents.get() == 1,
                "the default blacklist preserves vanilla destruction and its event");
        helper.succeed();
    }
}
