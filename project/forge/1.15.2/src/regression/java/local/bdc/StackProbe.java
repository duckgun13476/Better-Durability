package local.bdc;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Random;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.GatherDataEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("bdc_stack_probe")
public final class StackProbe {
    private static void assertHooks(String name, String... hooks) {
        try {
            java.lang.reflect.Method[] methods = Class.forName("oreexcavation.handlers." + name).getDeclaredMethods();
            for (String hook : hooks)
                if (java.util.Arrays.stream(methods).noneMatch(m -> m.getName().contains("betterdurability$" + hook)))
                    throw new AssertionError(name + " missing " + hook);
        } catch (ClassNotFoundException e) { throw new AssertionError(e); }
    }
    public StackProbe() { FMLJavaModLoadingContext.get().getModEventBus().addListener(this::run); }
    private void run(GatherDataEvent event) {
        checkEmergencySpeed(new ItemStack(Items.DIAMOND_PICKAXE), net.minecraft.block.Blocks.STONE.getDefaultState(), 8f, 4f, 2f);
        checkEmergencySpeed(new ItemStack(Items.DIAMOND_SHOVEL), net.minecraft.block.Blocks.DIRT.getDefaultState(), 8f, 1f, 1f);
        if (Boolean.getBoolean("bdc.oreProbe")) {
            if (!net.minecraftforge.fml.ModList.get().isLoaded("oreexcavation")) throw new AssertionError("Ore Excavation not loaded");
            assertHooks("MiningScheduler", "rejectBrokenTool");
            assertHooks("MiningAgent", "rejectBrokenPass", "stopBrokenChain", "finishBrokenChain");
            System.out.println("BDC_LEGACY_ORE_PASS " + net.minecraftforge.versions.mcp.MCPVersion.getMCVersion() + " scheduler and miner have all four hooks");
        }
        ItemStack shield = new ItemStack(Items.SHIELD);
        shield.setDamage(shield.getMaxDamage() - 5);
        if (shield.attemptDamageItem(20, new Random(1), null) || shield.getMaxDamage() - shield.getDamage() != 4
                || !net.minecraft.util.text.ITextComponent.Serializer.toJson(shield.getDisplayName()).contains("tooltip.betterdurability.broken_suffix"))
            throw new AssertionError("shield reserve");
        shield.setDamage(0);
        if (net.minecraft.util.text.ITextComponent.Serializer.toJson(shield.getDisplayName()).contains("tooltip.betterdurability.broken_suffix"))
            throw new AssertionError("repaired shield stayed broken");
        System.out.println("BDC_LEGACY_SHIELD_PASS shield overshoot clamped to 4, name broken then restored");
        for (Enchantment enchantment : new Enchantment[]{Enchantments.FROST_WALKER, Enchantments.THORNS}) {
            ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
            boots.addEnchantment(enchantment, 2);
            String originalLore = null;
            for (int phase = 0; phase < 3; phase++) {
                if (phase == 1) {
                    boots.setDamage(boots.getMaxDamage() - 3);
                    if (boots.attemptDamageItem(10, new Random(17), null)
                            || boots.getMaxDamage() - boots.getDamage() != 2) throw new AssertionError("reserve");
                }
                if (phase == 2) boots.setDamage(0);
                if (!boots.isEnchanted() || EnchantmentHelper.getEnchantmentLevel(enchantment, boots) != (phase == 1 ? 0 : 2))
                    throw new AssertionError("enchantment at phase " + phase);
                if (boots.getAttributeModifiers(EquipmentSlotType.FEET).containsKey(SharedMonsterAttributes.ARMOR.getName()) != (phase != 1))
                    throw new AssertionError("defense at phase " + phase);
                String label = enchantment.getDisplayName(2).getString();
                net.minecraft.nbt.ListNBT lore = new net.minecraft.nbt.ListNBT();
                net.minecraft.nbt.CompoundNBT textTag = new net.minecraft.nbt.CompoundNBT();
                textTag.putString("line", net.minecraft.util.text.ITextComponent.Serializer.toJson(
                        new net.minecraft.util.text.StringTextComponent(label).applyTextStyle(net.minecraft.util.text.TextFormatting.GREEN)));
                lore.add(textTag.get("line"));
                boots.getOrCreateChildTag("display").put("Lore", lore);
                for (int hidden = 1; hidden >= 0; hidden--) {
                    boots.getOrCreateTag().putInt("HideFlags", hidden);
                    int matches = 0, red = 0, preservedLore = 0;
                    for (net.minecraft.util.text.ITextComponent line : boots.getTooltip(null, net.minecraft.client.util.ITooltipFlag.TooltipFlags.NORMAL)) {
                        if (!label.equals(line.getString())) continue;
                        matches++;
                        if (line.getStyle().getColor() == net.minecraft.util.text.TextFormatting.RED) red++;
                        String rendered = net.minecraft.util.text.ITextComponent.Serializer.toJson(line);
                        if (phase == 0 && hidden == 1) originalLore = rendered;
                        if (rendered.equals(originalLore)) preservedLore++;
                    }
                    if (matches != 2 - hidden || preservedLore != 1 || red != (phase == 1 && hidden == 0 ? 1 : 0))
                        throw new AssertionError("tooltip matches/unchanged-lore/red " + matches + "/" + preservedLore + "/" + red + " phase=" + phase + " hidden=" + hidden);
                }
            }
        }
        try { Files.write(Paths.get("bdc-" + net.minecraftforge.versions.mcp.MCPVersion.getMCVersion() + "-stack-result.txt"), Collections.singletonList(
                "PASS: Frost Walker/Thorns retained, reserve 2, effective levels 2/0/2, armor recovery; visible red enchantments only, same-text lore matches the healthy native component, HideFlags preserved"), StandardCharsets.UTF_8); }
        catch (IOException ex) { throw new UncheckedIOException(ex); }
    }
    private static void checkEmergencySpeed(ItemStack tool, net.minecraft.block.BlockState block,
                                            float expectedBase, float expectedCap, float expectedSpeed) {
        tool.addEnchantment(Enchantments.EFFICIENCY, 10);
        for (int phase = 0; phase < 3; phase++) {
            tool.setDamage(phase == 1 ? tool.getMaxDamage() - 2 : 0);
            boolean broken = darkorg.betterdurability.util.BrokenToolPolicy.isBrokenTool(tool);
            if (broken != (phase == 1) || !tool.isEnchanted() ||
                    EnchantmentHelper.getEnchantmentLevel(Enchantments.EFFICIENCY, tool) != (broken ? 0 : 10))
                throw new AssertionError("Unexpected emergency eligibility or Efficiency level at phase " + phase);
            if (broken) {
                float base = darkorg.betterdurability.util.BrokenToolPolicy.baseMiningSpeed(tool, block);
                float cap = Items.STONE_PICKAXE.getDestroySpeed(new ItemStack(Items.STONE_PICKAXE), block);
                float speed = betterdurability.shared.BrokenToolRules.miningSpeed(base, cap);
                if (base != expectedBase || cap != expectedCap || speed != expectedSpeed)
                    throw new AssertionError("Unexpected base/cap/speed: "+base+"/"+cap+"/"+speed);
                System.out.println("BDC_EMERGENCY_SPEED "+net.minecraftforge.versions.mcp.MCPVersion.getMCVersion()
                        +" "+tool.getItem()+" base="+base+" cap="+cap+" final="+speed);
            }
        }
    }
}
