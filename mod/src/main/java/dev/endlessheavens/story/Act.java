package dev.endlessheavens.story;

import dev.endlessheavens.city.CityLogic;
import dev.endlessheavens.clan.Clan;
import dev.endlessheavens.clan.ClanLife.Bond;
import dev.endlessheavens.clan.ClanLife.Mood;
import dev.endlessheavens.clan.ClanLogic;
import dev.endlessheavens.clan.ClanMember;
import dev.endlessheavens.clan.ClanSeat;
import dev.endlessheavens.craft.Cost;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.story.Saga.Power;
import dev.endlessheavens.story.Saga.Spot;
import dev.endlessheavens.world.SpiritWorld;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** What a scene can do: everything a choice may change. */
final class Act {
    static final long DAY = 24000;

    final ServerPlayer p;
    final Saga saga;
    final Scene scene;
    final Spot spot;
    /** The family this is about, or null. */
    @Nullable final Clan clan;
    /** Another result takes the place of this one. */
    @Nullable String instead;

    Act(ServerPlayer p, Scene scene, Spot spot) { this(p, scene, spot, scene.clan == null ? null : scene.clan.apply(p, spot)); }
    Act(ServerPlayer p, Scene scene, Spot spot, @Nullable Clan clan) {
        this.p = p;
        this.saga = CultivationLogic.get(p).saga;
        this.scene = scene;
        this.spot = spot;
        this.clan = clan;
    }

    // --- Asking ---

    Cultivation cultivation() { return CultivationLogic.get(p); }
    int realm() { return cultivation().realm().ordinal(); }
    boolean has(String mark) { return saga.has(mark); }
    int grudge(Power power) { return saga.grudge(power); }
    boolean chance(double c) { return p.getRandom().nextDouble() < c; }
    boolean carries(Item item, int count) { return p.isCreative() || dev.endlessheavens.item.Purse.count(p, item) >= count; }

    // --- Changing ---

    /** A stronger hero lives in a more expensive world. */
    void earn(int stones) { stones(Math.round(stones * (1 + 0.5F * realm()))); }
    /** Exactly this many. A negative number pays. */
    void stones(int count) {
        if (count < 0 && !p.isCreative()) dev.endlessheavens.item.Purse.take(p, Math.min(-count, dev.endlessheavens.item.Purse.count(p)));
        if (count > 0) dev.endlessheavens.item.Purse.give(p, count);
    }
    void give(ItemStack stack) { SectLogic.give(p, stack); }
    void take(Item item, int count) { if (!p.isCreative()) Cost.take(p, item, count); }
    void insight(float amount) { CultivationLogic.addInsight(p, amount); }
    void body(float amount) { CultivationLogic.addBody(p, amount); }
    void progress(float amount) { CultivationLogic.addProgress(p, amount * (1 + realm())); }
    /** Word gets around everywhere, and most of all here. */
    void renown(int amount) {
        if (amount > 0) dev.endlessheavens.heart.Hearts.deed(p);
        saga.addRenown(amount);
        repute(Math.round(amount * 0.6F));
    }
    /** One of the great ones was watching. */
    void judged(boolean good) { dev.endlessheavens.heart.Masters.judged(p, good); }
    /** What only this town thinks. */
    void repute(int amount) { CityLogic.addRepute(p, spot, amount); }
    int standing() { return CityLogic.tier(p, spot); }

    /** What the player won at the auction, if it is still in the bag. */
    boolean hasLot() { return p.getInventory().items.stream().anyMatch(this::isLot); }
    void giveLot() {
        for (ItemStack s : p.getInventory().items) if (isLot(s)) {
            s.shrink(lot().getCount());
            return;
        }
    }
    int lotPrice() { return cultivation().city.grudge == null ? 0 : cultivation().city.grudge.price(); }
    private ItemStack lot() { return cultivation().city.grudge == null ? ItemStack.EMPTY : ItemStack.parseOptional(p.registryAccess(), cultivation().city.grudge.lot()); }
    private boolean isLot(ItemStack s) { return !s.isEmpty() && ItemStack.isSameItem(s, lot()) && s.getCount() >= lot().getCount(); }
    void grudge(Power power, int amount) { saga.addGrudge(power, amount); }
    void mark(String mark) { saga.marks.add(mark); }
    void unmark(String mark) { saga.marks.remove(mark); }
    /** The scene goes on with another result. */
    void result(String id) { instead = id; }

