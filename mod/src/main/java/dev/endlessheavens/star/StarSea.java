package dev.endlessheavens.star;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Flight;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.world.SpiritWorld;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/** The third world: stars like islands in the dark, each with its own weight, sky and people. Ships sail between them. */
public final class StarSea {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, EndlessHeavens.id("star_sea"));
    /** What a Cultivation remembers about it. */
    public static final String ARRIVED = "star_sea", DOCK_SEEN = "star_dock", ALL_KINDS = "star_kinds";
    /** Weight between the stars, and how much more Qi flying costs there for anybody below a Saint. */
    private static final float VOID_WEIGHT = 0.3F, VOID_DRAIN = 6;
    private static final int BOTTOM = 6, FEE = 12, HIGH_FEE = 60, SHOWN = 5;
    /** The deck of the template lies this high above its lowest block. */
    static final int DECK = 8;

    private StarSea() {}

    public static boolean is(Level level) { return level.dimension() == KEY; }
    /** Whether this is a world above the mortal one. */
    public static boolean isAbove(Level level) { return is(level) || SpiritWorld.is(level) || dev.endlessheavens.open.OpenHeaven.is(level); }

    public static StarMap map(ServerLevel stars) { return StarMap.of(stars.getChunkSource().randomState().getOrCreateNoise(StarMap.NOISE)); }

    /** The star somebody is on, or null out in the dark. */
    @Nullable
    public static StarMap.Star at(ServerLevel stars, Vec3 pos) {
        StarMap.Star s = map(stars).nearest(pos.x, pos.z);
        return s.distance(pos.x, pos.z) < s.radius() + 30 ? s : null;
    }

    // --- Being there ---

    public static void tick(ServerPlayer p, Cultivation c) {
        if (!is(p.level())) {
            if (p.tickCount % 10 == 0) weigh(p, 1);
            if (p.tickCount % 100 == 50 && SpiritWorld.is(p.level()) && c.realm().atLeast(Realm.DOMAIN_LORD) && c.discover(DOCK_SEEN)) showDock(p);
            return;
        }
        if (p.getY() < BOTTOM && p.isAlive() && !p.isSpectator() && !(p.isCreative() && p.getAbilities().flying)) caught(p, c);
        if (p.tickCount % 10 != 0) return;
        StarMap.Star s = at(p.serverLevel(), p.position());
        weigh(p, s == null ? VOID_WEIGHT : s.kind().weight);
        if (s == null || p.isPassenger() || p.isSpectator() || !c.discover(s.key())) return;
        CultivationLogic.title(p, s.title(), "star." + s.kind().id());
        if (s.kind().weight != 1) p.sendSystemMessage(Component.translatable("message.endlessheavens.star.weight", s.title(), s.kind().displayName(), Math.round(s.kind().weight * 100)).withStyle(ChatFormatting.GRAY));
        CultivationLogic.addInsight(p, c.discover("star_kind/" + s.kind().id()) ? 25 : 8);
        for (StarMap.Kind k : StarMap.Kind.values()) if (!c.hasDiscovered("star_kind/" + k.id())) return;
        c.discover(ALL_KINDS);
    }

    /** Things fall faster or slower, and heavy stars let nobody jump high, so there the step gets longer instead. */
    private static void weigh(ServerPlayer p, float weight) {
        weigh(p, Attributes.GRAVITY, weight - 1, Operation.ADD_MULTIPLIED_TOTAL);
        weigh(p, Attributes.FALL_DAMAGE_MULTIPLIER, weight - 1, Operation.ADD_MULTIPLIED_TOTAL);
        weigh(p, Attributes.STEP_HEIGHT, weight > 1.1F ? 0.5 : 0, Operation.ADD_VALUE);
    }

    private static void weigh(ServerPlayer p, Holder<Attribute> what, double amount, Operation how) {
        var a = p.getAttribute(what);
        var id = EndlessHeavens.id("star_weight");
        if (a == null) return;
        var old = a.getModifier(id);
        if (Math.abs(amount) < 0.001) {
            if (old != null) a.removeModifier(id);
        } else if (old == null || Math.abs(old.amount() - amount) > 0.001) a.addOrUpdateTransientModifier(new AttributeModifier(id, amount, how));
    }

    /** Heavy stars train the body. */
    public static float training(ServerPlayer p) {
        StarMap.Star s = is(p.level()) ? at(p.serverLevel(), p.position()) : null;
        return s == null ? 1 : Math.max(1, s.kind().weight);
    }

    /** How much more flying costs here. Only a Saint is at home between the stars. */
    public static float drain(ServerPlayer p) { return is(p.level()) && !Realm.of(p).atLeast(Realm.SAINT) && at(p.serverLevel(), p.position()) == null ? VOID_DRAIN : 1; }

    /** Whoever falls out of the sky is fished out by the people of the nearest dock. */
    private static void caught(ServerPlayer p, Cultivation c) {
        ServerLevel level = p.serverLevel();
        Flight.stop(p, false);
        BlockPos dock = map(level).nearest(p.getX(), p.getZ()).dock();
        p.stopRiding();
        p.teleportTo(level, dock.getX() + 0.5, dock.getY() + 0.2, dock.getZ() + 0.5, 180, 0);
        p.resetFallDistance();
        p.setDeltaMovement(Vec3.ZERO);
        if (p.tickCount > 200) c.setQi(0);
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false));
        p.sendSystemMessage(Component.translatable("message.endlessheavens.star.caught").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    // --- The dock of the Spirit World ---

    private static class Dock extends SavedData {
        @Nullable BlockPos pos;

        static Dock load(CompoundTag tag, HolderLookup.Provider provider) {
            Dock d = new Dock();
            d.pos = BlockPos.of(tag.getLong("dock"));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            if (pos != null) tag.putLong("dock", pos.asLong());
            return tag;
        }
    }

    /** The middle of the dock high above the arrival gate. It is built when it is needed, so that worlds from before the Star Sea have one, too. */
    public static BlockPos spiritDock(ServerLevel spirit) {
        Dock data = spirit.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Dock::new, Dock::load), "endlessheavens_star_dock");
        if (data.pos == null) {
            BlockPos gate = SpiritWorld.gate(spirit), at = gate.offset(0, 0, 52);
            int high = gate.getY() + 26;
            for (int x = -12; x <= 12; x += 6) for (int z = -18; z <= 18; z += 6) {
                spirit.getChunk(at.offset(x, 0, z));
                high = Math.max(high, spirit.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX() + x, at.getZ() + z) + 14);
            }
            data.pos = at.atY(Math.min(high, 236));
            place(spirit, data.pos, "star_dock_isle", 14);
            data.setDirty();
        }
        return data.pos;
    }

    /** Builds a template around the middle of its deck. */
    public static void place(net.minecraft.world.level.ServerLevelAccessor level, BlockPos middle, String name, int deck) {
        var template = level.getLevel().getStructureManager().getOrCreate(EndlessHeavens.id(name));
        BlockPos corner = middle.offset(-template.getSize().getX() / 2, -deck, -template.getSize().getZ() / 2);
        template.placeInWorld(level, corner, corner, new StructurePlaceSettings(), level.getRandom(), 2);
    }

    private static void showDock(ServerPlayer p) {
        BlockPos dock = spiritDock(p.serverLevel());
        p.sendSystemMessage(Component.translatable("message.endlessheavens.star.dock").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        SectLogic.track(p, dock, "place.endlessheavens.star_dock");
    }

    // --- Ships ---

    /** Where a ship lies, seen from the middle of a dock. */
    static Vec3 berth(BlockPos dock) { return new Vec3(dock.getX() + 11, dock.getY() - 0.4, dock.getZ() + 4); }

    public static boolean mayCommand(ServerPlayer p) { return p.isCreative() || Realm.of(p).atLeast(Realm.DOMAIN_LORD); }

    /** Somebody lays a hand on the wheel of a dock. */
    public static void helm(ServerPlayer p) { ask(p, false); }

    /** own: with a ship of one's own, which costs nothing and starts anywhere. */
    public static void ask(ServerPlayer p, boolean own) {
        Component name = Component.translatable(own ? "item.endlessheavens.star_ship" : "block.endlessheavens.star_helm");
        if (!isAbove(p.level())) {
            CultivationLogic.hint(p, "star.no_sea");
            return;
        }
        if (p.isPassenger() || CultivationLogic.get(p).inTribulation()) return;
        if (!mayCommand(p)) {
            Dialogue.open(p, null, name, Page.of("star.too_weak").leave());
            return;
        }
        boolean free = own || p.getInventory().hasAnyMatching(s -> s.is(ModItems.STAR_SHIP.get()));
        Vec3 start = own ? p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(5)).add(0, 0.4, 0) : null;
        ServerLevel level = p.serverLevel();
        if (dev.endlessheavens.open.OpenHeaven.is(level)) {
            Vec3 from = start != null ? start : berth(dev.endlessheavens.open.OpenHeaven.map(level).city(p.getX(), p.getZ()).dock());
            Dialogue.open(p, null, name, Page.of("star.heaven").option(Component.translatable("dialogue.endlessheavens.star.down", price(free ? 0 : FEE)), free || Purse.count(p) >= FEE, q -> {
                if (free || Purse.take(q, FEE)) StarShip.call(q, from, List.of(from.add(0, 4, 40), from.add(0, 60, 150)), null, true).beyond(KEY);
                return null;
            }).leave());
            return;
        }
        if (!is(level)) {
            Page page = Page.of(CultivationLogic.get(p).hasDiscovered(ARRIVED) ? "star.spirit_again" : "star.spirit");
            Dialogue.open(p, null, name, page.option(Component.translatable("dialogue.endlessheavens.star.set_sail", price(free ? 0 : FEE)), free || Purse.count(p) >= FEE, q -> {
                if (!free && !Purse.take(q, FEE)) return null;
                Vec3 from = start != null ? start : berth(spiritDock(q.serverLevel()));
                StarShip.call(q, from, List.of(from.add(0, 4, 40), from.add(0, 70, 150)), null, true);
                return null;
            }).leave());
            return;
        }
        StarMap map = map(level);
        StarMap.Star here = map.nearest(p.getX(), p.getZ());
        Cultivation c = CultivationLogic.get(p);
        Page page = Page.of("star.where", here.title());
        List<StarMap.Star> all = map.around(p.getX(), p.getZ(), 2);
        int shown = 0;
        for (StarMap.Star s : all) {
            if (s.equals(here) && !(own && at(level, p.position()) == null)) continue;
            if (++shown > SHOWN) break;
            double far = s.distance(p.getX(), p.getZ());
            int fee = free ? 0 : Mth.ceil(far / 256) * 3;
            Component line = Component.translatable(c.hasDiscovered(s.key()) ? "dialogue.endlessheavens.star.known" : "dialogue.endlessheavens.star.unknown", s.title(), s.kind().displayName(), Math.round(far / 10) * 10, direction(s.x() - p.getX(), s.z() - p.getZ()), price(fee));
            page.option(line, Purse.count(p) >= fee, q -> {
                if (fee > 0 && !Purse.take(q, fee)) return null;
                sail(q, start != null ? start : berth(here.dock()), s);
                return null;
            });
        }
        page.option(Component.translatable("dialogue.endlessheavens.star.home", price(free ? 0 : FEE)), free || Purse.count(p) >= FEE, q -> {
            if (!free && !Purse.take(q, FEE)) return null;
            Vec3 from = start != null ? start : berth(here.dock());
            StarShip.call(q, from, List.of(from.add(0, 4, 40), from.add(0, 70, 150)), null, true);
            return null;
        });
        if (c.realm().atLeast(Realm.SAINT) || p.isCreative()) page.option(Component.translatable("dialogue.endlessheavens.star.up", price(free ? 0 : HIGH_FEE)), free || Purse.count(p) >= HIGH_FEE, q -> {
            if (!free && !Purse.take(q, HIGH_FEE)) return null;
            Vec3 from = start != null ? start : berth(here.dock());
            StarShip.call(q, from, List.of(from.add(0, 4, 40), from.add(0, 90, 130)), null, true).beyond(dev.endlessheavens.open.OpenHeaven.KEY);
            return null;
        });
        Dialogue.open(p, null, name, page.leave());
    }

    private static Component price(int fee) { return fee == 0 ? Component.translatable("dialogue.endlessheavens.star.free") : Component.translatable("dialogue.endlessheavens.star.price", fee); }
    private static Component direction(double x, double z) { return Component.translatable("dialogue.endlessheavens.star.way." + Math.floorMod(Math.round(Math.toDegrees(Math.atan2(x, -z)) / 45), 8)); }

    public static StarShip sail(ServerPlayer p, Vec3 from, StarMap.Star to) { return StarShip.call(p, from, way(from, to), to, false); }

    /** Out over the edge, up above the highest mountains, across, and down again in front of the other dock. */
    private static List<Vec3> way(Vec3 from, StarMap.Star to) {
        Vec3 end = berth(to.dock());
        double far = Math.sqrt((end.x - from.x) * (end.x - from.x) + (end.z - from.z) * (end.z - from.z)), high = 214;
        Vec3 out = new Vec3(from.x, high, from.z + 170), before = new Vec3(end.x, high - 20, end.z + 230);
        if (far < 500) return List.of(from.add(0, 4, 40), out, before, end.add(0, 10, 70), end);
        return List.of(from.add(0, 4, 40), out, out.lerp(before, 0.5).add(0, 8, 0), before, end.add(0, 10, 70), end);
    }

    /** The ship has reached the border between the worlds. Everybody on it wakes up on another one, on the other side. */
    static void cross(StarShip ship, List<ServerPlayer> crew, @Nullable ResourceKey<Level> to) {
        if (crew.isEmpty()) return;
        ResourceKey<Level> goal = to != null ? to : is(crew.getFirst().level()) ? SpiritWorld.KEY : KEY;
        boolean up = goal == KEY, heaven = goal == dev.endlessheavens.open.OpenHeaven.KEY;
        ServerLevel there = crew.getFirst().server.getLevel(goal);
        if (there == null) return;
        BlockPos dock = heaven ? dev.endlessheavens.open.OpenHeaven.map(there).land(0, 0).dock() : up ? map(there).star(0, 0).dock() : spiritDock(there);
        Vec3 end = berth(dock), start = end.add(up ? 40 : 0, up ? 60 : 24, up ? 330 : 170);
        for (ServerPlayer p : crew) {
            p.stopRiding();
            Flight.stop(p, false);
            p.teleportTo(there, start.x, start.y + 1, start.z, 180, 8);
            p.setDeltaMovement(Vec3.ZERO);
            p.resetFallDistance();
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, true, false));
        }
        StarShip.wait(there, start, List.of(end.add(0, 12, 90), end), up ? map(there).star(0, 0) : null, crew);
        for (ServerPlayer p : crew) {
            there.playSound(null, BlockPos.containing(start), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.3F, 1.6F);
            Cultivation c = CultivationLogic.get(p);
            if (heaven) dev.endlessheavens.open.OpenHeaven.welcome(p);
            if (!up || !c.discover(ARRIVED)) continue;
            CultivationLogic.title(p, Component.translatable("place.endlessheavens.star_sea"), "ant_among_stars");
            for (int i = 0; i < 3; i++) p.sendSystemMessage(Component.translatable("message.endlessheavens.star.arrival." + i).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
            CultivationLogic.addInsight(p, 90);
        }
    }

    static void wake(ServerLevel level, Vec3 at) { Qi.send(level, Qi.of(Qi.Look.MOTE, 0xBFD8FF, 0.8F), at.x, at.y + 0.2, at.z, 2, 0.6, 0.2, 0.6, 0.02); }
}
