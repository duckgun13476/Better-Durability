package local.bdc.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;

public final class FrostWalkerGameTests implements FabricGameTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void brokenBootsCanRemoveAnAlreadyActiveSoulSpeedBonus(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var ground = new BlockPos(1, 1, 1);
        helper.setBlock(ground, Blocks.SOUL_SOIL);
        var stand = helper.absolutePos(ground);
        player.setPos(stand.getX() + 0.5, stand.getY() + 1, stand.getZ() + 0.5);
        player.setOnGround(true);
        var boots = new ItemStack(Items.IRON_BOOTS);
        boots.enchant(helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.SOUL_SPEED), 1);
        double base = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        EnchantmentHelper.runLocationChangedEffects(helper.getLevel(), boots, player, EquipmentSlot.FEET);
        helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) > base,
                "healthy boots activate the native Soul Speed bonus");
        boots.setDamageValue(boots.getMaxDamage() - 1);
        EnchantmentHelper.stopLocationBasedEffects(boots, player, EquipmentSlot.FEET);
        helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - base) < 0.000001,
                "cleanup on broken boots removes the previous movement modifier");
        EnchantmentHelper.runLocationChangedEffects(helper.getLevel(), boots, player, EquipmentSlot.FEET);
        helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - base) < 0.000001,
                "broken boots do not reactivate Soul Speed on the same soil");
        helper.succeed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void frostWalkerFreezesWaterOnlyWhileBootsAreUsable(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var origin = new BlockPos(1, 1, 1);
        var water = origin.east();
        var stand = helper.absolutePos(origin);
        helper.setBlock(origin, Blocks.STONE);
        helper.setBlock(water.above(), Blocks.AIR);
        player.setPos(stand.getX() + 0.5, stand.getY() + 1, stand.getZ() + 0.5);
        player.setOnGround(true);
        var boots = new ItemStack(Items.IRON_BOOTS);
        boots.enchant(helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.FROST_WALKER), 1);
        player.setItemSlot(EquipmentSlot.FEET, boots);

        for (int phase = 0; phase < 3; phase++) {
            boots.setDamageValue(phase == 1 ? boots.getMaxDamage() - 1 : 0);
            helper.setBlock(water, Blocks.WATER);
            EnchantmentHelper.runLocationChangedEffects(helper.getLevel(), player);
            helper.assertTrue(helper.getBlockState(water).is(phase == 1 ? Blocks.WATER : Blocks.FROSTED_ICE),
                    switch (phase) {
                        case 0 -> "intact enchanted boots freeze a water source";
                        case 1 -> "the same boots must not freeze water when broken";
                        default -> "repair reactivates Frost Walker";
                    });
        }
        helper.succeed();
    }
}
