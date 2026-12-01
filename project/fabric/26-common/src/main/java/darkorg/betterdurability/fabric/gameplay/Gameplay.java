package darkorg.betterdurability.fabric.gameplay;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;

/** Stops broken stacks from starting right-click interactions. */
public final class Gameplay {
    private Gameplay() {}

    public static void init() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                BrokenItems.isBroken(player.getItemInHand(hand)) ? blocked(level) : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                BrokenItems.isBroken(player.getItemInHand(hand)) ? blocked(level) : InteractionResult.PASS);
        UseItemCallback.EVENT.register((player, level, hand) ->
                BrokenItems.isBroken(player.getItemInHand(hand)) ? blocked(level) : InteractionResult.PASS);
    }

    private static InteractionResult blocked(Level level) {
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }
}
