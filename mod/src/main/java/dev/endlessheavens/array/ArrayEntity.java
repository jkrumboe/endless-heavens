package dev.endlessheavens.array;

import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.craft.Craft;
import dev.endlessheavens.craft.Quality;
import dev.endlessheavens.craft.Secret;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.own.OwnSects;
import dev.endlessheavens.rift.Rift;
import dev.endlessheavens.rift.SpaceCrack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A running array: who laid it, how good it is, how much Qi is left, and what it does to those who stand in it. */
public class ArrayEntity extends BlockEntity {
    public static final int LEAVING = 60;
    private static final int MOST_STONES = 128, VOID_PRICE = 16;
    /** Arrays that have worked during the last two seconds. */
    private static final Map<Level, Map<BlockPos, ArrayEntity>> RUNNING = new WeakHashMap<>();

    private Quality quality = Quality.COMMON;
    /** What the rank and the secrets of whoever laid it add. */
    private float reach;
    private int seconds;
    private boolean off;
    @Nullable UUID owner;
    String maker = "";
    @Nullable Component ownName;
    /** Everybody may travel from here and to here. */
    boolean open;
    private long worked;
    private boolean known, connected;
    /** For arrays of towns and sects the server finds out where they stand, and tells everybody. */
    @Nullable private Portals.Rank rank;
    // A journey that is about to begin
    public int leaving;
    @Nullable private Portals.Place target;
    @Nullable private UUID payer;
    private int paid, waited;
    private long restUntil;
    /** Only on the client: how far it has unfolded. */
    public float glow, lastGlow;

    public ArrayEntity(BlockPos pos, BlockState state) { super(ModBlocks.ARRAY_ENTITY.get(), pos, state); }

    public ArrayKind kind() { return getBlockState().getValue(ArrayBlock.KIND); }
    public Quality quality() { return quality; }
    public Portals.Rank rank() { return isPublicProperty() ? rank == null ? Portals.Rank.RIVER : rank : Portals.Rank.of(quality); }
    public int color() { return kind() == ArrayKind.TELEPORT ? rank().color : kind().color; }
    public boolean isOpen() { return open; }
    /** Laid by this player or their sect, not by a city. */
    public boolean belongsTo(Player p) { return owner != null && isMaster(p); }
    public boolean isNear(ServerPlayer p) { return Portals.isNear(p, this); }
    public boolean isPublicProperty() { return open && owner == null; }
    public int stonesLeft() { return kind().burnsStones() ? seconds / kind().seconds : 0; }
    private int minutes() { return (seconds + 59) / 60; }

    public static float radius(ArrayKind kind, Quality q, float reach) {
        return kind.burnsStones() ? kind.radius * switch (q) { case FLAWED -> 0.8F; case COMMON -> 1; case FINE -> 1.15F; case HEAVENLY -> 1.35F; } * (1 + reach) : kind.radius;
    }
    public float radius() { return radius(kind(), quality, reach); }
    /** How strong it works, 1 for an ordinary one. */
    public float power() { return quality.strength * (1 + reach); }

    /** With enough Qi for this many stones. */
    public void fill(int stones) {
        seconds = Math.min(stones, MOST_STONES) * kind().seconds;
        off = false;
        changed();
    }

    public void lay(ItemStack stack, @Nullable Player p) {
        quality = Quality.of(stack);
        maker = stack.getOrDefault(ModItems.MAKER.get(), "");
        ownName = stack.get(DataComponents.CUSTOM_NAME);
        if (p instanceof ServerPlayer s) {
            owner = p.getUUID();
            var artisan = CultivationLogic.get(s).artisan;
            reach = 0.05F * artisan.skill(Craft.ARRAYS).rank + (artisan.knows(Secret.DRAGON_VEIN) ? 0.12F : 0);
        }
        changed();
    }

