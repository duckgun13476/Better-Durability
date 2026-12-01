package local.bdc.gametest;

import darkorg.betterdurability.fabric.gameplay.BrokenItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

import java.util.concurrent.atomic.AtomicInteger;

/** Runtime tests against the release JAR, kept outside the product source set. */
public final class BdcGameTests {
    @GameTest(structure = "fabric-gametest-api-v1:empty", maxTicks = 80)
    public void durabilityThresholdRetainsItemAndRepairRestoresIt(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(sword.getMaxDamage() - 3);
        AtomicInteger breakCallbacks = new AtomicInteger();

        sword.hurtAndBreak(1, helper.getLevel(), null, ignored -> breakCallbacks.incrementAndGet());

        check(helper, !sword.isEmpty(), "crossing the sword threshold retains the item");
        check(helper, sword.getMaxDamage() - sword.getDamageValue() == 2,
                "sword stops at the configured two-point threshold");
        check(helper, BrokenItems.isBroken(sword), "retained sword is classified broken");
        check(helper, breakCallbacks.get() == 0, "vanilla destructive break callback is suppressed");

        int thresholdDamage = sword.getDamageValue();
        sword.hurtAndBreak(1, helper.getLevel(), null, ignored -> breakCallbacks.incrementAndGet());
        check(helper, sword.getDamageValue() == thresholdDamage,
                "additional durability loss is blocked while broken");
        check(helper, breakCallbacks.get() == 0, "repeat damage does not invoke break callback");

        sword.setDamageValue(0);
        check(helper, !BrokenItems.isBroken(sword), "repair clears the broken state");
        helper.succeed();
    }

    @GameTest(structure = "fabric-gametest-api-v1:empty", maxTicks = 80)
    public void brokenEnchantedToolKeepsDataButDisablesEnchantmentEffect(GameTestHelper helper) {
        Holder<Enchantment> efficiency = helper.getLevel().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY);
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        pickaxe.enchant(efficiency, 3);
        check(helper, EnchantmentHelper.getItemEnchantmentLevel(efficiency, pickaxe) == 3,
                "enchantment is active while the tool is healthy");

        pickaxe.setDamageValue(pickaxe.getMaxDamage() - 2);
        check(helper, BrokenItems.isBroken(pickaxe), "pickaxe reaches its protected broken threshold");
        check(helper, pickaxe.isEnchanted(), "broken item retains its enchantment data");
        check(helper, EnchantmentHelper.getItemEnchantmentLevel(efficiency, pickaxe) == 0,
                "broken item has no effective enchantment level");

        pickaxe.setDamageValue(0);
        check(helper, EnchantmentHelper.getItemEnchantmentLevel(efficiency, pickaxe) == 3,
                "repair restores the retained enchantment effect");
        helper.succeed();
    }

    @GameTest(structure = "fabric-gametest-api-v1:empty", maxTicks = 80)
    public void brokenArmorLosesAttributesAndRepairRestoresThem(GameTestHelper helper) {
        ItemStack chestplate = new ItemStack(Items.DIAMOND_CHESTPLATE);
        int normalModifiers = modifierCount(chestplate, EquipmentSlotGroup.CHEST);
        check(helper, normalModifiers > 0, "control chestplate exposes armor attributes");

        chestplate.setDamageValue(chestplate.getMaxDamage() - 2);
        check(helper, BrokenItems.isBroken(chestplate), "chestplate reaches its broken threshold");
        check(helper, modifierCount(chestplate, EquipmentSlotGroup.CHEST) == 0,
                "broken armor exposes no equipment attribute modifiers");

        chestplate.setDamageValue(0);
        check(helper, modifierCount(chestplate, EquipmentSlotGroup.CHEST) == normalModifiers,
                "repair restores the original armor modifiers");
        helper.succeed();
    }

    @GameTest(structure = "fabric-gametest-api-v1:empty", maxTicks = 80)
    public void brokenEmergencyMiningIsQuarterSpeedAndStonePickaxeCapped(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setOnGround(true);
        var stone = Blocks.STONE.defaultBlockState();
        ItemStack fastPickaxe = new ItemStack(BdcRegressionFixture.FAST_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, fastPickaxe);
        float fastNormal = player.getDestroySpeed(stone);
        float stonePickaxeSpeed = new ItemStack(Items.STONE_PICKAXE).getDestroySpeed(stone);
        check(helper, fastNormal > stonePickaxeSpeed * 4.0F,
                "high-speed test pickaxe exceeds the stone-pickaxe ceiling before breakage");

        fastPickaxe.setDamageValue(fastPickaxe.getMaxDamage() - 2);
        check(helper, BrokenItems.isBroken(fastPickaxe), "fast pickaxe reaches its protected threshold");
        float brokenSpeed = player.getDestroySpeed(stone);
        check(helper, Math.abs(brokenSpeed - stonePickaxeSpeed) < 0.0001F,
                "broken high-speed pickaxe is capped at stone-pickaxe speed");

        ItemStack ironPickaxe = new ItemStack(Items.IRON_PICKAXE);
        player.setItemInHand(InteractionHand.MAIN_HAND, ironPickaxe);
        float ironNormal = player.getDestroySpeed(stone);
        ironPickaxe.setDamageValue(ironPickaxe.getMaxDamage() - 2);
        float ironBroken = player.getDestroySpeed(stone);
        check(helper, Math.abs(ironBroken - ironNormal * 0.25F) < 0.0001F,
                "ordinary broken pickaxe uses exactly one-quarter mining speed");
        helper.succeed();
    }

    @GameTest(structure = "fabric-gametest-api-v1:empty", maxTicks = 80)
    public void brokenShieldNoLongerBlocksAfterVanillaDelay(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        ItemStack shield = new ItemStack(Items.SHIELD);
        player.setItemInHand(InteractionHand.OFF_HAND, shield);
        player.startUsingItem(InteractionHand.OFF_HAND);
        for (int i = 0; i < 20; i++) player.doTick();
        check(helper, player.getItemBlockingWith() == shield,
                "intact shield blocks after its native delay");

        shield.setDamageValue(shield.getMaxDamage() - 4);
        check(helper, BrokenItems.isBroken(shield), "shield reaches its four-point threshold");
        check(helper, player.getItemBlockingWith() == null,
                "broken shield is excluded from blocking after the native delay");
        helper.succeed();
    }

    private static int modifierCount(ItemStack stack, EquipmentSlotGroup slot) {
        AtomicInteger count = new AtomicInteger();
        stack.forEachModifier(slot, (Holder<Attribute> attribute, AttributeModifier modifier,
                                     net.minecraft.world.item.component.ItemAttributeModifiers.Display display) ->
                count.incrementAndGet());
        return count.get();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, message);
    }
}
