package dev.endlessheavens.city;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.WindowBlock;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.item.Purse;
import dev.endlessheavens.sect.Dialogue.Page;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.story.Saga.Spot;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Streets at night: knocking at doors and windows, and fingers that are not one's own in one's purse. */
@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class NightLife {
    private static final int AWAY = 1200;
    private static final Map<ServerPlayer, Theft> THEFTS = new WeakHashMap<>();
    /** The last night on which somebody tried it. */
    private static final Map<ServerPlayer, Long> TRIED = new WeakHashMap<>();

    private record Theft(UUID thief, int stones, long until) {}

    private NightLife() {}

    private static void say(ServerPlayer p, ChatFormatting color, String key, Object... args) { p.sendSystemMessage(Component.translatable("message.endlessheavens." + key, args).withStyle(color)); }

    // --- Knocking ---

    /** An empty hand against a door or a window. */
    @SubscribeEvent
    static void onKnock(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START || !p.getMainHandItem().isEmpty()) return;
        ServerLevel level = p.serverLevel();
        BlockState state = level.getBlockState(event.getPos());
        if (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof WindowBlock) knock(p, event.getPos());
    }

    /** Returns how many people got up. */
    public static int knock(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        if (!Hours.count(level) || !Hours.isDark(level) || CityLogic.here(p) == Spot.NOWHERE) return 0;
        level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 1.2F, 0.7F);
        int woken = Hours.wake(level, pos, 9, 1200, p);
        if (woken > 0) CultivationLogic.hint(p, "knock");
        return woken;
    }

    // --- Thieves ---

    static void tick(ServerPlayer p, Spot here) {
        Theft t = THEFTS.get(p);
        long now = p.serverLevel().getGameTime();
        if (t != null) {
            boolean near = p.serverLevel().getEntity(t.thief) instanceof Citizen c && c.isAlive() && c.distanceToSqr(p) < 48 * 48;
            if (near && now < t.until) return;
            if (p.serverLevel().getEntity(t.thief) instanceof Citizen c) c.leave();
            THEFTS.remove(p);
            say(p, ChatFormatting.GRAY, "thief_gone");
            return;
        }
        double often = Config.NIGHT_THIEVES.get();
        if (often <= 0 || here == Spot.NOWHERE || here.radius() < 50 || p.isCreative() || !Hours.count(p.level()) || !Hours.isDark(p.level()) || TRIED.getOrDefault(p, -1L) == CityLogic.day(p)) return;
        if (p.getRandom().nextDouble() * 200 > often || !p.onGround() || p.isPassenger() || Purse.count(p) < 12 || Festivals.isBusy(p) || !dev.endlessheavens.story.StoryLogic.isFree(p)) return;
        // Where a lantern of the watch shines, nobody dares
        if (!p.serverLevel().getEntitiesOfClass(Citizen.class, p.getBoundingBox().inflate(13, 5, 13), c -> c.getKind() == Citizen.Kind.GUARD).isEmpty()) return;
        steal(p);
    }

    public static Citizen steal(ServerPlayer p) {
        TRIED.put(p, CityLogic.day(p));
        ServerLevel level = p.serverLevel();
        int stones = Mth.clamp(Purse.count(p) / 12, 3, 60);
        Purse.take(p, stones);
        Citizen c = Citizen.actor(level, "beggar", Component.translatable("role.endlessheavens.pickpocket"), SectLogic.openSpot(level, p.blockPosition(), 3, p.getRandom()), Citizen.Errand.FLEE, p);
        THEFTS.put(p, new Theft(c.getUUID(), stones, level.getGameTime() + AWAY));
        say(p, ChatFormatting.RED, "thief_struck", stones);
        level.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1, 1.3F);
        return c;
    }

    /** A hand on the shoulder. Null: this one has stolen nothing from the player. */
    @Nullable
    public static Page caught(ServerPlayer p, Citizen c) {
        Theft t = THEFTS.get(p);
        if (t == null || !t.thief.equals(c.getUUID())) return null;
        THEFTS.remove(p);
        c.leave();
        Purse.give(p, t.stones);
        CityLogic.addRepute(p, CityLogic.here(p), 3);
        return Page.of("thief_caught." + p.getRandom().nextInt(2), t.stones).leave();
    }
}
