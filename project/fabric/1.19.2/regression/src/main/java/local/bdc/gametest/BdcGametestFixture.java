package local.bdc.gametest;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.state.BlockState;

public final class BdcGametestFixture implements ModInitializer {
    public static Item FAST_TEST_TOOL;

    @Override
    public void onInitialize() {
        FAST_TEST_TOOL = new PickaxeItem(Tiers.IRON, 5, -2.4F, new Item.Properties().durability(1000)) {
            @Override
            public float getDestroySpeed(ItemStack stack, BlockState state) {
                return 64.0F;
            }
        };
        Registry.register(Registry.ITEM,
                new ResourceLocation("bdc_gametest_fixture", "fast_test_tool"), FAST_TEST_TOOL);
    }
}
