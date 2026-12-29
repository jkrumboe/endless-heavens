package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import dev.endlessheavens.array.ArrayBlock;
import dev.endlessheavens.array.ArrayEntity;
import dev.endlessheavens.array.ArrayKind;
import dev.endlessheavens.block.DecoBlocks;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.MonumentBlock;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.RobeItem;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Statues, arrays of every rank, small things, how one sits and stands up, and roofs from below. Run with: gradlew runClientShots -Ponly=polish */
final class PolishRun {
    private static Vec3 base = Vec3.ZERO;

    private static void clear(ServerPlayer p) {
        p.serverLevel().getEntitiesOfClass(Entity.class, new AABB(BlockPos.containing(base)).inflate(60), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
        for (BlockPos b : BlockPos.betweenClosed(BlockPos.containing(base).offset(-22, 0, 1), BlockPos.containing(base).offset(22, 20, 40))) if (!p.serverLevel().getBlockState(b).isAir()) p.serverLevel().removeBlock(b, false);
        for (EquipmentSlot s : EquipmentSlot.values()) if (s != EquipmentSlot.BODY) p.setItemSlot(s, ItemStack.EMPTY);
        p.teleportTo(p.serverLevel(), base.x, base.y, base.z, 0, 4);
    }
    private static void scene(Minecraft mc, int wait, String name, java.util.function.Consumer<ServerPlayer> what) {
        step(4, () -> { mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(CameraType.FIRST_PERSON); server(mc, p -> { clear(p); what.accept(p); }); });
        step(wait, () -> { });
        step(3, () -> shot(mc, name));
    }
    private static void put(ServerPlayer p, double x, double y, double z, float yaw, float pitch) { p.teleportTo(p.serverLevel(), base.x + x, base.y + y, base.z + z, yaw, pitch); }

    /** Alone with -Ponly=polish_sit. */
    static void sitting(Minecraft mc) {
        // Before, while and after sitting, without and with armor
        for (int k = 0; k <= RobeItem.Set.values().length + 1; k++) {
            int n = k;
            step(10, () -> { mc.options.hideGui = true; mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); server(mc, p -> {
                clear(p);
                if (n > RobeItem.Set.values().length) { // clothes of the game
                    p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(net.minecraft.world.item.Items.IRON_LEGGINGS));
                    p.setItemSlot(EquipmentSlot.FEET, new ItemStack(net.minecraft.world.item.Items.GOLDEN_BOOTS));
                } else if (n > 0) for (var t : RobeItem.Piece.COMMON) if (t.set() == RobeItem.Set.values()[n - 1]) p.setItemSlot(t.type().getSlot(), t.stack());
            }); });
            step(16, () -> { });
            step(3, () -> shot(mc, "f" + n + "_0_before"));
            step(4, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            step(3, () -> shot(mc, "f" + n + "_0_before_back"));
            step(4, () -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); server(mc, CultivationLogic::toggleMeditation); });
            step(24, () -> { });
            step(3, () -> shot(mc, "f" + n + "_1_sits"));
            step(4, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            step(3, () -> shot(mc, "f" + n + "_1_sits_back"));
            step(4, () -> { mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); mc.player.setXRot(-40); });
            step(3, () -> shot(mc, "f" + n + "_1_sits_top"));
            step(1, () -> mc.player.setXRot(0));
            step(4, () -> server(mc, CultivationLogic::toggleMeditation));
            step(24, () -> { });
            step(3, () -> shot(mc, "f" + n + "_2_after"));
        }
    }

    static List<ItemStack> things() {
        List<ItemStack> all = new ArrayList<>();
        ModItems.RINGS.values().forEach(i -> all.add(new ItemStack(i.get())));
        for (Craft c : Craft.values()) all.add(new ItemStack(ModItems.BADGES.get(c).get()));
        all.add(new ItemStack(ModItems.JADE_SLIP.get()));
        all.add(new ItemStack(ModItems.SPATIAL_TALISMAN.get()));
        all.add(new ItemStack(ModItems.HANDBOOK.get()));
        ModItems.TALISMANS.values().forEach(i -> all.add(new ItemStack(i.get())));
        all.add(new ItemStack(ModItems.SEALING_SCRIPT.get()));
        for (Quality q : Quality.values()) all.add(q.on(new ItemStack(ModItems.PILLS.get(Pill.HEALING).get())));
        for (Pill k : Pill.values()) all.add(new ItemStack(ModItems.PILLS.get(k).get()));
        for (String s : new String[] {"nine_phoenix", "flowing_river"}) for (var m : dev.endlessheavens.cultivation.Manual.values()) if (m.name().equalsIgnoreCase(s)) { ItemStack b = new ItemStack(ModItems.CULTIVATION_MANUAL.get()); b.set(ModItems.MANUAL.get(), m); all.add(b); }
        for (Technique t : new Technique[] {Technique.AZURE_DRAGON, Technique.WILDFIRE}) { ItemStack b = new ItemStack(ModItems.TECHNIQUE_SCROLL.get()); b.set(ModItems.TECHNIQUE.get(), t); all.add(b); }
        for (String s : new String[] {"spirit_stone", "middle_spirit_stone", "high_spirit_stone", "supreme_spirit_stone", "spatial_stone"}) all.add(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(dev.endlessheavens.EndlessHeavens.id(s))));
        return all;
    }

    static void plan(Minecraft mc) {
        step(40, () -> server(mc, p -> {
            base = p.position();
            p.setGameMode(GameType.CREATIVE);
            p.serverLevel().setDayTime(4000);
            p.serverLevel().setWeatherParameters(100000, 0, false, false);
        }));
        if (System.getProperty("endlessheavens.only", "").endsWith("sit")) {
            sitting(mc);
            return;
        }
        String[] statues = {"sword", "sage", "general", "lotus", "dragon"};
        scene(mc, 30, "a_statues", p -> {
            for (int i = 0; i < 5; i++) p.serverLevel().setBlockAndUpdate(BlockPos.containing(base).offset(12 - 6 * i, 0, 14), DecoBlocks.ALL.get("statue_" + statues[i]).get().defaultBlockState().setValue(MonumentBlock.FACING, Direction.NORTH).setValue(MonumentBlock.SIZE, 3));
        });
        step(6, () -> server(mc, p -> put(p, -5, 2, 5, -30, -6)));
        step(3, () -> shot(mc, "a_statues_near"));
        // Every rank
        for (int hour : new int[] {4000, 14500}) scene(mc, 70, "b_arrays_" + hour, p -> {
            p.serverLevel().setDayTime(hour);
            for (int i = 0; i < 4; i++) {
                BlockPos at = BlockPos.containing(base).offset(12 - 8 * i, 0, 13);
                p.serverLevel().setBlockAndUpdate(at, ModBlocks.ARRAY.get().defaultBlockState().setValue(ArrayBlock.KIND, ArrayKind.TELEPORT).setValue(ArrayBlock.LIT, true));
                ((ArrayEntity) p.serverLevel().getBlockEntity(at)).lay(Quality.values()[i].on(ArrayKind.TELEPORT.stack()), p);
            }
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            put(p, 0, 4.5, 0, 0, 20);
        });
        for (int i = 0; i < 4; i++) {
            int n = i;
            step(8, () -> server(mc, p -> { p.serverLevel().setDayTime(4000); put(p, 12 - 8 * n, 2, 7, 0, 18); }));
            step(3, () -> shot(mc, "b_array_" + n));
        }
        // Small things: framed, on the ground, in the hand
        scene(mc, 30, "c_framed", p -> {
            var all = things();
            for (int i = 0; i < all.size(); i++) {
                BlockPos wall = BlockPos.containing(base).offset(5 - i % 11, 3 - i / 11, 5);
                p.serverLevel().setBlockAndUpdate(wall, Blocks.SMOOTH_STONE.defaultBlockState());
                ItemFrame f = new ItemFrame(p.serverLevel(), wall.north(), Direction.NORTH);
                f.setItem(all.get(i));
                p.serverLevel().addFreshEntity(f);
            }
        });
        scene(mc, 30, "c_ground", p -> {
            var all = things();
            for (int i = 0; i < all.size(); i++) {
                ItemEntity e = new ItemEntity(p.serverLevel(), base.x + 3.6 - i % 8, base.y + 0.2, base.z + 2 + i / 8 * 1.1, all.get(i), 0, 0, 0);
                e.setPickUpDelay(32767);
                p.serverLevel().addFreshEntity(e);
            }
        });
        int[] held = {3, 4, 7, 8, 9, 10, 18, 31, 32, 34, 36, 37, 38, 39, 40};
        for (int i : held) {
            step(4, () -> { mc.setScreen(null); mc.options.hideGui = false; mc.options.setCameraType(CameraType.FIRST_PERSON); server(mc, p -> { clear(p); p.setItemSlot(EquipmentSlot.MAINHAND, things().get(i)); }); });
            step(26, () -> { });
            step(3, () -> shot(mc, String.format("d_%02d_first", i)));
            step(5, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            step(3, () -> shot(mc, String.format("d_%02d_third", i)));
        }
        step(6, () -> { mc.options.setCameraType(CameraType.FIRST_PERSON); server(mc, p -> { clear(p); p.setGameMode(GameType.SURVIVAL); var all = things(); for (int i = 0; i < 36; i++) p.getInventory().setItem(i, i < all.size() ? all.get(i) : ItemStack.EMPTY); }); });
        step(12, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(3, () -> shot(mc, "e_inventory"));
        step(2, () -> { mc.player.closeContainer(); server(mc, p -> p.getInventory().clearContent()); });
        sitting(mc);
        // A roof from below
        scene(mc, 40, "g_roof", p -> {
            var l = p.serverLevel();
            var house = l.getStructureManager().getOrCreate(dev.endlessheavens.EndlessHeavens.id("road_teahouse"));
            BlockPos at = BlockPos.containing(base).offset(-house.getSize().getX() / 2, 0, 8);
            house.placeInWorld(l, at, at, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(), l.getRandom(), 2);
            put(p, 3, 0, 6, 10, -38);
        });
        step(6, () -> server(mc, p -> put(p, -7, 0, 6, -50, -32)));
        step(3, () -> shot(mc, "g_roof_corner"));
        // Which way the dragon flies
        scene(mc, 1, "h_dragon", p -> { p.getAbilities().flying = true; p.onUpdateAbilities(); put(p, 0, 9, -9, 0, 8); });
        step(6, () -> server(mc, p -> {
            var z = net.minecraft.world.entity.EntityType.HUSK.create(p.serverLevel());
            z.setNoAi(true);
            z.moveTo(base.x, base.y, base.z + 11);
            p.serverLevel().addFreshEntity(z);
            p.setInvulnerable(true);
            Techniques.cast(new Techniques.Cast(p, Technique.AZURE_DRAGON, 1, SpiritRoot.WATER, 1));
        }));
        step(20, () -> { });
        for (int i = 0; i < 6; i++) { int n = i; step(3, () -> shot(mc, "h_dragon_" + n)); }
    }
}
