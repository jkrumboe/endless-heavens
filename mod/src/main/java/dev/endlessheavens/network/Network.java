package dev.endlessheavens.network;

import dev.endlessheavens.sect.Shop;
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
import dev.endlessheavens.item.ScrollItem;
import dev.endlessheavens.sect.Dialogue;
import net.minecraft.world.InteractionHand;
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
    public enum Action { MEDITATE, TECHNIQUE, GUARD, ASSIGN, BREAKTHROUGH, OPEN_MERIDIAN, DIALOGUE, MINIGAME, FLY, SOUL, BUY, SELL, LEAVE_SHOP, STUDY, BIRTH, CRAFT, DELIVER, BOARD, UNSEAL, ABANDON, PRESENCE, MAP, MAP_GO, MAP_POINT, MAP_STEP, MAP_LOCK, RING }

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

    public record ShopEntry(ItemStack item, int price, int most, Component note) {
        static final StreamCodec<RegistryFriendlyByteBuf, ShopEntry> CODEC = StreamCodec.composite(ItemStack.OPTIONAL_STREAM_CODEC, ShopEntry::item, ByteBufCodecs.VAR_INT, ShopEntry::price,
                ByteBufCodecs.VAR_INT, ShopEntry::most, ComponentSerialization.STREAM_CODEC, ShopEntry::note, ShopEntry::new);
    }

    /** Who stands behind a counter, and what they are paid with. */
    public record ShopHead(int seller, Component name, Component greeting, int currency, int balance) {
        static final StreamCodec<RegistryFriendlyByteBuf, ShopHead> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ShopHead::seller, ComponentSerialization.STREAM_CODEC, ShopHead::name,
                ComponentSerialization.STREAM_CODEC, ShopHead::greeting, ByteBufCodecs.VAR_INT, ShopHead::currency, ByteBufCodecs.VAR_INT, ShopHead::balance, ShopHead::new);
    }

    /** Server to client: everything on a counter. flags: 1 the seller also buys, 2 there is a page to go back to. */
    public record ShopPayload(ShopHead head, List<ShopEntry> goods, List<ShopEntry> wanted, int flags) implements CustomPacketPayload {
        public static final Type<ShopPayload> TYPE = new Type<>(EndlessHeavens.id("shop"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ShopPayload> CODEC = StreamCodec.composite(ShopHead.CODEC, ShopPayload::head, ShopEntry.CODEC.apply(ByteBufCodecs.list(64)), ShopPayload::goods,
                ShopEntry.CODEC.apply(ByteBufCodecs.list(64)), ShopPayload::wanted, ByteBufCodecs.VAR_INT, ShopPayload::flags, ShopPayload::new);

        @Override
        public Type<ShopPayload> type() { return TYPE; }
    }

    /** Server to client: this player starts or stops riding a sword. */
    public record FlightPayload(int player, boolean flying) implements CustomPacketPayload {
        public static final Type<FlightPayload> TYPE = new Type<>(EndlessHeavens.id("flight"));
        public static final StreamCodec<ByteBuf, FlightPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, FlightPayload::player, ByteBufCodecs.BOOL, FlightPayload::flying, FlightPayload::new);

        @Override
        public Type<FlightPayload> type() { return TYPE; }
    }

    /** Server to client: the realm of another player, as far as this one can tell, and whether they show it. See Presence. */
    public record RealmPayload(int player, int realm, int presence) implements CustomPacketPayload {
        public static final Type<RealmPayload> TYPE = new Type<>(EndlessHeavens.id("realm"));
        public static final StreamCodec<ByteBuf, RealmPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, RealmPayload::player, ByteBufCodecs.VAR_INT, RealmPayload::realm, ByteBufCodecs.VAR_INT, RealmPayload::presence, RealmPayload::new);

        @Override
        public Type<RealmPayload> type() { return TYPE; }
    }

    /** Server to client: how far the testing stone has come. -1 means not known yet. */
    public record CeremonyPayload(int stage, int element, int lit, int grade, List<Integer> minor, int body) implements CustomPacketPayload {
        public enum Stage { START, RUNE, SILENCE, REVEAL, BODY, END }
        public static final Type<CeremonyPayload> TYPE = new Type<>(EndlessHeavens.id("ceremony"));
        public static final StreamCodec<ByteBuf, CeremonyPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, CeremonyPayload::stage, ByteBufCodecs.VAR_INT, CeremonyPayload::element,
                ByteBufCodecs.VAR_INT, CeremonyPayload::lit, ByteBufCodecs.VAR_INT, CeremonyPayload::grade, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(8)), CeremonyPayload::minor,
                ByteBufCodecs.VAR_INT, CeremonyPayload::body, CeremonyPayload::new);

        @Override
        public Type<CeremonyPayload> type() { return TYPE; }
    }

    /** Server to client: something to read, on a scroll. */
    public record StoryPayload(Component title, Component line, List<Component> text) implements CustomPacketPayload {
        public static final Type<StoryPayload> TYPE = new Type<>(EndlessHeavens.id("story"));
        public static final StreamCodec<RegistryFriendlyByteBuf, StoryPayload> CODEC = StreamCodec.composite(ComponentSerialization.STREAM_CODEC, StoryPayload::title, ComponentSerialization.STREAM_CODEC, StoryPayload::line,
                ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(8)), StoryPayload::text, StoryPayload::new);

        @Override
        public Type<StoryPayload> type() { return TYPE; }
    }

    /** Server to client: the player stands at a cauldron or a forge. */
    public record WorkshopPayload(int craft, boolean inTown) implements CustomPacketPayload {
        public static final Type<WorkshopPayload> TYPE = new Type<>(EndlessHeavens.id("workshop"));
        public static final StreamCodec<ByteBuf, WorkshopPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, WorkshopPayload::craft, ByteBufCodecs.BOOL, WorkshopPayload::inTown, WorkshopPayload::new);

        @Override
        public Type<WorkshopPayload> type() { return TYPE; }
    }

    /** Server to client: a game of Go or chess, as the list of everything played so far. side: 0, 1, or -1 for those who only watch. */
    public record BoardPayload(net.minecraft.core.BlockPos pos, int game, int side, List<Integer> moves, Component first, Component second, int stake, int result, Component note) implements CustomPacketPayload {
        public static final Type<BoardPayload> TYPE = new Type<>(EndlessHeavens.id("board"));
        public static final StreamCodec<RegistryFriendlyByteBuf, BoardPayload> CODEC = StreamCodec.of((buf, b) -> {
            buf.writeBlockPos(b.pos).writeVarInt(b.game).writeVarInt(b.side + 1);
            buf.writeCollection(b.moves, (o, n) -> o.writeVarInt(n));
            ComponentSerialization.STREAM_CODEC.encode(buf, b.first);
            ComponentSerialization.STREAM_CODEC.encode(buf, b.second);
            buf.writeVarInt(b.stake).writeVarInt(b.result + 1);
            ComponentSerialization.STREAM_CODEC.encode(buf, b.note);
        }, buf -> new BoardPayload(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt() - 1, buf.readList(o -> o.readVarInt()), ComponentSerialization.STREAM_CODEC.decode(buf),
                ComponentSerialization.STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readVarInt() - 1, ComponentSerialization.STREAM_CODEC.decode(buf)));

        @Override
        public Type<BoardPayload> type() { return TYPE; }
    }

    /** Server to client: the work begins. */
    public record CraftPayload(int craft, int recipe, int method, float difficulty, int secrets, long seed, List<ItemStack> goods, List<Integer> shape) implements CustomPacketPayload {
        public static final Type<CraftPayload> TYPE = new Type<>(EndlessHeavens.id("craft"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CraftPayload> CODEC = StreamCodec.of((buf, c) -> {
            buf.writeVarInt(c.craft).writeVarInt(c.recipe).writeVarInt(c.method);
            buf.writeFloat(c.difficulty);
            buf.writeVarInt(c.secrets);
            buf.writeLong(c.seed);
            ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, c.goods);
            buf.writeCollection(c.shape, (b, n) -> b.writeVarInt(n));
        }, buf -> new CraftPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readFloat(), buf.readVarInt(), buf.readLong(), ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf), buf.readList(b -> b.readVarInt())));

        @Override
        public Type<CraftPayload> type() { return TYPE; }
    }

    /** Server to client: a new character may choose where to be born. */
    public record BirthPayload() implements CustomPacketPayload {
        public static final Type<BirthPayload> TYPE = new Type<>(EndlessHeavens.id("birth"));
        public static final StreamCodec<ByteBuf, BirthPayload> CODEC = StreamCodec.unit(new BirthPayload());

        @Override
        public Type<BirthPayload> type() { return TYPE; }
    }

    /** Server to client: how the rings of a seal stand. hint: the best turn, see SealRings, or -1. */
    public record UnsealPayload(int tier, List<Integer> at, List<Integer> links, int strain, int bears, int news, int hint, Component name) implements CustomPacketPayload {
        public static final Type<UnsealPayload> TYPE = new Type<>(EndlessHeavens.id("unseal"));
        public static final StreamCodec<RegistryFriendlyByteBuf, UnsealPayload> CODEC = StreamCodec.of((buf, s) -> {
            buf.writeVarInt(s.tier);
            buf.writeCollection(s.at, (b, n) -> b.writeVarInt(n));
            buf.writeCollection(s.links, (b, n) -> b.writeVarInt(n + 1));
            buf.writeVarInt(s.strain).writeVarInt(s.bears).writeVarInt(s.news).writeVarInt(s.hint + 1);
            ComponentSerialization.STREAM_CODEC.encode(buf, s.name);
        }, buf -> new UnsealPayload(buf.readVarInt(), buf.readList(b -> b.readVarInt()), buf.readList(b -> b.readVarInt() - 1), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt() - 1,
                ComponentSerialization.STREAM_CODEC.decode(buf)));

        @Override
        public Type<UnsealPayload> type() { return TYPE; }
    }

    /** Server to client: Qi may be led into a channel. risk runs from 0 to 100. */
    public record MeridianPayload(int meridian, int choice, int risk) implements CustomPacketPayload {
        public static final Type<MeridianPayload> TYPE = new Type<>(EndlessHeavens.id("meridian"));
        public static final StreamCodec<ByteBuf, MeridianPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, MeridianPayload::meridian, ByteBufCodecs.VAR_INT, MeridianPayload::choice, ByteBufCodecs.VAR_INT, MeridianPayload::risk, MeridianPayload::new);

        @Override
        public Type<MeridianPayload> type() { return TYPE; }
    }

    /** Server to client: starts a small skill game. */
    public record MinigamePayload(int difficulty, Component title) implements CustomPacketPayload {
        public static final Type<MinigamePayload> TYPE = new Type<>(EndlessHeavens.id("minigame"));
        public static final StreamCodec<RegistryFriendlyByteBuf, MinigamePayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, MinigamePayload::difficulty, ComponentSerialization.STREAM_CODEC, MinigamePayload::title, MinigamePayload::new);

        @Override
        public Type<MinigamePayload> type() { return TYPE; }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("18");
        registrar.playToClient(StoryPayload.TYPE, StoryPayload.CODEC, (payload, context) -> EndlessHeavensClient.openStory(payload));
        registrar.playToClient(BirthPayload.TYPE, BirthPayload.CODEC, (payload, context) -> EndlessHeavensClient.openBirth());
        registrar.playToClient(ShopPayload.TYPE, ShopPayload.CODEC, (payload, context) -> EndlessHeavensClient.openShop(payload));
        registrar.playToClient(CeremonyPayload.TYPE, CeremonyPayload.CODEC, (payload, context) -> EndlessHeavensClient.ceremony(payload));
        registrar.playToClient(RealmPayload.TYPE, RealmPayload.CODEC, (payload, context) -> EndlessHeavensClient.setRealm(payload));
        registrar.playToClient(FlightPayload.TYPE, FlightPayload.CODEC, (payload, context) -> EndlessHeavensClient.setFlying(payload));
        registrar.playToClient(BoardPayload.TYPE, BoardPayload.CODEC, (payload, context) -> EndlessHeavensClient.openBoard(payload));
        registrar.playToClient(WorkshopPayload.TYPE, WorkshopPayload.CODEC, (payload, context) -> EndlessHeavensClient.openWorkshop(payload));
        registrar.playToClient(CraftPayload.TYPE, CraftPayload.CODEC, (payload, context) -> EndlessHeavensClient.openCraft(payload));
        registrar.playToClient(UnsealPayload.TYPE, UnsealPayload.CODEC, (payload, context) -> EndlessHeavensClient.openSeal(payload));
        registrar.playToClient(MeridianPayload.TYPE, MeridianPayload.CODEC, (payload, context) -> EndlessHeavensClient.openMeridian(payload));
        registrar.playToClient(MinigamePayload.TYPE, MinigamePayload.CODEC, (payload, context) -> EndlessHeavensClient.openMinigame(payload));
        registrar.playToClient(DialoguePayload.TYPE, DialoguePayload.CODEC, (payload, context) -> EndlessHeavensClient.openDialogue(payload));
        registrar.playToClient(SyncPayload.TYPE, SyncPayload.CODEC, (payload, context) -> {
            Cultivation received = Cultivation.load(payload.data);
            received.wallRunTicks = context.player().getData(EndlessHeavens.CULTIVATION).wallRunTicks; // counted by the client itself
            context.player().setData(EndlessHeavens.CULTIVATION, received);
        });
        registrar.playToClient(dev.endlessheavens.map.MapNet.MapPayload.TYPE, dev.endlessheavens.map.MapNet.MapPayload.CODEC, (payload, context) -> EndlessHeavensClient.openMap(payload));
        registrar.playToClient(dev.endlessheavens.map.MapNet.LandPayload.TYPE, dev.endlessheavens.map.MapNet.LandPayload.CODEC, (payload, context) -> EndlessHeavensClient.mapLand(payload));
        registrar.playToServer(dev.endlessheavens.map.MapNet.AskPayload.TYPE, dev.endlessheavens.map.MapNet.AskPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) dev.endlessheavens.map.WorldMap.ask(player, payload);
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
            case MINIGAME -> Minigame.finish(player, a, b);
            case CRAFT -> dev.endlessheavens.craft.Workshop.make(player, a, b);
            case BOARD -> dev.endlessheavens.board.BoardEntity.act(player, a);
            case UNSEAL -> dev.endlessheavens.seal.Unsealing.act(player, a, b);
            case ABANDON -> dev.endlessheavens.city.Jobs.abandon(player, a);
            case PRESENCE -> dev.endlessheavens.cultivation.Presence.toggle(player, dev.endlessheavens.cultivation.Presence.Mode.byIndex(a));
            case MAP -> dev.endlessheavens.map.WorldMap.look(player);
            case MAP_GO -> dev.endlessheavens.map.WorldMap.travel(player, a);
            case MAP_POINT -> dev.endlessheavens.map.WorldMap.point(player, a, b - 1);
            case MAP_STEP -> dev.endlessheavens.map.WorldMap.step(player, a, b);
            case MAP_LOCK -> dev.endlessheavens.map.WorldMap.lock(player);
            case RING -> dev.endlessheavens.item.RingMenu.act(player, a, b);
            case DELIVER -> dev.endlessheavens.craft.Workshop.deliver(player, a);
            case BUY -> Shop.buy(player, a, b);
            case SELL -> Shop.sell(player, a, b);
            case LEAVE_SHOP -> Shop.leave(player, a == 1);
            case STUDY -> ScrollItem.study(player, a == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
            case BIRTH -> dev.endlessheavens.cultivation.Births.begin(player, a);
            case DIALOGUE -> Dialogue.choose(player, a);
            case BREAKTHROUGH -> CultivationLogic.tryBreakthrough(player, a == 1);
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
