package dev.endlessheavens.open;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.HerbBlock;
import dev.endlessheavens.craft.Forged;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.seal.Unsealing;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** The fourth world. Every land in it obeys one law, and whoever wants to make a world of their own has to be given one. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class OpenHeaven {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, EndlessHeavens.id("open_heaven"));
    /** What a Cultivation remembers about it. */
    public static final String ARRIVED = "open_heaven", ALL_LAWS = "all_laws", CALLED = "heaven_called";
    private static final String ECHO = "LawEcho";
    /** The law of life takes this much of the body instead of an old herb. */
    private static final float BLOOD = 40;

    private OpenHeaven() {}

    public static boolean is(Level level) { return level.dimension() == KEY; }
    public static HeavenMap map(ServerLevel heaven) { return HeavenMap.of(heaven.getChunkSource().randomState().getOrCreateNoise(HeavenMap.NOISE)); }

    private static String key(int law) { return "law/" + HeavenMap.Kind.values()[law + 1].id(); }
    public static boolean knows(Cultivation c, int law) { return c.hasDiscovered(key(law)); }
    public static int laws(Cultivation c) {
        int n = 0;
        for (int i = 0; i < 4; i++) if (knows(c, i)) n++;
        return n;
    }

    // --- Being there ---

    public static void tick(ServerPlayer p, Cultivation c) {
        if (p.tickCount % 20 != 0 || p.isSpectator()) return;
        if (dev.endlessheavens.star.StarSea.is(p.level()) && c.realm().atLeast(Realm.SAINT) && c.discover(CALLED))
            p.sendSystemMessage(Component.translatable("message.endlessheavens.heaven.called").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        if (!is(p.level()) || p.isPassenger()) return;
        HeavenMap.Land l = map(p.serverLevel()).nearest(p.getX(), p.getZ());
        if (l.distance(p.getX(), p.getZ()) > l.radius() || !c.discover("heaven/" + l.kind().id())) return;
        CultivationLogic.title(p, l.kind().displayName(), "heaven." + l.kind().id());
        CultivationLogic.addInsight(p, 30);
        if (l.kind() != HeavenMap.Kind.CITY) p.sendSystemMessage(Component.translatable("message.endlessheavens.heaven.stone", l.kind().displayName()).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        if (l.kind() != HeavenMap.Kind.CITY && !knows(c, l.kind().ordinal() - 1)) SectLogic.track(p, l.centre(), "block.endlessheavens.law_stone");
    }

    /** Somebody has come up here for the first time. */
    public static void welcome(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        if (!c.discover(ARRIVED)) return;
        CultivationLogic.title(p, Component.translatable("place.endlessheavens.open_heaven"), "one_of_many");
        for (int i = 0; i < 3; i++) p.sendSystemMessage(Component.translatable("message.endlessheavens.heaven.arrival." + i).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        CultivationLogic.addInsight(p, 150);
        SectLogic.track(p, map(p.serverLevel()).land(0, 0).cradle(), "block.endlessheavens.world_cradle");
    }

    // --- Laws ---

    /** Somebody touches the stone in the middle of a land. */
    public static void stone(ServerPlayer p) {
        Component name = Component.translatable("block.endlessheavens.law_stone");
        if (!is(p.level())) {
            Dialogue.open(p, null, name, Page.of("law.silent").leave());
            return;
        }
        HeavenMap.Land l = map(p.serverLevel()).nearest(p.getX(), p.getZ());
        if (l.kind() == HeavenMap.Kind.CITY) return;
        int law = l.kind().ordinal() - 1;
        Cultivation c = CultivationLogic.get(p);
        String id = "law." + l.kind().id();
        if (knows(c, law)) {
            Dialogue.open(p, null, name, Page.of(id + ".known").leave());
            return;
        }
        if (!c.realm().atLeast(Realm.SAINT)) {
            Dialogue.open(p, null, name, Page.of("law.too_weak").leave());
            return;
        }
        Page page = Page.of(id);
        switch (law) {
            case WorldPart.LIFE -> {
                page.option(Component.translatable("dialogue.endlessheavens.law.life.herb"), oldest(p) != null, q -> {
                    ItemStack herb = oldest(q);
                    if (herb == null) return null;
                    herb.shrink(1);
                    return learn(q, law);
                });
                page.option(Component.translatable("dialogue.endlessheavens.law.life.blood", Math.round(BLOOD)), c.body() >= BLOOD, q -> {
                    Cultivation d = CultivationLogic.get(q);
                    if (d.body() < BLOOD) return null;
                    d.setBody(d.body() - BLOOD);
                    CultivationLogic.applyBonuses(q);
                    q.setHealth(Math.min(q.getHealth(), 2));
                    return learn(q, law);
                });
            }
            case WorldPart.CALM -> page.option("law.calm.begin", q -> {
                Unsealing.start(q, l.centre(), 5, name, x -> Dialogue.open(x, null, name, learn(x, law)));
                return null;
            });
            case WorldPart.FORCE -> page.option("law.force.begin", q -> {
                echo(q, l.centre());
                return null;
            });
            default -> {
                ItemStack held = p.getMainHandItem();
                boolean worthy = isDear(held);
                page.option(worthy ? Component.translatable("dialogue.endlessheavens.law.end.give", held.getHoverName()) : Component.translatable("dialogue.endlessheavens.law.end.nothing"), worthy, q -> Page.of("law.end.sure", q.getMainHandItem().getHoverName())
                        .option("law.end.yes", r -> {
                            if (!isDear(r.getMainHandItem())) return null;
                            r.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                            return learn(r, law);
                        }).leave());
            }
        }
        Dialogue.open(p, null, name, page.leave());
    }

    /** Only something that somebody has carried for long counts for the law of the end. */
    private static boolean isDear(ItemStack s) { return s.getItem() instanceof Forged && Forged.soul(s).grade() >= 2; }

    @javax.annotation.Nullable
    private static ItemStack oldest(ServerPlayer p) {
        for (ItemStack s : p.getInventory().items) if (HerbBlock.isHerb(s) && HerbBlock.age(s) == HerbBlock.OLDEST) return s;
        return null;
    }

    private static Page learn(ServerPlayer p, int law) {
        Cultivation c = CultivationLogic.get(p);
        HeavenMap.Kind kind = HeavenMap.Kind.values()[law + 1];
        if (c.discover(key(law))) {
            c.markChanged();
            CultivationLogic.addInsight(p, 80);
            CultivationLogic.title(p, kind.displayName(), "law_learned");
            ServerLevel level = p.serverLevel();
            Qi.burst(level, p.getX(), p.getY(), p.getZ(), kind.color, 80, 0.2);
            Qi.far(level, Qi.of(Qi.Look.BEAM, kind.color, 60, 80), p.getX(), p.getY(), p.getZ(), 1, 0, 0, 0, 0);
            level.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2F, 0.8F);
            if (laws(c) == 4) c.discover(ALL_LAWS);
        }
        return Page.of("law." + kind.id() + ".learned").leave();
    }

    /** The law of force only talks to those it cannot throw down. */
    public static RogueCultivator echo(ServerPlayer p, BlockPos stone) {
        ServerLevel level = p.serverLevel();
        for (RogueCultivator old : level.getEntitiesOfClass(RogueCultivator.class, new AABB(stone).inflate(60))) if (old.getPersistentData().contains(ECHO) && old.getPersistentData().getUUID(ECHO).equals(p.getUUID())) old.discard();
        RogueCultivator e = EndlessHeavens.ROGUE_CULTIVATOR.get().create(level);
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(stone), MobSpawnType.EVENT, null);
        e.makeLord(Realm.SAINT);
        e.play("", Component.translatable("entity.endlessheavens.law_echo"), p.getUUID(), false);
        e.getPersistentData().putUUID(ECHO, p.getUUID());
        BlockPos at = SectLogic.openSpot(level, stone, 6, level.random);
        e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        e.setHealth(e.getMaxHealth());
        e.setTarget(p);
        level.addFreshEntity(e);
        CultivationLogic.thunder(level, e.position());
        return e;
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof RogueCultivator e) || !e.getPersistentData().hasUUID(ECHO)) return;
        if (e.level().getPlayerByUUID(e.getPersistentData().getUUID(ECHO)) instanceof ServerPlayer p && p.isAlive()) Dialogue.open(p, null, Component.translatable("block.endlessheavens.law_stone"), learn(p, WorldPart.FORCE));
    }

    // --- The place where worlds are made ---

    public static void cradle(ServerPlayer p) {
        if (InnerWorld.is(p.level())) {
            InnerWorld.heart(p);
            return;
        }
        Component name = Component.translatable("block.endlessheavens.world_cradle");
        Cultivation c = CultivationLogic.get(p);
        Page page = !is(p.level()) ? Page.of("law.silent") : c.realm().atLeast(Realm.WORLD_CREATOR) ? Page.of("world.made") : !c.realm().atLeast(Realm.SAINT) ? Page.of("law.too_weak") : null;
        Dialogue.open(p, null, name, page != null ? page.leave() : cradlePage(p));
    }

    private static Page cradlePage(ServerPlayer p) {
        Cultivation c = CultivationLogic.get(p);
        boolean whole = c.hasWorldParts();
        Page page = Page.of(whole ? "world.ready" : "world.cradle", Component.keybind("key.endlessheavens.breakthrough"));
        for (WorldPart part : WorldPart.values()) {
            int now = c.worldPart(part);
            page.option(Component.translatable("dialogue.endlessheavens.world.part", part.displayName(), now < 0 ? Component.translatable("dialogue.endlessheavens.world.open") : part.choice(now)), true, q -> partPage(q, part));
        }
        return page.leave();
    }

    private static Page partPage(ServerPlayer p, WorldPart part) {
        Cultivation c = CultivationLogic.get(p);
        boolean paid = c.worldPart(part) >= 0; // whoever has given once may still think it over
        Page page = part == WorldPart.LAW ? Page.of("world.law") : paid ? Page.of("world." + part.id() + ".again") : Page.of("world." + part.id(), WorldPart.list(p, part.price()));
        for (int i = 0; i < 4; i++) {
            int choice = i;
            boolean may = part == WorldPart.LAW ? knows(c, i) : paid || WorldPart.canPay(p, part.price());
            page.option(Component.translatable("dialogue.endlessheavens.world.choice", part.choice(i), part.effect(i)), may, q -> {
                if (!choose(q, part, choice)) return null;
                return cradlePage(q);
            });
        }
        return page.option("option.back", OpenHeaven::cradlePage);
    }

    static boolean choose(ServerPlayer p, WorldPart part, int choice) {
        Cultivation c = CultivationLogic.get(p);
        if (c.realm().atLeast(Realm.WORLD_CREATOR) || c.inTribulation()) return false;
        if (part == WorldPart.LAW ? !knows(c, choice) : c.worldPart(part) < 0 && !WorldPart.pay(p, part.price())) return false;
        c.worldPart(part, choice);
        ServerLevel level = p.serverLevel();
        level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.2F, 0.6F + 0.2F * part.ordinal());
        Qi.send(level, Qi.of(Qi.Look.GATHER, part.color(), 1.4F), p.getX(), p.getY() + 1.4, p.getZ(), 30, 1.5, 1, 1.5, 0.6);
        return true;
    }
}
