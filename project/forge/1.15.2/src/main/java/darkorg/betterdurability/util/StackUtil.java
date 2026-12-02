package darkorg.betterdurability.util;

import betterdurability.shared.DurabilityThresholdRules;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import static darkorg.betterdurability.util.ItemUtil.*;

public class StackUtil {
    public static boolean isBroken(ItemStack stack) {
        int reserve = getReserve(stack);
        return reserve > 0 && stack.isDamageable()
                && DurabilityThresholdRules.isAtOrBelow(stack.getMaxDamage(), stack.getDamage(), reserve);
    }

    public static int getReserve(ItemStack stack) {
        if (!darkorg.betterdurability.config.LegacyBlacklist.protects(stack.getItem())) return 0;
        Item item = stack.getItem();
        if (item instanceof net.minecraft.item.ArmorItem || isTool(item) || isSword(item) || isTrident(item)) return 2;
        if (item instanceof net.minecraft.item.ShieldItem) return 4;
        if (isCrossbow(item)) return 9;
        if (isFishingRod(item)) return 5;
        if (isHoe(item) || isShears(item) || isFlintAndSteel(item) || isBow(item)) return 1;
        return 0;
    }

    public static boolean isInvalidLeftClickBlock(ItemStack stack) {
        if (!darkorg.betterdurability.config.LegacyBlacklist.protects(stack.getItem())) return false;
        if (stack.isDamageable()) {
            int durability = stack.getMaxDamage();
            int durabilityLost = stack.getDamage();
            int durabilityLeft = durability - durabilityLost;

            Item item = stack.getItem();

            if (isSword(item) || isTrident(item)) {
                return durabilityLeft <= 2;
            }
            if (isTool(item) || isHoe(item) || isShears(item)) {
                return durabilityLeft <= 1;
            }
        }
        return false;
    }

    public static boolean isInvalidLeftClickEntity(ItemStack stack) {
        if (!darkorg.betterdurability.config.LegacyBlacklist.protects(stack.getItem())) return false;
        if (stack.isDamageable()) {
            int durability = stack.getMaxDamage();
            int durabilityLost = stack.getDamage();
            int durabilityLeft = durability - durabilityLost;

            Item item = stack.getItem();

            if (isTool(item)) {
                return durabilityLeft <= 2;
            }
            if (isHoe(item) || isSword(item) || isTrident(item)) {
                return durabilityLeft <= 1;
            }
        }
        return false;
    }

    public static boolean isInvalidRightClickItem(ItemStack stack) {
        if (!darkorg.betterdurability.config.LegacyBlacklist.protects(stack.getItem())) return false;
        if (stack.isDamageable()) {
            int durability = stack.getMaxDamage();
            int durabilityLost = stack.getDamage();
            int durabilityLeft = durability - durabilityLost;

            Item item = stack.getItem();

            if (isCrossbow(item)) {
                return durabilityLeft <= 9;
            }
            if (isFishingRod(item)) {
                return durabilityLeft <= 5;
            }
            if (isBow(item) || isTrident(item)) {
                return durabilityLeft <= 1;
            }
        }
        return false;
    }

    public static boolean isInvalidRightClickBlock(ItemStack stack) {
        if (!darkorg.betterdurability.config.LegacyBlacklist.protects(stack.getItem())) return false;
        if (stack.isDamageable()) {
            int durability = stack.getMaxDamage();
            int durabilityLost = stack.getDamage();
            int durabilityLeft = durability - durabilityLost;

            Item item = stack.getItem();

            if (isTool(item) || isHoe(item) || isFlintAndSteel(item)) {
                return durabilityLeft <= 1;
            }
        }
        return false;
    }

    public static boolean isInvalidRightClickEntity(ItemStack stack) {
        if (!darkorg.betterdurability.config.LegacyBlacklist.protects(stack.getItem())) return false;
        if (stack.isDamageable()) {
            int durability = stack.getMaxDamage();
            int durabilityLost = stack.getDamage();
            int durabilityLeft = durability - durabilityLost;

            if (isShears(stack.getItem())) {
                return durabilityLeft <= 1;
            }
        }
        return false;
    }
}
