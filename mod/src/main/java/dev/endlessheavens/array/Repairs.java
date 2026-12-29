package dev.endlessheavens.array;

import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Minigame;
import dev.endlessheavens.craft.Workshop;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.map.Waypoint;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.world.Settlement;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Broken teleportation arrays: mended by somebody who knows the craft, or by a master who waits at an array that works. */
public final class Repairs {
    /** Marks the masters among the people who only stand somewhere for a while. */
    public static final String MASTER = "endlessheavens.array_master";
    private static final int STONES = 12;

    private Repairs() {}

    /** The rank in the craft of arrays that it takes, what else goes into it, and what a master asks for. */
    public static int rank(boolean city) { return city ? 2 : 1; }
    private static int shards(boolean city) { return city ? 3 : 1; }
    private static int fee(ServerLevel where, boolean city) { return (city ? 110 : 45) * (Settlement.sphere(where) == Settlement.SKY ? 4 : 1); }

    /** What somebody sees who steps on a broken one. */
    public static void show(ServerPlayer p, ArrayEntity at) {
        Settlement town = Settlement.at(p.serverLevel(), at.getBlockPos());
        boolean city = town != null && town.kind().equals("city");
        int rank = CultivationLogic.get(p).artisan.skill(Craft.ARRAYS).rank, shards = shards(city);
        boolean able = rank >= rank(city), has = p.getInventory().countItem(ModItems.VOID_SHARD.get()) >= shards && Purse.count(p) >= STONES;
        Page page = Page.of("array_broken", at.placeName(), Craft.ARRAYS.rankName(rank(city)), Craft.ARRAYS.rankName(rank));
        page.option(Component.translatable("dialogue.endlessheavens.array_broken.mend", shards, STONES), p.isCreative() || able && has, new ItemStack(ModItems.VOID_SHARD.get(), shards), q -> {
            if (Portals.isNear(q, at)) begin(q, at, city);
            return null;
        });
        page.option(Component.translatable("dialogue.endlessheavens.array_broken.master"), true, q -> {
            Portals.Place there = master(q, at.getBlockPos());
            if (there == null) return Page.of("array_broken.nobody").leave();
            Waypoint.set(q, there.dimension(), there.pos(), "waypoint.endlessheavens.master", 12);
            return Page.of("array_broken.way", name(q, there), Math.round(Math.sqrt(there.pos().distSqr(q.blockPosition())))).leave();
        });
        Dialogue.open(p, null, at.kind().displayName(), page.leave());
    }

    static Component name(ServerPlayer p, Portals.Place q) { return Component.Serializer.fromJson(q.name(), p.registryAccess()); }

    /** The nearest array where a master will be: one that works, of a town or a city. */
    @Nullable
    private static Portals.Place master(ServerPlayer p, BlockPos pos) {
        return Portals.connected(p.serverLevel(), pos).stream().filter(q -> hasMaster(q.kind()) && !Portals.isBroken(p.server, q))
                .min(java.util.Comparator.comparingDouble(q -> q.pos().distSqr(pos))).orElse(null);
    }

    private static boolean hasMaster(String kind) { return kind.equals("town") || kind.equals("city") || kind.equals("capital"); }

    private static void begin(ServerPlayer p, ArrayEntity at, boolean city) {
        int shards = shards(city);
        if (!p.isCreative()) {
            if (p.getInventory().countItem(ModItems.VOID_SHARD.get()) < shards || !Purse.take(p, STONES)) return;
            p.getInventory().clearOrCountMatchingItems(s -> s.is(ModItems.VOID_SHARD.get()), shards, p.inventoryMenu.getCraftSlots());
        }
        Minigame.start(p, city ? 3 : 2, Component.translatable("minigame.endlessheavens.mend"), (q, score) -> {
            if (at.isRemoved() || q.level() != at.getLevel()) return;
            if (score < 45) {
                CultivationLogic.hint(q, "array_mend_failed");
                Workshop.learn(q, Craft.ARRAYS, 4);
                return;
            }
            mended(q, q.serverLevel(), at.getBlockPos());
            Workshop.learn(q, Craft.ARRAYS, city ? 40 : 22);
            CityLogic.addRepute(q, CityLogic.here(q), city ? 30 : 20);
        });
    }

    private static void mended(ServerPlayer p, ServerLevel level, BlockPos pos) {
        Portals.mend(p.server, level.dimension(), pos);
        Settlement town = Settlement.at(p.serverLevel(), pos);
        if (level == p.level()) {
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1, 0.9F);
            Qi.far(level, Qi.of(Qi.Look.BEAM, ArrayKind.TELEPORT.color, 14, 40), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1, 0, 0, 0, 0);
        }
        p.sendSystemMessage(Component.translatable("message.endlessheavens.array_mended", town == null ? Component.empty() : town.name()).withStyle(ChatFormatting.AQUA));
    }

    // --- The master ---

    /** Every few seconds at an array that works: somebody looks after it while there are people around. */
    static void tend(ServerLevel level, ArrayEntity at) {
        BlockPos pos = at.getBlockPos();
        if (level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 40, false) == null || !level.getEntitiesOfClass(Citizen.class, new net.minecraft.world.phys.AABB(pos).inflate(24), c -> c.getTags().contains(MASTER)).isEmpty()) return;
        Settlement town = Settlement.at(level, pos);
        if (town == null || !hasMaster(town.kind()) || Settlement.sphere(level) >= Settlement.STARS) return;
        Citizen.actor(level, "family_scribe", Component.translatable("role.endlessheavens.array_master"), SectLogic.openSpot(level, pos, 5, level.random), Citizen.Errand.KEEPER, null).addTag(MASTER);
    }

    public static Page talk(ServerPlayer p, Citizen master) {
        List<Portals.Place> broken = Portals.brokenAround(p, master.blockPosition());
        Page page = Page.of(broken.isEmpty() ? "array_master.idle" : "array_master");
        for (Portals.Place q : broken.subList(0, Math.min(3, broken.size()))) {
            boolean city = q.kind().equals("city");
            int fee = fee(p.serverLevel(), city);
            Component name = name(p, q);
            page.option(Component.translatable("dialogue.endlessheavens.array_master.order", name, fee), p.isCreative() || Purse.count(p) >= fee, r -> {
                ServerLevel there = r.server.getLevel(q.dimension());
                if (there == null || !Portals.isBroken(r.server, q) || !r.isCreative() && !Purse.take(r, fee)) return null;
                Portals.mend(r.server, q.dimension(), q.pos());
                return Page.of("array_master.done", name).leave();
            });
        }
        page.option("array_master.ask", q -> Page.of("array_master.ranks").option("array_master.ask_own", r -> Page.of("array_master.own").leave()).leave());
        return page.leave();
    }
}
