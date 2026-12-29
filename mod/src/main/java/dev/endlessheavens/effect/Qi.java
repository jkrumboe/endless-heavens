package dev.endlessheavens.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.cultivation.SpiritRoot;
import dev.endlessheavens.technique.Technique;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's own particles. Pictures come from tools/particles.py, movement from client/QiParticle. */
public final class Qi {
    /** What a particle looks like and how it moves. */
    public enum Look {
        /** A tongue of Qi that rises and curls. */ WISP,
        /** A small light that drifts. */ MOTE,
        /** A light that spirals from (position + velocity) into the position. */ GATHER,
        /** A glowing character. */ RUNE,
        EMBER, DROP, LEAF, METAL, PEBBLE, SPARK, FROST, PETAL,
        /** Ink in water: dark, slow and soft. */ INK,
        MIST,
        /** Lies on the ground and grows to its size. */ RING,
        /** A formation circle that turns on the ground. */ SEAL,
        /** A crescent of sword light, flat, pointing where it flies. */ SLASH,
        /** A small sword of light, pointing where it flies, or down. */ SWORD,
        /** An opening lotus on the ground. */ LOTUS,
        /** A pillar of light. The size is its height. */ BEAM,
        /** A short bright flash with rays. */ FLARE,
        /** The seal of a technique. Lies on the ground, or stands upright across its velocity. The highest byte of the colour says which technique. */ SIGIL,
        /** The emblem of a technique, upright, large and moving. Without a sideways velocity it turns to the viewer. */ FIGURE,
        /** The ground breaks open. */ CRACK,
        /** Two plain circles, the first thing that Qi writes. */ CIRCLE,
        /** The eight trigrams around yin and yang, still without any characters. */ TRIGRAMS
    }

    /** Life 0 means the usual one for this look. */
    public record Option(Look look, int color, float size, int life) implements ParticleOptions {
        @Override
        public ParticleType<?> getType() { return HOLDERS.get(look).get(); }
    }

    private static final class Type extends ParticleType<Option> {
        private final MapCodec<Option> codec;
        private final StreamCodec<RegistryFriendlyByteBuf, Option> stream;

        Type(Look look) {
            super(look.ordinal() >= Look.RING.ordinal());
            codec = RecordCodecBuilder.mapCodec(i -> i.group(Codec.INT.optionalFieldOf("color", 0xFFFFFF).forGetter(Option::color),
                    Codec.FLOAT.optionalFieldOf("size", 1F).forGetter(Option::size), Codec.INT.optionalFieldOf("life", 0).forGetter(Option::life)).apply(i, (c, s, l) -> new Option(look, c, s, l)));
            stream = StreamCodec.composite(ByteBufCodecs.INT, Option::color, ByteBufCodecs.FLOAT, Option::size, ByteBufCodecs.VAR_INT, Option::life, (c, s, l) -> new Option(look, c, s, l));
        }

        @Override
        public MapCodec<Option> codec() { return codec; }
        @Override
        public StreamCodec<RegistryFriendlyByteBuf, Option> streamCodec() { return stream; }
    }

