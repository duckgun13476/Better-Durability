package darkorg.betterdurability.fabric.gameplay;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;

public final class Gameplay {
    private Gameplay() {}

    public static void init() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                ModItemStack.isBroken(player.getItemInHand(hand))
                        ? InteractionResult.sidedSuccess(level.isClientSide)
                        : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                ModItemStack.isBroken(player.getItemInHand(hand))
                        ? InteractionResult.sidedSuccess(level.isClientSide)
                        : InteractionResult.PASS);
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack stack = player.getItemInHand(hand);
            return ModItemStack.isBroken(stack)
                    ? InteractionResultHolder.sidedSuccess(stack, level.isClientSide)
                    : InteractionResultHolder.pass(stack);
        });
    }
}
