package dev.endlessheavens.city;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.DecoBlocks;
import dev.endlessheavens.craft.Pill;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.TalismanItem;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.sect.Shop;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.story.StoryLogic;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** What happens on a festival day: a host with a game, lights at night, and prizes. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Festivals {
    public static final int RIDDLES = 12, ROUNDS = 3, GATES = 8, CAKES = 5;
    private static final String[] FIGHTERS = {"house_guard", "challenger", "bandit_chief"};

    /** Three fights in the ring. */
    private static final class Contest {
        final Spot spot;
        final BlockPos centre;
        int round, wait = 3;
        @Nullable UUID foe;
        Contest(Spot spot, BlockPos centre) {
            this.spot = spot;
            this.centre = centre;
        }
    }
    private static final class Race {
        final Spot spot;
        final List<BlockPos> gates;
        final int ticks;
        int next, time;
        Race(Spot spot, List<BlockPos> gates, int ticks) {
            this.spot = spot;
            this.gates = gates;
            this.ticks = ticks;
        }
    }
    /** Whom the player has already given a cake. */
    private static final class Sharing {
        final Spot spot;
        final long day;
        final Set<UUID> people = new HashSet<>();
        Sharing(Spot spot, long day) {
            this.spot = spot;
            this.day = day;
        }
    }
    private static final Map<ServerPlayer, Contest> CONTESTS = new WeakHashMap<>();
    private static final Map<ServerPlayer, Race> RACES = new WeakHashMap<>();
    private static final Map<ServerPlayer, Sharing> SHARING = new WeakHashMap<>();

    private Festivals() {}

    /** Nobody else should interrupt now. */
    public static boolean isBusy(ServerPlayer p) { return CONTESTS.containsKey(p) || RACES.containsKey(p); }

    private static void say(ServerPlayer p, ChatFormatting color, String key, Object... args) { p.sendSystemMessage(Component.translatable("message.endlessheavens." + key, args).withStyle(color)); }

    // --- Every second ---

    static void tick(ServerPlayer p, Spot here) {
        CityLife life = CityLogic.life(p);
        if (life.gate != null && !RACES.containsKey(p)) { // the game was closed in the middle of a race
            life.gate = null;
            CultivationLogic.get(p).markChanged();
        }
        contest(p);
        Festival f = Festival.today(p, here);
        if (f == null) return;
        CityLife.Town town = life.town(here);
        long day = CityLogic.day(p);
        if (town.feastSeen != day) {
            town.feastSeen = day;
            CultivationLogic.get(p).markChanged();
            say(p, ChatFormatting.GOLD, "festival", here.displayName(), f.displayName());
            p.playNotifySound(SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 1, 1);
        }
        ServerLevel level = p.serverLevel();
        if (p.tickCount % 60 == 13 && p.onGround() && !isBusy(p) && level.getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(56, 30, 56), c -> c.errand() == Citizen.Errand.HOST).isEmpty())
            Citizen.actor(level, "herald", Component.translatable("role.endlessheavens.festival_host"), SectLogic.openSpot(level, p.blockPosition(), 8, p.getRandom()), Citizen.Errand.HOST, null);
        lights(level, p, f);
    }

    private static void lights(ServerLevel level, ServerPlayer p, Festival f) {
        RandomSource r = p.getRandom();
        long hour = level.getDayTime() % 24000;
        double a = r.nextDouble() * Math.PI * 2, far = 8 + r.nextInt(24);
        int x = (int) (p.getX() + Math.cos(a) * far), z = (int) (p.getZ() + Math.sin(a) * far);
        if (!level.isLoaded(new BlockPos(x, 0, z))) return;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (hour < 12500 || hour > 23300) {
            if (r.nextInt(3) == 0) Qi.send(level, Qi.of(Qi.Look.PETAL, 0xFFB0C0, 1.1F, 120), x, y + 6, z, 6, 4, 1, 4, 0.02);
            return;
        }
        if (r.nextInt(f == Festival.LANTERNS ? 1 : 3) == 0 && level.getEntitiesOfClass(SkyLantern.class, p.getBoundingBox().inflate(60, 90, 60)).size() < 40) SkyLantern.release(level, x + 0.5, y + 1, z + 0.5);
        if (r.nextInt(9) == 0) level.addFreshEntity(new FireworkRocketEntity(level, x, y + 1, z, firework(r)));
    }

    private static final int[] COLORS = {0xE8402C, 0xFFC24A, 0x5FD08A, 0x59A8F0, 0xC880FF, 0xFF8FB8};
    static ItemStack firework(RandomSource r) {
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        var shapes = FireworkExplosion.Shape.values();
        rocket.set(DataComponents.FIREWORKS, new Fireworks(1 + r.nextInt(2), List.of(new FireworkExplosion(shapes[r.nextInt(shapes.length)], it.unimi.dsi.fastutil.ints.IntList.of(COLORS[r.nextInt(COLORS.length)], COLORS[r.nextInt(COLORS.length)]), it.unimi.dsi.fastutil.ints.IntList.of(COLORS[r.nextInt(COLORS.length)]), r.nextBoolean(), r.nextBoolean()))));
        return rocket;
    }

    // --- The host ---

    public static Page host(ServerPlayer p) {
        Spot here = CityLogic.here(p);
        Festival f = Festival.today(p, here);
        if (f == null) return Page.of("festival.over").leave();
        boolean open = CityLogic.life(p).town(here).feastDone != CityLogic.day(p);
        Sharing cakes = SHARING.get(p);
        Page page = isBusy(p) ? Page.of("festival.busy") : new Page(Component.translatable(f.key() + (open ? ".text" : ".after")));
        if (open && !isBusy(p) && !(f == Festival.MOON && cakes != null && cakes.day == CityLogic.day(p))) page.option(Component.translatable(f.key() + ".join"), true, q -> begin(q, f, here));
        page.option("option.festival_goods", q -> {
            goods(q);
            return null;
        });
        return page.leave();
    }

    private static void goods(ServerPlayer p) {
        Shop.open(p, new Shop.Counter(null, Component.translatable("role.endlessheavens.festival_host"), Component.translatable("dialogue.endlessheavens.festival.goods"), Shop.Currency.STONES, q -> List.of(
                Shop.ware(new ItemStack(ModItems.MOONCAKE.get(), 4), 2, 16), Shop.ware(new ItemStack(ModItems.SKY_LANTERN.get(), 4), 2, 16),
                Shop.ware(new ItemStack(DecoBlocks.ALL.get("paper_lantern").get(), 4), 2, 16), Shop.ware(new ItemStack(Items.FIREWORK_ROCKET, 8), 2, 16),
                Shop.ware(new ItemStack(DecoBlocks.ALL.get("blossom_vase").get()), 3, 16), Shop.ware(new ItemStack(ModItems.DRAGON_BOAT.get()), 12, 1),
                Shop.ware(Pill.CLEAR_MIND.stack(Quality.FINE, 1), 5, 4)), null, null));
    }

    @Nullable
    private static Page begin(ServerPlayer p, Festival f, Spot here) {
        if (isBusy(p) || CityLogic.life(p).town(here).feastDone == CityLogic.day(p)) return null;
        switch (f) {
            case LANTERNS -> {
                List<Integer> all = new ArrayList<>();
                for (int i = 0; i < RIDDLES; i++) all.add(i);
                Util.shuffle(all, p.getRandom());
                return riddle(p, here, all.subList(0, 3), 0, 0);
            }
            case BLADES -> {
                CONTESTS.put(p, new Contest(here, p.blockPosition()));
                p.setHealth(p.getMaxHealth());
                return null;
            }
            case SWALLOWS -> {
                startRace(p, here);
                return null;
            }
            default -> {
                SHARING.put(p, new Sharing(here, CityLogic.day(p)));
                SectLogic.give(p, new ItemStack(ModItems.MOONCAKE.get(), CAKES + 1));
                return new Page(Component.translatable(f.key() + ".go", CAKES)).leave();
            }
        }
    }

    /** share: how much of it was done, from 0 to 1. */
    static Component prize(ServerPlayer p, Spot spot, float share) {
        CityLife.Town town = CityLogic.life(p).town(spot);
        town.feastDone = CityLogic.day(p);
        CultivationLogic.get(p).discover("festival");
        CultivationLogic.get(p).markChanged();
        int stones = Math.round(14 * share * (1 + 0.5F * Realm.of(p).ordinal()));
        if (stones > 0) Purse.give(p, stones);
        CultivationLogic.addInsight(p, 2 + 8 * share);
        ItemStack gift = share < 0.99F ? new ItemStack(ModItems.SKY_LANTERN.get(), 2) : switch (p.getRandom().nextInt(4)) {
            case 0 -> Pill.HEAVEN_WARD.stack(Quality.FINE, 1);
            case 1 -> Pill.SPIRIT_ASCENT.stack(Quality.FINE, 1);
            case 2 -> Quality.FINE.on(new ItemStack(ModItems.TALISMANS.get(TalismanItem.Kind.THUNDER).get(), 4));
            default -> new ItemStack(ModItems.BEAST_CORE.get(), 4);
        };
        Component name = gift.getHoverName();
        int count = gift.getCount();
        SectLogic.give(p, gift);
        p.playNotifySound(share < 0.5F ? SoundEvents.NOTE_BLOCK_CHIME.value() : SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1);
        CityLogic.addRepute(p, spot, Math.round(3 + 12 * share));
        return Component.translatable("festival.endlessheavens.prize", stones, count, name);
    }

    // --- Riddles ---

    /** The first of the three answers in the language file is the right one. */
    private static Page riddle(ServerPlayer p, Spot spot, List<Integer> all, int at, int right) {
        if (at >= all.size()) return new Page(Component.translatable("festival.endlessheavens.lanterns.result", right, all.size()).append("\n\n").append(prize(p, spot, (float) right / all.size()))).leave();
        String key = "riddle.endlessheavens." + all.get(at);
        Page page = new Page(Component.translatable(key));
        List<Integer> order = new ArrayList<>(List.of(0, 1, 2));
        Util.shuffle(order, p.getRandom());
        for (int i : order) page.option(Component.translatable(key + "." + i), true, q -> {
            q.playNotifySound(i == 0 ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.6F, 1);
            return riddle(q, spot, all, at + 1, i == 0 ? right + 1 : right);
        });
        return page;
    }

    // --- The ring ---

    private static void contest(ServerPlayer p) {
        Contest c = CONTESTS.get(p);
        if (c == null) return;
        if (!p.blockPosition().closerThan(c.centre, 40)) {
            endContest(p, c);
            return;
        }
        if (c.foe != null) {
            if (!(p.serverLevel().getEntity(c.foe) instanceof LivingEntity e) || !e.isAlive()) won(p, c); // fell, one way or another
            else if (e instanceof RogueCultivator r && r.getTarget() == null) r.setTarget(p);
            return;
        }
        if (c.wait-- > 0) return;
        ServerLevel level = p.serverLevel();
        BlockPos pos = SectLogic.openSpot(level, p.blockPosition(), 6, p.getRandom());
        RogueCultivator foe = EndlessHeavens.ROGUE_CULTIVATOR.get().create(level);
        foe.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p.getYRot() + 180, 0);
        foe.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        foe.setRealm(Realm.byIndex(Realm.of(p).ordinal() - (c.round == 0 ? 1 : 0)));
        foe.play(FIGHTERS[c.round], Component.translatable("festival.endlessheavens.fighter." + c.round), p.getUUID(), true);
        if (c.round == 2) {
            var max = foe.getAttribute(Attributes.MAX_HEALTH);
            max.setBaseValue(max.getBaseValue() * 1.3);
        }
        foe.setHealth(foe.getMaxHealth());
        foe.addTag(StoryLogic.TAG);
        foe.setPersistenceRequired();
        level.addFreshEntity(foe);
        foe.setTarget(p);
        c.foe = foe.getUUID();
        level.playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1, 1.2F);
        p.displayClientMessage(Component.translatable("message.endlessheavens.wave", c.round + 1, ROUNDS).withStyle(ChatFormatting.RED), true);
    }

    private static void won(ServerPlayer p, Contest c) {
        c.foe = null;
        c.wait = 4;
        p.heal(p.getMaxHealth() * 0.5F);
        CultivationLogic.addBody(p, 3);
        if (++c.round >= ROUNDS) endContest(p, c);
    }

    private static void endContest(ServerPlayer p, Contest c) {
        CONTESTS.remove(p);
        if (c.foe != null && p.serverLevel().getEntity(c.foe) instanceof RogueCultivator r) {
            Qi.vanish(p.serverLevel(), r, 18);
            r.discard();
        }
        p.setLastHurtByMob(null);
        say(p, ChatFormatting.GOLD, "contest_over", c.round, ROUNDS);
        p.sendSystemMessage(prize(p, c.spot, (float) c.round / ROUNDS));
    }

    /** Nobody dies at a festival. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity victim = event.getEntity();
        var attacker = event.getSource().getEntity();
        ServerPlayer p = victim instanceof ServerPlayer v ? v : attacker instanceof ServerPlayer h ? h : null;
        Contest c = p == null ? null : CONTESTS.get(p);
        if (c == null || c.foe == null || victim.getHealth() - event.getNewDamage() > victim.getMaxHealth() * 0.2F) return;
        if (victim == p ? attacker == null || !attacker.getUUID().equals(c.foe) : !victim.getUUID().equals(c.foe)) return;
        event.setNewDamage(0);
        UUID foe = c.foe;
        p.server.tell(new net.minecraft.server.TickTask(p.server.getTickCount(), () -> { // not in the middle of a blow
            if (CONTESTS.get(p) != c || !foe.equals(c.foe)) return;
            if (victim == p) {
                p.setHealth(Math.max(p.getHealth(), p.getMaxHealth() * 0.4F));
                endContest(p, c);
                return;
            }
            Qi.vanish(p.serverLevel(), victim, 18);
            victim.discard();
            won(p, c);
        }));
    }

    // --- The race ---

    private static void startRace(ServerPlayer p, Spot spot) {
        ServerLevel level = p.serverLevel();
        RandomSource r = p.getRandom();
        boolean roofs = Realm.of(p).ordinal() >= Realm.QI_TRANSFORMATION.ordinal();
        List<BlockPos> gates = new ArrayList<>();
        double turn = r.nextDouble() * Math.PI * 2, way = 0;
        BlockPos last = p.blockPosition();
        for (int i = 0; i < GATES; i++) {
            BlockPos at = null;
            for (int tries = 0; tries < 12 && at == null; tries++) {
                double a = turn + i * Math.PI * 2 / GATES * 1.5 + (r.nextDouble() - 0.5) * 0.6, far = 14 + r.nextInt(18);
                BlockPos flat = p.blockPosition().offset((int) (Math.cos(a) * far), 0, (int) (Math.sin(a) * far));
                if (!level.isLoaded(flat)) continue;
                if (roofs) {
                    BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, flat);
                    if (Math.abs(top.getY() - p.getBlockY()) < 26) at = top;
                } else {
                    BlockPos free = SectLogic.openSpot(level, flat, 2, r);
                    if (!free.equals(flat) && level.canSeeSky(free)) at = free;
                }
            }
            if (at == null) at = SectLogic.openSpot(level, p.blockPosition(), 5, r);
            way += Math.sqrt(at.distSqr(last));
            last = at;
            gates.add(at);
        }
        Race race = new Race(spot, gates, (int) (20 * (10 + way / (roofs ? 4 : 3.4))));
        RACES.put(p, race);
        aim(p, race);
        say(p, ChatFormatting.GOLD, "race", GATES, race.ticks / 20);
        level.playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1, 1.5F);
    }

    private static void aim(ServerPlayer p, @Nullable Race race) {
        CityLife life = CityLogic.life(p);
        life.gate = race == null ? null : race.gates.get(race.next);
        life.gatesLeft = race == null ? 0 : GATES - race.next;
        CultivationLogic.get(p).markChanged();
    }

    /** Every tick, for whoever runs. */
    static void race(ServerPlayer p) {
        Race race = RACES.get(p);
        if (race == null) return;
        if (CultivationLogic.get(p).flying) {
            say(p, ChatFormatting.RED, "race_flight");
            endRace(p, race);
            return;
        }
        if (++race.time >= race.ticks) {
            endRace(p, race);
            return;
        }
        BlockPos gate = race.gates.get(race.next);
        double x = gate.getX() + 0.5, y = gate.getY() + 1.4, z = gate.getZ() + 0.5;
        if (race.time % 6 == 0) {
            for (int i = 0; i < 14; i++) {
                double a = i * Math.PI / 7;
                p.serverLevel().sendParticles(p, Qi.of(Qi.Look.MOTE, Qi.GOLD, 1.4F, 10), true, x + Math.cos(a) * 1.7, y + Math.sin(a) * 1.7, z, 1, 0, 0, 0, 0);
            }
            p.serverLevel().sendParticles(p, Qi.of(Qi.Look.BEAM, Qi.GOLD, 5, 14), true, x, gate.getY(), z, 1, 0, 0, 0, 0);
        }
        if (race.time % 20 == 0) p.displayClientMessage(Component.translatable("message.endlessheavens.race_time", race.next, GATES, (race.ticks - race.time) / 20).withStyle(ChatFormatting.GOLD), true);
        if (p.position().distanceToSqr(x, y - 1, z) > 3.2 * 3.2) return;
        Qi.burst(p.serverLevel(), x, y, z, Qi.GOLD, 24, 0.2);
        p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1, 0.8F + 0.12F * race.next);
        if (++race.next >= GATES) endRace(p, race);
        else aim(p, race);
    }

    private static void endRace(ServerPlayer p, Race race) {
        RACES.remove(p);
        aim(p, null);
        say(p, ChatFormatting.GOLD, "race_over", race.next, GATES);
        p.sendSystemMessage(prize(p, race.spot, (float) race.next / GATES));
    }

    // --- Cakes ---

    static void options(ServerPlayer p, Citizen c, Spot here, Page page) {
        Sharing s = SHARING.get(p);
        if (s == null || s.day != CityLogic.day(p) || !CityLife.key(s.spot).equals(CityLife.key(here)) || s.people.contains(c.getUUID()) || p.getInventory().countItem(ModItems.MOONCAKE.get()) == 0) return;
        page.option(Component.translatable("dialogue.endlessheavens.option.share_cake"), true, new ItemStack(ModItems.MOONCAKE.get()), q -> {
            if (SHARING.get(q) != s || !s.people.add(c.getUUID())) return null;
            dev.endlessheavens.craft.Cost.take(q, ModItems.MOONCAKE.get(), 1);
            Component thanks = Component.translatable("festival.endlessheavens.moon.thanks." + q.getRandom().nextInt(6));
            if (s.people.size() < CAKES) return new Page(Component.empty().append(thanks).append("\n\n").append(Component.translatable("festival.endlessheavens.moon.more", CAKES - s.people.size()))).leave();
            SHARING.remove(q);
            return new Page(Component.empty().append(thanks).append("\n\n").append(prize(q, s.spot, 1))).leave();
        });
    }

    /** The player fell. */
    static void stop(ServerPlayer p) {
        Contest c = CONTESTS.remove(p);
        if (c != null && c.foe != null && p.serverLevel().getEntity(c.foe) instanceof RogueCultivator r) r.discard();
        if (RACES.remove(p) != null) aim(p, null);
    }

    /** For tests and scripts: joins right away. */
    @Nullable
    public static Page join(ServerPlayer p, Festival f, Spot here) { return begin(p, f, here); }
    /** For tests and scripts. */
    @Nullable
    public static UUID opponent(ServerPlayer p) { return CONTESTS.containsKey(p) ? CONTESTS.get(p).foe : null; }
}
