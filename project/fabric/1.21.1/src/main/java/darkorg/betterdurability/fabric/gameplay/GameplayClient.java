package darkorg.betterdurability.fabric.gameplay;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;

public final class GameplayClient {
    private GameplayClient() {}
    public static void init() {
        ItemTooltipCallback.EVENT.register((stack, context, flags, lines) -> {
            if (!stack.isDamageableItem() || stack.has(DataComponents.HIDE_TOOLTIP)) return;
            if (!flags.isAdvanced()) lines.add(Component.translatable("item.durability",
                    stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage()));
        });
    }
}
