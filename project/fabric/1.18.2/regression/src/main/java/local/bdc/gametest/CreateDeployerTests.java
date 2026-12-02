package local.bdc.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.util.UUID;

public final class CreateDeployerTests implements FabricGameTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void deployerConsumesListedToolsAndStallsWithProtectedTools(GameTestHelper test) throws Exception {
        String prefix = "com.simibubi.create.content.kinetics.deployer.";
        Class<?> type = Class.forName(prefix + "DeployerFakePlayer");
        ServerPlayer hand = (ServerPlayer) type.getConstructor(ServerLevel.class, UUID.class)
                .newInstance(test.getLevel(), UUID.randomUUID());
        Class<?> mode = Class.forName(prefix + "DeployerBlockEntity$Mode");
        Method activate = Class.forName(prefix + "DeployerHandler")
                .getDeclaredMethod("activate", type, Vec3.class, BlockPos.class, Vec3.class, mode);
        activate.setAccessible(true);
        Object use = java.util.Arrays.stream(mode.getEnumConstants())
                .filter(value -> ((Enum<?>) value).name().equals("USE")).findFirst().orElseThrow();
        BlockPos target = test.absolutePos(new BlockPos(1, 2, 1));
        Vec3 arm = Vec3.atCenterOf(target.west(2));
        Vec3 direction = new Vec3(1, 0, 0);

        // Create repositions its fake player when it actually executes activateInner.
        Vec3 sentinel = Vec3.atCenterOf(target.above(4));
        hand.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        hand.setPos(sentinel.x, sentinel.y, sentinel.z);
        activate.invoke(null, hand, arm, target, direction, use);
        if (hand.position().equals(sentinel)) throw new AssertionError("Healthy deployer did not run");

        ItemStack wood = new ItemStack(Items.WOODEN_PICKAXE);
        wood.setDamageValue(wood.getMaxDamage() - 3);
        hand.setItemInHand(InteractionHand.MAIN_HAND, wood);
        int[] callbacks = {0};
        wood.hurtAndBreak(1, hand, player -> callbacks[0]++);
        if (!wood.isEmpty() || callbacks[0] != 1) throw new AssertionError("Listed tool not consumed exactly once");

        ItemStack foundBroken = new ItemStack(Items.IRON_PICKAXE);
        foundBroken.setDamageValue(foundBroken.getMaxDamage() - 2);
        hand.setItemInHand(InteractionHand.MAIN_HAND, foundBroken);
        activate.invoke(null, hand, arm, target, direction, use);
        if (!hand.getMainHandItem().isEmpty()) throw new AssertionError("Already broken iron tool retained");

        ItemStack enchanted = new ItemStack(Items.IRON_PICKAXE);
        enchanted.enchant(Enchantments.BLOCK_EFFICIENCY, 1);
        for (ItemStack protectedTool : new ItemStack[]{enchanted, new ItemStack(Items.DIAMOND_PICKAXE)}) {
            protectedTool.setDamageValue(protectedTool.getMaxDamage() - 3);
            hand.setItemInHand(InteractionHand.MAIN_HAND, protectedTool);
            protectedTool.hurtAndBreak(1, hand, player -> {throw new AssertionError("Protected tool destroyed");});
            hand.setPos(sentinel.x, sentinel.y, sentinel.z);
            activate.invoke(null, hand, arm, target, direction, use);
            if (hand.getMainHandItem() != protectedTool || protectedTool.isEmpty()
                    || protectedTool.getDamageValue() != protectedTool.getMaxDamage() - 2
                    || !hand.position().equals(sentinel))
                throw new AssertionError("Broken protected tool was lost or deployer continued");
        }
        test.succeed();
    }
}
