package darkorg.betterdurability.forge.event;

import darkorg.betterdurability.common.BetterDurability;
import darkorg.betterdurability.common.impl.BrokenToolPolicy;
import betterdurability.shared.BrokenToolRules;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = BetterDurability.MOD_ID)
public final class BrokenToolEvents {
    private BrokenToolEvents() {}

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void mining(PlayerEvent.BreakSpeed event) {
        ItemStack stack = event.getEntity().getMainHandItem();
        if (BrokenToolPolicy.isBrokenTool(stack) && !event.isCanceled()) {
            // Start from the item's unenchanted speed, never an efficiency-boosted final speed.
            float base = BrokenToolPolicy.baseMiningSpeed(stack, event.getState());
            float cap = net.minecraft.world.item.Items.STONE_PICKAXE.getDestroySpeed(
                    new ItemStack(net.minecraft.world.item.Items.STONE_PICKAXE), event.getState());
            event.setNewSpeed(BrokenToolRules.miningSpeed(base, cap));
        }
    }

    @SubscribeEvent
    public static void melee(LivingHurtEvent event) {
        if (event.getSource().getDirectEntity() instanceof Player) {
            Player player = (Player) event.getSource().getDirectEntity();
            if (BrokenToolPolicy.isBrokenTool(player.getMainHandItem())) {
                event.setAmount(BrokenToolRules.reduced(event.getAmount()));
            }
        }
    }
}
