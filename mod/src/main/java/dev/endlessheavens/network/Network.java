package dev.endlessheavens.network;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.technique.QiPalm;
import io.netty.buffer.ByteBuf;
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

    /** Server to client: the player's own cultivation, for the HUD. */
    public record SyncPayload(int realm, int stage, float qi, float progress) implements CustomPacketPayload {
        public static final Type<SyncPayload> TYPE = new Type<>(EndlessHeavens.id("sync"));
        public static final StreamCodec<ByteBuf, SyncPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SyncPayload::realm, ByteBufCodecs.VAR_INT, SyncPayload::stage,
                ByteBufCodecs.FLOAT, SyncPayload::qi, ByteBufCodecs.FLOAT, SyncPayload::progress, SyncPayload::new);

        @Override
        public Type<SyncPayload> type() { return TYPE; }
    }

    /** Client to server: a key was pressed. The server decides whether it is allowed. */
    public record ActionPayload(int action) implements CustomPacketPayload {
        public static final int MEDITATE = 0;
        public static final int QI_PALM = 1;
        public static final int BREAKTHROUGH = 2;
        public static final Type<ActionPayload> TYPE = new Type<>(EndlessHeavens.id("action"));
        public static final StreamCodec<ByteBuf, ActionPayload> CODEC =
                ByteBufCodecs.VAR_INT.map(ActionPayload::new, ActionPayload::action);

        @Override
        public Type<ActionPayload> type() { return TYPE; }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(SyncPayload.TYPE, SyncPayload.CODEC, (payload, context) ->
                context.player().setData(EndlessHeavens.CULTIVATION,
                        new Cultivation(payload.realm, payload.stage, payload.qi, payload.progress)));
        registrar.playToServer(ActionPayload.TYPE, ActionPayload.CODEC, (payload, context) -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            switch (payload.action) {
                case ActionPayload.MEDITATE -> CultivationLogic.toggleMeditation(player);
                case ActionPayload.QI_PALM -> QiPalm.tryUse(player);
                case ActionPayload.BREAKTHROUGH -> CultivationLogic.tryBreakthrough(player);
                default -> { }
            }
        });
    }

    public static void sync(ServerPlayer player, Cultivation c) {
        if (player.connection != null && player.connection.hasChannel(SyncPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new SyncPayload(c.realm().ordinal(), c.stage(), c.qi(), c.progress()));
        }
    }
}
