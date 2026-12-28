package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.*;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.array.ArrayBlock;
import dev.endlessheavens.array.ArrayEntity;
import dev.endlessheavens.array.ArrayKind;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.OrnamentBlock;
import dev.endlessheavens.client.screen.InscribeScreen;
import dev.endlessheavens.client.screen.WorkshopScreen;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Glyph;
import dev.endlessheavens.craft.Inscribing;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.craft.Workshop;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.rift.Rift;
import dev.endlessheavens.rift.SpaceCrack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Draws figures through the real screen, lets every array work, travels, goes through a crack, and takes pictures of all of it. */
final class ArrayRun {
    private static BlockPos o;
    private static CraftBots.Scribe scribe;
    private static boolean pen, looks;

    private static void look(ServerPlayer p, double x, double y, double z, double tx, double ty, double tz) {
        p.teleportTo(o.getX() + x, o.getY() + y, o.getZ() + z);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(o.getX() + tx, o.getY() + ty, o.getZ() + tz));
    }
    private static void view(Minecraft mc, String name, int wait, double x, double y, double z, double tx, double ty, double tz) {
        step(wait, () -> { mc.setScreen(null); server(mc, p -> look(p, x, y, z, tx, ty, tz)); });
        step(3, () -> server(mc, p -> look(p, x, y, z, tx, ty, tz)));
        step(3, () -> shot(mc, name));
    }
    private static void hold(ServerPlayer p, ItemStack main, ItemStack off) {
        p.setItemInHand(InteractionHand.MAIN_HAND, main);
        p.setItemInHand(InteractionHand.OFF_HAND, off);
    }
    private static void array(ServerPlayer p, ArrayKind kind, Quality q, int x, int z) {
        BlockPos at = o.offset(x, 0, z);
        ServerLevel l = p.serverLevel();
        l.setBlockAndUpdate(at, ModBlocks.ARRAY.get().defaultBlockState().setValue(ArrayBlock.KIND, kind).setValue(ArrayBlock.LIT, true));
        CompoundTag tag = new CompoundTag();
        tag.putString("Quality", q.getSerializedName());
        tag.putInt("Seconds", 3600);
        tag.putUUID("Owner", p.getUUID());
        ((ArrayEntity) l.getBlockEntity(at)).loadCustomOnly(tag, l.registryAccess());
        l.sendBlockUpdated(at, l.getBlockState(at), l.getBlockState(at), 3);
    }

    static void plan(Minecraft mc) {
        step(20, () -> server(mc, p -> {
            o = p.blockPosition();
            ServerLevel l = p.serverLevel();
            l.setDayTime(13800);
            CultivationLogic.advance(p, Realm.QI_TRANSFORMATION, 1);
            CultivationLogic.get(p).artisan.skill(Craft.ARRAYS).rank = 5;
            l.setBlockAndUpdate(o.offset(0, 0, 3), ModBlocks.ARRAY_TABLE.get().defaultBlockState().setValue(OrnamentBlock.FACING, Direction.NORTH));
            l.setBlockAndUpdate(o.offset(2, 0, 3), ModBlocks.VOID_CRYSTAL.get().defaultBlockState());
            l.setBlockAndUpdate(o.offset(3, 0, 3), ModBlocks.VOID_ROCK.get().defaultBlockState());
            for (Glyph g : Glyph.values()) g.cost.get().items().forEach(s -> p.getInventory().add(s.copyWithCount(Math.min(64, s.getCount() * 8))));
            // Children among grown-ups
            for (int i = 0; i < 6; i++) {
                Citizen c = EndlessHeavens.CITIZEN.get().create(l);
                CompoundTag t = new CompoundTag();
                t.putInt("Kind", i % 3 == 2 ? Citizen.Kind.CITIZEN.ordinal() : Citizen.Kind.CHILD.ordinal());
                t.putInt("Look", i);
                c.readAdditionalSaveData(t);
                c.moveTo(o.getX() - 20.5 + i * 1.3, o.getY(), o.getZ() + 0.5, 180, 0);
                c.setYHeadRot(180);
                c.setYBodyRot(180);
                c.setNoAi(true);
                l.addFreshEntity(c);
            }
            // One of every array, far enough from each other
            int i = 0;
            for (ArrayKind k : ArrayKind.values()) array(p, k, i % 2 == 0 ? Quality.FINE : Quality.COMMON, 40 + 45 * (i++), 40);
            p.setGameMode(GameType.CREATIVE);
        }));
        String part = System.getProperty("endlessheavens.only", "");
        if (part.equals("arrays_work")) work(mc);
        else if (part.equals("arrays_rift")) rift(mc);
        else crafts(mc);
    }

    private static void crafts(Minecraft mc) {
        step(10, () -> { mc.options.hideGui = true; mc.options.fov().set(50); });
        view(mc, "a01_table", 10, 0.5, 0, 0.8, 0.9, 0.7, 3.5);
        view(mc, "a02_children", 25, -17, 0, -4, -17, 0.8, 0.5);
        view(mc, "a03_child_near", 5, -19.3, 0, -1.6, -19.7, 0.7, 0.5);
        step(10, () -> { mc.options.hideGui = false; mc.options.fov().set(70); server(mc, p -> { p.setGameMode(GameType.SURVIVAL); look(p, 0.5, 0, 0.5, 0.5, 0.8, 3.5); Workshop.open(p, Craft.ARRAYS, o.offset(0, 0, 3)); }); });
        for (int i : new int[] {0, 6, 12}) {
            step(3, () -> page(mc, 0, i));
            step(3, () -> shot(mc, "b0" + i + "_recipe"));
        }
        step(3, () -> page(mc, 1, 0));
        step(3, () -> shot(mc, "b20_riddles"));
        step(3, () -> page(mc, 2, 0));
        step(3, () -> shot(mc, "b21_orders"));
        inscribe(mc, "b3", Glyph.FIRE_TALISMAN);
        step(10, () -> server(mc, p -> Workshop.open(p, Craft.ARRAYS, o.offset(0, 0, 3))));
        inscribe(mc, "b4", Glyph.KILLING_ARRAY);
        step(20, () -> { });
        step(3, () -> shot(mc, "b50_after"));

        // Things in the hand and on the ground
        step(10, () -> { mc.setScreen(null); server(mc, p -> { p.getInventory().clearContent(); hold(p, new ItemStack(ModItems.SPIRIT_STONE.get(), 3), Quality.HEAVENLY.on(ArrayKind.KILLING.stack())); look(p, 0.5, 0, -8, 0.5, 1.4, -14); p.serverLevel().setDayTime(5000); }); });
        step(3, () -> shot(mc, "c01_stone"));
        for (Quality q : Quality.values()) {
            step(12, () -> server(mc, p -> hold(p, q.on(WeaponItem.Kind.SWORD.stack()), Pill.HEALING.stack(q, 1))));
            step(3, () -> shot(mc, "c1" + q.ordinal() + "_" + q.getSerializedName()));
        }
        step(12, () -> server(mc, p -> { p.setGameMode(GameType.CREATIVE); hold(p, ItemStack.EMPTY, ItemStack.EMPTY); }));
        step(10, () -> mc.setScreen(new CreativeModeInventoryScreen(mc.player, mc.level.enabledFeatures(), false)));
        step(6, () -> { if (mc.screen instanceof CreativeModeInventoryScreen s) tab(s); });
        step(4, () -> shot(mc, "c20_creative"));
        step(4, () -> { if (mc.screen instanceof CreativeModeInventoryScreen s) s.mouseScrolled(s.width / 2.0, s.height / 2.0, 0, -4); });
        step(4, () -> shot(mc, "c21_creative"));
        step(5, () -> mc.setScreen(null));

        // Meditation on a hay bale and on the ground, from outside
        step(20, () -> server(mc, p -> { p.setGameMode(GameType.SURVIVAL); p.serverLevel().setBlockAndUpdate(o.offset(0, 0, -20), Blocks.HAY_BLOCK.defaultBlockState()); look(p, 0.5, 1, -19.5, 0.5, 2.5, -25); }));
        step(50, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT); mc.options.hideGui = true; server(mc, CultivationLogic::toggleMeditation); });
        step(5, () -> shot(mc, "d01_meditation_hay"));
        step(10, () -> server(mc, CultivationLogic::toggleMeditation));
        step(20, () -> server(mc, p -> look(p, 6.5, 0, -19.5, 6.5, 1.5, -25)));
        step(50, () -> server(mc, CultivationLogic::toggleMeditation));
        step(5, () -> shot(mc, "d02_meditation"));
        for (dev.endlessheavens.cultivation.Realm r : dev.endlessheavens.cultivation.Realm.values()) { // what lies on the ground grows with the realm
            step(75, () -> server(mc, p -> CultivationLogic.get(p).set(r, 1)));
            step(5, () -> shot(mc, "d03_meditation_" + r.ordinal()));
        }
        step(70, () -> server(mc, p -> { CultivationLogic.get(p).set(dev.endlessheavens.cultivation.Realm.BODY_TEMPERING, 2); p.setHealth(p.getMaxHealth()); CultivationLogic.beginTribulation(p); }));
        step(5, () -> shot(mc, "d04_tribulation"));
        step(100, () -> { });
        step(5, () -> { server(mc, p -> EndlessHeavens.LOGGER.info("SHOTRUN after the tribulation: {} sits {}", CultivationLogic.get(p).realm(), CultivationLogic.isMeditating(p))); shot(mc, "d05_through"); });
        step(10, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); server(mc, p -> { CultivationLogic.toggleMeditation(p); p.setGameMode(GameType.CREATIVE); p.getAbilities().flying = true; p.onUpdateAbilities(); }); });

    }

    private static void work(Minecraft mc) {
        step(10, () -> { mc.options.hideGui = true; server(mc, p -> { p.getInventory().clearContent(); p.getAbilities().flying = true; p.onUpdateAbilities(); }); });
        for (int hour : new int[] {5000, 14500}) for (ArrayKind k : ArrayKind.values()) {
            int x = 40 + 45 * k.ordinal();
            if (hour == 14500 && k.ordinal() % 3 != 0 && k != ArrayKind.TELEPORT) continue;
            step(40, () -> server(mc, p -> {
                p.serverLevel().setDayTime(hour);
                look(p, x + 0.5, 8, 40 - 17, x + 0.5, 0.5, 38);
                for (int i = 0; i < 3; i++) {
                    var husk = EntityType.HUSK.create(p.serverLevel());
                    husk.moveTo(o.getX() + x + 3 - 2.5 * i, o.getY(), o.getZ() + 44);
                    husk.setNoAi(true);
                    p.serverLevel().addFreshEntity(husk);
                }
            }));
            for (int i = 0; i < 2; i++) {
                String name = "e" + (hour > 9000 ? "n" : "d") + k.ordinal() + "_" + k.id() + i;
                step(i == 0 ? 13 : 2, () -> shot(mc, name));
            }
            if (hour < 9000) view(mc, "f" + k.ordinal() + "_" + k.id(), 5, x + 0.5, 1.6, 38, x + 0.5, 0, 40.5);
        }

        // A journey
        int x = 40 + 45 * ArrayKind.TELEPORT.ordinal();
        step(20, () -> server(mc, p -> { array(p, ArrayKind.TELEPORT, Quality.FINE, x + 90, 90); look(p, x + 0.5, 0.2, 40.5, x + 0.5, 1.5, 50); }));
        step(10, () -> { mc.options.hideGui = false; server(mc, p -> { p.setGameMode(GameType.SURVIVAL); hold(p, new ItemStack(ModItems.SPIRIT_STONE.get(), 40), ItemStack.EMPTY); mc.getToasts().clear(); use(p, x, 40); }); });
        step(5, () -> shot(mc, "g01_places"));
        step(5, () -> server(mc, p -> dev.endlessheavens.sect.Dialogue.choose(p, 0)));
        step(20, () -> { mc.setScreen(null); mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK); });
        step(16, () -> shot(mc, "g02_leaving"));
        step(20, () -> shot(mc, "g03_leaving"));
        step(20, () -> shot(mc, "g04_gone"));
        step(5, () -> server(mc, p -> { if (p.blockPosition().getX() != o.getX() + x + 90) EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: not carried, at {}", p.blockPosition()); }));

    }

    private static void rift(Minecraft mc) {
        step(60, () -> { mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); mc.options.hideGui = true; server(mc, p -> {
            p.setGameMode(GameType.CREATIVE);
            p.serverLevel().setDayTime(5000);
            SpaceCrack.open(p.serverLevel(), new Vec3(o.getX() - 60, o.getY() + 0.5, o.getZ() + 0.5), 2400, 1.1F, SpaceCrack.Kind.NATURAL);
            look(p, -60, 0, -7.5, -60, 1.8, 0.5);
        }); });
        step(3, () -> shot(mc, "h01_crack"));
        view(mc, "h02_crack_side", 5, -53, 0, -5, -60, 1.8, 0.5);
        step(20, () -> server(mc, p -> p.serverLevel().setDayTime(15000)));
        step(3, () -> shot(mc, "h03_crack_night"));
        step(30, () -> server(mc, ArrayRun::journeys)); // the test server has only one world, so this is tested here
        step(30, () -> { mc.options.hideGui = false; server(mc, p -> { p.setGameMode(GameType.SURVIVAL); Rift.enter(p, null); }); });
        step(60, () -> { });
        step(5, () -> shot(mc, "i01_void"));
        for (int i = 0; i < 4; i++) {
            int turn = i;
            step(10, () -> { mc.options.hideGui = true; server(mc, p -> p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), turn * 90, 15)); });
            step(3, () -> shot(mc, "i1" + turn + "_void"));
        }
        step(40, () -> server(mc, p -> {
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            var at = p.position();
            p.teleportTo(at.x - 34, at.y + 26, at.z - 34);
            p.lookAt(EntityAnchorArgument.Anchor.EYES, at);
        }));
        step(3, () -> shot(mc, "i20_from_above"));
        step(40, () -> server(mc, p -> p.serverLevel().getEntitiesOfClass(SpaceCrack.class, p.getBoundingBox().inflate(140)).forEach(c -> {
            Vec3 at = c.position();
            p.teleportTo(at.x + 6, at.y + 1.5, at.z + 6);
            p.lookAt(EntityAnchorArgument.Anchor.EYES, at.add(0, 1.6, 0));
        })));
        step(3, () -> shot(mc, "i30_exit"));
        step(30, () -> server(mc, p -> { p.setGameMode(GameType.SURVIVAL); Rift.leave(p, false); }));
        step(3, () -> { mc.options.hideGui = false; shot(mc, "i40_back"); });
    }

    private static void expect(boolean good, String what) { if (!good) EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: {}", what); }

    /** Too weak, in, out again, and thrown out after a fall. */
    private static void journeys(ServerPlayer p) {
        ServerLevel home = p.serverLevel();
        Vec3 from = p.position();
        p.setGameMode(GameType.SURVIVAL);
        CultivationLogic.advance(p, Realm.QI_AWAKENING, 0);
        p.setHealth(p.getMaxHealth());
        p.invulnerableTime = 0;
        Rift.enter(p, null);
        expect(!Rift.is(p.level()) && p.getHealth() < p.getMaxHealth(), "the crack does not reject a weak body");
        CultivationLogic.advance(p, Realm.QI_TRANSFORMATION, 1);
        Rift.enter(p, null);
        expect(Rift.is(p.level()), "the crack leads nowhere");
        if (!Rift.is(p.level())) return;
        ServerLevel rift = p.serverLevel();
        expect(rift.getBlockState(p.blockPosition().below()).isSolid(), "there is no ground");
        int chests = 0, crystals = 0;
        for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-70, -30, -70), p.blockPosition().offset(70, 40, 70))) {
            if (rift.getBlockEntity(b) instanceof dev.endlessheavens.block.TreasureChestBlock.Entity) chests++;
            else if (rift.getBlockState(b).is(ModBlocks.VOID_CRYSTAL.get())) crystals++;
        }
        EndlessHeavens.LOGGER.info("SHOTRUN rift: {} chests, {} crystals", chests, crystals);
        expect(chests > 0 && crystals > 2, "a poor place");
        Rift.leave(p, false);
        expect(p.level() == home && p.position().distanceTo(from) < 9, "came out at " + p.position() + " instead of " + from);
        expect(CultivationLogic.get(p).hasDiscovered(Rift.LEFT), "nobody remembers the journey");
        Rift.enter(p, null);
        p.setHealth(p.getMaxHealth());
        p.teleportTo(p.getX(), 20, p.getZ());
        Rift.tick(p, CultivationLogic.get(p));
        expect(p.level() == home && p.getHealth() < p.getMaxHealth(), "whoever falls, falls for ever");
        p.setHealth(p.getMaxHealth());
    }

    private static void use(ServerPlayer p, int x, int z) {
        BlockPos at = o.offset(x, 0, z);
        p.serverLevel().getBlockState(at).useWithoutItem(p.serverLevel(), p, new net.minecraft.world.phys.BlockHitResult(at.getCenter(), Direction.UP, at, false));
    }

    private static void tab(CreativeModeInventoryScreen s) {
        var wanted = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.get(EndlessHeavens.id("crafts"));
        try {
            var m = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
            m.setAccessible(true);
            m.invoke(s, wanted);
        } catch (ReflectiveOperationException e) { EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: no tab", e); }
    }

    private static void page(Minecraft mc, int tab, int recipe) {
        mc.getToasts().clear();
        if (mc.screen instanceof WorkshopScreen s) s.show(tab, recipe);
        else EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: no workshop but {}", mc.screen);
    }

    private static void inscribe(Minecraft mc, String name, Glyph glyph) {
        step(10, () -> Network.send(Network.Action.CRAFT, glyph.ordinal(), 1));
        step(5, () -> mc.getToasts().clear());
        step(3, () -> shot(mc, name + "0_intro"));
        step(1, () -> {
            if (!(mc.screen instanceof InscribeScreen s)) { EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: no inscribing but {}", mc.screen); return; }
            s.keyPressed(GLFW.GLFW_KEY_SPACE, 0, 0);
            s.keyReleased(GLFW.GLFW_KEY_SPACE, 0, 0);
            s.guided = true;
            pen = looks = false;
            scribe = new CraftBots.Scribe(s.work, CraftBots.Skill.EXPERT, 5);
        });
        step(1, () -> {
            if (!(mc.screen instanceof InscribeScreen s) || s.work.phase == Inscribing.Phase.DONE) return;
            again();
            scribe.think();
            s.handX = scribe.handX;
            s.handY = scribe.handY;
            if (scribe.down != pen) { if (scribe.down) s.keyPressed(GLFW.GLFW_KEY_SPACE, 0, 0); else s.keyReleased(GLFW.GLFW_KEY_SPACE, 0, 0); }
            if (scribe.look != looks) { if (scribe.look) s.keyPressed(GLFW.GLFW_KEY_F, 0, 0); else s.keyReleased(GLFW.GLFW_KEY_F, 0, 0); }
            pen = scribe.down;
            looks = scribe.look;
            int t = s.work.time;
            if (t % 90 == 30 || s.work.isWave() && t % 9 == 0) shot(mc, name + "1_" + String.format("%04d", t));
        });
        step(20, () -> { });
        step(5, () -> {
            shot(mc, name + "2_result");
            if (mc.screen instanceof InscribeScreen s) EndlessHeavens.LOGGER.info("SHOTRUN inscribed {}: {} at {}, score {}", glyph, s.work.phase, s.work.time, s.work.score());
        });
    }
}
