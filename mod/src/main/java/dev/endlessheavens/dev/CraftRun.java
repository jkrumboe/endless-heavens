package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.*;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.OrnamentBlock;
import dev.endlessheavens.client.screen.BrewScreen;
import dev.endlessheavens.client.screen.ForgeScreen;
import dev.endlessheavens.client.screen.WorkshopScreen;
import dev.endlessheavens.craft.Brewing;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.Secret;
import dev.endlessheavens.craft.Smithing;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.craft.Workshop;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.network.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** Works at the cauldron and at the forge, through the real screens and keys, and takes pictures. */
final class CraftRun {
    private static BlockPos cauldron, forge;
    private static CraftBots.Brew brewer;
    private static CraftBots.Smith smith;
    private static boolean fire, hammer;

    static void plan(Minecraft mc) {
        step(20, () -> server(mc, p -> {
            BlockPos at = p.blockPosition().offset(0, 0, 3);
            cauldron = at.offset(1, 0, 0);
            forge = at.offset(-1, 0, 0);
            p.serverLevel().setDayTime(6000);
            p.serverLevel().setBlockAndUpdate(cauldron, ModBlocks.ALCHEMY_CAULDRON.get().defaultBlockState().setValue(OrnamentBlock.FACING, Direction.NORTH));
            p.serverLevel().setBlockAndUpdate(forge, ModBlocks.SPIRIT_FORGE.get().defaultBlockState().setValue(OrnamentBlock.FACING, Direction.NORTH));
            p.serverLevel().setBlockAndUpdate(at.offset(3, 0, 1), ModBlocks.ALCHEMY_CAULDRON.get().defaultBlockState().setValue(OrnamentBlock.FACING, Direction.WEST));
            p.serverLevel().setBlockAndUpdate(at.offset(-3, 0, 1), ModBlocks.SPIRIT_FORGE.get().defaultBlockState().setValue(OrnamentBlock.FACING, Direction.WEST));
            ModBlocks.HERBS.forEach(b -> p.getInventory().add(new ItemStack(b.get(), 40)));
            p.getInventory().add(new ItemStack(ModItems.SPIRIT_STONE.get(), 64));
            p.getInventory().add(new ItemStack(ModItems.BEAST_CORE.get(), 20));
            p.getInventory().add(new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 64));
            p.getInventory().add(new ItemStack(net.minecraft.world.item.Items.GOLD_INGOT, 20));
            p.getInventory().add(new ItemStack(net.minecraft.world.item.Items.COPPER_INGOT, 20));
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.position().add(0, 0.6, 3));
        }));
        step(20, () -> { mc.options.hideGui = true; mc.options.fov().set(50); });
        step(5, () -> shot(mc, "c01_blocks"));
        step(10, () -> server(mc, p -> { p.teleportTo(p.getX() + 1, p.getY(), p.getZ() + 1.2); p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, cauldron.getCenter()); }));
        step(5, () -> shot(mc, "c02_cauldron"));
        step(10, () -> server(mc, p -> { p.teleportTo(p.getX() - 2, p.getY(), p.getZ()); p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, forge.getCenter()); }));
        step(5, () -> shot(mc, "c03_forge"));
        step(10, () -> { mc.options.hideGui = false; mc.options.fov().set(70); server(mc, p -> Workshop.open(p, Craft.ALCHEMY, cauldron)); });
        for (int i : new int[] {0, 5, 9}) {
            step(3, () -> page(mc, 0, i));
            step(3, () -> shot(mc, "c1" + i + "_alchemy"));
        }
        step(3, () -> page(mc, 1, 0));
        step(3, () -> shot(mc, "c20_riddles"));
        step(3, () -> page(mc, 2, 0));
        step(3, () -> shot(mc, "c21_orders"));
        brew(mc, "c3", Pill.HEALING, 1);
        step(5, () -> server(mc, p -> {
            var a = CultivationLogic.get(p).artisan;
            a.skill(Craft.ALCHEMY).rank = 3;
            a.skill(Craft.SMITHING).rank = 2;
            Workshop.discover(p, Secret.BITTER_TONGUE);
            Workshop.discover(p, Secret.MOON_DEW);
            Workshop.discover(p, Secret.OLD_MASTERS);
            Workshop.discover(p, Secret.SINGING_METAL);
            Workshop.open(p, Craft.ALCHEMY, cauldron);
        }));
        brew(mc, "c4", Pill.SPIRIT_ASCENT, 2);
        step(20, () -> { });
        step(3, () -> page(mc, 1, 0));
        step(3, () -> shot(mc, "c50_secrets"));
        step(10, () -> server(mc, p -> {
            ItemStack sword = WeaponItem.Kind.SWORD.stack();
            p.getInventory().selected = 8;
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(8));
            ItemStack before = p.getInventory().getItem(8).copy();
            p.getInventory().setItem(8, sword);
            p.getInventory().add(before);
            WeaponItem.feed(p, 60);
            Workshop.open(p, Craft.SMITHING, forge);
        }));
        for (int i : new int[] {0, 6, 9, 10}) {
            step(3, () -> page(mc, 0, i));
            step(3, () -> shot(mc, "c6" + i + "_smithing"));
        }
        step(3, () -> page(mc, 1, 0));
        step(3, () -> shot(mc, "c70_riddles"));
        step(3, () -> page(mc, 2, 0));
        step(3, () -> shot(mc, "c71_orders"));
        forge(mc, "c8", WeaponItem.Kind.COMMON.indexOf(WeaponItem.Kind.SWORD), 1);
        forge(mc, "c9", WeaponItem.Kind.COMMON.indexOf(WeaponItem.Kind.HAMMER), 1);
        step(20, () -> { });
        step(3, () -> shot(mc, "c99_after"));
        step(5, () -> server(mc, p -> EndlessHeavens.LOGGER.info("SHOTRUN crafts: {}", CultivationLogic.get(p).artisan.save())));
        step(5, () -> mc.setScreen(null));
    }

    private static void page(Minecraft mc, int tab, int recipe) {
        if (mc.screen instanceof WorkshopScreen s) s.show(tab, recipe);
        else EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: no workshop but {}", mc.screen);
    }

    private static void key(Screen s, int key, boolean down) {
        if (down) s.keyPressed(key, 0, 0);
        else s.keyReleased(key, 0, 0);
    }

    private static void brew(Minecraft mc, String name, Pill pill, int method) {
        step(10, () -> Network.send(Network.Action.CRAFT, pill.ordinal(), method));
        step(3, () -> shot(mc, name + "0_intro"));
        step(1, () -> {
            if (!(mc.screen instanceof BrewScreen s)) { EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: no brewing"); return; }
            key(s, GLFW.GLFW_KEY_SPACE, true);
            key(s, GLFW.GLFW_KEY_SPACE, false);
            fire = false;
            brewer = new CraftBots.Brew(s.brew, CraftBots.Skill.EXPERT, 5, new CraftBots.Brewer() {
                @Override public void add(int index) { s.keyPressed(GLFW.GLFW_KEY_1 + index, 0, 0); }
                @Override public void skim(float x, float y) { s.skimAt(x, y); }
                @Override public void close() { key(s, GLFW.GLFW_KEY_SPACE, true); key(s, GLFW.GLFW_KEY_SPACE, false); }
            });
        });
        for (int i = 0; i < 1100; i++) step(1, () -> {
            if (!(mc.screen instanceof BrewScreen s)) return;
            if (s.brew.phase == Brewing.Phase.DONE) return;
            boolean now = brewer.think();
            if (now != fire) key(s, GLFW.GLFW_KEY_F, now);
            fire = now;
            int t = s.brew.time;
            if (t % 60 == 40 && t < 1000) shot(mc, name + "1_" + String.format("%04d", t));
            if (s.brew.phase == Brewing.Phase.CONDENSE && s.brew.ring > 0 && Math.abs(s.brew.ring - 0.6F) < 0.014F) shot(mc, name + "2_ring" + s.brew.ringsLeft);
        });
        step(20, () -> { });
        step(5, () -> { if (mc.screen instanceof BrewScreen s) EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: still brewing, {} at {}", s.brew.phase, s.brew.time); });
    }

    private static void forge(Minecraft mc, String name, int recipe, int method) {
        step(10, () -> Network.send(Network.Action.CRAFT, recipe, method));
        step(3, () -> shot(mc, name + "0_intro"));
        step(1, () -> {
            if (!(mc.screen instanceof ForgeScreen s)) { EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: no forging"); return; }
            key(s, GLFW.GLFW_KEY_SPACE, true);
            key(s, GLFW.GLFW_KEY_SPACE, false);
            fire = hammer = false;
            smith = new CraftBots.Smith(s.work, CraftBots.Skill.EXPERT, 5);
        });
        for (int i = 0; i < 900; i++) step(1, () -> {
            if (!(mc.screen instanceof ForgeScreen s)) return;
            if (s.work.phase == Smithing.Phase.DONE) {
                if (s.work.newsAge == 0) shot(mc, name + "3_done");
                return;
            }
            smith.think();
            if (smith.fire != fire) key(s, GLFW.GLFW_KEY_F, fire = smith.fire);
            if (smith.hammer != hammer) key(s, GLFW.GLFW_KEY_SPACE, hammer = smith.hammer);
            int t = s.work.time;
            if (t % 50 == 30 && t < 900) shot(mc, name + "1_" + String.format("%04d", t));
            if (s.work.phase == Smithing.Phase.QUENCH && s.work.newsAge == 10) shot(mc, name + "2_quench");
        });
        step(20, () -> { });
        step(5, () -> { if (mc.screen instanceof ForgeScreen s) EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: still forging, {} at {}", s.work.phase, s.work.time); });
    }
}
