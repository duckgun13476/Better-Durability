package local.bdc.gametest;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import java.util.HashSet;
import java.util.Set;

/** Online fixture only. The operator supplies seven isolated iron ores along X and a tagged test pick. */
public final class ConnectedFtbProbe implements ModInitializer {
    public void onInitialize() {
        if (!Boolean.getBoolean("bdc.test.ftbOnline") || !FabricLoader.getInstance().isModLoaded("ftbultimine")) return;
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> {
            if (environment != Commands.CommandSelection.DEDICATED) return;
            var root = Commands.literal("bdcftb1211").requires(src -> src.hasPermission(2));
            for (String phase : new String[]{"healthy", "broken", "crossing"})
                root.then(Commands.literal(phase).executes(ctx -> run(ctx.getSource().getPlayerOrException(), phase)));
            dispatcher.register(root);
        });
    }
    private static int run(ServerPlayer player, String phase) {
        var world = player.serverLevel();
        var pick = player.getMainHandItem();
        int remaining = pick.getMaxDamage() - pick.getDamageValue();
        var data = pick.get(DataComponents.CUSTOM_DATA);
        if (player.gameMode.getGameModeForPlayer() != GameType.SURVIVAL || !pick.is(Items.IRON_PICKAXE)
                || data == null || !data.copyTag().getBoolean("bdcFtbFixture") || pick.isEnchanted()
                || remaining != (phase.equals("healthy") ? pick.getMaxDamage() : phase.equals("broken") ? 2 : 3))
            throw new IllegalStateException("Use survival and a tagged unenchanted fixture pick at the requested wear.");
        var hit = player.pick(5, 1, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK)
            throw new IllegalStateException("Aim at the center ore.");
        BlockPos center = block.getBlockPos();
        Set<BlockPos> ores = new HashSet<>();
        for (int x = -3; x <= 3; x++) ores.add(center.offset(x, 0, 0));
        for (BlockPos pos : ores) {
            if (!world.getBlockState(pos).is(Blocks.IRON_ORE)) throw new IllegalStateException("Expected seven iron ores along X.");
            for (int x=-1; x<=1; x++) for (int y=-1; y<=1; y++) for (int z=-1; z<=1; z++) {
                BlockPos adjacent = pos.offset(x,y,z);
                if (!ores.contains(adjacent) && !world.isEmptyBlock(adjacent))
                    throw new IllegalStateException("Fixture must be surrounded by air.");
            }
        }
        try {
            var type = Class.forName("dev.ftb.mods.ftbultimine.FTBUltimine");
            var ftb = type.getMethod("getInstance").invoke(null);
            var key = type.getMethod("setKeyPressed", ServerPlayer.class, boolean.class);
            try {
                key.invoke(ftb, player, true);
                player.gameMode.destroyBlock(center);
            } finally { key.invoke(ftb, player, false); }
        } catch (ReflectiveOperationException ex) { throw new IllegalStateException(ex); }
        long removed = ores.stream().filter(world::isEmptyBlock).count();
        int after = pick.getMaxDamage() - pick.getDamageValue();
        String result = "BDC1211 FTB " + phase + " player=" + player.getUUID() + " removed=" + removed
                + "/7 remaining=" + remaining + "->" + after + " center=" + center;
        player.sendSystemMessage(Component.literal(result));
        if (removed != (phase.equals("healthy") ? 7 : 1) || player.getMainHandItem() != pick
                || !world.isEmptyBlock(center) || (phase.equals("healthy") ? after >= remaining : after != 2))
            throw new IllegalStateException(result);
        System.out.println(result + " PASS");
        return (int) removed;
    }
}
