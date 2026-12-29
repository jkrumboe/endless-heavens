package dev.endlessheavens.wild;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.city.News;
import dev.endlessheavens.clan.Clan;
import dev.endlessheavens.clan.ClanLogic;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.QiDensity;
import dev.endlessheavens.cultivation.QiDensity.Vein;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.SpiritBeast;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.road.Traveller;
import dev.endlessheavens.road.Travellers;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.Sect;
import dev.endlessheavens.story.StoryLogic;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.SpiritWorld;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Strong spirit veins belong to somebody: a sect, a family, a beast, or whoever is able to hold them. Weak ones stay free for all. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Veins extends SavedData {
    public static final int MOST = 3;
    /** So close to the middle nobody sits without being asked who they are. */
    private static final int GUARDED = 26, STORED = 5, FORGOTTEN = 30;

    public enum Owner { NOBODY, BEAST, SECT, CLAN, PLAYER }

    /** What is known about one vein. */
    public static final class Claim {
        final String world;
        final int x, z;
        public final int grade;
        public Owner owner;
        /** Number of the sect or the family. */
        public int which;
        @Nullable public UUID player;
        String playerName = "";
        public BlockPos stone;
        /** Days: when the stones were last fetched, when the owner was last seen, when the next challenger comes, and since when one is waiting (or -1). */
        long fetched, seen, challenge, waiting = -1;

        Claim(String world, int x, int z, int grade, BlockPos stone) {
            this.world = world;
            this.x = x;
            this.z = z;
            this.grade = grade;
            this.stone = stone;
        }
        public Sect sect() { return Sect.values()[Mth.clamp(which, 0, Sect.values().length - 1)]; }
        public Clan clan() { return Clan.values()[Mth.clamp(which, 0, Clan.values().length - 1)]; }
        public boolean isOf(ServerPlayer p) { return owner == Owner.PLAYER && p.getUUID().equals(player); }
        /** What one day here costs. */
        public int price() { return 4 * grade; }
        public boolean isWaiting() { return waiting >= 0; }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("world", world);
            tag.putInt("x", x);
            tag.putInt("z", z);
            tag.putInt("grade", grade);
            tag.putLong("stone", stone.asLong());
            tag.putInt("owner", owner.ordinal());
            tag.putInt("which", which);
            if (player != null) tag.putUUID("player", player);
            tag.putString("name", playerName);
            tag.putLong("fetched", fetched);
            tag.putLong("seen", seen);
            tag.putLong("challenge", challenge);
            tag.putLong("waiting", waiting);
            return tag;
        }
        static Claim load(CompoundTag tag) {
            Claim c = new Claim(tag.getString("world"), tag.getInt("x"), tag.getInt("z"), tag.getInt("grade"), BlockPos.of(tag.getLong("stone")));
            c.owner = Owner.values()[Mth.clamp(tag.getInt("owner"), 0, Owner.values().length - 1)];
            c.which = tag.getInt("which");
            if (tag.hasUUID("player")) c.player = tag.getUUID("player");
            c.playerName = tag.getString("name");
            c.fetched = tag.getLong("fetched");
            c.seen = tag.getLong("seen");
            c.challenge = tag.getLong("challenge");
            c.waiting = tag.getLong("waiting");
            return c;
        }
    }

    private final Map<String, Claim> all = new HashMap<>();
    /** Not saved: who has paid today, who has lost today, whose keeper has been sent away, and where no stone can stand. All with the day. */
    private static final Map<String, Long> PAID = new HashMap<>(), LOST = new HashMap<>(), NO_PLACE = new HashMap<>();
    /** How many seconds somebody has been sitting where they should not. */
    private static final Map<UUID, Integer> PATIENCE = new HashMap<>();

    public static Veins of(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Veins::new, Veins::load), "endlessheavens_veins"); }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        all.values().forEach(c -> list.add(c.save()));
        tag.put("all", list);
        return tag;
    }
    private static Veins load(CompoundTag tag, HolderLookup.Provider provider) {
        Veins v = new Veins();
        for (Tag t : tag.getList("all", Tag.TAG_COMPOUND)) if (t instanceof CompoundTag one) {
            Claim c = Claim.load(one);
            v.all.put(key(c.world, c.x, c.z), c);
        }
        return v;
    }

    private static String key(String world, int x, int z) { return world + "/" + x + "/" + z; }
    private static String key(ServerPlayer p, Claim c) { return p.getUUID() + "/" + key(c.world, c.x, c.z); }
    private static String world(ServerLevel level) { return level.dimension().location().toString(); }
    private static long day(ServerPlayer p) { return CityLogic.day(p); }
    private static boolean today(Map<String, Long> map, ServerPlayer p, Claim c) { return map.getOrDefault(key(p, c), -1L) == day(p); }
    private static void say(ServerPlayer p, ChatFormatting color, String key, Object... args) { p.sendSystemMessage(Component.translatable("message.endlessheavens." + key, args).withStyle(color)); }

    /** The strong vein whose ground this is, if anybody has been here before. */
    @Nullable
    public static Claim near(ServerLevel level, BlockPos pos, int radius) {
        Vein v = QiDensity.nearestVein(level, pos);
        if (v == null || v.grade() < 2 || Mth.square((double) v.x() - pos.getX()) + Mth.square((double) v.z() - pos.getZ()) > radius * radius) return null;
        return of(level.getServer()).all.get(key(world(level), v.x(), v.z()));
    }
    public static long owned(ServerPlayer p) { return of(p.server).all.values().stream().filter(c -> c.isOf(p)).count(); }

    /** Whoever holds a vein gets more out of it. */
    public static float homeQi(ServerPlayer p) {
        if (!Config.VEIN_OWNERS.get()) return 0;
        Claim c = near(p.serverLevel(), p.blockPosition(), QiDensity.VEIN_RADIUS);
        return c != null && c.isOf(p) ? 0.2F + 0.1F * c.grade : 0;
    }

    // --- The stone ---

    /** Comes out of the ground when somebody finds the vein. Only where nobody has built anything. */
    @Nullable
    public static Claim raise(ServerLevel level, Vein v) {
        String key = key(world(level), v.x(), v.z());
        Veins veins = of(level.getServer());
        if (veins.all.containsKey(key)) return veins.all.get(key);
        BlockPos at = null;
        for (int i = 0; i < 24 && at == null; i++) {
            BlockPos q = new BlockPos(v.x() + (i == 0 ? 0 : level.random.nextInt(17) - 8), 0, v.z() + (i == 0 ? 0 : level.random.nextInt(17) - 8));
            if (!level.isLoaded(q)) continue;
            q = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q);
            if (isGood(level, q)) at = q;
        }
        if (at == null) return null;
        Claim c = new Claim(world(level), v.x(), v.z(), v.grade(), at);
        birth(level, c);
        veins.all.put(key, c);
        veins.setDirty();
        level.setBlockAndUpdate(at, ModBlocks.VEIN_STONE.get().defaultBlockState().setValue(VeinStone.OWNED, c.owner != Owner.NOBODY));
        level.playSound(null, at, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2, 0.6F);
        return c;
    }

    private static boolean isGood(ServerLevel level, BlockPos at) {
        BlockState ground = level.getBlockState(at.below());
        if (at.getY() < level.getMinBuildHeight() + 5 || !level.getFluidState(at).isEmpty() || !level.getFluidState(at.below()).isEmpty() || !level.getBlockState(at).canBeReplaced() || !level.getBlockState(at.above()).canBeReplaced()) return false;
        if (!(ground.is(BlockTags.DIRT) || ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(BlockTags.SAND) || ground.is(Blocks.GRAVEL) || ground.is(BlockTags.SNOW)) || Settlement.at(level, at) != null) return false;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-5, -2, -5), at.offset(5, 4, 5))) { // somebody lives here
            BlockState s = level.getBlockState(q);
            if (s.hasBlockEntity() || s.is(BlockTags.PLANKS) || s.is(BlockTags.DOORS) || s.is(BlockTags.STAIRS) || s.is(BlockTags.SLABS) || s.is(BlockTags.WALLS) || s.is(Blocks.FARMLAND) || s.is(Blocks.COBBLESTONE)) return false;
        }
        return true;
    }

    /** Who has been sitting here since before the player was born. Always the same in the same world. */
    static void birth(ServerLevel level, Claim c) {
        long h = level.getSeed() ^ c.x * 6364136223846793005L ^ c.z * 1181783497276652981L;
        h = (h ^ h >>> 33) * 0xff51afd7ed558ccdL;
        h ^= h >>> 29;
        int dice = (int) Math.floorMod(h, 100L), more = c.grade == 3 ? 25 : 0;
        c.owner = dice < 40 - more ? Owner.NOBODY : dice < 60 - more / 2 ? Owner.BEAST : dice < 80 ? Owner.SECT : Owner.CLAN;
        boolean above = SpiritWorld.is(level);
        if (dev.endlessheavens.world.Settlement.sphere(level) >= dev.endlessheavens.world.Settlement.STARS && c.owner != Owner.NOBODY) c.owner = Owner.BEAST; // no sect has come this far
        if (c.owner == Owner.SECT) c.which = above ? Sect.NINE_HEAVENS.ordinal() : (int) Math.floorMod(h >>> 8, 5L);
        if (c.owner == Owner.CLAN) c.which = (int) Math.floorMod(h >>> 8, (long) Clan.values().length);
    }

    public static Component ownerName(Claim c) {
        return switch (c.owner) {
            case NOBODY -> Component.translatable("vein.endlessheavens.nobody");
            case BEAST -> Component.translatable("vein.endlessheavens.beast");
            case SECT -> c.sect().displayName();
            case CLAN -> c.clan().displayName();
            case PLAYER -> Component.literal(c.playerName);
        };
    }

    private static void show(MinecraftServer server, Claim c) {
        of(server).setDirty();
        for (ServerLevel level : server.getAllLevels()) if (world(level).equals(c.world) && level.isLoaded(c.stone)) {
            BlockState state = level.getBlockState(c.stone);
            if (state.is(ModBlocks.VEIN_STONE.get())) level.setBlockAndUpdate(c.stone, state.setValue(VeinStone.OWNED, c.owner != Owner.NOBODY));
        }
    }

    // --- At the stone ---

    /** Whether nobody has to object. */
    public static boolean mayUse(ServerPlayer p, Claim c) {
        return switch (c.owner) {
            case NOBODY, BEAST, PLAYER -> true; // the beast has its own way of objecting, and players can settle it among themselves
            case SECT -> CultivationLogic.get(p).standing.sect == c.sect() || today(PAID, p, c);
            case CLAN -> ClanLogic.bond(p, c.clan()).tier() >= 3 || today(PAID, p, c);
        };
    }

    public static void open(ServerPlayer p, BlockPos pos) {
        Claim c = near(p.serverLevel(), pos, 24);
        if (c == null || !c.stone.equals(pos)) {
            CultivationLogic.hint(p, "vein_silent");
            return;
        }
        Dialogue.open(p, null, ModBlocks.VEIN_STONE.get().getName(), page(p, c));
    }

    public static Page page(ServerPlayer p, Claim c) {
        Component grade = Component.translatable("vein.endlessheavens.grade." + c.grade);
        if (c.owner == Owner.PLAYER && day(p) - c.seen > FORGOTTEN) c.owner = Owner.NOBODY;
        if (c.isOf(p)) {
            int stones = stones(p, c);
            Page page = Page.of(c.isWaiting() ? "vein.own_challenged" : "vein.own", grade, stones);
            if (stones > 0) page.option(Component.translatable("dialogue.endlessheavens.option.vein_collect", stones), true, new ItemStack(ModItems.SPIRIT_STONE.get()), q -> {
                collect(q, c);
                return page(q, c);
            });
            return page.option("option.vein_give_up", q -> Page.of("vein.give_up").option("option.vein_give_up_yes", x -> {
                if (c.isOf(x)) free(x.server, c);
                return null;
            }).option("option.back", x -> page(x, c))).leave();
        }
        boolean room = owned(p) < MOST;
        return switch (c.owner) {
            case NOBODY -> {
                boolean strong = Realm.of(p) != Realm.BODY_TEMPERING;
                Page page = Page.of(!strong ? "vein.free_weak" : room ? "vein.free" : "vein.free_enough", grade, MOST);
                yield (strong && room ? page.option("option.vein_claim", q -> {
                    if (c.owner != Owner.NOBODY || owned(q) >= MOST) return null;
                    claim(q, c);
                    return page(q, c);
                }) : page).leave();
            }
            case BEAST -> Page.of("vein.beast", grade).leave();
            case PLAYER -> Page.of("vein.player", grade, ownerName(c)).leave();
            case SECT, CLAN -> Page.of(mayUse(p, c) ? "vein.welcome" : "vein.held", grade, ownerName(c)).option(Component.translatable("dialogue.endlessheavens.option.vein_pay", c.price()), !mayUse(p, c) && Purse.count(p) >= c.price(), q -> pay(q, c)).leave();
        };
    }

    public static void claim(ServerPlayer p, Claim c) {
        long today = day(p);
        c.owner = Owner.PLAYER;
        c.player = p.getUUID();
        c.playerName = p.getGameProfile().getName();
        c.fetched = c.seen = today;
        c.challenge = today + 3 + p.getRandom().nextInt(4);
        c.waiting = -1;
        show(p.server, c);
        CultivationLogic.get(p).discover("vein");
        CultivationLogic.get(p).saga.addRenown(2 * c.grade);
        CultivationLogic.get(p).markChanged();
        News.add(p.server, "vein_taken", p.getDisplayName(), Component.translatable("vein.endlessheavens.grade." + c.grade));
        say(p, ChatFormatting.GOLD, "vein_yours");
        ServerLevel level = p.serverLevel();
        Qi.send(level, Qi.of(Qi.Look.BEAM, Qi.GOLD, 26, 80), c.stone.getX() + 0.5, c.stone.getY(), c.stone.getZ() + 0.5, 1, 0, 0, 0, 0);
        level.playSound(null, c.stone, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.5F, 0.8F);
    }

    /** The vein has no owner anymore. */
    static void free(MinecraftServer server, Claim c) {
        c.owner = Owner.NOBODY;
        c.player = null;
        c.waiting = -1;
        show(server, c);
    }

    private static int stones(ServerPlayer p, Claim c) { return (int) Mth.clamp(day(p) - c.fetched, 0, STORED) * 3 * c.grade; }
    public static void collect(ServerPlayer p, Claim c) {
        int n = stones(p, c);
        if (n <= 0 || !c.isOf(p)) return;
        c.fetched = day(p);
        of(p.server).setDirty();
        Purse.give(p, n);
    }

    @Nullable
    private static Page pay(ServerPlayer p, Claim c) {
        if (mayUse(p, c) || Purse.count(p) < c.price()) return null;
        Purse.take(p, c.price());
        PAID.put(key(p, c), day(p));
        PATIENCE.remove(p.getUUID());
        return Page.of("vein.paid", ownerName(c)).leave();
    }

    // --- Those who watch over it ---

    private static List<Traveller> keepers(ServerLevel level, Claim c) { return level.getEntitiesOfClass(Traveller.class, new AABB(c.stone).inflate(48), t -> t.isAlive() && c.stone.equals(t.post)); }

    /** Whoever stands here, for the owner or against the owner. */
    private static Traveller keeper(ServerLevel level, Claim c, Component name, String look, Realm realm) {
        BlockPos at = Wilds.near(level, c.stone, 4);
        if (at == null) at = c.stone.above();
        Traveller t = EndlessHeavens.TRAVELLER.get().create(level);
        t.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        t.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        t.setRealm(realm);
        t.set(Traveller.Kind.KEEPER, Traveller.Temper.FRIENDLY, look, name);
        t.post = c.stone;
        t.hold(EquipmentSlot.MAINHAND, new ItemStack(ModItems.IRON_JIAN.get()));
        level.addFreshEntity(t);
        return t;
    }

    /** Puts everybody in their place when a player comes near. */
    public static void people(ServerPlayer p, Claim c) {
        ServerLevel level = p.serverLevel();
        if (!level.isPositionEntityTicking(c.stone)) return;
        Realm realm = Realm.byIndex(Math.min(Realm.DOMAIN_LORD.ordinal(), Realm.inTheWild(level, c.stone).ordinal() + (c.grade == 3 ? 1 : 0)));
        if (c.owner == Owner.BEAST) {
            if (level.getEntitiesOfClass(SpiritBeast.class, new AABB(c.stone).inflate(64), b -> c.stone.equals(b.home())).isEmpty()) {
                BlockPos at = Wilds.near(level, c.stone, 5);
                SpiritBeast b = Wilds.create(level, Wilds.guardian(level, c.stone), realm, at == null ? c.stone.above() : at);
                b.setHome(c.stone);
                b.addTag(StoryLogic.TAG);
                level.addFreshEntity(b);
            }
            return;
        }
        if (c.owner == Owner.PLAYER && c.isWaiting() && c.isOf(p)) {
            if (keepers(level, c).isEmpty() && !StoryLogic.isBusy(p) && !Travellers.isInDuel(p)) {
                Traveller t = keeper(level, c, Component.translatable("role.endlessheavens.vein_challenger"), "challenger", Realm.byIndex(Math.min(Realm.of(p).ordinal(), realm.ordinal())));
                say(p, ChatFormatting.RED, "vein_challenger_here", t.getDisplayName());
            }
            return;
        }
        if ((c.owner == Owner.SECT || c.owner == Owner.CLAN) && keepers(level, c).isEmpty() && !Travellers.isInDuel(p))
            keeper(level, c, Component.translatable("role.endlessheavens.vein_keeper", ownerName(c)), c.owner == Owner.SECT ? "disciple_2" : "family_clan_woman", realm);
    }

    @Nullable
    private static Claim claimOf(Traveller t) {
        Claim c = t.post == null ? null : near((ServerLevel) t.level(), t.post, 24);
        return c != null && c.stone.equals(t.post) ? c : null;
    }

    /** What a keeper has to say. */
    public static Page talk(ServerPlayer p, Traveller t) {
        Claim c = claimOf(t);
        if (c == null) return Page.of("vein.nothing").leave();
        if (c.owner == Owner.PLAYER) return c.isOf(p) && c.isWaiting() ? Page.of("vein.challenger").option("option.vein_defend", q -> Travellers.duel(q, t, 0, (x, won) -> defended(x, c, won)))
                .option("option.vein_yield", q -> {
                    lose(q, c);
                    t.discard();
                    return null;
                }).option("option.vein_not_yet", q -> null) : Page.of("vein.nothing").leave();
        Page page = Page.of(mayUse(p, c) ? "vein.keeper_welcome" : "vein.keeper", ownerName(c), c.price());
        if (!mayUse(p, c)) page.option(Component.translatable("dialogue.endlessheavens.option.vein_pay", c.price()), Purse.count(p) >= c.price(), q -> pay(q, c));
        boolean mine = c.owner == Owner.SECT && CultivationLogic.get(p).standing.sect == c.sect();
        if (!mine && Realm.of(p) != Realm.BODY_TEMPERING) page.option(Component.translatable("dialogue.endlessheavens.option.vein_challenge"), !today(LOST, p, c) && owned(p) < MOST, q -> Page.of("vein.challenge", ownerName(c)).option("option.vein_challenge_yes", x -> challenge(x, t, c)).option("option.back", x -> talk(x, t)));
        return page.leave();
    }

    /** Whoever wins has the vein. Its old owner will not forget it. */
    @Nullable
    public static Page challenge(ServerPlayer p, Traveller t, Claim c) {
        if (c.owner != Owner.SECT && c.owner != Owner.CLAN || !t.isAlive()) return null;
        return Travellers.duel(p, t, 0, (q, won) -> {
            if (c.owner != Owner.SECT && c.owner != Owner.CLAN) return Page.of("vein.nothing").leave();
            PATIENCE.remove(q.getUUID());
            if (!won || owned(q) >= MOST) {
                LOST.put(key(q, c), day(q));
                return Page.of("vein.keeper_won", ownerName(c)).leave();
            }
            Page page = Page.of("vein.keeper_lost", ownerName(c)).leave();
            if (c.owner == Owner.SECT) CultivationLogic.get(q).standing.addReputation(c.sect(), -8);
            else ClanLogic.addFace(q, c.clan(), -10);
            claim(q, c);
            return page;
        });
    }

    private static Page defended(ServerPlayer p, Claim c, boolean won) {
        if (!c.isOf(p)) return Page.of("vein.nothing").leave();
        if (!won) {
            lose(p, c);
            return Page.of("vein.challenger_won").leave();
        }
        c.waiting = -1;
        c.challenge = day(p) + 5 + p.getRandom().nextInt(5);
        of(p.server).setDirty();
        CultivationLogic.get(p).saga.addRenown(2);
        CultivationLogic.get(p).markChanged();
        News.add(p.server, "vein_defended", p.getDisplayName());
        return Page.of("vein.challenger_lost").leave();
    }

    private static void lose(ServerPlayer p, Claim c) {
        free(p.server, c);
        News.add(p.server, "vein_lost", p.getDisplayName());
        say(p, ChatFormatting.RED, "vein_lost");
    }

    // --- Time ---

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 15 || !Config.VEIN_OWNERS.get() || !p.isAlive() || p.isSpectator()) return;
        if (p.tickCount % 200 == 15) properties(p);
        ServerLevel level = p.serverLevel();
        if (!level.dimensionType().hasSkyLight() || dev.endlessheavens.rift.Rift.is(level) || dev.endlessheavens.hidden.HiddenRealms.is(level)) return;
        if (p.tickCount % 60 == 15 && level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) {
            Vein v = QiDensity.nearestVein(level, p.blockPosition());
            if (v != null && v.grade() >= 2 && Mth.square(v.x() - p.getX()) + Mth.square(v.z() - p.getZ()) < 52 * 52) {
                String key = key(world(level), v.x(), v.z());
                if (NO_PLACE.getOrDefault(key, -1L) != day(p)) {
                    Claim c = raise(level, v);
                    if (c == null) NO_PLACE.put(key, day(p));
                    else if (!p.isCreative()) people(p, c);
                }
            }
        }
        if (!CultivationLogic.isMeditating(p) || p.isCreative()) PATIENCE.remove(p.getUUID());
        else trespass(p);
    }

    /** Once a second for somebody who meditates. */
    static void trespass(ServerPlayer p) {
        Claim c = near(p.serverLevel(), p.blockPosition(), GUARDED);
        if (c == null || mayUse(p, c)) return;
        List<Traveller> keepers = keepers(p.serverLevel(), c);
        if (keepers.isEmpty()) return;
        Traveller t = keepers.getFirst();
        int n = PATIENCE.merge(p.getUUID(), 1, Integer::sum);
        t.getLookControl().setLookAt(p);
        if (n % 3 == 0 && t.distanceToSqr(p) > 9) t.getNavigation().moveTo(p, 0.9);
        if (n == 3) say(p, ChatFormatting.RED, "vein_warning", t.getDisplayName(), c.price());
        if (n == 12) Travellers.talk(p, t);
        if (n < 40) return;
        PATIENCE.remove(p.getUUID());
        CultivationLogic.standUp(p);
        say(p, ChatFormatting.RED, "vein_thrown_out", t.getDisplayName());
        p.knockback(1.2, t.getX() - p.getX(), t.getZ() - p.getZ());
        p.hurtMarked = true;
        p.playNotifySound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1, 0.8F);
    }

    /** What happens to the veins of somebody who is in the world. Nothing is lost while they are away. */
    static void properties(ServerPlayer p) {
        long today = day(p);
        for (Claim c : List.copyOf(of(p.server).all.values())) {
            if (!c.isOf(p)) continue;
            if (c.seen != today) {
                c.seen = today;
                of(p.server).setDirty();
            }
            if (!c.isWaiting() && today >= c.challenge) {
                c.waiting = today;
                of(p.server).setDirty();
                say(p, ChatFormatting.RED, "vein_challenged", c.stone.getX(), c.stone.getZ());
                p.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1, 0.8F);
            } else if (c.isWaiting() && today > c.waiting + 1 && !Travellers.isInDuel(p)) lose(p, c);
        }
    }

    @SubscribeEvent
    static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        for (Claim c : of(p.server).all.values()) if (c.isOf(p)) { // whoever was away gets their time
            if (c.isWaiting()) c.waiting = day(p);
            c.seen = day(p);
        }
    }

    /** The beast that slept on a vein is gone, one way or another. */
    static void freed(ServerPlayer p, SpiritBeast b) {
        if (b.home() == null) return;
        Claim c = near(p.serverLevel(), b.home(), 24);
        if (c == null || c.owner != Owner.BEAST || !c.stone.equals(b.home())) return;
        free(p.server, c);
        say(p, ChatFormatting.GOLD, "vein_free_now");
    }

    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof SpiritBeast b && b.home() != null && b.level() instanceof ServerLevel level) {
            ServerPlayer p = event.getSource().getEntity() instanceof ServerPlayer q ? q : level.getNearestPlayer(b, 48) instanceof ServerPlayer q ? q : null;
            if (p != null) freed(p, b);
        }
    }

    @SubscribeEvent
    static void onStop(ServerStoppedEvent event) {
        PAID.clear();
        LOST.clear();
        NO_PLACE.clear();
        PATIENCE.clear();
    }
}
