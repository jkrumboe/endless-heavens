package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.DecoBlocks;
import dev.endlessheavens.block.MonumentBlock;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.RobeItem;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.craft.WeaponSoul;
import dev.endlessheavens.craft.Workshop;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.item.ModItems;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Rotations;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Weapons and armor from all sides. Run with: gradlew runClientShots -Ponly=relic */
final class RelicRun {
    private static Vec3 base = Vec3.ZERO;

    private static ItemStack with(ItemStack s, int grade, float growth, Quality q) {
        s.set(ModItems.SOUL.get(), new WeaponSoul(grade, growth, 1));
        return q.on(s);
    }
    private static void dress(net.minecraft.world.entity.LivingEntity e, RobeItem.Set set, int grade, Quality q) {
        for (var p : RobeItem.Piece.COMMON) if (p.set() == set) e.setItemSlot(p.type().getSlot(), with(p.stack(), grade, 20, q));
    }
    private static ArmorStand stand(ServerPlayer p, double x, double z, float yaw) {
        ArmorStand a = new ArmorStand(p.serverLevel(), base.x + x, base.y, base.z + z);
        a.setShowArms(true);
        a.setNoBasePlate(true);
        a.setYRot(yaw);
        a.yBodyRot = a.yHeadRot = yaw;
        a.setRightArmPose(new Rotations(-40, 0, 8));
        a.setLeftArmPose(new Rotations(-6, 0, -8));
        p.serverLevel().addFreshEntity(a);
        return a;
    }
    private static void clear(ServerPlayer p) {
        p.serverLevel().getEntitiesOfClass(Entity.class, new AABB(BlockPos.containing(base)).inflate(40), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
        for (BlockPos b : BlockPos.betweenClosed(BlockPos.containing(base).offset(-14, 0, 1), BlockPos.containing(base).offset(14, 20, 24))) if (!p.serverLevel().getBlockState(b).isAir()) p.serverLevel().removeBlock(b, false);
        for (EquipmentSlot s : EquipmentSlot.values()) if (s != EquipmentSlot.BODY) p.setItemSlot(s, ItemStack.EMPTY);
        p.teleportTo(p.serverLevel(), base.x, base.y, base.z, 0, 8);
    }
    private static void scene(Minecraft mc, int wait, String name, java.util.function.Consumer<ServerPlayer> what) {
        step(4, () -> { mc.setScreen(null); mc.options.hideGui = true; mc.options.setCameraType(CameraType.FIRST_PERSON); server(mc, p -> { clear(p); what.accept(p); }); });
        step(wait, () -> { });
        step(3, () -> shot(mc, name));
    }

    static void plan(Minecraft mc) {
        step(40, () -> server(mc, p -> {
            base = p.position();
            p.setGameMode(GameType.CREATIVE);
            p.serverLevel().setDayTime(4000);
            p.serverLevel().setWeatherParameters(100000, 0, false, false);
        }));
        for (int side = 0; side < 2; side++) for (RobeItem.Set set : RobeItem.Set.values()) {
            float yaw = side == 0 ? 160 : -20;
            scene(mc, 24, "r1_" + set.id() + (side == 0 ? "_front" : "_back"), p -> { for (int g = 0; g < 4; g++) { ArmorStand a = stand(p, 2.1 - 1.4 * g, 3.4, yaw); dress(a, set, g, Quality.COMMON); a.setItemSlot(EquipmentSlot.MAINHAND, with(WeaponItem.Kind.COMMON.get(set.ordinal() * 3).stack(), g, g == 3 ? 300 : 0, Quality.COMMON)); } });
        }
        for (int side = 0; side < 2; side++) {
            float yaw = side == 0 ? 160 : -20;
            scene(mc, 24, "r2_treasures" + (side == 0 ? "_front" : "_back"), p -> { int i = 0; for (var t : RobeItem.Piece.TREASURES) { ArmorStand a = stand(p, 3.2 - 1.28 * i++, 4, yaw); dress(a, t.set(), 2, Quality.COMMON); a.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY); a.setItemSlot(EquipmentSlot.CHEST, t.stack()); a.setItemSlot(EquipmentSlot.MAINHAND, WeaponItem.Kind.of(t.sect()).stack()); } });
        }
        scene(mc, 24, "r3_qualities", p -> { for (Quality q : Quality.values()) { ArmorStand a = stand(p, 2.1 - 1.4 * q.ordinal(), 3.4, 160); dress(a, RobeItem.Set.TIDE, 1, q); a.setItemSlot(EquipmentSlot.MAINHAND, with(WeaponItem.Kind.SABER.stack(), 1, 0, q)); } });
        // Every weapon in the hand of its owner
        var kinds = List.of(WeaponItem.Kind.values());
        for (var k : kinds) {
            step(4, () -> { mc.setScreen(null); mc.options.setCameraType(CameraType.FIRST_PERSON); server(mc, RelicRun::clear); });
            step(1, () -> mc.options.hideGui = false);
            step(34, () -> server(mc, p -> p.setItemSlot(EquipmentSlot.MAINHAND, k.isTreasure() ? k.stack() : with(k.stack(), k.ordinal() % 4, k.ordinal() % 4 == 3 ? 300 : 0, Quality.COMMON))));
            step(3, () -> shot(mc, "r4_" + String.format("%02d", k.ordinal()) + "_first"));
            if (k.ordinal() % 3 == 0) { step(6, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT)); step(3, () -> shot(mc, "r5_" + String.format("%02d", k.ordinal()) + "_third")); }
        }
        scene(mc, 30, "r6_self", p -> { dress(p, RobeItem.Set.CLOUD, 3, Quality.HEAVENLY); p.setItemSlot(EquipmentSlot.CHEST, RobeItem.Piece.MANTLE.stack()); p.getItemBySlot(EquipmentSlot.CHEST).set(ModItems.SOUL.get(), new WeaponSoul(3, 300, 4)); p.setItemSlot(EquipmentSlot.MAINHAND, with(WeaponItem.Kind.CLOUD_PARTING_SWORD.stack(), 3, 300, Quality.COMMON)); });
        step(8, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(3, () -> shot(mc, "r6_self_front"));
        step(8, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        step(3, () -> shot(mc, "r6_self_back"));
        step(10, () -> server(mc, p -> p.serverLevel().setDayTime(18000)));
        step(3, () -> shot(mc, "r6_self_night"));
        step(10, () -> { server(mc, p -> p.serverLevel().setDayTime(4000)); mc.options.hideGui = false; server(mc, p -> p.setGameMode(GameType.SURVIVAL)); });
        step(8, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(3, () -> shot(mc, "r7_inventory"));
        step(2, () -> { mc.player.closeContainer(); server(mc, p -> p.setGameMode(GameType.CREATIVE)); });
        // Lying about, framed, and giant
        scene(mc, 24, "r8_ground", p -> {
            for (int i = 0; i < kinds.size(); i++) { ItemEntity e = new ItemEntity(p.serverLevel(), base.x + 3 - i % 5 * 1.5, base.y + 0.2, base.z + 2.5 + i / 5 * 1.4, kinds.get(i).stack(), 0, 0, 0); e.setNoPickUpDelay(); e.setPickUpDelay(32767); p.serverLevel().addFreshEntity(e); }
            for (int i = 0; i < 12; i++) { ItemEntity e = new ItemEntity(p.serverLevel(), base.x + 4 - i % 6 * 1.5, base.y + 0.2, base.z + 7 + i / 6 * 1.6, RobeItem.Piece.COMMON.get(i).stack(), 0, 0, 0); e.setPickUpDelay(32767); p.serverLevel().addFreshEntity(e); }
        });
        String[] great = {"great_cloud_sword", "great_shadow_fang", "great_moon_saber", "great_mountain_hammer", "great_dawn_sword", "great_iron_sword"};
        scene(mc, 24, "r9_great", p -> { for (int i = 0; i < 6; i++) p.serverLevel().setBlockAndUpdate(BlockPos.containing(base).offset(10 - 4 * i, 0, 13), DecoBlocks.ALL.get(great[i]).get().defaultBlockState().setValue(MonumentBlock.FACING, Direction.NORTH).setValue(MonumentBlock.SIZE, 2)); });
        step(3, () -> server(mc, p -> p.serverLevel().setDayTime(18000)));
        step(10, () -> { });
        step(3, () -> { shot(mc, "r9_great_night"); server(mc, p -> p.serverLevel().setDayTime(4000)); });
        scene(mc, 40, "ra_guards", p -> { for (int i = 0; i < 24; i++) { Citizen c = EndlessHeavens.CITIZEN.get().create(p.serverLevel()); c.setKind(Citizen.Kind.GUARD); c.setNoAi(true); c.moveTo(base.x + 4 - i % 6 * 1.6, base.y, base.z + 4 + i / 6 * 3, 180, 0); c.setYHeadRot(180); c.yBodyRot = 180; p.serverLevel().addFreshEntity(c); } });
        step(40, () -> { });
        step(1, () -> EndlessHeavens.LOGGER.info("SHOTRUN 24 guards: {} fps", mc.getFps()));
        step(60, () -> server(mc, p -> p.serverLevel().getEntitiesOfClass(Citizen.class, new AABB(BlockPos.containing(base)).inflate(40)).forEach(c -> { for (EquipmentSlot s : EquipmentSlot.values()) if (s != EquipmentSlot.BODY) c.setItemSlot(s, ItemStack.EMPTY); })));
        step(1, () -> EndlessHeavens.LOGGER.info("SHOTRUN the same without gear: {} fps", mc.getFps()));
        scene(mc, 24, "rd_shown", p -> {
            for (int i = 0; i < 5; i++) {
                BlockPos at = BlockPos.containing(base).offset(4 - 2 * i, 0, 4);
                p.serverLevel().setBlockAndUpdate(at, DecoBlocks.ALL.get("treasure_pedestal").get().defaultBlockState());
                if (p.serverLevel().getBlockEntity(at) instanceof dev.endlessheavens.block.PedestalEntity e) e.setItem(i < 3 ? WeaponItem.Kind.TREASURES.get(i).stack() : RobeItem.Piece.TREASURES.get(i).stack());
                BlockPos wall = at.offset(0, 2, 2);
                p.serverLevel().setBlockAndUpdate(wall, net.minecraft.world.level.block.Blocks.DARK_OAK_PLANKS.defaultBlockState());
                ItemFrame f = new ItemFrame(p.serverLevel(), wall.north(), Direction.NORTH);
                f.setItem(i % 2 == 0 ? WeaponItem.Kind.COMMON.get(i).stack() : RobeItem.Piece.COMMON.get(i).stack());
                p.serverLevel().addFreshEntity(f);
            }
        });
        scene(mc, 16, "re_place", p -> { dress(p, RobeItem.Set.TIDE, 2, Quality.FINE); p.setItemSlot(EquipmentSlot.MAINHAND, with(WeaponItem.Kind.SWORD.stack(), 3, 300, Quality.COMMON)); });
        step(1, () -> server(mc, p -> EndlessHeavens.LOGGER.info("SHOTRUN worn: server {} client {} menu {}", p.getItemBySlot(EquipmentSlot.CHEST), mc.player.getItemBySlot(EquipmentSlot.CHEST), p.containerMenu.getClass().getSimpleName())));
        step(12, () -> { mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); dev.endlessheavens.client.EndlessHeavensClient.setFlying(new dev.endlessheavens.network.Network.FlightPayload(mc.player.getId(), true)); });
        step(3, () -> { shot(mc, "re_flying"); dev.endlessheavens.client.EndlessHeavensClient.setFlying(new dev.endlessheavens.network.Network.FlightPayload(mc.player.getId(), false)); });
        // The forge
        scene(mc, 10, "rb_forge_place", p -> { p.serverLevel().setBlockAndUpdate(BlockPos.containing(base).offset(0, 0, 2), ModBlocks.SPIRIT_FORGE.get().defaultBlockState()); CultivationLogic.get(p).artisan.skill(Craft.SMITHING).rank = 3; CultivationLogic.get(p).markChanged(); p.setItemSlot(EquipmentSlot.MAINHAND, with(RobeItem.Piece.PLATE.stack(), 1, 500, Quality.COMMON)); Workshop.open(p, Craft.SMITHING, BlockPos.containing(base).offset(0, 0, 2)); });
        step(3, () -> { mc.options.hideGui = false; });
        step(3, () -> shot(mc, "rb_forge"));
        step(6, () -> { for (int i = 0; i < 9; i++) mc.screen.mouseScrolled(mc.screen.width / 2.0 - 100, mc.screen.height / 2.0, 0, -1); });
        step(3, () -> shot(mc, "rb_forge_down"));
        step(4, () -> { mc.screen.mouseClicked(mc.screen.width / 2.0 - 145, mc.screen.height / 2.0 + 10, 0); });
        step(3, () -> shot(mc, "rb_forge_robe"));
        step(10, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), false)));
        step(3, () -> shot(mc, "rc_creative"));
        step(6, () -> {
            mc.player.closeContainer();
            mc.setScreen(dev.endlessheavens.client.screen.CultivationScreen.openGuide());
            for (int i = 0; i < 58; i++) mc.screen.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.AbstractWidget b && b.getMessage().getString().equals("\u25b6")).findFirst().map(c -> (net.minecraft.client.gui.components.AbstractWidget) c).ifPresent(b -> b.mouseClicked(b.getX() + 3, b.getY() + 3, 0));
        });
        step(3, () -> shot(mc, "rf_guide"));
    }

    /** One press has to be enough, also from the ground and in survival. */
    static void flight(Minecraft mc) {
        step(40, () -> server(mc, p -> {
            p.serverLevel().setDayTime(4000);
            p.serverLevel().setWeatherParameters(100000, 0, false, false);
            CultivationLogic.advance(p, dev.endlessheavens.cultivation.Realm.GOLDEN_CORE, 1);
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
        }));
        step(200, () -> mc.setScreen(null)); // the ceremony
        String[] names = {"sword", "saber", "hammer", "bare"};
        for (int i = 0; i < names.length; i++) {
            int n = i;
            step(20, () -> { mc.setScreen(null); server(mc, p -> {
                p.setHealth(p.getMaxHealth());
                CultivationLogic.get(p).setQi(CultivationLogic.get(p).maxQi());
                p.getInventory().clearContent();
                if (n < 3) p.setItemSlot(EquipmentSlot.MAINHAND, (n == 0 ? WeaponItem.Kind.SWORD : n == 1 ? WeaponItem.Kind.MOON_DRINKER : WeaponItem.Kind.MOUNTAIN_HEART).stack());
            }); });
            step(2, () -> { mc.player.setXRot(20); EndlessHeavens.LOGGER.info("SHOTRUN {}: on the ground {}", names[n], mc.player.onGround()); shot(mc, "f" + n + "_before"); });
            step(1, () -> ScreenshotRun.press(org.lwjgl.glfw.GLFW.GLFW_KEY_H));
            step(30, () -> { });
            step(3, () -> { EndlessHeavens.LOGGER.info("SHOTRUN {}: one press, flies {} at {} above the ground", names[n], mc.player.getAbilities().flying, mc.player.getY() - mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, mc.player.getBlockX(), mc.player.getBlockZ())); shot(mc, "f" + n + "_ahead"); mc.player.setXRot(60); });
            step(3, () -> { shot(mc, "f" + n + "_down"); mc.player.setXRot(90); });
            step(3, () -> { shot(mc, "f" + n + "_straight_down"); mc.player.setXRot(20); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); });
            step(3, () -> { shot(mc, "f" + n + "_behind"); mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT); });
            step(3, () -> { shot(mc, "f" + n + "_front"); mc.options.setCameraType(CameraType.FIRST_PERSON); ScreenshotRun.press(org.lwjgl.glfw.GLFW.GLFW_KEY_H); });
            step(30, () -> { });
            step(3, () -> { EndlessHeavens.LOGGER.info("SHOTRUN {}: pressed again, flies {}", names[n], mc.player.getAbilities().flying); shot(mc, "f" + n + "_after"); });
        }
    }
}
