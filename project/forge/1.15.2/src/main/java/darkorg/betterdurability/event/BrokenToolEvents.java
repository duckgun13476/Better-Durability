package darkorg.betterdurability.event;

import darkorg.betterdurability.BetterDurability;
import darkorg.betterdurability.util.BrokenToolPolicy;
import betterdurability.shared.BrokenToolRules;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = BetterDurability.MOD_ID)
public final class BrokenToolEvents {
    private BrokenToolEvents() {}

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void mining(PlayerEvent.BreakSpeed event) {
        ItemStack stack = event.getPlayer().getHeldItemMainhand();
        if (BrokenToolPolicy.isBrokenTool(stack) && !event.isCanceled()) {
            // Start from the item's unenchanted speed, never an efficiency-boosted final speed.
            float base = BrokenToolPolicy.baseMiningSpeed(stack, event.getState());
            float cap = net.minecraft.item.Items.STONE_PICKAXE.getDestroySpeed(
                    new ItemStack(net.minecraft.item.Items.STONE_PICKAXE), event.getState());
            event.setNewSpeed(BrokenToolRules.miningSpeed(base, cap));
        }
    }

    @SubscribeEvent
    public static void melee(LivingHurtEvent event) {
        if (event.getSource().getImmediateSource() instanceof PlayerEntity) {
            PlayerEntity player = (PlayerEntity) event.getSource().getImmediateSource();
            if (BrokenToolPolicy.isBrokenTool(player.getHeldItemMainhand())) {
                event.setAmount(BrokenToolRules.reduced(event.getAmount()));
            }
        }
    }
}
