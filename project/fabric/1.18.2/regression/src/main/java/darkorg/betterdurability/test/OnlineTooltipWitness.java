package darkorg.betterdurability.test;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v1.ClientCommandManager;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.TextComponent;

/** Local test client only. Observe a tagged control sword without changing it or the server. */
public final class OnlineTooltipWitness implements ClientModInitializer {
    private int connection;

    @Override public void onInitializeClient() {
        if (!Boolean.getBoolean("bdc.test.keepClientOpen")) return;
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> connection++);
        ClientCommandManager.DISPATCHER.register(ClientCommandManager.literal("bdcinspect").executes(ctx -> {
            var client = ctx.getSource().getClient();
            if (client.player == null || client.getConnection() == null || client.hasSingleplayerServer()) {
                ctx.getSource().sendError(new TextComponent("This check requires a dedicated-server connection."));
                return 0;
            }
            ItemStack held = client.player.getMainHandItem();
            // Only observe the test item issued with /give ...wooden_sword{bdc_sync_probe:1b,Damage:58}.
            if (!held.is(Items.WOODEN_SWORD) || !held.hasTag() || !held.getTag().getBoolean("bdc_sync_probe")) {
                ctx.getSource().sendError(new TextComponent("Hold the tagged regression sword."));
                return 0;
            }
            Component suffix = findSuffix(held.getHoverName());
            boolean red = suffix != null && suffix.getStyle().getColor() != null
                    && suffix.getStyle().getColor().getValue() == ChatFormatting.RED.getColor();
            String state = "conn=" + connection + " player=" + client.player.getUUID()
                    + " slot=" + client.player.getInventory().selected + " count=" + held.getCount()
                    + " damage=" + held.getDamageValue() + "/" + held.getMaxDamage()
                    + " suffix=" + (suffix != null) + " red=" + red;
            ctx.getSource().sendFeedback(new TextComponent("BDC_CONNECTED_SWORD " + state));
            return 1;
        }));
    }

    private static Component findSuffix(Component component) {
        if (TranslationKey.matches(component, "tooltip.betterdurability.broken_suffix")) return component;
        for (Component child : component.getSiblings()) {
            Component found = findSuffix(child);
            if (found != null) return found;
        }
        return null;
    }
}
