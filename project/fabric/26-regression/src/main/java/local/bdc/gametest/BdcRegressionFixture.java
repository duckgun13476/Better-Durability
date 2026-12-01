package local.bdc.gametest;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

public final class BdcRegressionFixture implements ModInitializer {
    public static final Item FAST_PICKAXE = registerFastPickaxe();

    @Override
    public void onInitialize() {
    }

    private static Item registerFastPickaxe() {
        ResourceKey<Item> key = ResourceKey.create(
                Registries.ITEM, Identifier.fromNamespaceAndPath("bdc_regression_fixture", "fast_pickaxe"));
        ToolMaterial stone = ToolMaterial.STONE;
        ToolMaterial fastMaterial = new ToolMaterial(
                stone.incorrectBlocksForDrops(), stone.durability(), 64.0F,
                stone.attackDamageBonus(), stone.enchantmentValue(), stone.repairItems());
        Item item = new Item(new Item.Properties().pickaxe(fastMaterial, 0.0F, 0.0F).setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }
}
