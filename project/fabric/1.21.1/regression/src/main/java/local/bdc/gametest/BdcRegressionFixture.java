package local.bdc.gametest;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;

public final class BdcRegressionFixture implements ModInitializer {
    public static Item FAST_PICKAXE;
    public void onInitialize() {
        FAST_PICKAXE = Registry.register(BuiltInRegistries.ITEM,
                ResourceLocation.fromNamespaceAndPath("bdc_regression_fixture","fast_pickaxe"),
                new PickaxeItem(Tiers.IRON, new Item.Properties().durability(250)) {
                    @Override public float getDestroySpeed(ItemStack stack, BlockState state) { return 64.0F; }
                });
    }
}
