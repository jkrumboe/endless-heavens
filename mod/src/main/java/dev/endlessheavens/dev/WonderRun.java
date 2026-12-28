package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ChimeBlock;
import dev.endlessheavens.block.DecoBlocks;
import dev.endlessheavens.block.OrnamentBlock;
import dev.endlessheavens.block.TrapBlock;
import dev.endlessheavens.board.BoardEntity;
import dev.endlessheavens.client.screen.BoardScreen;
import dev.endlessheavens.entity.BoneCultivator;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.RiverBoat;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.network.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Sets up everything that can be played with, rung or walked into, high above the ground, and takes pictures. */
final class WonderRun {
    private static BlockPos o = BlockPos.ZERO;

    private static BlockState block(String name) { return DecoBlocks.ALL.get(name).get().defaultBlockState(); }
    private static void put(ServerLevel l, int x, int y, int z, String name) {
        BlockState s = block(name);
        l.setBlockAndUpdate(o.offset(x, y, z), s.hasProperty(OrnamentBlock.FACING) ? s.setValue(OrnamentBlock.FACING, Direction.NORTH) : s);
    }
    private static void look(ServerPlayer p, double x, double y, double z, double tx, double ty, double tz) {
        p.teleportTo(o.getX() + x, o.getY() + y, o.getZ() + z);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(o.getX() + tx, o.getY() + ty, o.getZ() + tz));
    }
    private static <T extends Mob> T stand(ServerLevel l, EntityType<T> type, double x, double z, CompoundTag tag) {
        T m = type.create(l);
        if (!tag.isEmpty()) m.readAdditionalSaveData(tag);
        m.moveTo(o.getX() + x, o.getY(), o.getZ() + z, 180, 0);
        m.setYHeadRot(180);
        m.setYBodyRot(180);
        m.setNoAi(true);
        m.setPersistenceRequired();
        l.addFreshEntity(m);
        return m;
    }

    private static void view(Minecraft mc, String name, double x, double y, double z, double tx, double ty, double tz) {
        step(12, () -> { mc.setScreen(null); server(mc, p -> look(p, x, y, z, tx, ty, tz)); });
        step(4, () -> server(mc, p -> look(p, x, y, z, tx, ty, tz)));
        step(3, () -> shot(mc, name));
    }

    /** The tomb and the fort, from inside. */
    static void buildings(Minecraft mc) {
        step(60, () -> server(mc, p -> {
            ServerLevel l = p.serverLevel();
            o = p.blockPosition().atY(180);
            p.setGameMode(GameType.SPECTATOR);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 99999, 0, false, false));
            l.setDayTime(5000);
            for (int i = 0; i < 2; i++) {
                BlockPos at = o.offset(i * 40, 0, 0);
                var t = l.getStructureManager().getOrCreate(EndlessHeavens.id(i == 0 ? "tomb" : "bandit_fort"));
                t.placeInWorld(l, at, at, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings().setKnownShape(true).setFinalizeEntities(true), l.random, 2);
            }
            l.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(o).inflate(80)).forEach(m -> m.setNoAi(true));
        }));
        step(30, () -> { mc.options.hideGui = true; mc.options.fov().set(70); });
        view(mc, "b01_mound", 22, 19, 58, 12, 13, 36);
        view(mc, "b02_stairs", 12.5, 14, 42, 12.5, 8, 30);
        view(mc, "b03_corridor", 12.5, 5, 30.5, 12.5, 5.6, 20);
        view(mc, "b04_hall", 12.5, 6, 21.5, 11, 6, 14);
        view(mc, "b05_hall", 4, 7, 15, 18, 5, 20);
        view(mc, "b06_chamber", 12.5, 6.5, 11.5, 12.5, 7, 3);
        view(mc, "b07_chamber", 3, 9, 10.5, 16, 6, 3);
        view(mc, "b08_tower", 40 + 10, 7, 13, 40 + 3, 9, 3);
        view(mc, "b09_tower", 40 + 4.7, 7.2, 4.7, 40 + 0, 8, 0);
        view(mc, "b10_fort", 40 + 24, 16, 44, 40 + 13, 3, 13);
        step(5, () -> mc.setScreen(null));
    }

    static void plan(Minecraft mc) {
        step(40, () -> server(mc, p -> {
            ServerLevel l = p.serverLevel();
            o = p.blockPosition().atY(180);
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            l.setDayTime(5000);
            for (int x = -4; x < 60; x++) for (int z = -8; z < 10; z++) l.setBlockAndUpdate(o.offset(x, -1, z), z > 6 || x > 44 && z > -2 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : block("tomb_floor"));
            String[] row = {"lacquer_chest", "iron_chest", "bronze_chest", "jade_chest", "treasure_heap", "spirit_stone_heap", "radiant_spirit_stone_heap", "bronze_bell", "bronze_gong", "war_drum"};
            for (int i = 0; i < row.length; i++) put(l, i * 2, 0, 0, row[i]);
            for (int i = 0; i < 14; i++) for (int y = 0; y < 4; y++) l.setBlockAndUpdate(o.offset(i, y, 7), i % 4 == 0 || y == 0 || y == 3 ? block("vermilion_wall") : block(i < 8 ? "lattice_window" : "dark_lattice_window").setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
            String[] grave = {"skeleton_remains", "sitting_skeleton", "bone_pile", "stone_coffin"};
            for (int i = 0; i < grave.length; i++) put(l, 22 + i * 3, 0, 0, grave[i]);
            int i = 0;
            for (TrapBlock.Kind k : TrapBlock.Kind.values()) {
                String n = k.name().toLowerCase(java.util.Locale.ROOT) + "_trap";
                l.setBlockAndUpdate(o.offset(22 + 2 * i, -1, -4), block(n));
                if (k == TrapBlock.Kind.SPIKES) l.setBlockAndUpdate(o.offset(32, -1, -4), block(n).setValue(TrapBlock.SPRUNG, true));
                i++;
            }
            put(l, 36, 0, 0, "go_table");
            put(l, 39, 0, 0, "chess_table");
            for (int x : new int[] {35, 37, 38, 40}) l.setBlockAndUpdate(o.offset(x, 0, 0), block("red_cushion").setValue(OrnamentBlock.FACING, x % 3 == 2 ? Direction.EAST : Direction.WEST));
            // People: twenty looks, then the families
            for (int n = 0; n < 10; n++) {
                CompoundTag t = new CompoundTag();
                t.putInt("Look", 10 + n);
                stand(l, EndlessHeavens.CITIZEN.get(), 0.5 + n * 1.5, 4.5, t);
            }
            String[] families = {"farmer", "healer", "fallen", "clan", "smith", "merchant", "sweeper", "ferryman", "scribe", "heir", "official", "beggar"};
            for (int n = 0; n < families.length; n++) {
                CompoundTag t = new CompoundTag();
                t.putInt("Kind", Citizen.Kind.FAMILY.ordinal());
                t.putString("Birth", families[n]);
                stand(l, EndlessHeavens.CITIZEN.get(), 18.5 + n * 1.5, 4.5, t);
            }
            for (int n = 0; n < 3; n++) {
                BoneCultivator b = stand(l, EndlessHeavens.BONE_CULTIVATOR.get(), 35.5 + n * 1.5, 4.5, new CompoundTag());
                b.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(dev.endlessheavens.item.ModItems.IRON_JIAN.get()));
            }
            for (int x = 45; x < 59; x++) for (int z = -7; z < 6; z++) l.setBlockAndUpdate(o.offset(x, 0, z), x == 45 || x == 58 || z == -7 || z == 5 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.WATER.defaultBlockState());
            for (int n = 0; n < 2; n++) {
                RiverBoat boat = (n == 0 ? EndlessHeavens.SAMPAN : EndlessHeavens.DRAGON_BOAT).get().create(l);
                boat.moveTo(o.getX() + 51, o.getY() + 1, o.getZ() - 3 + 5 * n, 90, 0);
                l.addFreshEntity(boat);
                Citizen c = stand(l, EndlessHeavens.CITIZEN.get(), 51, 0, new CompoundTag());
                c.startRiding(boat, true);
            }
        }));
        step(30, () -> { mc.options.hideGui = true; mc.options.fov().set(50); });
        view(mc, "w01_chests", 3, 1.2, -4, 3, 0.3, 0);
        view(mc, "w02_heaps", 10, 1.2, -3.4, 10, 0.3, 0);
        view(mc, "w03_chimes", 16.5, 0.6, -4, 16.5, 0.9, 0);
        step(4, () -> server(mc, p -> { for (int x = 14; x < 19; x += 2) ((ChimeBlock) p.serverLevel().getBlockState(o.offset(x, 0, 0)).getBlock()).ring(p.serverLevel(), o.offset(x, 0, 0)); }));
        step(3, () -> shot(mc, "w04_ringing"));
        view(mc, "w05_windows", 7, 1, 1, 7, 2, 8);
        view(mc, "w06_grave", 28, 2, -4, 27, 0, 1);
        view(mc, "w07_traps", 27.5, 2.6, -8, 27.5, -1, -4);
        view(mc, "w08_women", 4, 0.3, 0.8, 4, 1, 5);
        view(mc, "w09_women", 11.5, 0.3, 0.8, 11.5, 1, 5);
        step(1, () -> { });
        view(mc, "w10_families", 22, 0.3, 0.6, 22, 1, 5);
        view(mc, "w11_families", 31, 0.3, 0.6, 31, 1, 5);
        view(mc, "w12_bones", 37, 0.3, 1, 37, 1, 5);
        view(mc, "w13_boats", 51, 4, -10, 51, 0.5, -1);
        view(mc, "w14_dragon", 46, 2.6, -1, 51, 0.6, 2);
        view(mc, "w15_back", 20.5, 0.3, 8.6, 21.5, 1, 4.5);
        step(20, () -> server(mc, p -> { mc.options.hideGui = false; Purse.give(p, 100); look(p, 37, 0.2, -2.6, 37, 0.5, 0.5); ((BoardEntity) p.serverLevel().getBlockEntity(o.offset(36, 0, 0))).begin(p, Component.literal("Old Fisher"), 1, 5, null); }));
        game(mc, "w20_go", 34);
        step(10, () -> server(mc, p -> ((BoardEntity) p.serverLevel().getBlockEntity(o.offset(39, 0, 0))).begin(p, Component.literal("Old Fisher"), 1, 5, null)));
        game(mc, "w21_chess", 26);
        step(10, () -> { mc.setScreen(null); mc.options.hideGui = true; });
        view(mc, "w22_tables", 38, 1, -2.2, 38, 0.5, 0.5);
        step(10, () -> { mc.options.hideGui = false; mc.options.fov().set(70); server(mc, p -> p.serverLevel().getBlockState(o.offset(36, 0, 0)).useWithoutItem(p.serverLevel(), p, new net.minecraft.world.phys.BlockHitResult(Vec3.ZERO, Direction.UP, o.offset(36, 0, 0), false))); });
        step(3, () -> shot(mc, "w23_over"));
        step(20, () -> { mc.setScreen(null); server(mc, p -> { p.serverLevel().setBlockAndUpdate(o.offset(41, 0, 0), block("chess_table")); p.serverLevel().getBlockState(o.offset(41, 0, 0)).useWithoutItem(p.serverLevel(), p, new net.minecraft.world.phys.BlockHitResult(Vec3.ZERO, Direction.UP, o.offset(41, 0, 0), false)); }); });
        step(3, () -> shot(mc, "w24_dialogue"));
        step(5, () -> mc.setScreen(null));
    }

    /** Plays through the real screen. */
    private static void game(Minecraft mc, String name, int moves) {
        for (int i = 0; i < moves; i++) {
            int n = i;
            step(9, () -> {
                if (!(mc.screen instanceof BoardScreen s)) { EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: no board but {}", mc.screen); return; }
                var all = s.choices();
                if (!all.isEmpty()) Network.send(Network.Action.BOARD, all.get((n * 37 + 11) % all.size()), 0);
                if (n % 12 == 11) shot(mc, name + "_" + n);
            });
        }
        step(30, () -> Network.send(Network.Action.BOARD, BoardEntity.RESIGN, 0));
        step(5, () -> shot(mc, name + "_end"));
    }
}
