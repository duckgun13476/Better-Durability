package darkorg.betterdurability.util;

import darkorg.betterdurability.config.PolicyConfig;
import betterdurability.shared.DeployerToolRules;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.ForgeConfigSpec;

public final class DeployerPolicy {
    private static final List<String> DEFAULTS;
    static {
        List<String> ids = new ArrayList<>();
        for (String material : Arrays.asList("wooden", "stone", "iron"))
            for (String tool : Arrays.asList("sword", "pickaxe", "axe", "shovel", "hoe"))
                ids.add("minecraft:" + material + "_" + tool);
        DEFAULTS = Collections.unmodifiableList(ids);
    }
    private DeployerPolicy() {}
    public static void configure(ForgeConfigSpec.Builder builder) {
        builder.push("deployer");
        builder.defineList("consumableItemIds", DEFAULTS, value -> value instanceof String);
        builder.define("protectEnchantedItems", true);
        builder.pop();
    }
    public static boolean consumes(ItemStack stack) {
        return !stack.isEmpty() && !DeployerToolRules.protectsEnchantedItem(
                stack::isEnchanted, () -> PolicyConfig.get("deployer.protectEnchantedItems", true))
                && PolicyConfig.get("deployer.consumableItemIds", DEFAULTS).contains(String.valueOf(stack.getItem().getRegistryName()));
    }
}
