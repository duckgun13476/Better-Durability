package local.bdc.gametest;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Method;
import java.util.UUID;

public final class FtbUltimineTests implements FabricGameTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void nativeEligibilityTracksHeldToolDurability(GameTestHelper test) throws Exception {
        ServerPlayer player = new ServerPlayer(test.getLevel().getServer(), test.getLevel(),
                new GameProfile(UUID.randomUUID(), "BdcUltimineTest"));
        Class<?> type = Class.forName("dev.ftb.mods.ftbultimine.FTBUltimine");
        Object mod = type.getField("instance").get(null);
        Method eligible = type.getMethod("canUltimine", Player.class);
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, pick);
        pick.setDamageValue(pick.getMaxDamage() - 3);
        if (!(boolean) eligible.invoke(mod, player)) throw new AssertionError("Healthy tool rejected");
        pick.hurtAndBreak(1, player, p -> {throw new AssertionError("Tool destroyed");});
        if ((boolean) eligible.invoke(mod, player)) throw new AssertionError("Broken tool admitted");
        pick.setDamageValue(0);
        if (!(boolean) eligible.invoke(mod, player)) throw new AssertionError("Repaired tool rejected");
        test.succeed();
    }
}
