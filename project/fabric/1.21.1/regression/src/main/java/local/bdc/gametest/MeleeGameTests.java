package local.bdc.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MeleeGameTests implements FabricGameTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void equippingAnAlreadyBrokenSwordRetainsItsPrePenaltyBaseDamage(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        double bareHands = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        player.doTick();
        double healthy = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        helper.assertTrue(healthy > bareHands, "healthy sword contributes attack damage when equipped");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.doTick();
        var brokenSword = new ItemStack(Items.IRON_SWORD);
        brokenSword.setDamageValue(brokenSword.getMaxDamage() - 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, brokenSword);
        player.doTick();
        helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.ATTACK_DAMAGE) - healthy) < 0.000001,
                "broken sword still supplies its unenchanted base before the separate quarter-hit penalty");
        helper.succeed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void quarterDamageAppliesOnlyToDirectHitsWithBrokenTools(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockServerPlayerInLevel();
        var sword = new ItemStack(Items.IRON_SWORD);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        for (int phase = 0; phase < 4; phase++) {
            boolean damaged = phase == 1 || phase == 2;
            sword.setDamageValue(damaged ? sword.getMaxDamage() - 1 : 0);
            // Each comparison needs a fresh victim to avoid vanilla hurt immunity.
            var cowType = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.withDefaultNamespace("cow"));
            var victim = (LivingEntity) helper.spawn(cowType, new BlockPos(1, 1, 1));
            float before = victim.getHealth();
            var source = phase == 2 ? level.damageSources().generic() : level.damageSources().playerAttack(player);
            helper.assertTrue(victim.hurt(source, 8.0F), "control damage was accepted");
            float expected = phase == 1 ? 2.0F : 8.0F;
            helper.assertTrue(Math.abs(before - victim.getHealth() - expected) < 0.001F,
                    "expected " + expected + " damage in direct/intact, direct/broken, unrelated, repaired phase " + phase);
            victim.discard();
        }
        helper.succeed();
    }
}