    public static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, EndlessHeavens.MODID);
    public static final Map<Look, DeferredHolder<ParticleType<?>, ParticleType<Option>>> HOLDERS = new EnumMap<>(Look.class);

    static { for (Look look : Look.values()) HOLDERS.put(look, TYPES.register(look.name().toLowerCase(Locale.ROOT), () -> new Type(look))); }

    /** The colour of Qi that has no element. */
    public static final int JADE = 0x7FF0D8, GOLD = 0xFFD877, BLOOD = 0xE02838, PALE = 0xDCEBFF, INK_COLOR = 0x1A1624;

    private Qi() {}

    public static Option of(Look look, int color, float size) { return new Option(look, color, size, 0); }
    public static Option of(Look look, int color, float size, int life) { return new Option(look, color, size, life); }

    /** What lies under those who move Qi. Beginners leave no trace, and every realm writes more. Null for nothing. */
    @javax.annotation.Nullable
    public static Look trace(Realm realm) {
        return switch (realm) {
            case BODY_TEMPERING -> null;
            case QI_AWAKENING -> Look.CIRCLE;
            case QI_TRANSFORMATION -> Look.TRIGRAMS;
            default -> Look.SEAL;
        };
    }

    /** The seal or figure of one technique. */
    public static Option of(Look look, Technique t, int color, float size, int life) { return new Option(look, color & 0xFFFFFF | t.ordinal() << 24, size, life); }

    public static int color(SpiritRoot element) { return element == SpiritRoot.NONE ? JADE : element.color; }

    /** What an element looks like when it moves. */
    public static Option of(SpiritRoot element, float size) {
        return of(switch (element) {
            case FIRE -> Look.EMBER;
            case WATER -> Look.DROP;
            case WOOD -> Look.LEAF;
            case METAL -> Look.METAL;
            case EARTH -> Look.PEBBLE;
            case LIGHTNING -> Look.SPARK;
            case ICE -> Look.FROST;
            case SHADOW -> Look.INK;
            default -> Look.WISP;
        }, element == SpiritRoot.SHADOW ? 0x4A2C70 : color(element), size);
    }

    // --- Sending ---

    public static void send(ServerLevel level, Option what, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        level.sendParticles(what, x, y, z, count, dx, dy, dz, speed);
    }

    /** Seen from much farther away than usual. */
    public static void far(ServerLevel level, Option what, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        for (ServerPlayer viewer : level.players()) level.sendParticles(viewer, what, true, x, y, z, count, dx, dy, dz, speed);
    }

    /** One particle that flies in a given direction. */
    public static void fly(ServerLevel level, Option what, double x, double y, double z, double vx, double vy, double vz) {
        level.sendParticles(what, x, y, z, 0, vx, vy, vz, 1);
    }

    /** Someone appears or disappears: mist and a few strokes of ink. */
    public static void vanish(ServerLevel level, Entity e, int amount) {
        double y = e.getY() + e.getBbHeight() * 0.5;
        send(level, of(Look.MIST, PALE, 1), e.getX(), y, e.getZ(), amount, 0.3, 0.6, 0.3, 0.03);
        send(level, of(Look.INK, INK_COLOR, 0.8F), e.getX(), y, e.getZ(), amount / 3, 0.25, 0.5, 0.25, 0.02);
    }

    /** Lights fly outwards and a ring runs over the ground. */
    public static void burst(ServerLevel level, double x, double y, double z, int color, int amount, double speed) {
        send(level, of(Look.MOTE, color, 1.2F), x, y + 1, z, amount, 0.3, 0.6, 0.3, speed);
        send(level, of(Look.RING, color, (float) (2 + 12 * speed)), x, y + 0.1, z, 1, 0, 0, 0, 0);
        send(level, of(Look.FLARE, color, 1.6F), x, y + 1, z, 1, 0, 0, 0, 0);
    }

    // --- Auras. Only called on the client ---

    /** Somebody lets it all out: a storm around the body, a circle below it, and from Golden Core on the ground gives way. */
    public static void flare(Level level, LivingEntity e, Realm realm, int color) {
        var random = e.getRandom();
        int r = realm.ordinal(), t = e.tickCount;
        double w = e.getBbWidth() * 0.6 + 0.35;
        for (int i = 0; i < 1 + r / 2; i++) { // flames that stand close around the body
            double a = random.nextDouble() * Math.PI * 2;
            level.addParticle(of(Look.WISP, random.nextInt(4) == 0 ? 0xFFFFFF : color, 0.9F + 0.12F * r, 14), e.getX() + Math.cos(a) * w, e.getY() + random.nextDouble() * 0.9, e.getZ() + Math.sin(a) * w, -Math.sin(a) * 0.03, 0.1 + 0.02 * r, Math.cos(a) * 0.03);
        }
        for (int i = 0; i < Math.min(3, 1 + r / 3); i++) { // two or three lights that race up a spiral
            double a = t * 0.35 + i * Math.PI * 2 / 3, up = (t * 0.06 + i / 3.0) % 1;
            level.addParticle(of(Look.MOTE, color, 0.9F, 12), e.getX() + Math.cos(a) * (w + 0.5 - up * 0.4), e.getY() + 0.1 + up * (e.getBbHeight() + 0.6), e.getZ() + Math.sin(a) * (w + 0.5 - up * 0.4), 0, 0.02, 0);
        }
        if (t % 24 == 0) level.addParticle(of(Look.RING, color, 2 + 0.7F * r, 22), e.getX(), e.getY() + 0.06, e.getZ(), 0, 0, 0);
        Look trace = trace(realm);
        if (trace != null && t % 40 == 0) level.addParticle(of(trace, color, 1.3F + 0.3F * r, 50), e.getX(), e.getY() + 0.05, e.getZ(), 0, 0, 0);
        if (r >= 3 && t % 5 == 0) level.addParticle(of(Look.PEBBLE, 0x9A9088, 1), e.getX() + random.nextGaussian() * 1.4, e.getY() + 0.1, e.getZ() + random.nextGaussian() * 1.4, 0, 0.16, 0);
        if (r >= 4 && t % 7 == 0) level.addParticle(of(Look.SPARK, 0xFFFFFF, 1.1F), e.getX() + random.nextGaussian() * 0.6, e.getY() + random.nextDouble() * 2.2, e.getZ() + random.nextGaussian() * 0.6, 0, 0, 0);
        if (r >= 5 && t % 10 == 0) level.addParticle(of(Look.RUNE, color, 1), e.getX() + random.nextGaussian(), e.getY() + 0.4 + random.nextDouble() * 1.4, e.getZ() + random.nextGaussian(), 0, 0.03, 0);
    }

    /** Somebody sits and breathes: in for four seconds, out for four. */
    public static void breath(Level level, LivingEntity e, Realm realm, int color, double ground) {
        int r = realm.ordinal(), t = e.tickCount, phase = t % 160;
        var random = e.getRandom();
        double x = e.getX(), y = ground, z = e.getZ();
        Vec3 look = Vec3.directionFromRotation(0, e.yBodyRot);
        if (phase < 80) { // it runs along the ground, up the back and into the chest
            if (t % 4 == 0) level.addParticle(of(Look.GATHER, color, 0.8F), x, y + 0.75, z, random.nextGaussian() * 0.9, -0.55, random.nextGaussian() * 0.9);
        } else if (t % 6 == 0) level.addParticle(of(Look.MIST, PALE, 0.45F), x + look.x * 0.35, y + 1.15, z + look.z * 0.35, look.x * 0.03, 0.004, look.z * 0.03);
        for (int side = -1; side <= 1; side += 2) if (t % 9 == (side + 1) * 2) // a small flame on each open hand
            level.addParticle(of(Look.WISP, color, 0.35F, 16), x + look.x * 0.42 - look.z * 0.36 * side, y + 0.5, z + look.z * 0.42 + look.x * 0.36 * side, 0, 0.012, 0);
        int lights = Math.max(0, r - 1); // one more in every realm, slowly, like planets
        for (int i = 0; i < Math.min(5, lights); i++) if (t % 2 == 0) {
            double a = t * 0.035 + i * Math.PI * 2 / lights;
            level.addParticle(of(Look.MOTE, i % 2 == 0 ? color : 0xFFFFFF, 0.6F, 14), x + Math.cos(a) * 1.05, y + 0.75 + Math.sin(a * 2) * 0.18, z + Math.sin(a) * 1.05, 0, 0, 0);
        }
    }

    /** Standing next to a cultivator should feel different for every realm. */
    public static void aura(Level level, LivingEntity e, Realm realm, SpiritRoot element, boolean leader) {
        var random = e.getRandom();
        int r = realm.ordinal(), color = element == SpiritRoot.NONE ? realm.color : color(element), t = e.tickCount;
        if (r == 0 && !leader) return;
        double w = e.getBbWidth() * 0.75;
        if (random.nextInt(Math.max(1, 14 - 3 * r)) == 0) { // Qi seeps out of the body
            double a = random.nextDouble() * Math.PI * 2;
            level.addParticle(of(element, 0.6F + 0.1F * r).look == Look.WISP ? of(Look.WISP, color, 0.6F + 0.1F * r) : of(element, 0.6F + 0.1F * r),
                    e.getX() + Math.cos(a) * w, e.getY() + random.nextDouble() * e.getBbHeight() * 0.6, e.getZ() + Math.sin(a) * w, 0, 0.015 + 0.006 * r, 0);
        }
        if (r >= 2 && t % 3 == 0) { // two lights circle the body
            double a = t * 0.14, up = 0.5 + 0.5 * Math.sin(t * 0.05);
            for (int i = 0; i < (r >= 4 ? 2 : 1); i++) level.addParticle(of(Look.MOTE, color, 0.55F, 16), e.getX() + Math.cos(a + i * Math.PI) * (w + 0.35), e.getY() + 0.2 + up * e.getBbHeight() * 0.9, e.getZ() + Math.sin(a + i * Math.PI) * (w + 0.35), 0, 0, 0);
        }
        if ((r >= 3 || leader) && t % 50 == 0 && e.onGround()) level.addParticle(of(leader ? Look.LOTUS : Look.RING, color, leader ? 1.1F : 1.3F, 50), e.getX(), e.getY() + 0.04, e.getZ(), 0, 0, 0);
        if (r >= 5 && t % 12 == 0) level.addParticle(of(Look.RUNE, color, 0.8F), e.getX() + random.nextGaussian() * 0.7, e.getY() + 0.4 + random.nextDouble(), e.getZ() + random.nextGaussian() * 0.7, 0, 0.02, 0);
    }
}
