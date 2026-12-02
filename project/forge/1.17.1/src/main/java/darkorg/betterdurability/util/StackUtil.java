package darkorg.betterdurability.util;

import betterdurability.shared.DurabilityThresholdRules;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class StackUtil {
    public static boolean isInvalidLeftClickBlock(ItemStack stack) {
        if (!darkorg.betterdurability.config.PolicyConfig.isBlacklisted(stack.getItem()) && stack.isDamageableItem()) {
            int durability = stack.getMaxDamage();
            int durabilityLost = stack.getDamageValue();
            int durabilityLeft = durability - durabilityLost;

            Item item = stack.getItem();

            if (ItemUtil.isArmor(item)) return durabilityLeft <= 2;
            if (ItemUtil.isSword(item) || ItemUtil.isTrident(item)) return durabilityLeft <= 2;
            if (ItemUtil.isTool(item) || ItemUtil.isHoe(item) || ItemUtil.isShears(item)) return durabilityLeft <= 1;
        }
        return false;
    }

    public static boolean isInvalidLeftClickEntity(ItemStack stack) {
        if (!darkorg.betterdurability.config.PolicyConfig.isBlacklisted(stack.getItem()) && stack.isDamageableItem()) {
            int durability = stack.getMaxDamage();
            int durabilityLost = stack.getDamageValue();
            int durabilityLeft = durability - durabilityLost;

            Item item = stack.getItem();

            if (ItemUtil.isTool(item)) return durabilityLeft <= 2;
            if (ItemUtil.isHoe(item) || ItemUtil.isSword(item) || ItemUtil.isTrident(item)) return durabilityLeft <= 1;
        }
        return false;
    }

    public static boolean isInvalidRightClickItem(ItemStack stack) {
        if (!darkorg.betterdurability.config.PolicyConfig.isBlacklisted(stack.getItem()) && stack.isDamageableItem()) {
            int durability = stack.getMaxDamage();
            int durabilityLost = stack.getDamageValue();
            int durabilityLeft = durability - durabilityLost;

            Item item = stack.getItem();

            if (ItemUtil.isCrossbow(item)) return durabilityLeft <= 9;
            if (ItemUtil.isFishingRod(item)) return durabilityLeft <= 5;
            if (ItemUtil.isBow(item) || ItemUtil.isTrident(item)) return durabilityLeft <= 1;
        }
        return false;
    }

    public static boolean isInvalidRightClickBlock(ItemStack stack) {
        if (!darkorg.betterdurability.config.PolicyConfig.isBlacklisted(stack.getItem()) && stack.isDamageableItem()) {
            int durability = stack.getMaxDamage();
            int durabilityLost = stack.getDamageValue();
            int durabilityLeft = durability - durabilityLost;

            Item item = stack.getItem();

            if (ItemUtil.isTool(item) || ItemUtil.isHoe(item) || ItemUtil.isFlintAndSteel(item))
                return durabilityLeft <= 1;
        }
        return false;
    }

    public static boolean isInvalidRightClickEntity(ItemStack stack) {
        if (!darkorg.betterdurability.config.PolicyConfig.isBlacklisted(stack.getItem()) && stack.isDamageableItem()) {
            int durability = stack.getMaxDamage();
            int durabilityLost = stack.getDamageValue();
            int durabilityLeft = durability - durabilityLost;

            Item item = stack.getItem();

            if (ItemUtil.isShears(item)) return durabilityLeft <= 1;
        }
        return false;
    }

    public static boolean isBroken(ItemStack stack) {
        int brokenThreshold = getBrokenThreshold(stack);
        return brokenThreshold > 0 && stack.isDamageableItem()
                && DurabilityThresholdRules.isAtOrBelow(stack.getMaxDamage(), stack.getDamageValue(), brokenThreshold);
    }

    public static boolean wouldBreak(ItemStack stack, int damage) {
        int brokenThreshold = getBrokenThreshold(stack);
        return brokenThreshold > 0 && stack.isDamageableItem()
                && DurabilityThresholdRules.willBeAtOrBelow(stack.getMaxDamage(), stack.getDamageValue(), damage,
                        brokenThreshold);
    }

    public static int getBrokenThreshold(ItemStack stack) {
        if (darkorg.betterdurability.config.PolicyConfig.isBlacklisted(stack.getItem())) return 0;
        Item item = stack.getItem();
        if (item instanceof net.minecraft.world.item.ShieldItem) return 4;
        if (ItemUtil.isArmor(item) || ItemUtil.isTool(item) || ItemUtil.isSword(item) || ItemUtil.isTrident(item)) return 2;
        if (ItemUtil.isCrossbow(item)) return 9;
        if (ItemUtil.isFishingRod(item)) return 5;
        if (ItemUtil.isHoe(item) || ItemUtil.isShears(item) || ItemUtil.isFlintAndSteel(item) || ItemUtil.isBow(item)) return 1;
        return 0;
    }
}
