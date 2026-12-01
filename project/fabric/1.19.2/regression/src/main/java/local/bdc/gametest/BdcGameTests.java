package local.bdc.gametest;

import darkorg.betterdurability.fabric.gameplay.BrokenToolPolicy;
import darkorg.betterdurability.fabric.gameplay.ModItemStack;
import darkorg.betterdurability.fabric.config.PolicyConfig;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.FrostWalkerEnchantment;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Isolated runtime checks against the actual BDC Fabric 1.20.1 mod and mixins. */
public final class BdcGameTests implements FabricGameTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 80)
    public void hurtAndBreakRetainsBrokenItemAndRepairRestoresIt(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(sword.getMaxDamage() - 3);
        Zombie holder = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));

        sword.hurtAndBreak(2, holder, ignored -> {});

        assertFalse(sword.isEmpty(), "Eligible broken item must remain in the stack");
        assertTrue(ModItemStack.isBroken(sword), "ItemStack.hurtAndBreak must reach BDC broken state; damage="
                + sword.getDamageValue() + ", max=" + sword.getMaxDamage() + ", count=" + sword.getCount());
        assertTrue(sword.getDamageValue() == sword.getMaxDamage() - 2,
                "Broken iron sword must stop at its two-durability threshold");

        sword.setDamageValue(0);
        assertFalse(ModItemStack.isBroken(sword), "Repairing the item must clear broken state");
        helper.succeed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 80)
    public void hurtAndBreakUsesPerItemDurabilityThresholds(GameTestHelper helper) {
        Zombie holder = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        assertBreakBoundary(helper, holder, Items.IRON_PICKAXE, 2, "pickaxe");
        assertBreakBoundary(helper, holder, Items.IRON_SWORD, 2, "sword");
        assertBreakBoundary(helper, holder, Items.DIAMOND_CHESTPLATE, 2, "armor");
        assertBreakBoundary(helper, holder, Items.CROSSBOW, 9, "crossbow");
        assertBreakBoundary(helper, holder, Items.FISHING_ROD, 5, "fishing rod");
        assertBreakBoundary(helper, holder, Items.IRON_HOE, 1, "hoe");
        assertBreakBoundary(helper, holder, Items.BOW, 1, "bow");
        helper.succeed();
    }

    private static void assertBreakBoundary(GameTestHelper helper, Zombie holder,
                                           net.minecraft.world.item.Item item, int threshold, String label) {
        ItemStack stack = new ItemStack(item);
        stack.setDamageValue(stack.getMaxDamage() - threshold - 1);
        assertFalse(ModItemStack.isBroken(stack), label + " must remain healthy above its threshold");

        int[] breakCallbacks = {0};
        stack.hurtAndBreak(1, holder, ignored -> breakCallbacks[0]++);
        assertTrue(!stack.isEmpty(), label + " must be retained at its broken threshold");
        assertTrue(stack.getMaxDamage() - stack.getDamageValue() == threshold,
                label + " must stop at remaining durability " + threshold + ", got "
                        + (stack.getMaxDamage() - stack.getDamageValue()));
        assertTrue(ModItemStack.isBroken(stack), label + " must be broken exactly at its threshold");
        assertTrue(breakCallbacks[0] == 0,
                label + " preservation must not invoke vanilla destructive break callback");

        int damageAtBrokenState = stack.getDamageValue();
        stack.hurtAndBreak(1, holder, ignored -> breakCallbacks[0]++);
        assertTrue(stack.getDamageValue() == damageAtBrokenState,
                label + " must not accumulate damage past its broken threshold");
        assertTrue(breakCallbacks[0] == 0,
                label + " follow-up damage must not invoke destructive break callback");
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 80)
    public void enchantedBrokenToolRetainsEnchantmentButSuppressesItsEffect(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(Enchantments.SHARPNESS, 3);
        assertTrue(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SHARPNESS, sword) == 3,
                "Sharpness should be active before breakage");
        sword.setDamageValue(sword.getMaxDamage() - 1);
        assertTrue(ModItemStack.isBroken(sword), "Enchanted sword should enter broken state");
        assertTrue(sword.isEnchanted(), "Broken state must preserve enchantment data");
        assertTrue(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SHARPNESS, sword) == 0,
                "Broken-tool mixin must suppress enchantment level reads");

        sword.setDamageValue(0);
        assertTrue(EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SHARPNESS, sword) == 3,
                "Repair must restore the retained enchantment effect");
        helper.succeed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 80)
    public void brokenFrostWalkerBootsDoNotFreezeWater(GameTestHelper helper) {
        BlockPos feet = new BlockPos(2, 1, 2);
        Zombie normalZombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, feet);
        ItemStack normalBoots = new ItemStack(Items.DIAMOND_BOOTS);
        normalBoots.enchant(Enchantments.FROST_WALKER, 2);
        normalZombie.setItemSlot(EquipmentSlot.FEET, normalBoots);

        Zombie brokenZombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, feet.offset(8, 0, 0));
        ItemStack brokenBoots = new ItemStack(Items.DIAMOND_BOOTS);
        brokenBoots.enchant(Enchantments.FROST_WALKER, 2);
        brokenBoots.setDamageValue(brokenBoots.getMaxDamage() - 1);
        brokenZombie.setItemSlot(EquipmentSlot.FEET, brokenBoots);

        BlockPos normalGround = normalZombie.blockPosition().below();
        BlockPos controlWater = normalGround.east();
        BlockPos brokenGround = brokenZombie.blockPosition().below();
        BlockPos brokenWater = brokenGround.east();
        helper.getLevel().setBlockAndUpdate(normalGround, Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(controlWater.below(), Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(controlWater, Blocks.WATER.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(brokenGround, Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(brokenWater.below(), Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(brokenWater, Blocks.WATER.defaultBlockState());
        normalZombie.setOnGround(true);
        brokenZombie.setOnGround(true);
        assertTrue(helper.getLevel().getBlockState(controlWater).is(Blocks.WATER),
                "Frost Walker control water must be present at " + controlWater);
        assertTrue(helper.getLevel().getBlockState(controlWater.above()).isAir(),
                "Frost Walker control water must have air above at " + controlWater.above());
        assertTrue(Blocks.FROSTED_ICE.defaultBlockState().canSurvive(helper.getLevel(), controlWater),
                "Frosted ice must be able to survive at " + controlWater);
        assertTrue(controlWater.closerToCenterThan(normalZombie.position(), 4.0D),
                "Control water must be within the Frost Walker radius");
        FrostWalkerEnchantment.onEntityMoved(normalZombie, helper.getLevel(), normalZombie.blockPosition(), 2);
        assertTrue(helper.getLevel().getBlockState(controlWater).is(Blocks.FROSTED_ICE),
                "Unbroken Frost Walker control must freeze adjacent water at " + controlWater
                        + " from entity " + normalZombie.blockPosition());
        FrostWalkerEnchantment.onEntityMoved(brokenZombie, helper.getLevel(), brokenZombie.blockPosition(), 2);
        assertTrue(helper.getLevel().getBlockState(brokenWater).is(Blocks.WATER),
                "Broken Frost Walker boots must leave water unchanged");
        helper.succeed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 80)
    public void lateClientSnapshotCannotOverrideActiveServerPolicy(GameTestHelper helper) throws Exception {
        Class<?> policy = PolicyConfig.class;
        Field activeServer = policy.getDeclaredField("activeServer");
        Field serverSnapshot = policy.getDeclaredField("serverSnapshot");
        Field clientMirror = policy.getDeclaredField("clientMirror");
        Field serialized = Class.forName("darkorg.betterdurability.fabric.config.PolicyConfig$Snapshot")
                .getDeclaredField("serialized");
        Method parse = policy.getDeclaredMethod("parseAndValidate", String.class);
        Method applyClient = policy.getDeclaredMethod("applyClientSnapshot", String.class);
        activeServer.setAccessible(true);
        serverSnapshot.setAccessible(true);
        clientMirror.setAccessible(true);
        serialized.setAccessible(true);
        parse.setAccessible(true);
        applyClient.setAccessible(true);

        assertTrue(activeServer.get(null) == helper.getLevel().getServer(),
                "Server-authoritative snapshot test requires the active GameTest server");
        Object originalServer = serverSnapshot.get(null);
        Object originalClient = clientMirror.get(null);
        try {
            Object policyB = parse.invoke(null, "{\"gameplay\":{\"protectEnchantedItems\":false}}");
            serverSnapshot.set(null, policyB);
            String serializedB = (String) serialized.get(policyB);
            applyClient.invoke(null, "{\"gameplay\":{\"protectEnchantedItems\":true}}");

            assertFalse(PolicyConfig.protectEnchantedItems(),
                    "Late client mirror A must not replace active server policy B");
            Object currentServer = serverSnapshot.get(null);
            String serializedAfter = (String) serialized.get(currentServer);
            assertTrue(serializedB.equals(serializedAfter),
                    "JOIN snapshot payload must remain server policy B after client callback A");
            helper.succeed();
        } finally {
            serverSnapshot.set(null, originalServer);
            clientMirror.set(null, originalClient);
        }
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 80)
    public void brokenToolMiningUsesQuarterSpeedAndStonePickaxeCeiling(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        player.setOnGround(true);
        var stone = Blocks.STONE.defaultBlockState();

        ItemStack ironPickaxe = new ItemStack(Items.IRON_PICKAXE);
        ironPickaxe.setDamageValue(ironPickaxe.getMaxDamage() - 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, ironPickaxe);
        float ironBase = BrokenToolPolicy.baseMiningSpeed(ironPickaxe, stone);
        float ironActual = player.getDestroySpeed(stone);
        assertTrue(Math.abs(ironActual - ironBase * 0.25F) < 0.0001F,
                "Broken iron pickaxe mining speed must be one quarter of unenchanted base speed");

        ItemStack fastTool = new ItemStack(BdcGametestFixture.FAST_TEST_TOOL);
        player.setItemInHand(InteractionHand.MAIN_HAND, fastTool);
        float fastToolBase = BrokenToolPolicy.baseMiningSpeed(fastTool, stone);
        float fastToolControlSpeed = player.getDestroySpeed(stone);
        assertTrue(Math.abs(fastToolControlSpeed - fastToolBase) < 0.0001F,
                "Intact high-speed pickaxe must retain its full control speed; actual="
                        + fastToolControlSpeed + ", base=" + fastToolBase);
        fastTool.setDamageValue(fastTool.getMaxDamage() - 1);
        assertTrue(ModItemStack.isBroken(fastTool), "High-speed pickaxe must enter the broken state");
        float stonePickaxeSpeed = Items.STONE_PICKAXE.getDestroySpeed(new ItemStack(Items.STONE_PICKAXE), stone);
        assertTrue(BrokenToolPolicy.baseMiningSpeed(fastTool, stone) * 0.25F > stonePickaxeSpeed,
                "Fast-tool fixture must exceed the stone-pickaxe cap before clamping");
        assertTrue(Math.abs(player.getDestroySpeed(stone) - stonePickaxeSpeed) < 0.0001F,
                "Broken high-base-speed tool must be capped at stone-pickaxe mining speed");
        helper.succeed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 80)
    public void brokenMeleeDealsOneQuarterDirectDamage(GameTestHelper helper) {
        Player attacker = helper.makeMockPlayer();
        DamageSource source = DamageSource.playerAttack(attacker);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        Zombie normalTarget = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 1, 2));
        makeUnarmored(normalTarget);
        float normalBefore = normalTarget.getHealth();
        assertTrue(normalTarget.hurt(source, 4.0F), "Normal attack source must damage target");
        float normalDamage = normalBefore - normalTarget.getHealth();

        ItemStack brokenSword = new ItemStack(Items.IRON_SWORD);
        brokenSword.setDamageValue(brokenSword.getMaxDamage() - 1);
        attacker.setItemInHand(InteractionHand.MAIN_HAND, brokenSword);
        Zombie brokenTarget = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 1, 2));
        makeUnarmored(brokenTarget);
        float brokenBefore = brokenTarget.getHealth();
        assertTrue(brokenTarget.hurt(source, 4.0F), "Broken attack source must damage target");
        float brokenDamage = brokenBefore - brokenTarget.getHealth();

        assertTrue(normalDamage > 0.0F, "Normal attack must have positive measured damage");
        assertTrue(Math.abs(brokenDamage - normalDamage * 0.25F) < 0.0001F,
                "Broken melee damage must be one quarter of the same direct attack input; normal="
                        + normalDamage + ", broken=" + brokenDamage);
        helper.succeed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 80)
    public void brokenArmorRemovesDefenseAndToughnessAndRepairRestoresThem(GameTestHelper helper) {
        Player entity = helper.makeMockPlayer();
        ItemStack chestplate = new ItemStack(Items.DIAMOND_CHESTPLATE);
        ItemStack boots = new ItemStack(Items.IRON_BOOTS);
        entity.setItemSlot(EquipmentSlot.CHEST, chestplate);
        entity.setItemSlot(EquipmentSlot.FEET, boots);
        int[] intactArmor = {-1};
        double[] intactToughness = {-1.0D};
        int[] brokenArmorBeforeRefresh = {-1};
        double[] brokenToughnessBeforeRefresh = {-1.0D};
        int expectedBootDefense = ((net.minecraft.world.item.ArmorItem) boots.getItem()).getDefense();

        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    refreshVanillaEquipmentAttributes(entity);
                    assertTrue(entity.getItemBySlot(EquipmentSlot.CHEST) == chestplate,
                            "ServerPlayer must have the control chestplate equipped before measurement");
                    intactArmor[0] = entity.getArmorValue();
                    intactToughness[0] = entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
                    assertTrue(intactArmor[0] > 0, "Control armor must provide defense after equipment tick");
                    assertTrue(intactToughness[0] > 0.0D,
                            "Control armor must provide toughness after equipment tick");
                    chestplate.setDamageValue(chestplate.getMaxDamage() - 1);
                    assertTrue(ModItemStack.isBroken(chestplate), "Chestplate fixture must be broken");
                    brokenArmorBeforeRefresh[0] = entity.getArmorValue();
                    brokenToughnessBeforeRefresh[0] = entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
                    assertTrue(brokenArmorBeforeRefresh[0] == expectedBootDefense,
                            "Before equipment refresh, broken chestplate is removed while intact iron boots retain defense");
                    assertTrue(brokenToughnessBeforeRefresh[0] == 0.0D,
                            "Before equipment refresh, broken chestplate toughness is removed");
                })
                .thenExecuteAfter(1, () -> {
                    refreshVanillaEquipmentAttributes(entity);
                    int brokenArmor = entity.getArmorValue();
                    double brokenToughness = entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
                    assertTrue(brokenArmor == expectedBootDefense,
                            "Breaking diamond chestplate must preserve intact iron boots; armor=" + brokenArmor
                                    + ", expected=" + expectedBootDefense + ", beforeRefresh="
                                    + brokenArmorBeforeRefresh[0]);
                    assertTrue(brokenToughness == 0.0D, "Broken diamond chestplate must contribute no toughness");
                    assertTrue(brokenArmor >= 0 && brokenToughness >= 0.0D,
                            "Removing broken armor bonuses must not produce negative attributes");
                    chestplate.setDamageValue(0);
                })
                .thenExecuteAfter(1, () -> {
                    refreshVanillaEquipmentAttributes(entity);
                    assertTrue(entity.getArmorValue() == intactArmor[0],
                            "Repair must restore chestplate defense");
                    assertTrue(Math.abs(entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS)
                            - intactToughness[0]) < 0.0001D,
                            "Repair must restore chestplate toughness");
                    helper.succeed();
                });
    }

    private static void makeUnarmored(Zombie target) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            target.setItemSlot(slot, ItemStack.EMPTY);
        }
        target.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
        target.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(0.0D);
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void assertFalse(boolean condition, String message) {
        assertTrue(!condition, message);
    }

    private static void refreshVanillaEquipmentAttributes(LivingEntity entity) {
        try {
            Method detectEquipmentUpdates = LivingEntity.class.getDeclaredMethod("detectEquipmentUpdates");
            detectEquipmentUpdates.setAccessible(true);
            detectEquipmentUpdates.invoke(entity);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not call vanilla equipment attribute refresh", exception);
        }
    }
}
