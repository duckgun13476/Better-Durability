package darkorg.betterdurability.event;

import darkorg.betterdurability.BetterDurability;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = BetterDurability.MOD_ID, value = Dist.CLIENT)
public class ForgeClientEvents {
    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        List<ITextComponent> tooltip = event.getToolTip();
        net.minecraft.item.ItemStack stack = event.getItemStack();
        if (net.minecraftforge.fml.ModList.get().isLoaded("create") && darkorg.betterdurability.util.DeployerPolicy.consumes(stack))
            tooltip.add(new TranslationTextComponent("tooltip.betterdurability.deployer_consumable"));
        if (!event.getFlags().isAdvanced() && stack.isDamageable())
            tooltip.add(new TranslationTextComponent("item.durability", stack.getMaxDamage() - stack.getDamage(), stack.getMaxDamage()));
    }
}
