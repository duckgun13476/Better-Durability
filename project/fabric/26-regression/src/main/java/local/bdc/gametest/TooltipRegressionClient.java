package local.bdc.gametest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.component.DataComponents;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Runs tooltip assertions only in an actual client connection to the test server. */
public final class TooltipRegressionClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(() -> {
            try {
                verify(client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(Enchantments.EFFICIENCY), client.level.registryAccess(), client.player);
                Path result = FabricLoader.getInstance().getGameDir()
                        .resolve("regression/tooltip-26-client-result.txt");
                Files.createDirectories(result.getParent());
                Files.writeString(result,
                        "PASS: native joined-client hover name, red suffix/enchantment, hidden enchantment, repair recovery\n",
                        StandardCharsets.UTF_8);
            } catch (IOException | RuntimeException failure) {
                throw new IllegalStateException("BDC native tooltip regression failed", failure);
            }
        }));
    }

    private static void verify( net.minecraft.core.Holder<Enchantment> efficiency,
                                net.minecraft.core.HolderLookup.Provider registries,
                                net.minecraft.world.entity.player.Player player) {
        ItemStack healthy = new ItemStack(Items.IRON_PICKAXE);
        require(!containsRed(healthy.getHoverName()), "healthy item name has no broken red suffix");

        ItemStack broken = enchantedPickaxe(efficiency);
        List<Component> visible = tooltip(broken, registries, player);
        String enchantmentText = Enchantment.getFullname(efficiency, 2).getString();
        Component visibleEfficiency = findLine(visible, enchantmentText);
        require(containsRed(broken.getHoverName()), "broken item hover name includes a red suffix");
        require(visibleEfficiency != null, "efficiency II tooltip line is visible while broken");
        require(isRed(visibleEfficiency), "visible efficiency II tooltip line is red while broken");

        ItemStack hidden = enchantedPickaxe(efficiency);
        hidden.set(DataComponents.TOOLTIP_DISPLAY,
                TooltipDisplay.DEFAULT.withHidden(DataComponents.ENCHANTMENTS, true));
        require(findLine(tooltip(hidden, registries, player), enchantmentText) == null,
                "Hide enchantments suppresses the efficiency II tooltip line");

        broken.setDamageValue(0);
        require(!containsRed(broken.getHoverName()), "repair removes the broken suffix styling");
        Component repairedEfficiency = findLine(tooltip(broken, registries, player), enchantmentText);
        require(repairedEfficiency != null, "repair leaves the efficiency II tooltip line visible");
        require(!isRed(repairedEfficiency), "repair restores the normal enchantment tooltip color");
    }

    private static ItemStack enchantedPickaxe(net.minecraft.core.Holder<Enchantment> efficiency) {
        ItemStack stack = new ItemStack(Items.IRON_PICKAXE);
        stack.enchant(efficiency, 2);
        stack.setDamageValue(stack.getMaxDamage() - 2);
        return stack;
    }

    private static List<Component> tooltip(ItemStack stack, net.minecraft.core.HolderLookup.Provider registries,
                                           net.minecraft.world.entity.player.Player player) {
        return stack.getTooltipLines(Item.TooltipContext.of(registries), player, TooltipFlag.NORMAL);
    }

    private static boolean containsRed(Component component) {
        if (isRed(component)) {
            return true;
        }
        return component.getSiblings().stream().anyMatch(TooltipRegressionClient::containsRed);
    }

    private static boolean isRed(Component component) {
        return Style.EMPTY.withColor(ChatFormatting.RED).getColor().equals(component.getStyle().getColor());
    }

    private static Component findLine(List<Component> lines, String exactText) {
        return lines.stream().filter(line -> line.getString().equals(exactText)).findFirst().orElse(null);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
