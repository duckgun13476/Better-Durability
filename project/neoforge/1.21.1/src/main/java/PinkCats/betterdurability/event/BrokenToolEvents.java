package PinkCats.betterdurability.event;

import PinkCats.betterdurability.BetterDurability;
import PinkCats.betterdurability.durability.BrokenToolPolicy;
import betterdurability.shared.BrokenToolRules;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.bus.api.SubscribeEvent;

@net.neoforged.fml.common.EventBusSubscriber(modid = BetterDurability.MOD_ID)
public final class BrokenToolEvents {
    private BrokenToolEvents() {}

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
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
    public static void melee(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof Player) {
            Player player = (Player) event.getSource().getDirectEntity();
            if (BrokenToolPolicy.isBrokenTool(player.getMainHandItem())) {
                event.setAmount(BrokenToolRules.reduced(event.getAmount()));
            }
        }
    }
}
