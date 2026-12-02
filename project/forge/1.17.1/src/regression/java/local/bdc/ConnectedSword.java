package local.bdc;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.ChatFormatting;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="bdc_armor_regression",value=Dist.CLIENT)
public final class ConnectedSword {
    private static String last="";
    private static Object connection;
    private static int joins;
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if(e.phase!=TickEvent.Phase.END || !Boolean.getBoolean("bdc.online117")) return;
        var mc=Minecraft.getInstance();
        if(mc.getConnection()!=connection){connection=mc.getConnection(); if(connection!=null) joins++; last="";}
        if(mc.player==null || mc.hasSingleplayerServer()) return;
        var sword=mc.player.getMainHandItem();
        if(!sword.is(Items.WOODEN_SWORD)||!sword.hasTag()||!"bdc117".equals(sword.getTag().getString("bdc_sync_probe"))) return;
        var suffix=sword.getHoverName().getSiblings().stream().filter(s->s instanceof TranslatableComponent t
                && t.getKey().equals("tooltip.betterdurability.broken_suffix")).findFirst();
        boolean red=suffix.map(s->s.getStyle().getColor()).map(c->c.getValue()==ChatFormatting.RED.getColor()).orElse(false);
        String state="conn="+joins+" player="+mc.player.getUUID()+" slot="+mc.player.getInventory().selected+" probe=bdc117 count="+sword.getCount()+" damage="+sword.getDamageValue()+"/"+sword.getMaxDamage()+" suffix="+suffix.isPresent()+" red="+red;
        if(!last.equals(state)){last=state;org.apache.logging.log4j.LogManager.getLogger("bdc_regression").info("BDC117_CONNECTED_SWORD {}",state);}
    }
}
