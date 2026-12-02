package local.bdc.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class VeinMiningTests implements FabricGameTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void originalStopPredicateTracksThresholdAndRepair(GameTestHelper helper) throws Exception {
        var configType = Class.forName("com.illusivesoulworks.veinmining.common.config.VeinMiningConfig");
        var server = configType.getField("SERVER").get(null);
        var limit = server.getClass().getField("limitedByDurability").get(server);
        var setter = limit.getClass().getMethod("set", Object.class);
        var previous = limit.getClass().getMethod("get").invoke(limit);
        try {
            setter.invoke(limit, false);
            var stop = Class.forName("com.illusivesoulworks.veinmining.common.veinmining.logic.VeinMiningLogic")
                    .getDeclaredMethod("stopVeining", ItemStack.class);
            stop.setAccessible(true);
            ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
            tool.setDamageValue(tool.getMaxDamage() - 3);
            helper.assertTrue(!(boolean) stop.invoke(null, tool), "healthy tool continues");
            tool.hurtAndBreak(1, helper.getLevel(), null, ignored -> {});
            helper.assertTrue(!tool.isEmpty() && tool.getMaxDamage() - tool.getDamageValue() == 2 &&
                    (boolean) stop.invoke(null, tool), "BDC threshold stops the actual upstream predicate");
            tool.setDamageValue(0);
            helper.assertTrue(!(boolean) stop.invoke(null, tool), "repaired tool resumes");
        } finally {
            setter.invoke(limit, previous);
        }
        helper.succeed();
    }
}
