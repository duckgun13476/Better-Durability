package local.bdc.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class FtbUltimineTests implements FabricGameTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void actualToolCheckRejectsOnlyTheBrokenPhase(GameTestHelper helper) throws Exception {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var pick = new ItemStack(Items.IRON_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, pick);
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.IRON_ORE);
        var block = helper.absolutePos(pos);
        var method = Class.forName("dev.ftb.mods.ftbultimine.FTBUltimine")
                .getMethod("isValidTool", Player.class, BlockPos.class, BlockState.class);
        pick.setDamageValue(pick.getMaxDamage() - 3);
        for (int phase = 0; phase < 3; phase++) {
            if (phase == 1) pick.hurtAndBreak(1, helper.getLevel(), player, ignored -> {});
            if (phase == 2) pick.setDamageValue(0);
            if (phase == 1) helper.assertTrue(pick.getDamageValue() == pick.getMaxDamage() - 2,
                    "survival hit must reach the threshold; observed damage=" + pick.getDamageValue());
            helper.assertTrue(!pick.isEmpty() && (boolean) method.invoke(null, player, block, helper.getLevel().getBlockState(block))
                    == (phase != 1), "FTB isValidTool follows the same held pickaxe in phase " + phase);
        }
        helper.succeed();
    }
}