    /** A city has it built. */
    void belongToAll() {
        quality = Quality.FINE;
        open = true;
        known = false;
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    // --- Friend or foe ---

    /** The one who laid it, and their sect. */
    public boolean isMaster(Player p) {
        if (p.getUUID().equals(owner) || p.isCreative()) return true;
        if (owner == null || !(p instanceof ServerPlayer s)) return owner == null && !open;
        OwnSect sect = OwnSects.of(s);
        return sect != null && sect.members.containsKey(owner);
    }

    private boolean isFriend(LivingEntity e) {
        return e instanceof Player p ? p.getUUID().equals(owner) || isMaster(p) : e instanceof TamableAnimal t && t.isTame() || e instanceof CultivatorMob && !isFoe(e);
    }

    private boolean isFoe(LivingEntity e) { return e instanceof Enemy || e instanceof Mob m && m.getTarget() instanceof Player p && isMaster(p); }

    // --- Hands on it ---

    void feed(ServerPlayer p, ItemStack stones, int grade) {
        int each = kind().seconds * Purse.worth(grade), room = MOST_STONES * kind().seconds - seconds;
        int count = Math.min(p.isSecondaryUseActive() ? stones.getCount() : 1, Math.max(0, room / each));
        if (count == 0 && seconds < MOST_STONES * kind().seconds / 2) count = 1; // a great stone may overflow a little
        if (count == 0) {
            CultivationLogic.hint(p, "array_full");
            return;
        }
        seconds += count * each;
        stones.consume(count, p);
        off = false;
        sound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.3F);
        changed();
        tell(p);
    }

    void use(ServerPlayer p) {
        switch (kind()) {
            case TELEPORT -> {
                if (leaving == 0) Portals.show(p, this);
            }
            case VOID -> tear(p);
            default -> {
                if (!isMaster(p)) {
                    CultivationLogic.hint(p, "array_foreign");
                    return;
                }
                off = !off;
                sound(off ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.BEACON_ACTIVATE, 1.5F);
                changed();
                tell(p);
            }
        }
    }

    private void tell(ServerPlayer p) {
        p.displayClientMessage(Component.translatable("message.endlessheavens.array." + (seconds == 0 ? "empty" : off ? "off" : "on"), kind().displayName(), minutes(), Math.round(radius())), true);
    }

    private void sound(SoundEvent s, float pitch) { level.playSound(null, worldPosition, s, SoundSource.BLOCKS, 0.8F, pitch); }

    /** Cuts a way into the space between the worlds. */
    private void tear(ServerPlayer p) {
        if (!isMaster(p)) CultivationLogic.hint(p, "array_foreign");
        else if (level.getGameTime() < restUntil) CultivationLogic.hint(p, "array_rests", (restUntil - level.getGameTime()) / 20);
        else if (!p.isCreative() && !Purse.take(p, VOID_PRICE)) CultivationLogic.hint(p, "array_price", VOID_PRICE);
        else {
            restUntil = level.getGameTime() + 2400;
            Vec3 at = Vec3.atBottomCenterOf(worldPosition);
            SpaceCrack.open((ServerLevel) level, at.add(0, 0.4, 0), Math.round(900 * quality.strength), 1.1F, SpaceCrack.Kind.MADE);
            sound(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 0.6F);
        }
    }

    // --- Work ---

    /** The strongest gathering array around. */
    public static float gatheredQi(ServerLevel level, BlockPos pos) {
        float best = 0;
        for (ArrayEntity e : running(level)) if (e.kind() == ArrayKind.GATHERING && e.worldPosition.closerThan(pos, e.radius())) best = Math.max(best, 0.7F * e.power());
        return best;
    }

    static List<ArrayEntity> running(ServerLevel level) {
        Map<BlockPos, ArrayEntity> all = RUNNING.get(level);
        if (all == null) return List.of();
        long now = level.getGameTime();
        all.values().removeIf(e -> e.isRemoved() || now - e.worked > 40 || e.worked > now);
        return List.copyOf(all.values());
    }

    /** The barrier that covers a place and does not know this player. Null if there is none. */
    @Nullable
    static ArrayEntity barrier(ServerLevel level, Vec3 at, @Nullable Player p) {
        for (ArrayEntity e : running(level)) if (e.kind() == ArrayKind.BARRIER && at.distanceTo(e.middle()) < e.radius() && (p == null || !e.isMaster(p))) return e;
        return null;
    }

