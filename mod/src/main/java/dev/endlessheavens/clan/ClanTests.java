package dev.endlessheavens.clan;

import com.mojang.authlib.GameProfile;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.DecoBlocks;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.city.Job;
import dev.endlessheavens.clan.ClanLife.Mood;
import dev.endlessheavens.clan.ClanMember.Role;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Option;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.story.Saga;
import dev.endlessheavens.story.Saga.Spot;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The great families: face, manors, stores, and heirs who remember. Run with: gradlew runGameTestServer */
@GameTestHolder(EndlessHeavens.MODID)
@PrefixGameTestTemplate(false)
public class ClanTests {
    private static final String ARENA = "arena";

    public static ServerPlayer player(GameTestHelper h, Realm realm) {
        var server = h.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "clan-player"), false);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 pos = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        p.moveTo(pos.x, pos.y, pos.z, 0, 0);
        p.getInventory().clearContent();
        CultivationLogic.get(p).set(realm, 0);
        CultivationLogic.get(p).saga = new Saga();
        CityLogic.PRETEND.put(p, new Spot("city.endlessheavens.legend.0.end.0|city.endlessheavens.name.0", p.blockPosition(), 105, p.level().dimension().location().toString()));
        return p;
    }
    public static void bye(GameTestHelper h, ServerPlayer p) {
        CityLogic.PRETEND.remove(p);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    public static void check(boolean fine, String problem) { if (!fine) throw new net.minecraft.gametest.framework.GameTestAssertException(problem); }

    /** The answer whose key ends like this. */
    public static int find(ServerPlayer p, String key) {
        List<Option> all = Dialogue.options(p);
        for (int i = 0; i < all.size(); i++) if (all.get(i).text().getContents() instanceof TranslatableContents t && t.getKey().contains(key)) return i;
        return -1;
    }
    public static void answer(ServerPlayer p, String key) {
        int i = find(p, key);
        check(i >= 0, "no such answer: " + key + " in " + Dialogue.text(p).getString());
        check(Dialogue.options(p).get(i).enabled(), "this answer is closed: " + key);
        Dialogue.choose(p, i);
        legible(p);
    }
    /** No text may show its key or a gap. */
    public static void legible(ServerPlayer p) {
        String all = Dialogue.text(p).getString();
        for (Option o : Dialogue.options(p)) all += "\n" + o.text().getString();
        check(!all.contains("endlessheavens.") && !all.contains("%"), "not a proper text: " + all);
    }
    private static void show(GameTestHelper h, ServerPlayer p, Page page) {
        Dialogue.open(p, null, Component.empty(), page);
        legible(p);
    }
    private static ClanMember member(GameTestHelper h, Clan clan, Role role) { return ClanMember.add(h.getLevel(), clan, role, Realm.QI_AWAKENING, h.absolutePos(new BlockPos(6, 2, 6)), 0, 0); }

    @GameTest(template = ARENA)
    public static void everyCityHasAFamily(GameTestHelper h) {
        RandomSource r = RandomSource.create(5);
        Set<Clan> seen = EnumSet.noneOf(Clan.class);
        for (int i = 0; i < 200; i++) {
            BlockPos at = new BlockPos(r.nextInt(100000), 64, r.nextInt(100000));
            Clan c = Clan.of(new Spot("a|b", at, 105, "minecraft:overworld"));
            h.assertTrue(c != null && c == Clan.of(new Spot("a|b", at.above(9), 105, "minecraft:overworld")), "a city forgets its family");
            seen.add(c);
        }
        h.assertTrue(seen.size() == 6, "only " + seen);
        h.assertTrue(Clan.of(new Spot("a|b", BlockPos.ZERO, 30, "minecraft:overworld")) == null, "a village with a great family");
        for (Clan c : Clan.values()) h.assertTrue(c.rival() != c && c.rival().rival() == c, "hate is mutual");
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void faceIsEarnedAndKept(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_AWAKENING);
        for (Clan c : Clan.values()) {
            for (int tier = 1; tier <= 4; tier++) {
                p.getInventory().clearContent();
                ClanLogic.addFace(p, c, ClanLife.STEPS[tier - 1] - ClanLogic.bond(p, c).face);
                h.assertTrue(ClanLogic.bond(p, c).tier() == tier, c + " tier " + tier);
                h.assertTrue(Purse.count(p) > 0, c + " gives nothing for tier " + tier);
                h.assertTrue(p.getInventory().items.stream().filter(s -> !s.isEmpty()).count() >= 2, c + " gives only stones for tier " + tier);
            }
            p.getInventory().clearContent();
            ClanLogic.addFace(p, c, -100);
            ClanLogic.addFace(p, c, 100);
            h.assertTrue(Purse.count(p) == 0, "the same gift twice");
            h.assertTrue(ClanLogic.bond(p, c.rival()).face < 0 || c.ordinal() % 2 == 1, c.rival() + " does not mind");
            CultivationLogic.get(p).clans.bonds.clear();
        }
        ClanLogic.addFace(p, Clan.YE, 70);
        ClanLogic.bond(p, Clan.YE).mood = Mood.ENEMY;
        CompoundTag saved = ClanLogic.life(p).save();
        h.assertTrue(ClanLife.load(saved).save().equals(saved) && ClanLife.load(saved).bond(Clan.YE).mood == Mood.ENEMY, "lost when saving");
        h.assertTrue(ClanLife.load(new CompoundTag()).bonds.isEmpty(), "older worlds cannot be read");
        bye(h, p);
    }

    /** Greeting, gifts, lessons, the store, work, atonement and peace, in every family. */
    @GameTest(template = ARENA)
    public static void everyFamilyTalks(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_AWAKENING);
        for (Clan c : Clan.values()) {
            CultivationLogic.get(p).clans.bonds.clear();
            CultivationLogic.get(p).city.jobs.clear();
            p.getInventory().clearContent();
            ClanMember head = member(h, c, Role.PATRIARCH), steward = member(h, c, Role.STEWARD), heir = member(h, c, Role.HEIR), disciple = member(h, c, Role.DISCIPLE);
            Set<String> skins = new HashSet<>(List.of(head.skin(), steward.skin(), heir.skin(), disciple.skin()));
            h.assertTrue(skins.size() == 4, "they all look alike: " + skins);
            for (String s : skins) h.assertTrue(EndlessHeavens.class.getResource("/assets/endlessheavens/textures/entity/" + s + ".png") != null, "no skin " + s);
            for (ClanMember m : List.of(head, steward, heir, disciple)) h.assertTrue(!m.getDisplayName().getString().contains("endlessheavens."), "no name");
            show(h, p, ClanLogic.talk(p, steward));
            answer(p, "clan_store_closed");
            show(h, p, ClanLogic.talk(p, head));
            answer(p, "clan_greet");
            h.assertTrue(ClanLogic.bond(p, c).face == 5, "a greeting is worth something");
            show(h, p, ClanLogic.talk(p, head));
            h.assertTrue(find(p, "clan_greet") < 0, "greeted twice");
            h.assertTrue(!Dialogue.options(p).get(find(p, "clan_gift")).enabled(), "a gift out of empty pockets");
            Purse.give(p, 900);
            show(h, p, ClanLogic.talk(p, head));
            answer(p, "clan_gift");
            show(h, p, ClanLogic.talk(p, head));
            h.assertTrue(find(p, "clan_gift") < 0, "two gifts a day");
            ClanLogic.addFace(p, c, 30);
            for (int i = 0; i < 4; i++) ClanLogic.talk(p, disciple);
            show(h, p, ClanLogic.talk(p, head));
            float insight = CultivationLogic.get(p).insight();
            answer(p, "clan_lesson");
            h.assertTrue(CultivationLogic.get(p).insight() > insight, "nothing learned");
            show(h, p, ClanLogic.talk(p, head));
            h.assertTrue(find(p, "clan_lesson") < 0, "two lessons a day");
            // The store
            show(h, p, ClanLogic.talk(p, steward));
            answer(p, "clan_store");
            h.assertTrue(find(p, "clan_later") >= 0, "the best is shown to everybody");
            int stones = Purse.count(p);
            answer(p, "clan_buy");
            h.assertTrue(Purse.count(p) < stones, "for free");
            answer(p, "clan_buy");
            h.assertTrue(find(p, "clan_buy") < 0, "the same thing twice");
            ClanLogic.addFace(p, c, 20);
            show(h, p, ClanLogic.talk(p, steward));
            answer(p, "clan_store");
            answer(p, "clan_buy");
            for (ItemStack s : p.getInventory().items) h.assertTrue(!s.getHoverName().getString().contains("endlessheavens."), "no name: " + s);
            // Work
            show(h, p, ClanLogic.talk(p, steward));
            answer(p, "clan_work");
            answer(p, "take_job");
            Job j = CultivationLogic.get(p).city.jobs.getFirst();
            h.assertTrue(j.clan == c.ordinal() && Job.load(j.save()).clan == c.ordinal(), "the work belongs to nobody");
            show(h, p, ClanLogic.talk(p, steward));
            h.assertTrue(find(p, "clan_work") < 0, "endless work");
            answer(p, "clan_realm");
            int face = ClanLogic.bond(p, c).face;
            ClanLogic.commissionDone(p, c);
            h.assertTrue(ClanLogic.bond(p, c).face == face + 10, "work without thanks");
            show(h, p, ClanLogic.tablet(p, c));
            answer(p, "clan_incense");
            // Every mood of the heir
            for (Mood m : Mood.values()) for (int wins = 0; wins < 3; wins++) {
                ClanLogic.bond(p, c).mood = m;
                ClanLogic.bond(p, c).wins = wins;
                ClanLogic.bond(p, c).losses = 1;
                show(h, p, ClanLogic.talk(p, heir));
            }
            for (int i = 0; i < 12; i++) show(h, p, ClanLogic.talk(p, disciple));
            ClanLogic.bond(p, c).mood = Mood.ENEMY;
            show(h, p, ClanLogic.talk(p, head));
            answer(p, "clan_peace");
            h.assertTrue(ClanLogic.bond(p, c).mood == Mood.PEACE, "peace was paid for");
            ClanLogic.addFace(p, c, 200);
            show(h, p, ClanLogic.talk(p, head));
            answer(p, "clan_stipend");
            // And how to lose all of it
            ClanLogic.addFace(p, c, -400);
            show(h, p, ClanLogic.talk(p, heir));
            show(h, p, ClanLogic.talk(p, head));
            answer(p, "clan_atone");
            h.assertTrue(ClanLogic.bond(p, c).tier() == 0, "the apology was not accepted");
            for (ClanMember m : List.of(head, steward, heir, disciple)) m.discard();
        }
        show(h, p, ClanLogic.gossip(p, CityLogic.here(p)));
        h.assertTrue(find(p, "clan_way") >= 0 || find(p, "clan_send") >= 0, "nobody knows the way");
        bye(h, p);
    }

    /** A manor hangs its signs, calls its people, and replaces those who are gone. */
    @GameTest(template = ARENA, timeoutTicks = 260)
    public static void aManorFillsItself(GameTestHelper h) {
        ServerPlayer p = player(h, Realm.QI_AWAKENING);
        BlockPos seat = new BlockPos(4, 2, 1), sign = new BlockPos(2, 2, 1), banner = new BlockPos(6, 2, 1);
        h.setBlock(sign, DecoBlocks.ALL.get("shen_emblem").get().defaultBlockState());
        h.setBlock(banner, DecoBlocks.ALL.get("clan_banner").get().defaultBlockState());
        h.setBlock(seat, ModBlocks.CLAN_TABLET.get().defaultBlockState().setValue(ClanTablet.FACING, Direction.SOUTH));
        ClanSeat e = (ClanSeat) h.getBlockEntity(seat);
        Map<String, int[]> places = new HashMap<>();
        places.put("PATRIARCH", new int[] {0, 0, 2});
        places.put("STEWARD", new int[] {-1, 0, 4});
        places.put("HEIR", new int[] {1, 0, 4});
        places.put("DISCIPLE1", new int[] {-2, 0, 6});
        places.put("DISCIPLE2", new int[] {2, 0, 6});
        e.settle(Clan.GUAN, Realm.QI_TRANSFORMATION, new int[] {-3, 3, 0, 3, -1, 7}, places);
        AABB all = new AABB(h.absolutePos(new BlockPos(4, 2, 4))).inflate(9);
        h.runAfterDelay(50, () -> {
            List<ClanMember> home = h.getLevel().getEntitiesOfClass(ClanMember.class, all, m -> m.clan() == Clan.GUAN);
            h.assertTrue(home.size() == 5, "who came: " + home);
            h.assertTrue(h.getBlockState(sign).is(DecoBlocks.ALL.get("guan_emblem").get()), "the wrong sign");
            h.assertTrue(h.getBlockState(banner).getValue(ClanBanner.CLAN) == Clan.GUAN.ordinal(), "the wrong colours");
            h.assertTrue(ClanSeat.near(h.getLevel(), p.blockPosition(), 20, Clan.GUAN) == e, "the manor cannot be found");
            CompoundTag saved = e.saveWithoutMetadata(h.getLevel().registryAccess());
            ClanSeat copy = new ClanSeat(e.getBlockPos(), e.getBlockState());
            copy.loadWithComponents(saved, h.getLevel().registryAccess());
            h.assertTrue(copy.clan() == Clan.GUAN && copy.saveWithoutMetadata(h.getLevel().registryAccess()).equals(saved), "the manor forgets itself");
            // On another day the one who is gone has been replaced
            home.stream().filter(m -> m.role() == Role.STEWARD).findFirst().orElseThrow().discard();
            saved.putLong("Called", 0);
            e.loadWithComponents(saved, h.getLevel().registryAccess());
            h.getLevel().setDayTime(h.getLevel().getDayTime() + 48000);
            h.runAfterDelay(50, () -> {
                List<ClanMember> now = h.getLevel().getEntitiesOfClass(ClanMember.class, all, m -> m.clan() == Clan.GUAN);
                h.assertTrue(now.size() == 5 && now.stream().filter(m -> m.role() == Role.STEWARD).count() == 1, "the next day: " + now);
                now.forEach(ClanMember::discard);
                bye(h, p);
            });
        });
    }
}
