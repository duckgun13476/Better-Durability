package darkorg.betterdurability.fabric.gameplay;

import darkorg.betterdurability.fabric.config.PolicyConfig;
import net.minecraft.core.Holder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/** Version-neutral broken-state classification for supported vanilla item families. */
public final class BrokenItems {
    private enum Family {
        TOOL(2, 1),
        SHORT_LIVED_TOOL(1, 1),
        FISHING_ROD(5, 2),
        CROSSBOW(9, 4),
        ARMOR(2, 1),
        SHIELD(4, 2),
        OTHER(1, 1);

        private final int threshold;
        private final int protectValue;

        Family(int threshold, int protectValue) {
            this.threshold = threshold;
            this.protectValue = protectValue;
        }
    }

    private BrokenItems() {}

    public static boolean isBroken(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem() || !stack.isDamaged()
                || PolicyConfig.isBlacklisted(stack)) {
            return false;
        }
        int remaining = stack.getMaxDamage() - stack.getDamageValue();
        if (remaining > MAX_BROKEN_THRESHOLD) return false;
        Family family = family(stack);
        return stack.getMaxDamage() > family.protectValue && remaining <= family.threshold;
    }

    public static int getProtectValue(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem() || PolicyConfig.isBlacklisted(stack)) return 0;
        Family family = family(stack);
        return stack.getMaxDamage() <= family.protectValue ? 0 : family.protectValue;
    }

    public static boolean isTool(ItemStack stack) {
        Family family = family(stack);
        return family == Family.TOOL || family == Family.SHORT_LIVED_TOOL
                || family == Family.FISHING_ROD || family == Family.CROSSBOW;
    }

    public static boolean isCombatAttribute(Holder<Attribute> attribute) {
        return attribute.is(Attributes.ATTACK_DAMAGE) || attribute.is(Attributes.ATTACK_SPEED);
    }

    private static Family family(ItemStack stack) {
        var item = stack.getItem();
        var holder = stack.getItemHolder();
        if (item instanceof ArmorItem || holder.is(ItemTags.HEAD_ARMOR) || holder.is(ItemTags.CHEST_ARMOR)
                || holder.is(ItemTags.LEG_ARMOR) || holder.is(ItemTags.FOOT_ARMOR)) {
            return Family.ARMOR;
        }
        if (item instanceof ShieldItem) return Family.SHIELD;
        if (item instanceof CrossbowItem) return Family.CROSSBOW;
        if (item instanceof FishingRodItem) return Family.FISHING_ROD;
        if (item instanceof HoeItem || holder.is(ItemTags.HOES) || item instanceof ShearsItem
                || item instanceof FlintAndSteelItem || item instanceof BowItem
                || holder.is(ItemTags.BOW_ENCHANTABLE)) {
            return Family.SHORT_LIVED_TOOL;
        }
        if (item instanceof CrossbowItem || holder.is(ItemTags.CROSSBOW_ENCHANTABLE)) {
            return Family.CROSSBOW;
        }
        if (item instanceof FishingRodItem || holder.is(ItemTags.FISHING_ENCHANTABLE)) {
            return Family.FISHING_ROD;
        }
        if (item instanceof DiggerItem || item instanceof SwordItem || holder.is(ItemTags.AXES) || holder.is(ItemTags.PICKAXES) || holder.is(ItemTags.SHOVELS)
                || holder.is(ItemTags.SWORDS)
                || item instanceof MaceItem || item instanceof TridentItem
                || holder.is(ItemTags.WEAPON_ENCHANTABLE)
                || stack.has(DataComponents.TOOL)
                || hasCombatAttributes(stack)) {
            return Family.TOOL;
        }
        // Preserve the loader-neutral policy for modded damageable items that
        // do not expose vanilla tool/weapon/armor tags or components.
        return Family.OTHER;
    }

    private static final int MAX_BROKEN_THRESHOLD = 9;

    private static boolean hasCombatAttributes(ItemStack stack) {
        return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,
                        net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY)
                .modifiers().stream().anyMatch(entry -> isCombatAttribute(entry.attribute()));
    }
}