    // --- What comes next ---

    void later(String scene, double days) { later(scene, "", days); }
    /** One result of a scene, after some days. */
    void later(String scene, String result, double days) { saga.coming.add(new Saga.Coming(scene, result, StoryLogic.now(p) + (long) (days * DAY), spot, clan)); }
    /** A result of this scene. */
    void strikes(double days) { later(scene.id, "strike", days); }

    /** Days 0: there is no hurry. */
    void task(Task.Kind kind, int amount, double days, String done, String failed) { task(kind, "", amount, days, done, failed); }
    void bring(Item item, int amount, double days, String done, String failed) { task(Task.Kind.GATHER, BuiltInRegistries.ITEM.getKey(item).toString(), amount, days, done, failed); }

    private void task(Task.Kind kind, String item, int amount, double days, String done, String failed) {
        BlockPos place = null;
        if (kind != Task.Kind.GATHER && kind != Task.Kind.SECT) { // outside the walls; above there is nothing outside the walls
            double angle = p.getRandom().nextDouble() * Math.PI * 2, far = SpiritWorld.is(p.level()) ? spot.radius() * 0.6 : dev.endlessheavens.world.Settlement.sphere(p.level()) >= dev.endlessheavens.world.Settlement.STARS ? spot.radius() + 30 : dev.endlessheavens.star.StarSea.is(p.level()) ? spot.radius() + 30 : spot.radius() * 1.2 + 45;
            BlockPos from = spot.name().isEmpty() ? p.blockPosition() : spot.centre();
            place = from.offset((int) (Math.cos(angle) * far), 0, (int) (Math.sin(angle) * far));
        }
        saga.tasks.add(new Task(kind, scene.id, done, failed, item, amount, spot, place, days == 0 ? 0 : StoryLogic.now(p) + (long) (days * DAY)));
    }

    // --- Fights ---

    /** Against one opponent who gives up before it is too late, and lets the player do the same. */
    void duel(String look, int stronger, String win, String lose) { duel(look, stronger, 1, win, lose, true); }
    void duel(String look, int stronger, float health, String win, String lose, boolean yields) { StoryLogic.duel(this, look, scene.look.equals(look) ? scene.speaker() : Component.translatable(scene.key("foe")), stronger, health, win, lose, yields); }
    /** Against somebody of a great family. The heir is never weaker than the player. */
    void clash(Clan who, ClanMember.Role role, int stronger, float health, String win, String lose) {
        if (role == ClanMember.Role.HEIR) stronger = ClanLogic.heirRealm(p, who, stronger).ordinal() - realm();
        StoryLogic.duel(this, ClanMember.skin(who, role, 0), ClanMember.title(who, role), stronger, health, win, lose, true);
        if (p.serverLevel().getEntity(saga.fight.foes.getFirst()) instanceof net.minecraft.world.entity.Mob foe) foe.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, who.arms(role));
    }
    /** Several waves come for the city. Strength 1 is what happens if nobody prepared. */
    void assault(Task.Kind who, int waves, float strength, String win, String lose) { StoryLogic.assault(this, who, waves, strength, win, lose); }
    boolean isHere() { return spot.contains(p.blockPosition(), p.level().dimension().location().toString(), 24); }

    // --- The great families ---

    Bond bond() { return ClanLogic.bond(p, clan); }
    Mood mood() { return clan == null ? Mood.UNKNOWN : bond().mood; }
    void mood(Mood mood) { bond().mood = mood; }
    /** Shows the way to the manor, if there is one here. */
    void guide() {
        ClanSeat seat = ClanSeat.near(p.serverLevel(), p.blockPosition(), 260, clan);
        if (seat != null) SectLogic.track(p, seat.getBlockPos(), "clan.endlessheavens.manor." + clan.id());
    }
    void respect(int amount) { bond().respect += amount; }
    void face(int amount) { ClanLogic.addFace(p, clan, amount); }
    /** What the family thinks that hates this one. */
    void feud(int amount) { ClanLogic.addFace(p, clan.rival(), amount); }

    // --- What a city remembers ---

    void saved() { saga.marks.add("saved/" + spot.id()); }
    void fell() { saga.marks.add("fell/" + spot.id()); }

    @Nullable
    LivingEntity actor() { return saga.actor != null && p.serverLevel().getEntity(saga.actor) instanceof LivingEntity e ? e : null; }
}
