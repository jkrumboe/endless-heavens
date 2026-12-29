package dev.endlessheavens.cultivation;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.craft.WeaponItem;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.SkyDragon;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.own.OwnSect;
import dev.endlessheavens.own.OwnSects;
import dev.endlessheavens.sect.SectLogic;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.bus.api.EventPriority;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;

@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class CultivationEvents {
    private CultivationEvents() {}

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CultivationLogic.tick(player);
        Cultivation c = CultivationLogic.get(player);
        Births.tick(player, c);
        if (c.changed && player.tickCount % 5 == 0) {
            c.changed = false;
            Network.sync(player, c);
        }
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        boolean firstTime = CultivationLogic.get(player).discover("welcome"); // the data itself can exist before this event
        CultivationLogic.applyBonuses(player);
        Soul.back(player, 0); // the game was closed while the soul was out
        Network.sync(player, CultivationLogic.get(player));
        if (firstTime) {
            Births.welcome(CultivationLogic.get(player));
            SectLogic.give(player, new ItemStack(ModItems.HANDBOOK.get()));
            player.sendSystemMessage(Component.translatable("message.endlessheavens.welcome",
                    Component.keybind("key.endlessheavens.meditate"),
                    Component.keybind("key.endlessheavens.technique1"),
                    Component.keybind("key.endlessheavens.screen")));
        }
    }

    /** Other players see a cultivator's realm above their head. */
    static void showRealm(ServerPlayer player) {
        for (ServerPlayer viewer : player.serverLevel().players()) if (viewer != player) Network.send(viewer, realm(player, viewer));
    }

    private static Network.RealmPayload realm(ServerPlayer p, net.minecraft.world.entity.player.Player viewer) {
        Cultivation c = CultivationLogic.get(p);
        return new Network.RealmPayload(p.getId(), Presence.seen(p, viewer).ordinal(), c.presence.ordinal());
    }

    @SubscribeEvent
    static void onSeen(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer other && event.getEntity() instanceof ServerPlayer viewer) Network.send(viewer, realm(other, viewer));
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) Soul.back(player, 0);
        // Stand up first, so the seat is not saved as the player's vehicle.
        if (event.getEntity() instanceof ServerPlayer player && CultivationLogic.isMeditating(player)) {
            CultivationLogic.standUp(player);
        }
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CultivationLogic.applyBonuses(player);
        if (!event.isEndConquered()) player.setHealth(player.getMaxHealth());
        Network.sync(player, CultivationLogic.get(player));
    }

    @SubscribeEvent
    static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        // The client builds a new player object here, so send the data again.
        if (event.getEntity() instanceof ServerPlayer player) Network.sync(player, CultivationLogic.get(player));
    }

    @SubscribeEvent
    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target instanceof ServerPlayer hit) event.setAmount(Constitution.taken(hit, event.getSource(), event.getAmount()));
        if (target instanceof CultivatorMob m) event.setAmount(event.getAmount() / m.toughness());
        if (target.level().isClientSide || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == target) return;
        Realm attackerRealm = Realm.of(attacker);
        Realm targetRealm = Realm.of(target);
        event.setAmount(CultivationLogic.suppressedDamage(attackerRealm, targetRealm, event.getAmount()));
        if (attacker instanceof ServerPlayer player && targetRealm.ordinal() > attackerRealm.ordinal()) {
            player.displayClientMessage(Component.translatable("message.endlessheavens.suppressed"), true);
        }
    }

    /** The heavens test whether somebody stays calm. Everything else throws them out of it. */
    private static boolean isTribulation(ServerPlayer player, net.minecraft.world.damagesource.DamageSource source) {
        return source.is(net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT) && CultivationLogic.get(player).inTribulation();
    }

    @SubscribeEvent
    static void onDamaged(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0 && CultivationLogic.isMeditating(player) && !isTribulation(player, event.getSource())) {
            CultivationLogic.standUp(player);
            CultivationLogic.addDeviation(player, 5);
            CultivationLogic.hint(player, "meditation_broken");
        }
        // Taking and dealing blows hardens the body.
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() != player) {
            CultivationLogic.addBody(player, event.getNewDamage() * 0.5F);
        }
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player && isWorthyOpponent(event.getEntity())) {
            CultivationLogic.addBody(player, Math.min(event.getNewDamage(), 40) * 0.2F);
            Constitution.struck(player, event.getEntity());
        }
    }

    /** What a defeated opponent teaches somebody: a sixth of a stage if they are as strong as is usual in their realm, so that nobody gets far by only sitting. */
    static float lesson(double health, int foe, int own) {
        return (float) (0.16 * Cultivation.usualStage(Math.min(foe, own)) * Math.clamp(health / CultivatorMob.usualHealth(foe), 0.25, 1.6));
    }

    private static boolean isWorthyOpponent(LivingEntity e) { return e instanceof Enemy || e instanceof CultivatorMob; }

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level() instanceof ServerLevel level) for (ServerPlayer p : level.players()) {
            if (victim.getUUID().equals(CultivationLogic.get(p).foe) && p.isAlive()) {
                CultivationLogic.foeDefeated(p);
                return;
            }
        }
        if (victim instanceof ServerPlayer player) {
            if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && Soul.escapeDeath(player)) {
                event.setCanceled(true);
                return;
            }
            CultivationLogic.failTribulation(player);
        } else if (isWorthyOpponent(victim) && event.getSource().getEntity() instanceof ServerPlayer killer) {
            if (victim instanceof SkyDragon) CultivationLogic.get(killer).discover(Milestones.DRAGON);
            // Fighting teaches you something, unless the enemy was beneath you.
            int above = Realm.of(victim).ordinal() - Realm.of(killer).ordinal();
            float factor = above < 0 ? 0.1F : 1 + above;
            Cultivation c = CultivationLogic.get(killer);
            WeaponItem.feed(killer, factor * Math.min(4, 1 + victim.getMaxHealth() / 40));
            CultivationLogic.addProgress(killer, lesson(victim instanceof CultivatorMob m ? m.getMaxHealth() * m.toughness() : victim.getMaxHealth(), Realm.of(victim).ordinal(), c.realm().ordinal()) * factor * c.manual().combatProgress);
            CultivationLogic.addInsight(killer, (above < 0 ? 0.2F : 1 + 5 * above) * (c.realm().ordinal() + 1));
        }
    }

    /** Shortcuts for testing: /cultivation set|fill|root|grade|body|birth|story|reset */
    @SubscribeEvent
    static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sect").then(Commands.literal("rename").then(Commands.argument("name", StringArgumentType.greedyString()).executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            OwnSect s = OwnSects.of(p);
            String name = OwnSects.clean(StringArgumentType.getString(ctx, "name"));
            if (s == null || !s.leader.equals(p.getUUID()) || name.isEmpty()) {
                ctx.getSource().sendFailure(Component.translatable("message.endlessheavens.rename_failed"));
                return 0;
            }
            s.name = name;
            OwnSects.changed(p.server, s);
            ctx.getSource().sendSuccess(() -> Component.translatable("message.endlessheavens.renamed", s.displayName()), false);
            return 1;
        }))));
        var root = Commands.literal("cultivation").requires(s -> s.hasPermission(2));
        root.then(Commands.literal("set")
                .then(Commands.argument("realm", IntegerArgumentType.integer(1, Realm.values().length))
                        .then(Commands.argument("stage", IntegerArgumentType.integer(1, Realm.STAGES)).executes(ctx -> {
                            CultivationLogic.advance(ctx.getSource().getPlayerOrException(),
                                    Realm.byIndex(IntegerArgumentType.getInteger(ctx, "realm") - 1),
                                    IntegerArgumentType.getInteger(ctx, "stage") - 1);
                            return 1;
                        }))));
        root.then(Commands.literal("fill").executes(ctx -> {
            fill(ctx.getSource().getPlayerOrException());
            return 1;
        }));
        root.then(Commands.literal("birth").executes(ctx -> { // a new life for an old character
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            CultivationLogic.get(player).birth = Birth.PENDING;
            CultivationLogic.get(player).markChanged();
            Network.send(player, new Network.BirthPayload());
            return 1;
        }));
        root.then(Commands.literal("story").executes(ctx -> { // what was going to happen later happens now
            dev.endlessheavens.story.StoryLogic.hurry(ctx.getSource().getPlayerOrException());
            return 1;
        }).then(Commands.argument("scene", StringArgumentType.word()).suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(dev.endlessheavens.story.Scenes.ids(), b))
                .executes(ctx -> dev.endlessheavens.story.StoryLogic.play(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "scene")) ? 1 : 0)));
        var hidden = Commands.literal("realm"); // a secret realm next to the player, open at once
        for (var kind : dev.endlessheavens.hidden.HiddenKind.values()) hidden.then(Commands.literal(kind.id()).executes(ctx -> {
            dev.endlessheavens.hidden.HiddenRealms.open(ctx.getSource().getPlayerOrException(), kind, true);
            return 1;
        }));
        root.then(hidden);
        root.then(Commands.literal("reset").executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            player.setData(EndlessHeavens.CULTIVATION, new Cultivation());
            CultivationLogic.applyBonuses(player);
            return 1;
        }));
        var crafts = Commands.literal("craft");
        for (var craft : dev.endlessheavens.craft.Craft.values()) crafts.then(Commands.literal(craft.id()).then(Commands.argument("rank", IntegerArgumentType.integer(0, 5)).executes(ctx -> {
            Cultivation c = CultivationLogic.get(ctx.getSource().getPlayerOrException());
            var skill = c.artisan.skill(craft);
            skill.rank = IntegerArgumentType.getInteger(ctx, "rank");
            skill.xp = 0;
            skill.orders.clear();
            c.markChanged();
            return 1;
        })));
        root.then(crafts);
        var roots = Commands.literal("root");
        for (SpiritRoot r : SpiritRoot.values()) {
            roots.then(Commands.literal(r.getSerializedName()).executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                CultivationLogic.get(player).setRoot(r);
                CultivationLogic.applyBonuses(player);
                RootTest.awakenFusions(player);
                return 1;
            }));
        }
        root.then(roots);
        var grades = Commands.literal("grade");
        for (RootGrade g : RootGrade.values()) {
            grades.then(Commands.literal(g.id()).executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                CultivationLogic.get(player).setGrade(g);
                CultivationLogic.applyBonuses(player);
                return 1;
            }));
        }
        root.then(grades);
        var bodies = Commands.literal("body");
        for (Constitution b : Constitution.values()) {
            bodies.then(Commands.literal(b.id()).executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                CultivationLogic.get(player).setConstitution(b);
                CultivationLogic.applyBonuses(player);
                return 1;
            }));
        }
        root.then(bodies);
        event.getDispatcher().register(root);
    }

    /** Makes the player ready for the next stage or breakthrough. */
    public static void fill(ServerPlayer player) {
        Cultivation c = CultivationLogic.get(player);
        c.setBody(c.trainingCap());
        c.setInsight(c.trainingCap());
        if (c.realm() != Realm.BODY_TEMPERING) for (Meridian m : Meridian.ALL) if (c.meridian(m) == 0) c.setMeridian(m, 1);
        CultivationLogic.applyBonuses(player);
        c.setQi(c.maxQi());
        c.setProgress(c.requiredProgress());
        if (!c.isLastStage()) CultivationLogic.advance(player, c.realm(), c.stage() + 1);
    }
}