    Vec3 middle() { return Vec3.atCenterOf(worldPosition); }
    void strain(int seconds) { this.seconds = Math.max(0, this.seconds - seconds); }

    private List<LivingEntity> inside(double r) { return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(middle(), 2 * r, 2 * r, 2 * r), e -> e.isAlive() && !e.isSpectator() && e.position().distanceTo(middle()) < r); }

    static void tick(Level l, BlockPos pos, BlockState state, ArrayEntity e) {
        ServerLevel level = (ServerLevel) l;
        ArrayKind kind = state.getValue(ArrayBlock.KIND);
        if (kind == ArrayKind.TELEPORT) {
            if (!e.known) {
                e.known = true;
                Portals.remember(level, e);
            }
            if (!e.connected && e.isPublicProperty() && level.getGameTime() % 2 == 0) e.connected = Portals.search(level, pos);
            if (level.getGameTime() % 40 == 11 && e.isPublicProperty()) {
                Portals.Rank rank = Portals.rankAt(level, e);
                if (rank != e.rank) {
                    e.rank = rank;
                    e.changed();
                }
                boolean works = !Portals.isBroken(level, e);
                if (state.getValue(ArrayBlock.LIT) != works) level.setBlockAndUpdate(pos, state.setValue(ArrayBlock.LIT, works));
                if (!works) Qi.send(level, Qi.of(Qi.Look.EMBER, kind.color, 0.9F), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 4, 1.2, 0.1, 1.2, 0.03);
                else if (level.getGameTime() % 120 == 11) Repairs.tend(level, e);
            }
            if (e.leaving > 0 && --e.leaving == 0) {
                if (e.isReady()) e.leave(level);
                else e.leaving = 1;
            }
            return;
        }
        if (!kind.burnsStones()) return;
        boolean runs = e.seconds > 0 && !e.off;
        if (runs && kind == ArrayKind.BARRIER) e.stopProjectiles(level);
        if (level.getGameTime() % 20 != 0) return;
        if (state.getValue(ArrayBlock.LIT) != runs) level.setBlockAndUpdate(pos, state.setValue(ArrayBlock.LIT, runs));
        if (!runs) return;
        e.seconds--;
        e.worked = level.getGameTime();
        e.setChanged();
        RUNNING.computeIfAbsent(level, x -> new HashMap<>()).put(pos.immutable(), e);
        e.work(level, kind);
    }

    private void work(ServerLevel level, ArrayKind kind) {
        float r = radius(), power = power();
        long second = level.getGameTime() / 20;
        Vec3 middle = middle();
        switch (kind) {
            case WARDING, BARRIER -> {
                for (LivingEntity e : inside(r)) {
                    if (isFoe(e)) push(e, middle, kind == ArrayKind.WARDING ? 0.9F + 0.25F * power : 0.8F);
                    else if (isFriend(e) && kind == ArrayKind.WARDING && quality.ordinal() >= Quality.FINE.ordinal()) give(e, MobEffects.DAMAGE_RESISTANCE, quality == Quality.HEAVENLY ? 1 : 0);
                }
            }
            case HEALING -> {
                for (LivingEntity e : inside(r)) {
                    if (isFoe(e) || !isFriend(e)) continue;
                    if (e.getHealth() < e.getMaxHealth()) {
                        e.heal(power * (0.6F + 0.012F * e.getMaxHealth()));
                        Qi.send(level, Qi.of(Qi.Look.LEAF, kind.color, 0.9F), e.getX(), e.getY() + 0.8, e.getZ(), 3, 0.3, 0.4, 0.3, 0.02);
                    }
                    if (second % 3 == 0) for (var bad : List.of(MobEffects.POISON, MobEffects.WITHER)) e.removeEffect(bad);
                    if (e instanceof ServerPlayer p) {
                        Cultivation c = CultivationLogic.get(p);
                        if (c.deviation() > 0) c.setDeviation(c.deviation() - 0.15F * power);
                    }
                }
            }
            case CONCEALING -> {
                List<LivingEntity> hidden = inside(r).stream().filter(this::isFriend).toList();
                for (LivingEntity e : hidden) if (e instanceof Player) give(e, MobEffects.INVISIBILITY, 0);
                for (Mob m : level.getEntitiesOfClass(Mob.class, AABB.ofSize(middle, 2 * r + 60, 2 * r + 60, 2 * r + 60), m -> m.getTarget() != null && hidden.contains(m.getTarget())))
                    if (m.position().distanceTo(middle) > r * 0.6F) { // whoever is already in the middle of it is not fooled
                        m.setTarget(null);
                        m.getNavigation().stop();
                    }
                for (int i = 0; i < 10; i++) {
                    double a = level.random.nextDouble() * Math.PI * 2, d = Math.sqrt(level.random.nextDouble()) * r;
                    Qi.send(level, Qi.of(Qi.Look.MIST, kind.color, 2.4F, 60), middle.x + Math.cos(a) * d, middle.y + 0.4 + level.random.nextDouble(), middle.z + Math.sin(a) * d, 1, 0.2, 0.1, 0.2, 0.004);
                }
            }
            case BINDING -> {
                for (LivingEntity e : inside(r)) {
                    if (!isFoe(e)) continue;
                    give(e, MobEffects.MOVEMENT_SLOWDOWN, Math.min(5, 1 + Math.round(1.6F * power)));
                    give(e, MobEffects.WEAKNESS, power > 1.2F ? 1 : 0);
                    e.setDeltaMovement(e.getDeltaMovement().multiply(0.2, 1, 0.2).add(0, e.onGround() ? 0 : -0.25, 0));
                    e.hurtMarked = true;
                    Qi.send(level, Qi.of(Qi.Look.RUNE, kind.color, 0.9F), e.getX(), e.getY() + 0.6, e.getZ(), 2, 0.4, 0.4, 0.4, 0.01);
                }
            }
            case KILLING -> {
                if (second % 2 != 0) return;
                Player p = owner == null ? null : level.getPlayerByUUID(owner);
                float damage = (4 + (p == null ? 0 : 1.2F * CultivationLogic.get((ServerPlayer) p).level())) * power;
                for (LivingEntity e : inside(r)) {
                    if (!isFoe(e)) continue;
                    e.hurt(p == null ? level.damageSources().magic() : level.damageSources().indirectMagic(p, p), damage);
                    Qi.send(level, Qi.of(Qi.Look.SPARK, kind.color, 1.4F), e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 8, 0.3, 0.5, 0.3, 0.05);
                    for (int i = 0; i < 3; i++) Qi.fly(level, Qi.of(Qi.Look.SWORD, kind.color, 2, 9), e.getX() + level.random.nextGaussian() * 0.5, e.getY() + 3.4, e.getZ() + level.random.nextGaussian() * 0.5, 0, -0.34, 0);
                }
            }
            default -> { }
        }
    }

    private static void push(LivingEntity e, Vec3 middle, float force) {
        Vec3 away = e.position().subtract(middle).multiply(1, 0, 1).normalize();
        double hold = 1 - e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        e.push(away.x * force * hold, 0.22, away.z * force * hold);
        e.hurtMarked = true;
    }

    private static void give(LivingEntity e, net.minecraft.core.Holder<MobEffect> effect, int level) { e.addEffect(new MobEffectInstance(effect, 45, level, true, false)); }

    /** Whatever flies in from outside and does not come from a friend bursts on the barrier. */
    private void stopProjectiles(ServerLevel level) {
        double r = radius();
        for (Projectile q : level.getEntitiesOfClass(Projectile.class, AABB.ofSize(middle(), 2 * r + 4, 2 * r + 4, 2 * r + 4))) {
            Vec3 before = new Vec3(q.xOld, q.yOld, q.zOld);
            boolean entersNow = before.distanceTo(middle()) >= r && q.position().add(q.getDeltaMovement()).distanceTo(middle()) < r;
            if (!entersNow || q.getOwner() instanceof Player p && isMaster(p)) continue;
            q.discard();
            strain(3);
            Qi.send(level, Qi.of(Qi.Look.FLARE, color(), 1.6F), q.getX(), q.getY(), q.getZ(), 1, 0, 0, 0, 0);
            level.playSound(null, q.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1, 0.8F);
        }
    }

    // --- Journeys ---

    public void depart(ServerPlayer p, Portals.Place to, int price) {
        if (leaving > 0) return;
        target = to;
        payer = p.getUUID();
        paid = price;
        leaving = LEAVING;
        waited = 0;
        prepare();
        sound(SoundEvents.PORTAL_TRIGGER, 1.6F);
        changed();
    }

    /** The land at the other end is made while the rings still rise. Nobody has to have been there before. */
    private void prepare() {
        ServerLevel there = target == null ? null : ((ServerLevel) level).getServer().getLevel(target.dimension());
        if (there != null) there.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(target.pos()), 3, target.pos());
    }

    private boolean isReady() {
        ServerLevel there = target == null ? null : ((ServerLevel) level).getServer().getLevel(target.dimension());
        if (there == null || waited > 900 || there.getChunkSource().getChunkNow(target.pos().getX() >> 4, target.pos().getZ() >> 4) != null && there.areEntitiesLoaded(ChunkPos.asLong(target.pos()))) return true;
        if (waited++ % 100 == 0) {
            prepare();
            for (LivingEntity e : inside(radius() + 0.4)) if (e instanceof ServerPlayer p) CultivationLogic.hint(p, "array_waits");
        }
        if (waited % 20 == 0) {
            leaving = 6; // so everybody sees that it still works
            changed();
        }
        return false;
    }

    private void leave(ServerLevel from) {
        Portals.Place to = target;
        target = null;
        changed();
        List<LivingEntity> all = inside(radius() + 0.4).stream().filter(e -> !(e instanceof Enemy) && (e instanceof Player || e instanceof TamableAnimal t && t.isTame() || e instanceof dev.endlessheavens.entity.Disciple)).toList();
        ServerPlayer payedBy = payer == null ? null : from.getServer().getPlayerList().getPlayer(payer);
        ServerLevel level = to == null ? null : from.getServer().getLevel(to.dimension());
        if (level != null && to.owner() == null && !(level.getBlockEntity(to.pos()) instanceof ArrayEntity)) Portals.raise(level, to.pos());
        ArrayEntity there = level != null && level.getBlockEntity(to.pos()) instanceof ArrayEntity e && e.kind() == ArrayKind.TELEPORT ? e : null; // loads the place if it has to
        if (there == null || all.isEmpty()) {
            if (level != null && there == null) Portals.forget(level, to.pos());
            if (payedBy != null) {
                Purse.give(payedBy, paid);
                CultivationLogic.hint(payedBy, there == null ? "array_gone" : "array_nobody");
            }
            return;
        }
        boolean slips = (quality == Quality.FLAWED || there.quality == Quality.FLAWED) && from.random.nextInt(5) == 0;
        Qi.far(from, Qi.of(Qi.Look.BEAM, color(), 14, 24), middle().x, middle().y, middle().z, 1, 0, 0, 0, 0);
        sound(SoundEvents.PLAYER_TELEPORT, 0.8F);
        for (LivingEntity e : all) {
            if (slips && e instanceof ServerPlayer p) {
                p.sendSystemMessage(Component.translatable("message.endlessheavens.array_slips").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
                if (Realm.of(p).ordinal() >= Rift.SAFE.ordinal()) {
                    Rift.enter(p, null);
                    continue;
                }
            }
            Vec3 offset = e.position().subtract(Vec3.atBottomCenterOf(worldPosition)), at = Vec3.atBottomCenterOf(to.pos()).add(offset.x, Math.max(0.13, offset.y), offset.z);
            if (slips) at = Portals.astray(level, to.pos());
            else if (!level.noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(at))) at = Vec3.atBottomCenterOf(to.pos()).add(0, 0.13, 0);
            e.stopRiding();
            if (e instanceof ServerPlayer p) {
                p.teleportTo(level, at.x, at.y, at.z, p.getYRot(), p.getXRot());
                CultivationLogic.get(p).discover("portal_used");
                CultivationLogic.get(p).discover(to.key());
                CultivationLogic.get(p).markChanged();
            } else e.teleportTo(level, at.x, at.y, at.z, java.util.Set.of(), e.getYRot(), e.getXRot());
            e.resetFallDistance();
        }
        Vec3 m = there.middle();
        Qi.far(level, Qi.of(Qi.Look.BEAM, color(), 14, 24), m.x, m.y, m.z, 1, 0, 0, 0, 0);
        level.playSound(null, to.pos(), SoundEvents.PLAYER_TELEPORT, SoundSource.BLOCKS, 1, 1.2F);
    }

    /** A name for the list of places. */
    public Component placeName() { return Portals.nameOf((ServerLevel) level, worldPosition, ownName); }

    // --- On the client ---

    /** What the renderer shows between two ticks, and a few lights. */
    static void shine(Level level, BlockPos pos, BlockState state, ArrayEntity e) {
        ArrayKind kind = state.getValue(ArrayBlock.KIND);
        e.lastGlow = e.glow;
        e.glow += ((state.getValue(ArrayBlock.LIT) ? 1 : 0) - e.glow) * 0.08F;
        if (e.leaving > 0) e.leaving--;
        if (e.glow < 0.3F) return;
        var random = level.random;
        double x = pos.getX() + 0.5, y = pos.getY() + 0.2, z = pos.getZ() + 0.5, a = random.nextDouble() * Math.PI * 2, r = e.radius();
        if (random.nextInt(3) == 0) level.addParticle(Qi.of(Qi.Look.MOTE, e.color(), 0.9F), x + Math.cos(a) * r, y + 0.2, z + Math.sin(a) * r, 0, 0.02, 0);
        if (kind == ArrayKind.GATHERING) level.addParticle(Qi.of(Qi.Look.GATHER, kind.color, 1), x, y + 0.5, z, Math.cos(a) * r * 0.6, 0.6, Math.sin(a) * r * 0.6);
        else if (kind != ArrayKind.TELEPORT && random.nextInt(12) == 0) level.addParticle(Qi.of(Qi.Look.RUNE, kind.color, 0.9F), x + Math.cos(a) * r * random.nextDouble(), y, z + Math.sin(a) * r * random.nextDouble(), 0, 0.02, 0);
        if (e.leaving > 0) for (int i = 0; i < 4; i++) {
            double b = a + i * Math.PI / 2;
            level.addParticle(Qi.of(Qi.Look.WISP, e.color(), 1.3F), x + Math.cos(b) * 2.3, y, z + Math.sin(b) * 2.3, 0, 0.16, 0);
        }
    }

    // --- Saving ---

    private void write(CompoundTag tag, HolderLookup.Provider registries) {
        if (rank != null) tag.putInt("Rank", rank.ordinal());
        tag.putString("Quality", quality.getSerializedName());
        tag.putFloat("Reach", reach);
        tag.putBoolean("Public", open);
        if (owner != null) tag.putUUID("Owner", owner);
        if (!maker.isEmpty()) tag.putString("Maker", maker);
        if (ownName != null) tag.putString("Name", Component.Serializer.toJson(ownName, registries));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        write(tag, registries);
        tag.putInt("Seconds", seconds);
        tag.putBoolean("Off", off);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (Quality q : Quality.values()) if (q.getSerializedName().equals(tag.getString("Quality"))) quality = q;
        reach = tag.getFloat("Reach");
        open = tag.getBoolean("Public");
        rank = tag.contains("Rank") ? Portals.Rank.values()[net.minecraft.util.Mth.clamp(tag.getInt("Rank"), 0, 3)] : null;
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        maker = tag.getString("Maker");
        ownName = tag.contains("Name") ? Component.Serializer.fromJson(tag.getString("Name"), registries) : null;
        seconds = tag.getInt("Seconds");
        off = tag.getBoolean("Off");
        if (tag.contains("Leaving")) leaving = tag.getInt("Leaving");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        write(tag, registries);
        tag.putInt("Leaving", leaving);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    public void setOpen(boolean open) {
        this.open = open;
        changed();
        Portals.remember((ServerLevel) level, this);
    }
}
