package darkorg.betterdurability.fabric.gameplay;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.HashSet;
import java.util.Set;

public final class GameplayClient {
    private GameplayClient() {}

    public static void init() {
        ItemTooltipCallback.EVENT.register((stack, context, lines) -> {
            if (!stack.isDamageableItem()) {
                return;
            }
            if (!context.isAdvanced()) {
                lines.add(new net.minecraft.network.chat.TranslatableComponent("item.durability",
                        stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage()));
            }
            boolean hideEnchantments = stack.hasTag() && (stack.getTag().getInt("HideFlags") & 1) != 0;
            if (ModItemStack.isBroken(stack) && !hideEnchantments) {
                Set<String> displayedEnchantments = new HashSet<>();
                EnchantmentHelper.getEnchantments(stack).forEach((enchantment, level) ->
                        displayedEnchantments.add(enchantment.getFullname(level).getString()));
                for (int index = 1; index < lines.size(); index++) {
                    Component line = lines.get(index);
                    if (displayedEnchantments.contains(line.getString())) {
                        lines.set(index, line.copy().withStyle(ChatFormatting.RED));
                    }
                }
            }
            if (DeployerToolPolicy.shouldShowConsumableWarning(stack)) {
                lines.add(new net.minecraft.network.chat.TranslatableComponent("tooltip.betterdurability.deployer_consumable")
                        .withStyle(ChatFormatting.RED));
            }
        });
    }
}
