package dev.endlessheavens.dev;

import static dev.endlessheavens.dev.ScreenshotRun.*;

import dev.endlessheavens.block.DecoBlocks;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.clan.Clan;
import dev.endlessheavens.clan.ClanBanner;
import dev.endlessheavens.clan.ClanLife.Mood;
import dev.endlessheavens.clan.ClanLogic;
import dev.endlessheavens.clan.ClanMember;
import dev.endlessheavens.client.screen.CultivationScreen;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.hidden.HiddenKind;
import dev.endlessheavens.hidden.HiddenRealms;
import dev.endlessheavens.hidden.Trials;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.story.StoryLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;

/** The families and everything they say, and the four secret realms. */
final class ClanRun {
    private static BlockPos o;
    private static Spot town;

    private static void look(ServerPlayer p, Vec3 eye, Vec3 at) {
        p.teleportTo(p.serverLevel(), eye.x, eye.y - p.getEyeHeight(), eye.z, 0, 0);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at);
    }
    private static void view(Minecraft mc, String name, int wait, java.util.function.Supplier<Vec3> eye, java.util.function.Supplier<Vec3> at) {
        step(wait, () -> { mc.setScreen(null); server(mc, p -> look(p, eye.get(), at.get())); });
        step(8, () -> server(mc, p -> look(p, eye.get(), at.get())));
        step(3, () -> shot(mc, name));
    }
    private static void page(Minecraft mc, String name, java.util.function.Consumer<ServerPlayer> open) {
        step(6, () -> server(mc, open::accept));
        step(12, () -> { });
        step(3, () -> shot(mc, name));
    }
    private static void choose(ServerPlayer p, String key) {
        var all = Dialogue.options(p);
        for (int i = 0; i < all.size(); i++) if (all.get(i).text().getContents() instanceof TranslatableContents t && t.getKey().contains(key)) { Dialogue.choose(p, i); return; }
        dev.endlessheavens.EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: no answer {}", key);
    }
    private static ClanMember nearest(ServerPlayer p, Clan c, ClanMember.Role r) {
        return p.serverLevel().getEntitiesOfClass(ClanMember.class, p.getBoundingBox().inflate(60), m -> m.clan() == c && m.role() == r).getFirst();
    }
    private static void talk(ServerPlayer p, Clan c, ClanMember.Role r) {
        ClanMember m = nearest(p, c, r);
        look(p, m.getEyePosition().add(0, 0, -3), m.getEyePosition());
        Dialogue.open(p, m, m.getDisplayName(), ClanLogic.talk(p, m));
    }
    private static Vec3 rel(double x, double y, double z) { return new Vec3(o.getX() + x, o.getY() + y, o.getZ() + z); }

    static void plan(Minecraft mc) {
        step(20, () -> server(mc, p -> {
            o = p.blockPosition();
            ServerLevel l = p.serverLevel();
            l.setDayTime(5000);
            CultivationLogic.advance(p, Realm.QI_TRANSFORMATION, 1);
            town = new Spot("city.endlessheavens.legend.0.end.0|city.endlessheavens.name.0", o, 105, l.dimension().location().toString());
            CityLogic.PRETEND.put(p, town);
            for (Clan c : Clan.values()) {
                int x = c.ordinal() * 6 - 15;
                for (ClanMember.Role r : ClanMember.Role.values()) ClanMember.add(l, c, r, Realm.QI_AWAKENING, o.offset(x + r.ordinal() - 2, 0, 9), 180, r.ordinal()).setNoAi(true);
                for (int i = -2; i <= 2; i++) for (int y = 0; y < 5; y++) l.setBlockAndUpdate(o.offset(x + i, y, 12), net.minecraft.world.level.block.Blocks.WHITE_TERRACOTTA.defaultBlockState());
                l.setBlockAndUpdate(o.offset(x, 0, 11), DecoBlocks.ALL.get(c.id() + "_emblem").get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
                for (int side : new int[] {-2, 2}) for (int y = 2; y < 4; y++) l.setBlockAndUpdate(o.offset(x + side, y, 11), DecoBlocks.ALL.get("clan_banner").get().defaultBlockState().setValue(ClanBanner.FACING, Direction.NORTH).setValue(ClanBanner.CLAN, c.ordinal()).setValue(ClanBanner.TOP, y == 3));
            }
            String[] things = {"trial_stone_strength", "trial_stone_heart", "trial_stone_body", "realm_heart"};
            for (int i = 0; i < 4; i++) l.setBlockAndUpdate(o.offset(-6 + 3 * i, 0, -8), DecoBlocks.ALL.get(things[i]).get().defaultBlockState());
            l.setBlockAndUpdate(o.offset(6, 0, -8), dev.endlessheavens.block.ModBlocks.CLAN_TABLET.get().defaultBlockState());
            p.getInventory().clearContent();
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        }));
        step(10, () -> { mc.options.hideGui = true; mc.options.fov().set(60); });
        for (Clan c : Clan.values()) view(mc, "a" + c.ordinal() + "_" + c.id(), 10, () -> rel(c.ordinal() * 6 - 14.5, 2.4, 3.6), () -> rel(c.ordinal() * 6 - 14.5, 1.7, 11));
        view(mc, "b01_stones", 10, () -> rel(0.5, 2.2, -2), () -> rel(0.5, 0.8, -8));
        step(6, () -> server(mc, p -> { p.getAbilities().flying = false; p.onUpdateAbilities(); p.setGameMode(GameType.SURVIVAL); look(p, rel(0.5, 1.6, 2), rel(0.5, 1.5, 9)); Purse.give(p, 400); }));
        step(6, () -> mc.options.hideGui = false);
        Clan c = Clan.SHEN;
        page(mc, "c01_steward", p -> talk(p, c, ClanMember.Role.STEWARD));
        page(mc, "c02_patriarch", p -> talk(p, c, ClanMember.Role.PATRIARCH));
        page(mc, "c03_greeted", p -> choose(p, "clan_greet"));
        page(mc, "c04_heir", p -> talk(p, c, ClanMember.Role.HEIR));
        page(mc, "c05_provoked", p -> choose(p, "clan_provoke"));
        page(mc, "c06_friend", p -> { ClanLogic.addFace(p, c, 60); talk(p, c, ClanMember.Role.PATRIARCH); });
        page(mc, "c07_steward", p -> talk(p, c, ClanMember.Role.STEWARD));
        page(mc, "c08_store", p -> choose(p, "clan_store"));
        page(mc, "c09_work", p -> { talk(p, c, ClanMember.Role.STEWARD); choose(p, "clan_work"); });
        page(mc, "c10_realm", p -> { talk(p, c, ClanMember.Role.STEWARD); choose(p, "clan_realm"); });
        page(mc, "c11_gossip", p -> Dialogue.open(p, null, Component.literal("..."), ClanLogic.gossip(p, town)));
        page(mc, "c12_feud", p -> Dialogue.open(p, null, Clan.GUAN.displayName(), StoryLogic.open(p, "clan_feud", Clan.GUAN)));
        page(mc, "c13_pill", p -> Dialogue.open(p, null, Clan.YE.heir(), StoryLogic.open(p, "heir_pill", Clan.YE)));
        step(10, () -> { mc.setScreen(null); server(mc, p -> {
            ClanLogic.addFace(p, Clan.YE, 120);
            ClanLogic.addFace(p, Clan.JIN, 300);
            ClanLogic.addFace(p, Clan.DU, -40);
            var b = ClanLogic.bond(p, Clan.YE);
            b.mood = Mood.RIVAL;
            b.wins = 3;
            b.losses = 2;
            ClanLogic.bond(p, Clan.JIN).mood = Mood.FRIEND;
            ClanLogic.bond(p, Clan.DU).mood = Mood.ENEMY;
            CultivationLogic.get(p).markChanged();
        }); });
        step(30, () -> mc.setScreen(CultivationScreen.openClans()));
        step(5, () -> shot(mc, "d01_families"));
        for (int i = 0; i < 4; i++) {
            int n = i;
            step(6, () -> mc.setScreen(CultivationScreen.openGuide()));
            step(4, () -> { if (mc.screen instanceof dev.endlessheavens.client.screen.GuideScreen s) s.guidePage(42 + n); });
            step(4, () -> shot(mc, "d1" + n + "_guide"));
        }
        step(10, () -> { mc.setScreen(null); server(mc, p -> {
            p.getInventory().clearContent();
            for (var i : new net.minecraft.world.item.Item[] {ModItems.MOON_DEW.get(), ModItems.STAR_MARROW.get(), DecoBlocks.ALL.get("ye_emblem").asItem(), DecoBlocks.ALL.get("clan_banner").asItem(), DecoBlocks.ALL.get("trial_stone_body").asItem(), DecoBlocks.ALL.get("realm_heart").asItem()}) p.getInventory().add(new ItemStack(i));
            for (Clan k : Clan.values()) p.getInventory().add(ClanLogic.heirloom(k));
        }); });
        step(10, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(5, () -> shot(mc, "d20_items"));
        // A real quarrel in the street
        step(10, () -> { mc.setScreen(null); server(mc, p -> { ClanLogic.bond(p, Clan.YE).mood = Mood.RIVAL; look(p, rel(0.5, 1.6, -14), rel(0.5, 1.2, -24)); StoryLogic.visit(p, "heir_rematch", Clan.YE); }); });
        step(30, () -> server(mc, p -> p.serverLevel().getEntitiesOfClass(dev.endlessheavens.entity.Citizen.class, p.getBoundingBox().inflate(40)).stream().findFirst().ifPresent(a -> look(p, a.getEyePosition().add(0, 0.2, 3), a.getEyePosition()))));
        step(6, () -> shot(mc, "e01_heir_comes"));
        step(6, () -> server(mc, p -> { Dialogue.open(p, null, Clan.YE.heir(), StoryLogic.open(p, "heir_rematch", Clan.YE)); choose(p, "opt.plain"); }));
        step(14, () -> { mc.setScreen(null); });
        step(6, () -> shot(mc, "e02_duel"));
    }

    // --- Secret realms ---

    /** Plays all four realms from the gate to the last treasure and checks what happens. */
    static void skies(Minecraft mc) {
        step(40, () -> server(mc, p -> attempt(() -> dev.endlessheavens.hidden.HiddenTests.begin(p))));
        step(2, () -> {
            if (dev.endlessheavens.hidden.HiddenTests.finished) {
                dev.endlessheavens.EndlessHeavens.LOGGER.info("SHOTRUN all four realms passed");
                return;
            }
            if (failed) return;
            server(mc, p -> attempt(() -> dev.endlessheavens.hidden.HiddenTests.go(p)));
            again();
        });
    }
    private static boolean failed;
    private static void attempt(Runnable what) {
        try {
            what.run();
        } catch (RuntimeException e) {
            failed = true;
            dev.endlessheavens.EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: secret realms", e);
        }
    }

    private static BlockPos find(ServerLevel l, String id) {
        BlockPos m = HiddenRealms.middle(HiddenRealms.number(l.getServer()));
        for (BlockPos q : BlockPos.betweenClosed(m.offset(-70, -20, -70), m.offset(70, 40, 70))) if (l.getBlockState(q).is(DecoBlocks.ALL.get(id).get())) return q.immutable();
        throw new IllegalStateException("no " + id);
    }
    private static final BlockPos[] at = new BlockPos[4];
    private static Vec3 mid(double x, double y, double z) { return middle.add(x, y, z); }
    private static Vec3 middle = Vec3.ZERO;

    static void realms(Minecraft mc) {
        step(20, () -> server(mc, p -> {
            o = p.blockPosition();
            p.serverLevel().setDayTime(5000);
            CultivationLogic.advance(p, Realm.QI_TRANSFORMATION, 1);
            p.setGameMode(GameType.CREATIVE);
            p.getInventory().clearContent();
            HiddenRealms.open(p, HiddenKind.GARDEN, false);
        }));
        step(140, () -> { });
        step(30, () -> server(mc, p -> gate(p, 9)));
        step(20, () -> { mc.setScreen(null); mc.options.fov().set(70); shot(mc, "a01_sealed"); });
        for (HiddenKind k : HiddenKind.values()) {
            String n = k.ordinal() + "_" + k.id();
            if (System.getProperty("endlessheavens.only", "").startsWith("hidden_") && !System.getProperty("endlessheavens.only").endsWith(k.id())) continue; // only one of them
            step(20, () -> server(mc, p -> { p.teleportTo(p.server.overworld(), o.getX(), o.getY(), o.getZ(), 0, 0); HiddenRealms.open(p, k, true); }));
            step(40, () -> server(mc, p -> gate(p, 7)));
            step(20, () -> shot(mc, "b" + n + "_gate"));
            step(10, () -> server(mc, p -> {
                HiddenRealms.enter(p);
                middle = Vec3.atCenterOf(HiddenRealms.middle(HiddenRealms.number(p.server)));
                int i = 0;
                for (String id : new String[] {"trial_stone_strength", "trial_stone_heart", "trial_stone_body", "realm_heart"}) at[i++] = find(p.serverLevel(), id);
                p.setInvulnerable(true);
            }));
            step(120, () -> { });
            step(4, () -> shot(mc, "c" + n + "_arrival"));
            step(5, () -> { mc.options.hideGui = true; server(mc, p -> p.setGameMode(GameType.SPECTATOR)); });
            view(mc, "c" + n + "_all", 30, () -> mid(-70, 62, 88), () -> mid(0, 0, 0));
            view(mc, "c" + n + "_way", 20, () -> mid(0, 5, 40), () -> mid(0, 2, 0));
            view(mc, "c" + n + "_strength", 20, () -> Vec3.atCenterOf(at[0]).add(7, 5, 11), () -> Vec3.atCenterOf(at[0]));
            view(mc, "c" + n + "_question", 20, () -> Vec3.atCenterOf(at[1]).add(-4, 3, 8), () -> Vec3.atCenterOf(at[1]));
            view(mc, "c" + n + "_body", 20, () -> Vec3.atCenterOf(at[2]).add(-7, 5, 11), () -> Vec3.atCenterOf(at[2]));
            view(mc, "c" + n + "_heart", 20, () -> Vec3.atCenterOf(at[3]).add(0, 3, 13), () -> Vec3.atCenterOf(at[3]).add(0, 1, 0));
            view(mc, "c" + n + "_north", 20, () -> Vec3.atCenterOf(at[3]).add(16, 9, 26), () -> Vec3.atCenterOf(at[3]).add(0, 3, 0));
            step(5, () -> { mc.options.hideGui = false; server(mc, p -> { p.setGameMode(GameType.SURVIVAL); look(p, Vec3.atCenterOf(at[0]).add(0, 2.2, 5), Vec3.atCenterOf(at[0]).add(0, 1.6, -5)); Trials.begin(p, at[0], Trials.Kind.STRENGTH); }); });
            step(30, () -> { });
            step(4, () -> shot(mc, "d" + n + "_wave"));
            step(10, () -> server(mc, p -> { look(p, Vec3.atCenterOf(at[2]).add(0, 2.6, 7), Vec3.atCenterOf(at[2]).add(0, 0.5, -4)); Trials.begin(p, at[2], Trials.Kind.BODY); }));
            step(110, () -> { });
            step(4, () -> shot(mc, "d" + n + "_light"));
            if (k == HiddenKind.GARDEN) {
                page(mc, "e01_stone", p -> Dialogue.open(p, null, Trials.Kind.HEART.displayName(), Trials.stone(p, at[1], Trials.Kind.HEART)));
                page(mc, "e02_question", p -> choose(p, "trial_begin"));
            }
            page(mc, "e1" + n + "_heart", p -> { HiddenRealms.rivalKey(p); HiddenRealms.rivalKey(p); HiddenRealms.rivalKey(p); Dialogue.open(p, null, k.displayName(), Trials.heart(p)); });
            if (k == HiddenKind.STAR) page(mc, "e20_rival", p -> Dialogue.open(p, null, Clan.LU.heir(), StoryLogic.open(p, "realm_rival", Clan.LU)));
            step(5, () -> mc.setScreen(null));
        }
    }
    private static void gate(ServerPlayer p, double far) {
        p.serverLevel().getEntitiesOfClass(dev.endlessheavens.hidden.RealmGate.class, p.getBoundingBox().inflate(60)).stream().findFirst().ifPresentOrElse(g -> look(p, g.position().add(far * 0.3, 2.2, far), g.position().add(0, 2.2, 0)), () -> dev.endlessheavens.EndlessHeavens.LOGGER.error("SHOTRUN PROBLEM: no gate"));
    }
}
