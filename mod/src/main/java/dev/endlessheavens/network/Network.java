package dev.endlessheavens.network;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Meridian;
import dev.endlessheavens.technique.Combat;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import dev.endlessheavens.client.EndlessHeavensClient;
import dev.endlessheavens.craft.Minigame;
import dev.endlessheavens.cultivation.Flight;
import dev.endlessheavens.cultivation.Soul;
import dev.endlessheavens.sect.Dialogue;
import net.minecraft.world.item.ItemStack;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = EndlessHeavens.MODID)
public final class Network {
    private Network() {}

    /** Server to client: the player's own cultivation, for the HUD and screens. */
    public record SyncPayload(CompoundTag data) implements CustomPacketPayload {
        public static final Type<SyncPayload> TYPE = new Type<>(EndlessHeavens.id("sync"));
        public static final StreamCodec<ByteBuf, SyncPayload> CODEC = ByteBufCodecs.COMPOUND_TAG.map(SyncPayload::new, SyncPayload::data);

        @Override
        public Type<SyncPayload> type() { return TYPE; }
    }

    /** What a key press or button asks for. The server decides whether it is allowed. */
    public enum Action { MEDITATE, TECHNIQUE, GUARD, ASSIGN, BREAKTHROUGH, OPEN_MERIDIAN, DIALOGUE, MINIGAME, FLY, SOUL }

    public record ActionPayload(int action, int a, int b) implements CustomPacketPayload {
        public static final Type<ActionPayload> TYPE = new Type<>(EndlessHeavens.id("action"));
        public static final StreamCodec<ByteBuf, ActionPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ActionPayload::action,
                ByteBufCodecs.VAR_INT, ActionPayload::a, ByteBufCodecs.VAR_INT, ActionPayload::b, ActionPayload::new);

        @Override
        public Type<ActionPayload> type() { return TYPE; }
    }

    /** Server to client: one page of a conversation. "enabled" has one bit per answer. */
    public record DialoguePayload(int speaker, Component name, Component text, List<Component> options, int enabled, List<ItemStack> icons) implements CustomPacketPayload {
        public static final Type<DialoguePayload> TYPE = new Type<>(EndlessHeavens.id("dialogue"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DialoguePayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, DialoguePayload::speaker,
                ComponentSerialization.STREAM_CODEC, DialoguePayload::name, ComponentSerialization.STREAM_CODEC, DialoguePayload::text,
                ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(16)), DialoguePayload::options, ByteBufCodecs.VAR_INT, DialoguePayload::enabled,
                ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(16)), DialoguePayload::icons, DialoguePayload::new);

        @Override
        public Type<DialoguePayload> type() { return TYPE; }
    }

    /** Server to client: this player starts or stops riding a sword. */
    public record FlightPayload(int player, boolean flying) implements CustomPacketPayload {
        public static final Type<FlightPayload> TYPE = new Type<>(EndlessHeavens.id("flight"));
        public static final StreamCodec<ByteBuf, FlightPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, FlightPayload::player, ByteBufCodecs.BOOL, FlightPayload::flying, FlightPayload::new);

        @Override
        public Type<FlightPayload> type() { return TYPE; }
    }

    /** Server to client: the realm of another player. */
    public record RealmPayload(int player, int realm, int stage) implements CustomPacketPayload {
        public static final Type<RealmPayload> TYPE = new Type<>(EndlessHeavens.id("realm"));
        public static final StreamCodec<ByteBuf, RealmPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, RealmPayload::player, ByteBufCodecs.VAR_INT, RealmPayload::realm, ByteBufCodecs.VAR_INT, RealmPayload::stage, RealmPayload::new);

        @Override
        public Type<RealmPayload> type() { return TYPE; }
    }

    /** Server to client: starts a small skill game. */
    public record MinigamePayload(int kind, int difficulty, Component title) implements CustomPacketPayload {
        public static final Type<MinigamePayload> TYPE = new Type<>(EndlessHeavens.id("minigame"));
        public static final StreamCodec<RegistryFriendlyByteBuf, MinigamePayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, MinigamePayload::kind,
                ByteBufCodecs.VAR_INT, MinigamePayload::difficulty, ComponentSerialization.STREAM_CODEC, MinigamePayload::title, MinigamePayload::new);

        @Override
        public Type<MinigamePayload> type() { return TYPE; }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("8");
        registrar.playToClient(RealmPayload.TYPE, RealmPayload.CODEC, (payload, context) -> EndlessHeavensClient.setRealm(payload));
        registrar.playToClient(FlightPayload.TYPE, FlightPayload.CODEC, (payload, context) -> EndlessHeavensClient.setFlying(payload));
        registrar.playToClient(MinigamePayload.TYPE, MinigamePayload.CODEC, (payload, context) -> EndlessHeavensClient.openMinigame(payload));
        registrar.playToClient(DialoguePayload.TYPE, DialoguePayload.CODEC, (payload, context) -> EndlessHeavensClient.openDialogue(payload));
        registrar.playToClient(SyncPayload.TYPE, SyncPayload.CODEC, (payload, context) -> {
            Cultivation received = Cultivation.load(payload.data);
            received.wallRunTicks = context.player().getData(EndlessHeavens.CULTIVATION).wallRunTicks; // counted by the client itself
            context.player().setData(EndlessHeavens.CULTIVATION, received);
        });
        registrar.playToServer(ActionPayload.TYPE, ActionPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player && payload.action >= 0 && payload.action < Action.values().length) {
                handle(player, Action.values()[payload.action], payload.a, payload.b);
            }
        });
    }

    private static void handle(ServerPlayer player, Action action, int a, int b) {
        switch (action) {
            case MEDITATE -> CultivationLogic.toggleMeditation(player);
            case TECHNIQUE -> Techniques.use(player, a);
            case GUARD -> Combat.setGuard(player, a == 1);
            case ASSIGN -> {
                if (b >= 0 && b < Technique.values().length) CultivationLogic.get(player).assign(a, Technique.values()[b]);
            }
            case SOUL -> Soul.toggle(player);
            case FLY -> Flight.toggle(player);
            case MINIGAME -> Minigame.finish(player, a);
            case DIALOGUE -> Dialogue.choose(player, a);
            case BREAKTHROUGH -> CultivationLogic.tryBreakthrough(player);
            case OPEN_MERIDIAN -> {
                if (a >= 0 && a < Meridian.ALL.length) CultivationLogic.openMeridian(player, Meridian.ALL[a], b);
            }
        }
    }

    /** Client side only. */
    public static void send(Action action, int a, int b) {
        PacketDistributor.sendToServer(new ActionPayload(action.ordinal(), a, b));
    }

    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload.type())) PacketDistributor.sendToPlayer(player, payload);
    }

    public static void sync(ServerPlayer player, Cultivation c) {
        send(player, new SyncPayload(c.save()));
    }
}
