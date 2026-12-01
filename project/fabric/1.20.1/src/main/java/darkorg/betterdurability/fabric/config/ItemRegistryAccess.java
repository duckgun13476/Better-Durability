package darkorg.betterdurability.fabric.config;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** Version-specific access to the built-in item registry. */
final class ItemRegistryAccess {
    private ItemRegistryAccess() {}

    static Item getItem(ResourceLocation id) {
        return BuiltInRegistries.ITEM.get(id);
    }

    static ResourceLocation getId(Item item) {
        return BuiltInRegistries.ITEM.getKey(item);
    }
}
