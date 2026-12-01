package darkorg.betterdurability.fabric.config;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** Minecraft 1.19.2's built-in item registry access. */
final class ItemRegistryAccess {
    private ItemRegistryAccess() {}

    static Item getItem(ResourceLocation id) {
        return Registry.ITEM.get(id);
    }

    static ResourceLocation getId(Item item) {
        return Registry.ITEM.getKey(item);
    }
}
