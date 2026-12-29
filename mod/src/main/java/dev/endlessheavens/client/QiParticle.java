package dev.endlessheavens.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.effect.Qi.Look;
import dev.endlessheavens.technique.Technique;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Draws and moves everything from {@link Qi}. */
public class QiParticle extends TextureSheetParticle {
    /** GLOW adds up to white, which suits small sparks. COLOR covers what is behind it, so drawings keep their colour in front of a bright sky. */
    private static final ParticleRenderType GLOW = new Light(GlStateManager.DestFactor.ONE), COLOR = new Light(GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);

    private record Light(GlStateManager.DestFactor behind) implements ParticleRenderType {
        @Override
        public BufferBuilder begin(Tesselator t, TextureManager textures) {
            RenderSystem.depthMask(false);
            Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer(); // things that fly to whoever picks them up are drawn before and turn it off
            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, behind);
            return t.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public boolean isTranslucent() { return true; }
    }

    /** Shapes made of blocks. What is in front hides what is behind, or one would look into them. */
    private static final ParticleRenderType SHAPE = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(Tesselator t, TextureManager textures) {
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer(); // things that fly to whoever picks them up are drawn before and turn it off
            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            return t.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public boolean isTranslucent() { return true; }
    };

    private final Look look;
    /** For the shape of a technique. */
    private final Technique art;
    /** Whoever the shape goes along with, and where they stood when it appeared. */
    private net.minecraft.world.entity.LivingEntity owner;
    private net.minecraft.world.phys.Vec3 from;
    private final float size;
    private final float spin, phase;
    /** Stands instead of lying on the ground. */
    private final boolean upright;
    private final double tx, ty, tz, ox, oy, oz;
    private final Quaternionf facing = new Quaternionf();

