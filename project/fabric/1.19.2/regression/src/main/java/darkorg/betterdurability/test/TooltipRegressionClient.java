package darkorg.betterdurability.test;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public final class TooltipRegressionClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("BDC Tooltip Regression");
    private boolean finished;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Allow the startup resource reload to finish before asking Minecraft to shut down.
            if (finished || client.getOverlay() != null || client.screen == null) return;
            finished = true;
            runAssertions();
            client.stop();
        });
    }

    private static void runAssertions() {
        try {
            ItemStack ordinary = new ItemStack(Items.IRON_PICKAXE);
            List<Component> ordinaryLines = tooltip(ordinary);
            checkDeployerWarning(ordinaryLines);
            require(findTranslatable(ordinaryLines, "item.durability") != null,
                    "normal durability tooltip line is present");
            require(findTranslatable(ordinary.getHoverName(), "tooltip.betterdurability.broken_suffix") == null,
                    "undamaged item name has no broken suffix");

            ItemStack brokenEnchanted = enchantedBrokenPickaxe();
            List<Component> brokenLines = tooltip(brokenEnchanted);
            Component suffix = findTranslatable(brokenEnchanted.getHoverName(),
                    "tooltip.betterdurability.broken_suffix");
            require(suffix != null, "broken suffix exists in hover name");
            require(suffix.getStyle().getColor() != null
                            && suffix.getStyle().getColor().getValue() == ChatFormatting.RED.getColor(),
                    "broken suffix is red");
            Component efficiencyLine = findString(brokenLines,
                    EnchantmentHelper.getEnchantments(brokenEnchanted).entrySet().stream()
                            .filter(entry -> entry.getKey() == Enchantments.BLOCK_EFFICIENCY)
                            .findFirst().orElseThrow().getKey().getFullname(2).getString());
            require(efficiencyLine != null, "visible efficiency enchantment line exists");
            require(efficiencyLine.getStyle().getColor() != null
                            && efficiencyLine.getStyle().getColor().getValue() == ChatFormatting.RED.getColor(),
                    "visible enchantment line is red while broken");

            ItemStack hidden = enchantedBrokenPickaxe();
            hidden.getOrCreateTag().putInt("HideFlags", 1);
            List<Component> hiddenLines = tooltip(hidden);
            require(findString(hiddenLines, Enchantments.BLOCK_EFFICIENCY.getFullname(2).getString()) == null,
                    "HideFlags hides enchantment line");

            brokenEnchanted.setDamageValue(0);
            List<Component> repairedLines = tooltip(brokenEnchanted);
            require(findTranslatable(brokenEnchanted.getHoverName(),
                            "tooltip.betterdurability.broken_suffix") == null,
                    "repaired item name loses broken suffix");
            Component repairedEfficiency = findString(repairedLines,
                    Enchantments.BLOCK_EFFICIENCY.getFullname(2).getString());
            require(repairedEfficiency != null, "repaired enchantment line remains visible");
            require(repairedEfficiency.getStyle().getColor() == null
                            || repairedEfficiency.getStyle().getColor().getValue() != ChatFormatting.RED.getColor(),
                    "repaired enchantment line returns to normal color");

            LOGGER.info("BDC_TOOLTIP_REGRESSION PASS: durability line, red broken suffix, red visible enchantment, HideFlags, and repair recovery");
        } catch (Throwable failure) {
            LOGGER.error("BDC_TOOLTIP_REGRESSION FAIL", failure);
            throw new IllegalStateException("BDC tooltip regression failed", failure);
        }
    }

    private static ItemStack enchantedBrokenPickaxe() {
        ItemStack stack = new ItemStack(Items.IRON_PICKAXE);
        stack.enchant(Enchantments.BLOCK_EFFICIENCY, 2);
        stack.setDamageValue(stack.getMaxDamage() - 1);
        return stack;
    }

    private static void checkDeployerWarning(List<Component> ordinaryIron) {
        String key = "tooltip.betterdurability.deployer_consumable";
        boolean create = FabricLoader.getInstance().isModLoaded("create");
        if (Boolean.getBoolean("bdc.test.requireCreate")) require(create, "real Create mod is loaded");
        Component warning = findTranslatable(ordinaryIron, key);
        if (!create) {
            require(warning == null, "no Deployer warning without Create");
            return;
        }
        require(warning != null && warning.getStyle().getColor() != null
                        && warning.getStyle().getColor().getValue() == ChatFormatting.RED.getColor(),
                "plain iron tool displays the red Deployer consumption warning");
        ItemStack enchantedIron = new ItemStack(Items.IRON_PICKAXE);
        enchantedIron.enchant(Enchantments.BLOCK_EFFICIENCY, 1);
        require(findTranslatable(tooltip(enchantedIron), key) == null,
                "default enchanted-item protection suppresses the Deployer warning");
        require(findTranslatable(tooltip(new ItemStack(Items.DIAMOND_PICKAXE)), key) == null,
                "unlisted diamond tool does not display the Deployer warning");
    }

    private static List<Component> tooltip(ItemStack stack) {
        return stack.getTooltipLines(Minecraft.getInstance().player, TooltipFlag.Default.NORMAL);
    }

    private static Component findTranslatable(Component component, String key) {
        if (component.getContents() instanceof TranslatableContents translatable
                && translatable.getKey().equals(key)) {
            return component;
        }
        for (Component child : component.getSiblings()) {
            Component found = findTranslatable(child, key);
            if (found != null) return found;
        }
        return null;
    }

    private static Component findTranslatable(List<Component> components, String key) {
        for (Component component : components) {
            Component found = findTranslatable(component, key);
            if (found != null) return found;
        }
        return null;
    }

    private static Component findString(List<Component> components, String value) {
        return components.stream().filter(component -> component.getString().equals(value)).findFirst().orElse(null);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        LOGGER.info("PASS: {}", message);
    }
}
