package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.*;

import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.OrnamentBlock;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.city.Festival;
import dev.endlessheavens.city.Festivals;
import dev.endlessheavens.city.HouseEntity;
import dev.endlessheavens.city.HousePlaque;
import dev.endlessheavens.city.Houses;
import dev.endlessheavens.city.Job;
import dev.endlessheavens.city.Jobs;
import dev.endlessheavens.city.SkyLantern;
import dev.endlessheavens.client.screen.CultivationScreen;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Trading;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.story.StoryLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Work, houses, rivals and festivals: every page and every new thing, in a town that exists only on paper. */
final class CityRun {
    private static BlockPos o;
    private static Spot town;

    private static void look(ServerPlayer p, double x, double y, double z, double tx, double ty, double tz) {
        p.teleportTo(o.getX() + x, o.getY() + y, o.getZ() + z);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(o.getX() + tx, o.getY() + ty, o.getZ() + tz));
    }
    private static void view(Minecraft mc, String name, int wait, double x, double y, double z, double tx, double ty, double tz) {
        step(wait, () -> { mc.setScreen(null); server(mc, p -> look(p, x, y, z, tx, ty, tz)); });
        step(4, () -> server(mc, p -> look(p, x, y, z, tx, ty, tz)));
        step(3, () -> shot(mc, name));
    }
    private static void page(Minecraft mc, String name, java.util.function.Consumer<ServerPlayer> open) {
        step(6, () -> server(mc, open::accept));
        step(12, () -> { });
        step(3, () -> shot(mc, name));
    }
    private static HouseEntity house(ServerPlayer p) { return (HouseEntity) p.serverLevel().getBlockEntity(o.offset(3, 1, 4)); }

    static void plan(Minecraft mc) {
        step(20, () -> server(mc, p -> {
            o = p.blockPosition();
            ServerLevel l = p.serverLevel();
            l.setDayTime(5000);
            CultivationLogic.advance(p, Realm.QI_TRANSFORMATION, 1);
            town = new Spot("city.endlessheavens.legend.0.end.0|city.endlessheavens.name.0", o, 105, l.dimension().location().toString());
            CityLogic.PRETEND.put(p, town);
            l.setBlockAndUpdate(o.offset(0, 0, 4), ModBlocks.NOTICE_BOARD.get().defaultBlockState().setValue(OrnamentBlock.FACING, Direction.NORTH));
            for (int x = 2; x < 7; x++) for (int y = 0; y < 3; y++) l.setBlockAndUpdate(o.offset(x, y, 5), net.minecraft.world.level.block.Blocks.WHITE_TERRACOTTA.defaultBlockState());
            for (int i = 0; i < 2; i++) l.setBlockAndUpdate(o.offset(3 + 2 * i, 1, 4), ModBlocks.HOUSE_PLAQUE.get().defaultBlockState().setValue(HousePlaque.FACING, Direction.NORTH).setValue(HousePlaque.SOLD, i == 1));
            house(p).survey(1, -8, 8, -2, 8, -20, -1);
            p.getInventory().clearContent();
            Purse.give(p, 900);
            for (var item : new net.minecraft.world.item.Item[] {ModItems.PARCEL.get(), ModItems.MOONCAKE.get(), ModItems.SKY_LANTERN.get()}) p.getInventory().add(new ItemStack(item, 3));
            p.setGameMode(GameType.CREATIVE);
        }));
        step(10, () -> { mc.options.hideGui = true; mc.options.fov().set(50); });
        view(mc, "c01_board", 10, 0.5, 0, 0.6, 0.5, 0.9, 4.5);
        view(mc, "c02_board_side", 5, 2.6, 0.4, 1.6, 0.5, 0.9, 4.5);
        view(mc, "c03_plaques", 5, 4.5, 0, 1.6, 4.5, 1.4, 4.5);
        for (int i = 0; i < 3; i++) {
            int n = i;
            step(10, () -> server(mc, p -> { look(p, 0.5, 0, -4, 0.5, 1.2, -12); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(new net.minecraft.world.item.Item[] {ModItems.PARCEL.get(), ModItems.MOONCAKE.get(), ModItems.SKY_LANTERN.get()}[n])); }));
            step(10, () -> { mc.options.hideGui = false; });
            step(3, () -> shot(mc, "c1" + n + "_hand"));
        }
        // Work
        step(10, () -> { mc.options.fov().set(70); server(mc, p -> { p.setGameMode(GameType.SURVIVAL); look(p, 0.5, 0, 1, 0.5, 1, 4.5); }); });
        page(mc, "d01_board", p -> Dialogue.open(p, null, Component.translatable("block.endlessheavens.notice_board"), Jobs.board(p, town)));
        page(mc, "d02_note", p -> Dialogue.choose(p, 0));
        page(mc, "d03_jobs", p -> {
            RandomSource r = RandomSource.create(3);
            Dialogue.open(p, null, Component.translatable("block.endlessheavens.notice_board"), Jobs.accept(p, Jobs.make(p, town, Job.Type.WATCH, r)));
            Jobs.accept(p, Jobs.make(p, town, Job.Type.HERBS, r));
            Jobs.accept(p, Jobs.make(p, town, Job.Type.CHILD, r));
        });
        step(20, () -> mc.setScreen(null));
        step(4, () -> shot(mc, "d04_hud"));
        step(10, () -> server(mc, p -> CityLogic.addRepute(p, town, 70)));
        step(10, () -> mc.setScreen(CultivationScreen.open(5)));
        step(4, () -> shot(mc, "d05_tab"));
        // A house
        page(mc, "e01_offer", p -> Houses.open(p, house(p), null));
        page(mc, "e02_bought", p -> Dialogue.choose(p, 0));
        page(mc, "e03_own", p -> { Houses.build(p, house(p), HouseEntity.Upgrade.LODGERS); Houses.open(p, house(p), null); });
        page(mc, "e04_improve", p -> { int n = Dialogue.options(p).size(); for (int i = 0; i < n; i++) if (Dialogue.options(p).get(i).text().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents c && c.getKey().endsWith("house.endlessheavens.improve")) { Dialogue.choose(p, i); break; } });
        step(6, () -> mc.setScreen(CultivationScreen.open(5)));
        step(4, () -> shot(mc, "e05_tab"));
        // Festivals
        for (Festival f : new Festival[] {Festival.LANTERNS, Festival.MOON}) page(mc, "f0" + f.ordinal() + "_" + f.name().toLowerCase(java.util.Locale.ROOT), p -> {
            CultivationLogic.get(p).city.town(town).feastDone = -1;
            Dialogue.open(p, null, Component.translatable("role.endlessheavens.festival_host"), Festivals.join(p, f, town));
        });
        step(10, () -> { mc.setScreen(null); server(mc, p -> { CultivationLogic.get(p).city.town(town).feastDone = -1; Festivals.join(p, Festival.SWALLOWS, town); BlockPos g = CultivationLogic.get(p).city.gate; look(p, 0.5, 0, 0.5, g.getX() - o.getX() + 0.5, 2, g.getZ() - o.getZ() + 0.5); }); });
        step(20, () -> { });
        step(3, () -> shot(mc, "f11_race"));
        step(10, () -> server(mc, p -> { p.serverLevel().setDayTime(18000); look(p, 0.5, 0, 0.5, 0.5, 7, -14); for (int i = 0; i < 14; i++) SkyLantern.release(p.serverLevel(), o.getX() - 6 + i % 7 * 2 + 0.3 * i, o.getY() + 2 + i * 7 % 5, o.getZ() - 7 - i * 5 % 9); }));
        step(40, () -> { });
        step(3, () -> shot(mc, "f12_lanterns"));
        // A rival, first in the hall and then in the street
        step(10, () -> server(mc, p -> { p.serverLevel().setDayTime(5000); CultivationLogic.get(p).city.gate = null; Trading.grudge(p, 0, 30, new ItemStack(ModItems.BEAST_CORE.get(), 4)); }));
        page(mc, "g01_rival", p -> Dialogue.open(p, null, Trading.bidder(0), StoryLogic.open(p, "rival")));
        for (int i = 0; i < 4; i++) {
            int n = i;
            step(6, () -> mc.setScreen(CultivationScreen.openGuide()));
            step(4, () -> { if (mc.screen instanceof dev.endlessheavens.client.screen.GuideScreen s) s.guidePage(28 + n); });
            step(4, () -> shot(mc, "h0" + n + "_guide"));
        }
    }
}
