package local.bdc;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("bdc_armor_regression")
public final class ArmorRegression {
    public ArmorRegression() {
        MinecraftForge.EVENT_BUS.addListener(this::commands);
        if (Boolean.getBoolean("bdc.probe117")) {
            net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus()
                    .addListener(ArmorRegression::testStacks);
        }
    }
    private static void testStacks(net.minecraftforge.forge.event.lifecycle.GatherDataEvent event) {
        if (Boolean.getBoolean("bdc.veinProbe")) checkVeinMining();
        if (Boolean.getBoolean("bdc.createProbe")) checkCreate();
        if (net.minecraftforge.fml.ModList.get().isLoaded("oreexcavation")) {
            verifyHooks("oreexcavation.handlers.MiningScheduler", "rejectBrokenTool");
            verifyHooks("oreexcavation.handlers.MiningAgent", "rejectBrokenPass", "stopBrokenChain", "finishBrokenChain");
            System.out.println("BDC117_ORE_HOOKS_PASS real scheduler and miner with all four BDC hooks");
        }
        testBlacklist();
        testReloadInput();
        var shield = new ItemStack(Items.SHIELD);
        shield.setDamageValue(shield.getMaxDamage() - 5);
        if (shield.hurt(20, new java.util.Random(1), null) || shield.getMaxDamage() - shield.getDamageValue() != 4
                || !net.minecraft.network.chat.Component.Serializer.toJson(shield.getHoverName()).contains("tooltip.betterdurability.broken_suffix"))
            throw new AssertionError("shield overshot its reserve");
        shield.setDamageValue(0);
        if (net.minecraft.network.chat.Component.Serializer.toJson(shield.getHoverName()).contains("tooltip.betterdurability.broken_suffix"))
            throw new AssertionError("repaired shield stayed broken");
        System.out.println("BDC117_SHIELD_PASS shield overshoot clamped to 4, name broken then restored");
        testEnchantmentTooltip();
        for (var enchantment : java.util.List.of(net.minecraft.world.item.enchantment.Enchantments.FROST_WALKER,
                net.minecraft.world.item.enchantment.Enchantments.THORNS)) {
            var stack = new ItemStack(Items.DIAMOND_BOOTS);
            stack.enchant(enchantment, 2);
            for (int phase = 0; phase < 3; phase++) {
                if (phase == 1) {
                    stack.setDamageValue(stack.getMaxDamage() - 3);
                    if (stack.hurt(10, new java.util.Random(7), null)
                            || stack.getMaxDamage() - stack.getDamageValue() != 2)
                        throw new AssertionError("armor lost on crossing threshold");
                }
                if (phase == 2) stack.setDamageValue(0);
                var level = net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack);
                if (!stack.isEnchanted() || level != (phase == 1 ? 0 : 2))
                    throw new AssertionError("retained enchantment/effective level in phase " + phase);
                boolean hasArmor = stack.getAttributeModifiers(EquipmentSlot.FEET).containsKey(Attributes.ARMOR);
                if (hasArmor != (phase != 1)) throw new AssertionError("armor modifier in phase " + phase);
            }
        }
        try {
            java.nio.file.Files.writeString(java.nio.file.Path.of("bdc117-stack-result.txt"),
                    "PASS: real Forge ItemStack wear, armor modifiers, retained Frost Walker and Thorns, effective levels 2/0/2\n");
        } catch (java.io.IOException ex) { throw new java.io.UncheckedIOException(ex); }
    }
    private void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bdcprobe117armor").requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var source = context.getSource();
                    var pos = source.getPosition();
                    // Detached stand: use native equipment ticks without touching a player's inventory or spawning an entity.
                    var stand = new ArmorStand(source.getLevel(), pos.x, pos.y, pos.z);
                    stand.setNoGravity(true);
                    var plate = new ItemStack(Items.DIAMOND_CHESTPLATE);
                    stand.setItemSlot(EquipmentSlot.CHEST, plate);
                    source.getLevel().tickNonPassenger(stand);
                    check(stand, 8, 2, "healthy");
                    plate.setDamageValue(plate.getMaxDamage() - 3);
                    plate.hurtAndBreak(10, stand, entity -> {throw new AssertionError("chestplate shattered");});
                    if (plate.getCount() != 1 || plate.getMaxDamage() - plate.getDamageValue() != 2)
                        throw new IllegalStateException("expected one chestplate at two remaining durability");
                    check(stand, 0, 0, "same tick after damage");
                    source.getLevel().tickNonPassenger(stand);
                    check(stand, 0, 0, "after native equipment refresh");
                    plate.setDamageValue(0);
                    source.getLevel().tickNonPassenger(stand);
                    check(stand, 8, 2, "after repair");
                    var shield = new ItemStack(Items.SHIELD);
                    stand.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, shield);
                    stand.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
                    for (int tick = 0; tick < 8; tick++) source.getLevel().tickNonPassenger(stand);
                    if (!stand.isBlocking()) throw new AssertionError("healthy shield did not block");
                    shield.setDamageValue(shield.getMaxDamage() - 4);
                    if (stand.isBlocking()) throw new AssertionError("broken shield blocked");
                    shield.setDamageValue(0);
                    if (!stand.isBlocking()) throw new AssertionError("repaired shield did not block");
                    stand.stopUsingItem();
                    source.sendSuccess(new TextComponent("BDC117 ARMOR PASS: retained=1, remaining=2, defense/toughness 8/2 -> 0/0 -> 0/0 -> 8/2"), false);
                    return 1;
                }));
    }
    private static void testBlacklist() {
        try {
            var policy = Class.forName("darkorg.betterdurability.config.PolicyConfig");
            var apply = policy.getDeclaredMethod("apply", String.class);
            var values = policy.getDeclaredField("values");
            apply.setAccessible(true);
            values.setAccessible(true);
            Object before = values.get(null);
            try {
                var sword = new ItemStack(Items.WOODEN_SWORD);
                int wear = sword.getMaxDamage() - 2;
                sword.setDamageValue(wear);
                for (int phase = 0; phase < 3; phase++) {
                    apply.invoke(null, "[gameplay]\nblacklist=\"" + (phase == 1 ? " minecraft:wooden_sword " : "") + "\"");
                    boolean suffix = net.minecraft.network.chat.Component.Serializer.toJson(sword.getHoverName())
                            .contains("tooltip.betterdurability.broken_suffix");
                    if (sword.getDamageValue() != wear || suffix != (phase != 1)
                            || sword.copy().hurt(4, new java.util.Random(12), null) != (phase == 1))
                        throw new AssertionError("1.17 blacklist phase " + phase);
                }
                System.out.println("BDC117_BLACKLIST_PASS same sword suffix on/off/on, wear invariant, break only while listed");
            } finally {
                values.set(null, before);
            }
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    private static void testReloadInput() {
        java.nio.file.Path input = null;
        try {
            var policy = Class.forName("darkorg.betterdurability.config.PolicyConfig");
            var read = policy.getDeclaredMethod("readPolicyFile", java.nio.file.Path.class);
            var dispatcher = new com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack>();
            var registration = policy.getDeclaredMethod("registerCommands", RegisterCommandsEvent.class);
            registration.setAccessible(true);
            registration.invoke(null, new RegisterCommandsEvent(dispatcher, Commands.CommandSelection.DEDICATED));
            var reload = dispatcher.getRoot().getChild("betterdurability").getChild("reload");
            for (int level = 0; level <= 4; level++) {
                var src = new net.minecraft.commands.CommandSourceStack(net.minecraft.commands.CommandSource.NULL,
                        net.minecraft.world.phys.Vec3.ZERO, net.minecraft.world.phys.Vec2.ZERO, null, level, "test",
                        new TextComponent("test"), null, null);
                if (reload.canUse(src) != (level >= 2)) throw new AssertionError("reload permission " + level);
            }
            read.setAccessible(true);
            input = java.nio.file.Files.createTempFile(java.nio.file.Path.of("."), "bdc-reload-probe-", ".toml");
            String text = "[deployer]\nprotectEnchantedItems=true\nconsumableItemIds=[\"minecraft:iron_axe\"]\n[gameplay]\nblacklist=\"minecraft:wooden_sword\"\n";
            java.nio.file.Files.writeString(input, text);
            if (!text.equals(read.invoke(null, input))) throw new AssertionError("disk policy differed");
            for (String invalid : java.util.List.of(text.replace("protectEnchantedItems=true","protectEnchantedItems=7"), "[")) {
                java.nio.file.Files.writeString(input, invalid);
                try { read.invoke(null, input); throw new AssertionError("accepted invalid disk policy"); }
                catch (java.lang.reflect.InvocationTargetException expected) {
                    if (!(expected.getCause() instanceof java.io.IOException || expected.getCause() instanceof com.electronwill.nightconfig.core.io.ParsingException))
                        throw expected;
                }
            }
            System.out.println("BDC117_RELOAD_DISK_PASS valid TOML accepted; wrong type and syntax rejected; command levels 0/1 denied, 2/3/4 admitted");
        } catch (Exception ex) { throw new AssertionError(ex); }
        finally {
            if (input != null) try { java.nio.file.Files.deleteIfExists(input); }
            catch (java.io.IOException ex) { throw new java.io.UncheckedIOException(ex); }
        }
    }
    private static void check(ArmorStand stand, int defense, int toughness, String phase) {
        double actual = stand.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        if (stand.getArmorValue() != defense || actual != toughness)
            throw new IllegalStateException(phase + ": defense=" + stand.getArmorValue() + ", toughness=" + actual);
    }

    private static void testEnchantmentTooltip() {
        var enchant = net.minecraft.world.item.enchantment.Enchantments.FROST_WALKER;
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.enchant(enchant, 2);
        String label = enchant.getFullname(2).getString();
        var lore = new net.minecraft.nbt.ListTag();
        lore.add(net.minecraft.nbt.StringTag.valueOf(net.minecraft.network.chat.Component.Serializer.toJson(
                new TextComponent(label).withStyle(net.minecraft.ChatFormatting.GREEN))));
        boots.getOrCreateTagElement("display").put("Lore", lore);
        String original = null;
        for (int phase = 0; phase < 3; phase++) {
            boots.setDamageValue(phase == 1 ? boots.getMaxDamage() - 2 : 0);
            for (int hide = 1; hide >= 0; hide--) {
                boots.getOrCreateTag().putInt("HideFlags", hide);
                int matches = 0, red = 0, unchanged = 0;
                for (var line : boots.getTooltipLines(null, net.minecraft.world.item.TooltipFlag.Default.NORMAL)) {
                    if (!label.equals(line.getString())) continue;
                    matches++;
                    if (net.minecraft.network.chat.TextColor.fromLegacyFormat(net.minecraft.ChatFormatting.RED).equals(line.getStyle().getColor())) red++;
                    String json = net.minecraft.network.chat.Component.Serializer.toJson(line);
                    if (phase == 0 && hide == 1) original = json;
                    if (json.equals(original)) unchanged++;
                }
                if (matches != 2-hide || unchanged != 1 || red != (phase == 1 && hide == 0 ? 1 : 0))
                    throw new AssertionError("tooltip phase=" + phase + " hidden=" + hide + " matched/red/unchanged=" + matches + "/" + red + "/" + unchanged);
            }
        }
        System.out.println("BDC117_TOOLTIP_PASS visible enchant only red; hidden enchants absent; same-text lore unchanged across wear/repair");
    }
    private static void verifyHooks(String target, String... hooks) {
        try {
            var methods = Class.forName(target).getDeclaredMethods();
            for (String hook : hooks)
                if (java.util.Arrays.stream(methods).noneMatch(method -> method.getName().contains("betterdurability$" + hook)))
                    throw new AssertionError(target + " missing " + hook);
        } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    }
    private static void checkVeinMining() {
        try {
            if (!net.minecraftforge.fml.ModList.get().isLoaded("veinmining")) throw new AssertionError("Vein Mining missing");
            var stop = Class.forName("top.theillusivec4.veinmining.veinmining.logic.VeinMiningLogic")
                    .getDeclaredMethod("stopVeining", ItemStack.class);
            stop.setAccessible(true);
            var limit = Class.forName("top.theillusivec4.veinmining.config.VeinMiningConfig$VeinMining")
                    .getField("limitedByDurability");
            boolean original = limit.getBoolean(null);
            try {
                limit.setBoolean(null, false);
                var pick = new ItemStack(Items.IRON_PICKAXE);
                pick.setDamageValue(pick.getMaxDamage() - 3);
                if ((boolean)stop.invoke(null,pick)) throw new AssertionError("healthy rejected");
                if (pick.hurt(1, new java.util.Random(3), null) || pick.getMaxDamage()-pick.getDamageValue()!=2
                        || !(boolean)stop.invoke(null,pick)) throw new AssertionError("did not stop on crossing");
                pick.setDamageValue(0);
                if ((boolean)stop.invoke(null,pick)) throw new AssertionError("repaired rejected");
                System.out.println("BDC117_VEIN_PASS native per-block predicate false/true/false on wear and repair, upstream limit disabled");
            } finally { limit.setBoolean(null, original); }
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    private static void checkCreate() {
        try {
            if (!net.minecraftforge.fml.ModList.get().isLoaded("create")) throw new AssertionError("Create missing");
            verifyHooks("com.simibubi.create.content.contraptions.components.deployer.DeployerHandler", "handleBrokenDeployerTool");
            var policy = Class.forName("darkorg.betterdurability.util.DeployerToolPolicy");
            var consumes = policy.getMethod("destroysWhenBroken", ItemStack.class);
            var warns = policy.getMethod("shouldShowConsumableWarning", ItemStack.class);
            for (var item : java.util.List.of(Items.WOODEN_AXE, Items.STONE_PICKAXE, Items.IRON_SWORD, Items.DIAMOND_PICKAXE)) {
                var stack = new ItemStack(item);
                stack.setDamageValue(stack.getMaxDamage()-2);
                boolean listed = item != Items.DIAMOND_PICKAXE;
                if ((boolean)consumes.invoke(null,stack)!=listed || (boolean)warns.invoke(null,stack)!=listed)
                    throw new AssertionError("tier mismatch: " + item);
                stack.enchant(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING,1);
                if ((boolean)consumes.invoke(null,stack) || (boolean)warns.invoke(null,stack)) throw new AssertionError("enchanted override");
            }
            org.apache.logging.log4j.LogManager.getLogger("bdc_create_regression").info(
                "BDC117_CREATE_PASS native DeployerHandler hook, consume and warning for wood/stone/iron only; enchanted override");
        } catch (ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
}
