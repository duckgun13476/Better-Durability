package local.bdc.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class VeinMiningTests implements FabricGameTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void stopPredicateTracksActualDurabilityTransitions(GameTestHelper helper) throws Exception {
        Class<?> config = Class.forName("top.theillusivec4.veinmining.config.VeinMiningConfig$VeinMining");
        Field limit = config.getField("limitedByDurability");
        boolean original = limit.getBoolean(null);
        try {
            // Isolate BDC's guard from the upstream configurable vanilla break threshold.
            limit.setBoolean(null, false);
            Method stop = Class.forName("top.theillusivec4.veinmining.veinmining.logic.VeinMiningLogic")
                    .getDeclaredMethod("stopVeining", ItemStack.class);
            stop.setAccessible(true);
            ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
            tool.setDamageValue(tool.getMaxDamage() - 3);
            if ((boolean) stop.invoke(null, tool)) throw new AssertionError("Healthy pickaxe blocked");
            tool.hurtAndBreak(1, helper.makeMockPlayer(), p -> {});
            if (!(boolean) stop.invoke(null, tool)) throw new AssertionError("Broken pickaxe allowed");
            tool.setDamageValue(0);
            if ((boolean) stop.invoke(null, tool)) throw new AssertionError("Repaired pickaxe blocked");
        } finally {
            limit.setBoolean(null, original);
        }
        helper.succeed();
    }
}