    private QiParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, Qi.Option o, SpriteSet sprites) {
        super(level, x, y, z);
        look = o.look();
        xd = vx;
        yd = vy;
        zd = vz;
        hasPhysics = false;
        phase = random.nextFloat() * Mth.TWO_PI;
        // A sprite set can only be asked for a picture by its age, so that is what the number of the technique pretends to be
        art = look == Look.FIGURE ? Technique.values()[Math.min(o.color() >>> 24, Technique.values().length - 1)] : null;
        if (look == Look.SIGIL) setSprite(sprites.get(o.color() >>> 24, Technique.values().length - 1));
        else pickSprite(sprites);
        upright = look == Look.FIGURE || look == Look.SIGIL && vx * vx + vz * vz > 1e-6;
        float light = look.ordinal() >= Look.RING.ordinal() ? 1 : 0.86F + random.nextFloat() * 0.2F;
        rCol = Math.min(1, (o.color() >> 16 & 255) / 255F * light);
        gCol = Math.min(1, (o.color() >> 8 & 255) / 255F * light);
        bCol = Math.min(1, (o.color() & 255) / 255F * light);
        float base = 1, turn = 0;
        int life = 20;
        friction = 0.94F;
        switch (look) {
            case WISP -> { base = 0.26F; life = 24 + random.nextInt(14); yd += 0.012; turn = 0.02F; }
            case MOTE -> { base = 0.12F; life = 22 + random.nextInt(18); }
            case GATHER -> { base = 0.11F; life = 26 + random.nextInt(14); }
            case RUNE -> { base = 0.2F; life = 34 + random.nextInt(16); yd += 0.012; }
            case EMBER -> { base = 0.15F; life = 18 + random.nextInt(16); yd += 0.02; turn = 0.05F; }
            case DROP -> { base = 0.12F; life = 18 + random.nextInt(8); yd += 0.09; gravity = 0.45F; friction = 0.98F; }
            case LEAF, PETAL -> { base = 0.13F; life = 34 + random.nextInt(20); gravity = 0.035F; turn = 0.12F; }
            case METAL -> { base = 0.14F; life = 14 + random.nextInt(8); turn = 0.25F; }
            case PEBBLE -> { base = 0.1F; life = 22 + random.nextInt(12); yd += 0.1; gravity = 0.5F; turn = 0.2F; friction = 0.97F; hasPhysics = true; }
            case SPARK -> { base = 0.24F; life = 5 + random.nextInt(5); }
            case FROST -> { base = 0.13F; life = 30 + random.nextInt(16); gravity = 0.02F; turn = 0.05F; }
            case INK -> { base = 0.34F; life = 24 + random.nextInt(16); turn = 0.03F; friction = 0.9F; }
            case MIST -> { base = 0.42F; life = 26 + random.nextInt(18); turn = 0.015F; friction = 0.9F; }
            case RING -> { life = 14; still(); }
            case SEAL, CIRCLE, TRIGRAMS, LOTUS -> { life = 60; still(); }
            case SLASH -> { base = 1; life = 6; friction = 1; }
            case SWORD -> { base = 0.4F; life = 12; friction = 1; }
            case BEAM -> { life = 40; still(); }
            case FLARE -> { life = 9; still(); }
            case SIGIL, CRACK -> { life = 40; still(); }
            case FIGURE -> { life = 20; friction = isThrown() ? 1 : 0.96F; }
        }
        lifetime = o.life() > 0 ? o.life() : life;
        size = o.size() * base * (look.ordinal() >= Look.RING.ordinal() ? 1 : 0.8F + 0.4F * random.nextFloat());
        spin = turn * (random.nextBoolean() ? 1 : -1);
        if (turn != 0 && look != Look.WISP) roll = oRoll = phase;
        tx = x;
        ty = y;
        tz = z;
        ox = vx;
        oy = Math.abs(vy) * 0.6;
        oz = vz;
        if (look == Look.GATHER) {
            still();
            gather();
            xo = this.x;
            yo = this.y;
            zo = this.z;
        }
        if (look == Look.SLASH || look == Look.SWORD) aim(vx, vy, vz);
        else if (upright) { // the caster sees it the right way round
            double flat = Math.sqrt(vx * vx + vz * vz);
            facing.rotationYXZ(flat < 1e-5 ? 0 : (float) Math.atan2(-vx, -vz), look == Look.SIGIL || art == Technique.STAR_FALL || flat > 0.03 && isAimed() ? (float) Math.atan2(vy, flat) : 0, 0);
        }
        else if (isFlat()) facing.rotationX(-Mth.HALF_PI);
        if (art != null && follows()) {
            double best = 9;
            for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(x, y, z, x, y, z).inflate(1.6))) {
                double far = Math.hypot(e.getX() - x, e.getZ() - z);
                if (far >= best) continue;
                best = far;
                owner = e;
            }
            if (owner != null) from = owner.position();
        }
        alpha = 0;
        fade(0);
    }

    /** Moves exactly as fast as what it stands for. */
    private boolean isThrown() {
        return switch (art) {
            case STAR_FALL, PHOENIX_FLIGHT, WHITE_TIGER, HEAVEN_PALM, MOUNTAIN_SEAL, NINE_SUNS -> true;
            default -> false;
        };
    }
    /** Flies where the eyes look, also up and down. */
    private boolean isAimed() {
        return switch (art) {
            case QI_PALM, BLOOD_PALM, FINGER_RAY, TIGER_CLAWS, THOUSAND_FISTS, PHOENIX_FLIGHT -> true;
            default -> false;
        };
    }
    /** Goes along with whoever stands in it. */
    private boolean follows() {
        return switch (art) {
            case GOLDEN_BELL, IRON_BODY, PETAL_BLADES, CLOUD_HANDS, TURTLE_BREATH, CRANE_DIVE, SPIRIT_CHAINS, MOLTEN_BLADE -> true;
            default -> false;
        };
    }
    /** Degrees in a tick. */
    private float turning() {
        return switch (art) {
            case WHIRLWIND -> 17;
            case PETAL_BLADES -> 9;
            case SWORD_ARRAY -> 6;
            case AZURE_DRAGON -> -6; // head first
            case VOID_SWALLOW -> 5;
            case IRON_BODY, NINE_SUNS -> 3;
            case SPIRIT_CHAINS, STILL_WORLD -> 2;
            case DOMAIN, SPRING_RAIN, WORLD_TURNING -> 1;
            default -> 0;
        };
    }
    /** Grows out of the ground instead of out of nothing. */
    private boolean rises() {
        return switch (art) {
            case STONE_SPIKES, MAGMA_BURST, WILDFIRE, VERDANT_TIDE, ANCIENT_ROOTS, THORN_GARDEN, SWALLOWING_MIRE, STEAM_BURST -> true;
            default -> false;
        };
    }

    private void shape(VertexConsumer buffer, Camera camera, float partial) {
        var eye = camera.getPosition();
        float x = (float) (Mth.lerp(partial, xo, this.x) - eye.x), y = (float) (Mth.lerp(partial, yo, this.y) - eye.y), z = (float) (Mth.lerp(partial, zo, this.z) - eye.z), now = age + partial;
        Matrix4f m = new Matrix4f().translation(x, y, z);
        float strength = alpha * 0.94F;
        if (look == Look.SWORD) m.rotate(facing);
        else {
            if (camera.getEntity() instanceof net.minecraft.world.entity.LivingEntity && !camera.isDetached() && x * x + z * z < quadSize * quadSize && Math.abs(y) < quadSize * 1.3F) strength *= 0.16F; // nobody wants to look at a wall
            m.rotate(facing);
            if (turning() != 0) m.rotateY((float) Math.toRadians(turning() * now));
            if (art == Technique.GOLDEN_BELL || art == Technique.SOUL_CHIME) m.translate(0, quadSize, 0).rotateZ(0.16F * Mth.sin(now * 0.5F) * Math.max(0, 1 - now / 30)).translate(0, -quadSize, 0);
            else if (art == Technique.HEAVEN_SEVERING) m.translate(0, -0.9F * quadSize, 0).rotateX(-Mth.HALF_PI * cut(now / (lifetime * 0.55F))).translate(0, 0.9F * quadSize, 0); // falls ahead, around its hilt
            else if (art == Technique.MOLTEN_BLADE) m.rotateY(1.5F - 3 * cut(now / (lifetime * 0.7F))).rotateX(-Mth.HALF_PI).translate(0, 0.9F * quadSize, 0);
            else if (rises()) {
                float up = Math.min(1, 0.15F + now / 5);
                m.translate(0, -quadSize * (1 - up), 0).scale(1, up, 1);
            }
        }
        ArtMesh.get(look == Look.SWORD ? "sword" : art.getSerializedName()).draw(buffer, m.scale(quadSize), (int) (rCol * 255) << 16 | (int) (gCol * 255) << 8 | (int) (bCol * 255), strength, getU0(), getV0(), getU1() - getU0(), getV1() - getV0(), false);
    }
    /** Slowly at first, then all at once. */
    private static float cut(float t) { t = Mth.clamp(t, 0, 1); return t * t * t; }

    private void still() { xd = yd = zd = 0; }
    private boolean isFlat() { return look == Look.RING || look == Look.SEAL || look == Look.CIRCLE || look == Look.TRIGRAMS || look == Look.LOTUS || look == Look.CRACK || look == Look.SIGIL; }

    /** The pictures of blades point upwards. */
    private void aim(double vx, double vy, double vz) {
        double flat = Math.sqrt(vx * vx + vz * vz);
        if (flat + Math.abs(vy) < 1e-4) vy = -1;
        float yaw = (float) Math.atan2(-vx, -vz), pitch = (float) Math.atan2(vy, flat);
        facing.rotationYXZ(yaw, pitch - Mth.HALF_PI, 0);
        if (look == Look.SWORD) facing.rotateY(phase);
    }

    private void gather() {
        double t = Math.min(1, (double) age / lifetime), left = (1 - t) * (1 - t * 0.6), a = t * 3.2;
        double cos = Math.cos(a), sin = Math.sin(a);
        setPos(tx + (ox * cos - oz * sin) * left, ty + oy * left, tz + (ox * sin + oz * cos) * left);
    }

    @Override
    public void tick() {
        oRoll = roll;
        if (look == Look.GATHER) {
            xo = x;
            yo = y;
            zo = z;
            if (age++ >= lifetime) remove();
            else gather();
        } else {
            super.tick();
            if (owner != null) setPos(tx + owner.getX() - from.x, ty + owner.getY() - from.y, tz + owner.getZ() - from.z);
            if (look == Look.WISP || look == Look.MOTE || look == Look.INK || look == Look.MIST) { // drifts like smoke
                xd += Math.sin(age * 0.21 + phase) * 0.0016;
                zd += Math.cos(age * 0.17 + phase) * 0.0016;
            } else if (look == Look.LEAF || look == Look.PETAL || look == Look.FROST) {
                xd += Math.sin(age * 0.13 + phase) * 0.003;
                zd += Math.cos(age * 0.11 + phase) * 0.003;
            }
        }
        roll += spin;
    }

    /** Grows, glows and dies away. */
    private void fade(float partial) {
        float t = Mth.clamp((age + partial) / lifetime, 0, 1), in = Math.min(1, t * 6), out = Math.min(1, (1 - t) * 2.5F);
        float smooth = 1 - (1 - t) * (1 - t) * (1 - t);
        quadSize = size;
        alpha = in * out;
        switch (look) {
            case WISP -> quadSize = size * (0.6F + 0.7F * t);
            case MOTE, GATHER -> { quadSize = size * (0.8F + 0.25F * Mth.sin((age + partial) * 0.7F + phase)); }
            case EMBER -> { quadSize = size * (1 - 0.6F * t); alpha = in * out * (0.75F + 0.25F * Mth.sin((age + partial) * 1.9F + phase)); }
            case SPARK -> alpha = random.nextInt(4) == 0 ? 0.3F : 1;
            case INK -> { quadSize = size * (0.5F + 1.1F * smooth); alpha = 0.7F * in * out; }
            case MIST -> { quadSize = size * (0.6F + 1.2F * smooth); alpha = 0.42F * in * out; }
            case RING -> { quadSize = size * smooth; alpha = 1 - t * t; }
            case SEAL, CIRCLE, TRIGRAMS -> { quadSize = size * Math.min(1, 0.7F + t * 3); alpha = 0.85F * in * out; }
            case LOTUS -> { quadSize = size * (0.35F + 0.65F * Math.min(1, smooth * 1.6F)); alpha = 0.8F * in * out; }
            case SLASH -> alpha = 1 - t * t;
            case FLARE -> { quadSize = size * (0.4F + 0.8F * smooth); alpha = 1 - t; }
            case BEAM -> alpha = in * out;
            case SIGIL -> { quadSize = size * Math.min(1, 0.55F + 0.45F * Math.min(1, (age + partial) / 5)); alpha = 0.95F * in * out; }
            case FIGURE -> {
                quadSize = size * (rises() || isThrown() ? 1 : 0.5F + 0.5F * Math.min(1, (age + partial) / 5));
                alpha = Math.min(1, (age + partial + 1) / 3) * Math.min(1, (lifetime - age - partial) / (isThrown() ? 2F : 7F));
            }
            case CRACK -> { quadSize = size * Math.min(1, 0.3F + (age + partial) / 6); alpha = Math.min(1, (1 - t) * 1.8F); }
            default -> { }
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partial) {
        fade(partial);
        if (alpha <= 0.004F) return;
        if (look == Look.BEAM) {
            beam(buffer, camera, partial);
            return;
        }
        if (look == Look.FIGURE || look == Look.SWORD) {
            shape(buffer, camera, partial);
            return;
        }
        if (isFlat() || upright || look == Look.SLASH) {
            Quaternionf q = new Quaternionf(facing);
            // By the clock and not by its age: a seal that follows another on the same spot covers it exactly
            if (look == Look.SEAL || look == Look.CIRCLE || look == Look.TRIGRAMS || look == Look.SIGIL && !upright) q.rotateZ((float) ((level.getGameTime() % 100000 + partial) * Math.PI / 250));
            renderRotatedQuad(buffer, camera, q, partial);
            renderRotatedQuad(buffer, camera, new Quaternionf(q).rotateY(Mth.PI), partial); // the other side
            return;
        }
        super.render(buffer, camera, partial);
        if (look != Look.WISP && look != Look.MOTE && look != Look.GATHER && look != Look.EMBER && look != Look.SPARK) return;
        float r = rCol, g = gCol, b = bCol, wide = quadSize; // a white heart
        rCol = gCol = bCol = 1;
        quadSize *= 0.45F;
        alpha *= 0.8F;
        super.render(buffer, camera, partial);
        rCol = r;
        gCol = g;
        bCol = b;
        quadSize = wide;
    }

    /** Stands upright and turns only sideways towards the viewer. */
    private void beam(VertexConsumer buffer, Camera camera, float partial) {
        var eye = camera.getPosition();
        float x = (float) (this.x - eye.x), y = (float) (this.y - eye.y), z = (float) (this.z - eye.z);
        float distance = Math.max(0.01F, Mth.sqrt(x * x + z * z)), grow = Math.min(1, (age + partial) / 9);
        float height = size * (1 - (1 - grow) * (1 - grow));
        for (int layer = 0; layer < 2; layer++) {
            float wide = (0.35F + size * 0.02F) * (layer == 0 ? 1.6F : 0.6F) * (0.9F + 0.1F * Mth.sin((age + partial) * 0.5F));
            float sx = z / distance * wide, sz = -x / distance * wide;
            float r = layer == 0 ? rCol : 1, g = layer == 0 ? gCol : 1, b = layer == 0 ? bCol : 1;
            buffer.addVertex(x - sx, y, z - sz).setUv(getU0(), getV1()).setColor(r, g, b, alpha).setLight(0xF000F0);
            buffer.addVertex(x + sx, y, z + sz).setUv(getU1(), getV1()).setColor(r, g, b, alpha).setLight(0xF000F0);
            buffer.addVertex(x + sx, y + height, z + sz).setUv(getU1(), getV0()).setColor(r, g, b, alpha).setLight(0xF000F0);
            buffer.addVertex(x - sx, y + height, z - sz).setUv(getU0(), getV0()).setColor(r, g, b, alpha).setLight(0xF000F0);
            buffer.addVertex(x - sx, y + height, z - sz).setUv(getU0(), getV0()).setColor(r, g, b, alpha).setLight(0xF000F0);
            buffer.addVertex(x + sx, y + height, z + sz).setUv(getU1(), getV0()).setColor(r, g, b, alpha).setLight(0xF000F0);
            buffer.addVertex(x + sx, y, z + sz).setUv(getU1(), getV1()).setColor(r, g, b, alpha).setLight(0xF000F0);
            buffer.addVertex(x - sx, y, z - sz).setUv(getU0(), getV1()).setColor(r, g, b, alpha).setLight(0xF000F0);
        }
    }

    @Override
    public AABB getRenderBoundingBox(float partial) {
        AABB box = getBoundingBox().inflate(Math.max(1, look == Look.BEAM ? 2 : art == Technique.HEAVEN_SEVERING || art == Technique.MOLTEN_BLADE ? size * 2.2F : size * 1.2F));
        return look == Look.BEAM ? box.expandTowards(0, size, 0) : box;
    }

    private boolean isGlow() { return look == Look.MOTE || look == Look.GATHER || look == Look.METAL || look == Look.SPARK || look == Look.FROST || look == Look.FLARE; }
    private boolean isSolid() { return look == Look.INK || look == Look.MIST || look == Look.LEAF || look == Look.PETAL || look == Look.PEBBLE; }

    @Override
    protected int getLightColor(float partial) {
        if (!isSolid()) return 0xF000F0;
        int light = super.getLightColor(partial);
        return look == Look.LEAF || look == Look.PETAL ? Math.max(light & 0xFFFF, 0xA0) | light & 0xFFFF0000 : light;
    }

    @Override
    public ParticleRenderType getRenderType() { return look == Look.FIGURE || look == Look.SWORD ? SHAPE : look == Look.LEAF || look == Look.PETAL || look == Look.PEBBLE ? ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT : isGlow() ? GLOW : COLOR; }

    @EventBusSubscriber(modid = EndlessHeavens.MODID, value = Dist.CLIENT)
    static class Registration {
        @SubscribeEvent
        static void register(RegisterParticleProvidersEvent event) {
            Qi.HOLDERS.values().forEach(type -> event.registerSpriteSet(type.get(), sprites -> (o, level, x, y, z, vx, vy, vz) -> isLoose(o.look()) && level.random.nextFloat() >= dev.endlessheavens.Config.PARTICLES.get() ? null : new QiParticle(level, x, y, z, vx, vy, vz, o, sprites)));
        }
        /** Everything that is only there to be beautiful. Rings, seals and beams show where something happens. */
        private static boolean isLoose(Look look) {
            return switch (look) {
                case WISP, MOTE, GATHER, RUNE, EMBER, DROP, LEAF, METAL, PEBBLE, SPARK, FROST, PETAL, INK, MIST -> true;
                default -> false;
            };
        }
    }
}
