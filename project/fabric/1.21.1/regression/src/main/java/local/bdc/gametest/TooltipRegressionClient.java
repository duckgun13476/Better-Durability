package local.bdc.gametest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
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
    private int startupTicks;
    private boolean nameChecked;
    private int connection;
    @Override
    public void onInitializeClient() {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> connection++);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registries) ->
            dispatcher.register(ClientCommandManager.literal("bdcinspect").executes(ctx -> {
                var source = ctx.getSource();
                var client = source.getClient();
                if (client.hasSingleplayerServer() || client.getConnection() == null || client.player == null) {
                    source.sendError(Component.literal("Connect to the dedicated regression server."));
                    return 0;
                }
                var held = client.player.getMainHandItem();
                var data = held.get(DataComponents.CUSTOM_DATA);
                String id = data == null ? "" : data.copyTag().getString("bdc_sync_probe");
                if (!held.is(Items.WOODEN_SWORD) || id.isBlank()) {
                    source.sendError(Component.literal("Hold the wooden sword tagged with a regression ID."));
                    return 0;
                }
                var suffix = brokenSuffix(held.getHoverName());
                source.sendFeedback(Component.literal("BDC_CONNECTED_SWORD conn=" + connection
                        + " player=" + client.player.getUUID() + " slot=" + client.player.getInventory().selected
                        + " probe=" + id + " count=" + held.getCount() + " damage=" + held.getDamageValue()
                        + "/" + held.getMaxDamage() + " suffix=" + (suffix != null) + " red=" + (suffix != null && isRed(suffix))));
                return 1;
            })));
        if (Boolean.getBoolean("bdc.test.menuTooltip"))
            net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (nameChecked) return;
                if (client.getOverlay() != null || client.screen == null) {
                    if (++startupTicks >= 2400) throw new AssertionError("Initial client resource reload did not finish");
                    return;
                }
                nameChecked = true;
                try {
                    String key = "tooltip.betterdurability.broken_suffix";
                    String suffix = net.minecraft.client.resources.language.I18n.get(key);
                    require(!suffix.equals(key) && !suffix.isBlank(), "client resources translate the suffix");
                    ItemStack sword = new ItemStack(Items.WOODEN_SWORD);
                    String name = sword.getHoverName().getString();
                    require(!containsRed(sword.getHoverName()), "healthy name is not broken");
                    sword.setDamageValue(sword.getMaxDamage()-2);
                    Component broken = sword.getHoverName();
                    Component observed = brokenSuffix(broken);
                    require(observed != null && isRed(observed), "online inspector identifies the red suffix by translation key");
                    require(broken.getString().contains(name) && broken.getString().endsWith(suffix)
                            && broken.getSiblings().stream().anyMatch(line -> suffix.equals(line.getString()) && isRed(line)),
                            "translated suffix itself is red");
                    sword.setDamageValue(0);
                    require(brokenSuffix(sword.getHoverName()) == null, "online inspector sees no suffix after repair");
                    require(name.equals(sword.getHoverName().getString()) && !containsRed(sword.getHoverName()), "repair restores original name");
                    Path path = FabricLoader.getInstance().getGameDir().resolve("regression/name-result.txt");
                    Files.createDirectories(path.getParent());
                    Files.writeString(path, "PASS: " + name + " -> " + broken.getString() + " -> " + name + "\n", StandardCharsets.UTF_8);
                } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
                finally { client.stop(); }
            });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(() -> {
            try {
                verify(client.level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                        .getHolderOrThrow(Enchantments.EFFICIENCY), client.level.registryAccess(), client.player);
                Path result = FabricLoader.getInstance().getGameDir()
                        .resolve("regression/tooltip-1211-client-result.txt");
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
        hidden.set(DataComponents.ENCHANTMENTS, hidden.getEnchantments().withTooltip(false));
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

    private static Component brokenSuffix(Component component) {
        if (component.getContents() instanceof TranslatableContents t
                && t.getKey().equals("tooltip.betterdurability.broken_suffix")) return component;
        for (Component child : component.getSiblings()) {
            Component found = brokenSuffix(child);
            if (found != null) return found;
        }
        return null;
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
