package dev.endlessheavens.network;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Meridian;
import dev.endlessheavens.technique.Combat;
import dev.endlessheavens.technique.Technique;
import dev.endlessheavens.technique.Techniques;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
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
    public enum Action { MEDITATE, TECHNIQUE, GUARD, ASSIGN, BREAKTHROUGH, OPEN_MERIDIAN }

    public record ActionPayload(int action, int a, int b) implements CustomPacketPayload {
        public static final Type<ActionPayload> TYPE = new Type<>(EndlessHeavens.id("action"));
        public static final StreamCodec<ByteBuf, ActionPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ActionPayload::action,
                ByteBufCodecs.VAR_INT, ActionPayload::a, ByteBufCodecs.VAR_INT, ActionPayload::b, ActionPayload::new);

        @Override
        public Type<ActionPayload> type() { return TYPE; }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("3");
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

    public static void sync(ServerPlayer player, Cultivation c) {
        if (player.connection != null && player.connection.hasChannel(SyncPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new SyncPayload(c.save()));
        }
    }
}
