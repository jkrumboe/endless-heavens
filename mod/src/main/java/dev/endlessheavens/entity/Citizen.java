package dev.endlessheavens.entity;

import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.city.Festival;
import dev.endlessheavens.city.Festivals;
import dev.endlessheavens.city.HouseEntity;
import dev.endlessheavens.city.Hours;
import dev.endlessheavens.city.Houses;
import dev.endlessheavens.city.Jobs;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.RootTest;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.sect.Dialogue;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.Sect;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.story.StoryLogic;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.SpiritWorld;
import dev.endlessheavens.cultivation.Birth;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** The people of towns and cities. They walk about, know the way, and call the guards if somebody attacks them. */
public class Citizen extends CultivatorMob {
    public enum Kind { CITIZEN, GUARD, MONK, CHILD, LORD, FAMILY, ACTOR }
    public static final int LOOKS = 20, LINES = 12;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.INT);

    /** The skin of somebody who plays a part in a story. */
    private static final EntityDataAccessor<String> PART = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.STRING);
    /** Whom an actor has come for. */
    @Nullable private Player partner;
    private int leaving;

    /** What an actor does here if it is not about the story. HIDE: waits to be found. FLEE: runs from everybody. HOST: runs a festival. KEEPER: looks after a house. */
    public enum Errand { NONE, HIDE, FOLLOW, FLEE, HOST, KEEPER }
    private Errand errand = Errand.NONE;
    @Nullable private BlockPos house;

    public Errand errand() { return errand; }
    public void setErrand(Errand e) { errand = e; }
    public void setHouse(BlockPos plaque) { house = plaque; }

    /** Somebody who is only here for a while, and is not kept when the world is saved. */
    public static Citizen actor(ServerLevel level, String look, Component name, BlockPos pos, Errand errand, @Nullable Player partner) {
        Citizen c = dev.endlessheavens.EndlessHeavens.CITIZEN.get().create(level);
        c.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        c.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        c.play(look, name, partner);
        c.errand = errand;
        c.addTag(StoryLogic.TAG);
        if (errand != Errand.FOLLOW && errand != Errand.FLEE) c.restrictTo(pos, errand == Errand.HIDE ? 1 : 4);
        level.addFreshEntity(c);
        if (errand != Errand.HIDE) Qi.vanish(level, c, 14);
        return c;
    }

    private void errand(ServerLevel level) {
        if (leaving > 0) return;
        if (errand == Errand.HOST || errand == Errand.KEEPER) {
            if (tickCount % 100 == 0 && level.getNearestPlayer(this, 80) == null) discard();
            if (tickCount % 100 == 50 && errand == Errand.HOST && level.players().stream().filter(p -> p.distanceToSqr(this) < 80 * 80).noneMatch(p -> Festival.today(p, CityLogic.here(p)) != null)) leave();
            if (errand == Errand.HOST && tickCount % 12 == 0) Qi.send(level, Qi.of(Qi.Look.RUNE, Qi.GOLD, 0.9F, 16), getX(), getY() + getBbHeight() + 0.65, getZ(), 1, 0, 0, 0, 0);
            return;
        }
        if (partner == null || partner.isRemoved() || partner.level() != level || distanceToSqr(partner) > 110 * 110) {
            discard();
            return;
        }
        if (errand != Errand.FLEE || tickCount % 8 != 0) return;
        double far = distanceToSqr(partner);
        if (far > 26 * 26) getNavigation().stop(); // out of breath, and sure of having got away
        else if (far < 9 * 9 || getNavigation().isDone()) {
            var away = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(this, 16, 5, partner.position());
            if (away != null) getNavigation().moveTo(away.x, away.y, away.z, 1.35);
        }
        Qi.send(level, Qi.of(Qi.Look.RUNE, Qi.BLOOD, 0.9F, 12), getX(), getY() + getBbHeight() + 0.65, getZ(), 1, 0, 0, 0, 0);
    }

    public Citizen(EntityType<? extends Citizen> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation g) g.setCanOpenDoors(true);
    }

    // --- Day and night ---

    @Nullable private BlockPos bed;
    /** Game time until which somebody stays up who was woken. */
    private long awake;
    @Nullable private ServerPlayer visitor;

    @Nullable BlockPos bed() { return bed; }
    void setBed(@Nullable BlockPos pos) { bed = pos; }
    void hold(ItemStack item) { setItemSlot(EquipmentSlot.MAINHAND, item); setDropChance(EquipmentSlot.MAINHAND, 0); }

    boolean followsRoutine() {
        return Hours.count(level()) && getKind() != Kind.ACTOR && getKind() != Kind.LORD && getTarget() == null && !isNoAi() && level().getGameTime() >= awake && (getLastHurtByMob() == null || tickCount - getLastHurtByMobTimestamp() > 200);
    }

    /** Gets up, and goes to whoever is asking. False if somebody was awake anyway. */
    public boolean rouse(int ticks, @Nullable ServerPlayer who) {
        if (getKind() == Kind.ACTOR || getKind() == Kind.GUARD || !Hours.count(level()) || !isSleeping()) return false;
        awake = level().getGameTime() + ticks;
        if (isSleeping()) stopSleeping();
        visitor = who;
        return true;
    }

    private void routine(ServerLevel level) {
        if (tickCount % 20 == 3 && getKind() == Kind.GUARD) {
            boolean lamp = Hours.count(level) && Hours.isDark(level);
            if (lamp == getOffhandItem().isEmpty()) {
                setItemSlot(EquipmentSlot.OFFHAND, lamp ? new ItemStack(dev.endlessheavens.block.DecoBlocks.ALL.get("paper_lantern").get()) : ItemStack.EMPTY);
                setDropChance(EquipmentSlot.OFFHAND, 0);
            }
        }
        if (tickCount % 20 == 5 && tickCount > 40 && isSleeping() && goalSelector.getAvailableGoals().stream().noneMatch(g -> g.isRunning() && g.getGoal() instanceof Routine)) stopSleeping();
        if (visitor == null) return;
        if (visitor.isRemoved() || visitor.level() != level || level.getGameTime() > awake || distanceToSqr(visitor) < 9) visitor = null;
        else if (tickCount % 10 == 0) getNavigation().moveTo(visitor, 0.75);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (bed != null && level() instanceof ServerLevel level && level.getPoiManager().existsAtPosition(net.minecraft.world.entity.ai.village.poi.PoiTypes.HOME, bed)) level.getPoiManager().release(bed);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.3) {
            @Override
            public boolean canUse() { return getKind() != Kind.GUARD && getKind() != Kind.ACTOR && super.canUse(); }
        });
        goalSelector.addGoal(1, new CastGoal(Technique.QI_PALM, 0, 0, 4, 20, 100));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(3, new OpenDoorGoal(this, true));
        goalSelector.addGoal(4, new Routine(this));
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.7));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.55));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6F));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Citizen.class, 5F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() { return getKind() == Kind.GUARD && super.canUse(); }
        });
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 20, true, false, e -> e.getTags().contains(StoryLogic.RAIDER) || e instanceof Enemy && !(e instanceof Creeper) && !(e instanceof RogueCultivator r && r.isDuel())) {
            @Override
            public boolean canUse() { return getKind() == Kind.GUARD && super.canUse(); }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIND, 0);
        builder.define(LOOK, 0);
        builder.define(PART, "");
    }

    /** The lord of a city goes by that title. */
    @Override
    protected Component getTypeName() { return getKind() == Kind.LORD ? Component.translatable("role.endlessheavens.lord") : super.getTypeName(); }

    public Kind getKind() { return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)]; }
    public String skin() {
        return switch (getKind()) {
            case GUARD -> dev.endlessheavens.star.StarSea.isAbove(level()) ? "heaven_guard" : "city_guard";
            case MONK -> "monk";
            case LORD -> "city_lord";
            case ACTOR -> entityData.get(PART).isEmpty() ? "citizen_0" : entityData.get(PART);
            case FAMILY -> "family_" + entityData.get(PART);
            case CHILD -> look(entityData.get(LOOK) == 0 || entityData.get(LOOK) == 3 || entityData.get(LOOK) == 5 ? entityData.get(LOOK) + 1 : entityData.get(LOOK)); // no beards
            default -> look(entityData.get(LOOK));
        };
    }

    /** The first ten are men, the others women. */
    private static String look(int i) {
        i = Math.floorMod(i, LOOKS);
        return i < 10 ? "citizen_" + i : "citizen_woman_" + (i - 10);
    }

    private String birth = "";

    /** Whose family this is, or empty. */
    public String birth() { return birth; }

    /** Becomes whoever raised the people with this birth. */
    public void raise(Birth b) {
        birth = b.id();
        entityData.set(PART, familyLook());
        setRealm(Realm.byIndex(b.above ? 3 : 1));
        setKind(Kind.FAMILY);
        setCustomName(b.text(".family"));
        restrictTo(blockPosition(), 5);
    }

    /** Mothers, aunts and nurses look like it. The pictures come from tools/skins.py. */
    private String familyLook() { return WOMEN.contains(birth) ? birth + "_woman" : birth; }
    private static final java.util.Set<String> WOMEN = java.util.Set.of("farmer", "healer", "fallen", "clan");

    /** Comes to the player with something to say. */
    public void play(String look, Component name, Player partner) {
        entityData.set(PART, look);
        setKind(Kind.ACTOR);
        setCustomName(name);
        setInvulnerable(true);
        setRealm(Realm.BODY_TEMPERING);
        clearRestriction();
        this.partner = partner;
    }

    /** Has said everything and goes. */
    public void leave() {
        partner = null;
        leaving = 120;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        CityLogic.showWish(this);
        if (getKind() != Kind.ACTOR) {
            routine((ServerLevel) level());
            return;
        }
        if (leaving > 0 && --leaving == 0) {
            Qi.vanish((ServerLevel) level(), this, 18);
            discard();
        }
        if (errand != Errand.NONE) {
            errand((ServerLevel) level());
            if (errand != Errand.FOLLOW) return;
        }
        if (partner == null || partner.isRemoved() || partner.level() != level()) {
            if (leaving == 0) leave();
            return;
        }
        double far = distanceToSqr(partner);
        if (tickCount % 10 == 0) {
            if (far > 9) getNavigation().moveTo(partner, 1.05);
            else getNavigation().stop();
            getLookControl().setLookAt(partner);
        }
        if (tickCount % 200 == 0 && far > 64) { // walls are in the way
            BlockPos near = SectLogic.openSpot((ServerLevel) level(), partner.blockPosition(), 4, random);
            Qi.vanish((ServerLevel) level(), this, 12);
            teleportTo(near.getX() + 0.5, near.getY(), near.getZ() + 0.5);
        }
        if (tickCount % 12 == 0) Qi.send((ServerLevel) level(), Qi.of(Qi.Look.RUNE, Qi.GOLD, 0.9F, 16), getX(), getY() + getBbHeight() + 0.65, getZ(), 1, 0, 0, 0, 0);
    }

    public void setKind(Kind kind) {
        entityData.set(KIND, kind.ordinal());
        refreshDimensions();
        if (kind == Kind.GUARD) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.WEAPONS.get(WeaponItem.Kind.SPEAR).get()));
            setDropChance(EquipmentSlot.MAINHAND, 0);
            dev.endlessheavens.craft.RobeItem.dressGuard(this);
        }
    }

    @Override
    public boolean isBaby() { return entityData != null && (getKind() == Kind.CHILD || getKind() == Kind.ACTOR && skin().equals("orphan")); }
    /** A whole street of name tags would be too much: they only show when looked at. */
    @Override
    public boolean shouldShowName() { return getKind() == Kind.ACTOR; }
    @Override
    protected double healthFactor() { return 1; }
    @Override
    protected boolean hasAura() { return getKind() == Kind.LORD; }
    @Override
    protected boolean dodges() { return false; }
    @Override
    public boolean removeWhenFarAway(double distance) { return false; }
    /** Many live close together, so they hold it back. */
    @Override
    protected Realm auraRealm() { return Realm.byIndex(Math.min(1, getRealm().ordinal())); }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PLAYER_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type, @Nullable SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, type, data);
        entityData.set(LOOK, random.nextInt(LOOKS));
        setPersistenceRequired();
        restrictTo(blockPosition(), getKind() == Kind.LORD ? 4 : getKind() == Kind.FAMILY ? 5 : getKind() == Kind.GUARD ? 12 : 22);
        return result;
    }

    /** Hitting someone in a city is a bad idea. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (errand == Errand.FLEE && source.getEntity() instanceof ServerPlayer p) { // a hand on the shoulder is enough
            catchThem(p);
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && source.getEntity() instanceof Player p && !p.isCreative()) {
            if (p instanceof ServerPlayer s) CityLogic.struck(s);
            for (Citizen c : level().getEntitiesOfClass(Citizen.class, getBoundingBox().inflate(32, 10, 32))) if (c.getKind() == Kind.GUARD && c.getTarget() == null) c.setTarget(p);
        }
        return hurt;
    }

    // --- Talking ---

    private void catchThem(ServerPlayer p) {
        Page page = dev.endlessheavens.city.NightLife.caught(p, this);
        if (page == null) page = Jobs.touch(p, this);
        if (page != null) Dialogue.open(p, this, getName(), page);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || getTarget() != null) return super.mobInteract(player, hand);
        if (player instanceof ServerPlayer p) {
            getNavigation().stop();
            getLookControl().setLookAt(p);
            if (getKind() == Kind.ACTOR && errand != Errand.NONE) {
                if (errand == Errand.HOST) Dialogue.open(p, this, getName(), Festivals.host(p));
                else if (errand != Errand.KEEPER) catchThem(p);
                else if (getTags().contains(dev.endlessheavens.array.Repairs.MASTER)) Dialogue.open(p, this, getName(), dev.endlessheavens.array.Repairs.talk(p, this));
                else if (house != null && level().getBlockEntity(house) instanceof HouseEntity e) Houses.open(p, e, this);
                return InteractionResult.CONSUME;
            }
            if (getKind() == Kind.ACTOR) {
                Page page = StoryLogic.talk(p, this);
                if (page != null) Dialogue.open(p, this, getName(), page);
                return InteractionResult.CONSUME;
            }
            woken = rouse(1200, null);
            Dialogue.open(p, this, Component.translatable("role.endlessheavens." + getKind().name().toLowerCase(java.util.Locale.ROOT)), greet(p));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Whoever raised the player knows what comes next. */
    private Page familyPage(Birth b) {
        return new Page(b.text(".talk." + random.nextInt(2))).option("option.advice", q -> {
            var sects = java.util.Arrays.stream(Sect.values()).filter(s -> s.isAbove() == b.above && !s.equals(Sect.CRIMSON_MOON)).toList();
            for (int i = 0, first = random.nextInt(sects.size()); i < sects.size(); i++) if (SectLogic.home(q, sects.get((first + i) % sects.size()))) break;
            return new Page(b.text(".advice")).leave();
        });
    }

    private Page history(Settlement here, int part) {
        Page page = new Page(here.history().get(part));
        if (part < 2) page.option(part == 0 ? "option.more" : "option.today", q -> history(here, part + 1));
        return page.leave();
    }

    /** People notice where somebody comes from. */
    @Nullable
    private static String origin(@Nullable Birth b, boolean above) {
        if (b == null) return null;
        if (b.above != above) return b.above ? "above" : null;
        return b.wealth == Birth.Wealth.COMMON ? null : b.wealth.name().toLowerCase(java.util.Locale.ROOT);
    }

    private boolean woken;

    private Page greet(ServerPlayer p) {
        Page city = CityLogic.greet(p, this);
        if (city != null) return city;
        Birth own = CultivationLogic.get(p).birth();
        Settlement here = Settlement.at(p.serverLevel(), blockPosition());
        if (getKind() == Kind.FAMILY && own != null && own.id().equals(birth)) {
            Page family = familyPage(own);
            if (here != null) family.option("option.ask_history", q -> history(here, 0));
            return family.leave();
        }
        boolean heaven = dev.endlessheavens.open.OpenHeaven.is(level()), small = dev.endlessheavens.open.InnerWorld.is(level()), stars = heaven || small || dev.endlessheavens.star.StarSea.is(level()); // nobody here knows what happens below
        String place = small ? "own" : heaven ? "heaven" : stars ? "stars" : SpiritWorld.is(level()) ? "spirit" : "jianghu";
        Page page = Page.of(switch (getKind()) {
            case GUARD -> "citizen.guard." + random.nextInt(4);
            case MONK -> "citizen.monk." + random.nextInt(4);
            case CHILD -> "citizen.child." + random.nextInt(4);
            case LORD -> "citizen.lord." + random.nextInt(4);
            default -> "citizen." + place + "." + random.nextInt(stars ? 10 : LINES / 2);
        });
        String mood = RootTest.mood(CultivationLogic.get(p)); // word gets around
        if (!stars && !mood.isEmpty() && !mood.equals("plain") && random.nextInt(3) == 0) page = Page.of("root.citizen." + mood + "." + random.nextInt(2));
        String origin = origin(own, SpiritWorld.is(level()));
        if (!stars && origin != null && getKind() == Kind.CITIZEN && random.nextInt(4) == 0) page = Page.of("birth." + origin + "." + random.nextInt(2));
        String fame = getKind() == Kind.CITIZEN || getKind() == Kind.GUARD ? StoryLogic.fame(p) : null;
        if (!stars && fame != null && random.nextInt(fame.equals("fell") ? 2 : 3) == 0) page = Page.of("fame." + fame + "." + random.nextInt(2));
        var pride = CultivationLogic.get(p).heart.pride();
        if (!stars && pride != null && getKind() == Kind.CITIZEN && random.nextInt(5) == 0) page = Page.of("badge." + pride.id() + "." + random.nextInt(2));
        if (woken) page = Page.of((getKind() == Kind.CHILD ? "citizen.woken.child." : "citizen.woken.") + random.nextInt(getKind() == Kind.CHILD ? 2 : 4));
        CityLogic.options(p, this, page);
        if (getKind() == Kind.CHILD) return page.leave();
        if (getKind() == Kind.LORD && StoryLogic.canOpen(p, "audience")) page.option("option.audience", q -> StoryLogic.open(q, "audience"));
        else if (here != null && getKind() != Kind.LORD) page.option("option.news", StoryLogic::news);
        return page.option("option.ask", q -> questions(q, here)).leave();
    }

    /** What anybody who lives here can tell. */
    private Page questions(ServerPlayer p, @Nullable Settlement here) {
        Page page = Page.of("citizen.ask");
        if (here != null) page.option("option.ask_history", q -> history(here, 0));
        if (CityLogic.here(p) != dev.endlessheavens.story.Saga.Spot.NOWHERE) page.option("option.ask_festival", q -> CityLogic.nextFestival(q, CityLogic.here(q)).leave());
        if (CityLogic.here(p).radius() >= 50) page.option("option.ask_clans", q -> dev.endlessheavens.clan.ClanLogic.gossip(q, CityLogic.here(q)));
        page.option("option.ask_sect", q -> {
            Sect[] sects = Sect.values();
            int first = random.nextInt(sects.length);
            for (int i = 0; i < sects.length; i++) if (SectLogic.home(q, sects[(first + i) % sects.length])) return Page.of("citizen.way", Component.translatable("sect.endlessheavens." + sects[(first + i) % sects.length].getSerializedName())).leave();
            return Page.of("citizen.no_way").leave();
        });
        return page.option("option.ask_city", q -> {
            Component city = Settlement.track(q);
            return city == null ? Page.of("citizen.no_way").leave() : Page.of("citizen.way", city).leave();
        }).leave();
    }

    // --- Saving ---

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", getKind().ordinal());
        tag.putInt("Look", entityData.get(LOOK));
        if (!birth.isEmpty()) tag.putString("Birth", birth);
        tag.putLong("Home", getRestrictCenter().asLong());
        if (bed != null) tag.putLong("Bed", bed.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.values()[Mth.clamp(tag.getInt("Kind"), 0, Kind.values().length - 1)]);
        entityData.set(LOOK, tag.getInt("Look"));
        birth = tag.getString("Birth");
        if (getKind() == Kind.FAMILY) entityData.set(PART, familyLook());
        bed = tag.contains("Bed") ? BlockPos.of(tag.getLong("Bed")) : null;
        if (getKind() != Kind.GUARD) setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY); // whatever was used for work
        if (tag.contains("Home")) restrictTo(BlockPos.of(tag.getLong("Home")), getKind() == Kind.LORD ? 4 : getKind() == Kind.FAMILY ? 5 : getKind() == Kind.GUARD ? 12 : 22);
    }
}
