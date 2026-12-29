package dev.endlessheavens.map;

import dev.endlessheavens.EndlessHeavens;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** What server and client tell each other about the map. */
public final class MapNet {
    private MapNet() {}

    /** flags: see WorldMap. price: -1 if there is no way to travel there from here. radius: only for stars and lands, which are drawn as discs. */
    public record Entry(int world, int x, int z, String kind, Component name, Component note, int price, int flags, String site, int turned, int radius, int color) {
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.of((buf, e) -> {
            buf.writeVarInt(e.world).writeInt(e.x).writeInt(e.z);
            buf.writeUtf(e.kind);
            ComponentSerialization.STREAM_CODEC.encode(buf, e.name);
            ComponentSerialization.STREAM_CODEC.encode(buf, e.note);
            buf.writeVarInt(e.price + 1).writeVarInt(e.flags);
            buf.writeUtf(e.site);
            buf.writeVarInt(e.turned).writeVarInt(e.radius).writeInt(e.color);
        }, buf -> new Entry(buf.readVarInt(), buf.readInt(), buf.readInt(), buf.readUtf(), ComponentSerialization.STREAM_CODEC.decode(buf), ComponentSerialization.STREAM_CODEC.decode(buf),
                buf.readVarInt() - 1, buf.readVarInt(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readInt()));
        public boolean is(int flag) { return (flags & flag) != 0; }
    }

    /** here: the world the player is in, or -1 if it is on no map. worlds: one bit for each that they have been to. */
    public record MapPayload(int mode, Component title, Component line, int here, int worlds, int stones, List<Entry> entries) implements CustomPacketPayload {
        public static final Type<MapPayload> TYPE = new Type<>(EndlessHeavens.id("map"));
        public static final StreamCodec<RegistryFriendlyByteBuf, MapPayload> CODEC = StreamCodec.of((buf, m) -> {
            buf.writeVarInt(m.mode);
            ComponentSerialization.STREAM_CODEC.encode(buf, m.title);
            ComponentSerialization.STREAM_CODEC.encode(buf, m.line);
            buf.writeVarInt(m.here + 1).writeVarInt(m.worlds).writeVarInt(m.stones);
            buf.writeCollection(m.entries, (b, e) -> Entry.CODEC.encode((RegistryFriendlyByteBuf) b, e));
        }, buf -> new MapPayload(buf.readVarInt(), ComponentSerialization.STREAM_CODEC.decode(buf), ComponentSerialization.STREAM_CODEC.decode(buf), buf.readVarInt() - 1, buf.readVarInt(), buf.readVarInt(),
                buf.readList(b -> Entry.CODEC.decode((RegistryFriendlyByteBuf) b))));

        @Override
        public Type<MapPayload> type() { return TYPE; }
    }

    /** Client to server: what does the land look like there? */
    public record AskPayload(int world, int x, int z) implements CustomPacketPayload {
        public static final Type<AskPayload> TYPE = new Type<>(EndlessHeavens.id("map_ask"));
        public static final StreamCodec<ByteBuf, AskPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, AskPayload::world, ByteBufCodecs.INT, AskPayload::x, ByteBufCodecs.INT, AskPayload::z, AskPayload::new);

        @Override
        public Type<AskPayload> type() { return TYPE; }
    }

    /** Server to client: a square of land, see Terrain. Empty if nobody has told the player about it. */
    public record LandPayload(int world, int x, int z, byte[] kinds, byte[] heights) implements CustomPacketPayload {
        public static final Type<LandPayload> TYPE = new Type<>(EndlessHeavens.id("map_land"));
        public static final StreamCodec<ByteBuf, LandPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, LandPayload::world, ByteBufCodecs.INT, LandPayload::x, ByteBufCodecs.INT, LandPayload::z,
                ByteBufCodecs.byteArray(8192), LandPayload::kinds, ByteBufCodecs.byteArray(8192), LandPayload::heights, LandPayload::new);

        @Override
        public Type<LandPayload> type() { return TYPE; }
    }
}
