package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.server;
import static dev.endlessheavens.dev.ScreenshotRun.shot;
import static dev.endlessheavens.dev.ScreenshotRun.step;

import com.mojang.blaze3d.platform.InputConstants;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.TreasureChestBlock;
import dev.endlessheavens.client.screen.CultivationScreen;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Meridian;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.seal.SealRings;
import dev.endlessheavens.seal.Unsealing;
import dev.endlessheavens.world.Gate;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.Vec3;

/** The sealed gate, its steles, the ritual of the meridians and the warnings before a breakthrough. */
final class RitualRun {
    private static BlockPos o = BlockPos.ZERO;
    private static final int[] HEART = {27, 15, 7};

    private static void look(ServerPlayer p, double x, double y, double z, double tx, double ty, double tz) {
        p.teleportTo(o.getX() + x, o.getY() + y, o.getZ() + z);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(o.getX() + tx, o.getY() + ty, o.getZ() + tz));
    }

    private static void view(Minecraft mc, String name, double x, double y, double z, double tx, double ty, double tz) {
        step(10, () -> { mc.options.hideGui = true; mc.setScreen(null); server(mc, p -> look(p, x, y, z, tx, ty, tz)); });
        step(6, () -> shot(mc, name));
    }

    /** Solves the seal the player stands before, all but the last turns. */
    private static void work(ServerPlayer p, int left) {
        SealRings rings = Unsealing.rings(p);
        if (rings == null) return;
        for (int i = rings.turnsLeft(); i > left; i--) {
            CultivationLogic.get(p).setQi(9999);
            int turn = rings.bestTurn();
            Unsealing.act(p, turn / 2, turn % 2 == 1 ? 1 : -1);
        }
    }

    /** Everything that stands open before the clouds: they are drawn last and must not show through. */
    static void clouds(Minecraft mc) {
        step(60, () -> server(mc, p -> {
            mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.FANCY);
            o = p.blockPosition().atY(168);
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.serverLevel().setDayTime(5000);
            p.serverLevel().getStructureManager().getOrCreate(EndlessHeavens.id("sealed_gate")).placeInWorld(p.serverLevel(), o, o, new StructurePlaceSettings(), p.getRandom(), 2);
            dev.endlessheavens.hidden.HiddenRealms.begin(p.serverLevel(), o.offset(-40, 14, 0), Realm.QI_AWAKENING, 1);
            dev.endlessheavens.rift.SpaceCrack.open(p.serverLevel(), Vec3.atCenterOf(o.offset(-54, 15, 0)), 9999, 3, dev.endlessheavens.rift.SpaceCrack.Kind.MADE);
            look(p, 27, 6, 40, 27, 15, 7);
        }));
        step(60, () -> { });
        view(mc, "c0_front", 27, 5, 30, 27, 17, 7);
        view(mc, "c1_left", 14, 4, 26, 27, 17, 7);
        view(mc, "c2_back", 27, 6, -14, 27, 17, 7);
        view(mc, "c3_far", 27, 2, 60, 27, 16, 7);
        view(mc, "c4_realm", -38, 14, 8, -39.5, 17, 0.5);
        view(mc, "c5_realm_side", -33, 14, 4, -39.5, 17, 0.5);
        view(mc, "c6_realm_back", -39, 15, -7, -39.5, 17, 0.5);
        step(5, () -> server(mc, p -> CultivationLogic.get(p).discover(Gate.OPENED)));
        step(10, () -> { mc.options.hideGui = true; server(mc, p -> look(p, 27, 5, 30, 27, 17, 7)); });
        step(80, () -> shot(mc, "c7_open"));
        view(mc, "c8_open_back", 27, 6, -14, 27, 17, 7);
    }

    static void plan(Minecraft mc) {
        step(60, () -> server(mc, p -> {
            o = p.blockPosition().atY(225);
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.serverLevel().setDayTime(5000);
            CultivationLogic.advance(p, Realm.GOLDEN_CORE, 2);
            Cultivation c = CultivationLogic.get(p);
            c.setInsight(150);
            c.setBody(300);
            c.setQi(9999);
            var t = p.serverLevel().getStructureManager().getOrCreate(EndlessHeavens.id("sealed_gate"));
            t.placeInWorld(p.serverLevel(), o, o, new StructurePlaceSettings(), p.getRandom(), 2);
            look(p, 27, 14, 66, 27, 13, 7);
        }));
        step(40, () -> { });
        view(mc, "g_front", 27, 12, 58, 27, 13, 7);
        view(mc, "g_near", 20, 6, 27, 27, 14, 7);
        view(mc, "g_side", 60, 16, 40, 27, 8, 16);
        view(mc, "g_above", 27, 40, 44, 27, 0, 24);
        view(mc, "g_anchor", 15.5, 2, 26, 13.5, 2, 21.5);
        step(10, () -> server(mc, p -> Gate.touchAnchor(p, o.offset(41, 1, 21))));
        view(mc, "g_far", 40, 3, 25, 41.5, 1.5, 21.5);
        step(10, () -> server(mc, p -> Gate.touchAnchor(p, o.offset(41, 1, 21))));
        step(5, () -> shot(mc, "u_start"));
        step(5, () -> server(mc, p -> Unsealing.act(p, Unsealing.LOOK, 0)));
        step(5, () -> shot(mc, "u_hint"));
        step(5, () -> server(mc, p -> work(p, 1)));
        step(12, () -> shot(mc, "u_almost"));
        step(5, () -> server(mc, p -> work(p, 0)));
        step(12, () -> shot(mc, "u_breaking"));
        step(12, () -> shot(mc, "g_chain_falls"));
        view(mc, "g_one", 27, 12, 50, 27, 13, 7);
        for (int[] a : new int[][] {{13, 21}, {16, 41}, {38, 41}}) step(8, () -> server(mc, p -> {
            look(p, a[0], 3, a[1] + 3, a[0], 1, a[1]);
            Gate.touchAnchor(p, o.offset(a[0], 1, a[1]));
            work(p, 0);
        }));
        view(mc, "g_all", 27, 12, 50, 27, 13, 7);
        java.io.File old = new java.io.File(mc.gameDirectory, "old_gate.nbt"); // a gate from before 1.5
        if (old.exists()) {
            step(20, () -> server(mc, p -> {
                try {
                    var tag = net.minecraft.nbt.NbtIo.readCompressed(old.toPath(), net.minecraft.nbt.NbtAccounter.unlimitedHeap());
                    p.serverLevel().getStructureManager().readStructure(tag).placeInWorld(p.serverLevel(), o.offset(70, 0, 0), o.offset(70, 0, 0), new StructurePlaceSettings(), p.getRandom(), 2);
                } catch (java.io.IOException e) { throw new RuntimeException(e); }
            }));
            view(mc, "o_old", 97, 12, 58, 97, 13, 7);
            step(20, () -> server(mc, p -> Gate.renew(p.serverLevel(), o.offset(97, 15, 7))));
            view(mc, "o_new", 97, 12, 58, 97, 13, 7);
        }

        step(5, () -> server(mc, p -> CultivationLogic.get(p).discover(Gate.OPENED)));
        step(14, () -> shot(mc, "g_opening"));
        step(60, () -> shot(mc, "g_open"));
        view(mc, "g_open_near", 32, 8, 24, 27, 14, 7);
        step(5, () -> server(mc, p -> { // a sealed chest
            BlockPos at = o.offset(27, 1, 26);
            p.serverLevel().setBlockAndUpdate(at, dev.endlessheavens.block.DecoBlocks.ALL.get("bronze_chest").get().defaultBlockState().setValue(TreasureChestBlock.FACING, net.minecraft.core.Direction.SOUTH));
            if (p.serverLevel().getBlockEntity(at) instanceof TreasureChestBlock.Entity e) e.setSeal(2);
        }));
        view(mc, "g_chest", 28.5, 2, 29, 27.5, 1.6, 26.5);

        step(5, () -> EndlessHeavens.LOGGER.info("SHOTRUN chest {}", mc.level.getBlockEntity(o.offset(27, 1, 26)) instanceof TreasureChestBlock.Entity e ? e.seal() : "none"));
        // Meridians
        step(1, () -> mc.options.hideGui = false);
        step(5, () -> server(mc, p -> {
            CultivationLogic.advance(p, Realm.QI_AWAKENING, 2);
            Cultivation c = CultivationLogic.get(p);
            c.setMeridian(Meridian.CROWN, 1);
            c.setInsight(60);
            c.setBody(40);
            c.setQi(150);
        }));
        step(5, () -> {
            CultivationScreen s = CultivationScreen.open(1);
            mc.setScreen(s);
            s.select(Meridian.HEART);
        });
        step(5, () -> shot(mc, "m_tab"));
        step(5, () -> ((CultivationScreen) mc.screen).select(Meridian.CROWN));
        step(5, () -> shot(mc, "m_tab_open"));
        step(5, () -> server(mc, p -> CultivationLogic.openMeridian(p, Meridian.HEART, 1)));
        step(15, () -> shot(mc, "m_lore"));
        step(2, () -> mc.screen.mouseClicked(mc.getWindow().getGuiScaledWidth() / 2.0 - 60, mc.getWindow().getGuiScaledHeight() / 2.0 + 85, 0));
        for (int i = 0; i < 100; i++) { // held about half of the time
            int n = i;
            step(1, () -> {
                if (mc.screen == null) return;
                if (n % 5 < 3) mc.screen.keyPressed(InputConstants.KEY_SPACE, 0, 0);
                else mc.screen.keyReleased(InputConstants.KEY_SPACE, 0, 0);
            });
        }
        step(2, () -> shot(mc, "m_flow"));
        step(10, () -> mc.setScreen(null));

        // Too early
        step(5, () -> mc.setScreen(CultivationScreen.open(0)));
        step(5, () -> shot(mc, "b_not_ready"));
        step(25, () -> server(mc, p -> CultivationLogic.get(p).setProgress(CultivationLogic.get(p).requiredProgress() * 0.8F)));
        step(5, () -> shot(mc, "b_risk"));
        step(5, () -> mc.screen.mouseClicked(mc.getWindow().getGuiScaledWidth() / 2.0 - 80, mc.getWindow().getGuiScaledHeight() / 2.0 + 92, 0));
        step(5, () -> shot(mc, "b_sure"));
        step(5, () -> { mc.setScreen(null); server(mc, CultivationLogic::tryBreakthrough); });
        step(5, () -> shot(mc, "b_warning"));
        step(5, () -> server(mc, p -> {
            CultivationLogic.advance(p, Realm.DOMAIN_LORD, 2);
            CultivationLogic.get(p).setProgress(999999);
            CultivationLogic.tryBreakthrough(p);
        }));
        step(5, () -> shot(mc, "b_limit"));
        step(40, () -> server(mc, p -> { CultivationLogic.tellRealm(p); EndlessHeavens.LOGGER.info("SHOTRUN told {}", CultivationLogic.get(p).realm()); }));
        step(1, () -> EndlessHeavens.LOGGER.info("SHOTRUN screen {}", mc.screen));
        step(50, () -> shot(mc, "b_lore"));
        step(5, () -> mc.setScreen(CultivationScreen.open(0)));
        step(5, () -> shot(mc, "b_limit_screen"));
        step(5, () -> mc.setScreen(CultivationScreen.open(2)));
        step(5, () -> shot(mc, "t_technique"));
    }

    /** The five beats while a golden core forms. */
    static void core(Minecraft mc) {
        step(40, () -> mc.setScreen(null));
        step(20, () -> server(mc, p -> dev.endlessheavens.craft.Minigame.start(p, 2, net.minecraft.network.chat.Component.translatable("screen.endlessheavens.form_core"), (q, s) -> dev.endlessheavens.EndlessHeavens.LOGGER.info("SHOTRUN core: {} points", s))));
        step(4, () -> shot(mc, "k0_start"));
        step(30, () -> { });
        int[] waits = {5, 9, 22, 19};
        for (int i = 0; i < waits.length; i++) {
            int n = i;
            step(waits[i], () -> { mc.screen.keyPressed(InputConstants.KEY_SPACE, 0, 0); mc.screen.keyReleased(InputConstants.KEY_SPACE, 0, 0); });
            step(3, () -> shot(mc, "k" + (n + 1) + "_beat"));
            step(12, () -> { });
        }
        step(3, () -> shot(mc, "k5_wait"));
        step(5, () -> mc.screen.keyPressed(InputConstants.KEY_SPACE, 0, 0));
        step(20, () -> { });
    }
}
