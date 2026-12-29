package dev.endlessheavens.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.endlessheavens.EndlessHeavens;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** The sky over Open Heaven, full of the worlds of others, and the four skies one can give to a world of one's own. */
class HeavenSky extends DimensionSpecialEffects {
    /** Colours at the top, half way up, at the horizon and below: day and night over Open Heaven, then the four skies of WorldPart. */
    private static final int[][] SKY = {{0x4E86C8, 0xF0C890, 0xFFF0C8, 0xE8D8B0}, {0x140E38, 0x4A2A68, 0xE09868, 0x3A2A50},
            {0x5AA0DC, 0xBCE0F0, 0xFFE8C8, 0xD8E8F0}, {0x2A2458, 0xB05878, 0xFFB868, 0x5A3860}, {0x04081C, 0x101C48, 0x3A5490, 0x0A1230}, {0x051420, 0x0C2C40, 0x2A6A70, 0x081C28}};

    private final boolean small;

    HeavenSky(boolean small) {
        super(Float.NaN, false, SkyType.NONE, false, false);
        this.small = small;
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        if (!small) return color.scale(0.25 + 0.75 * brightness);
        int c = SKY[2 + own()][2];
        return new Vec3((c >> 16 & 255) / 255.0, (c >> 8 & 255) / 255.0, (c & 255) / 255.0);
    }
    @Override
    public boolean isFoggyAt(int x, int y) { return false; }

    private static int own() {
        var player = Minecraft.getInstance().player;
        return player == null ? 0 : player.getData(EndlessHeavens.CULTIVATION).worldSky & 3;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, Matrix4f view, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
        float time = ticks + partial, day = Mth.clamp(Mth.cos(level.getTimeOfDay(partial) * Mth.TWO_PI) * 2 + 0.5F, 0, 1);
        int kind = own();
        int[] c = new int[4];
        for (int i = 0; i < 4; i++) c[i] = small ? SKY[2 + kind][i] : SealPainter.mix(SKY[1][i], SKY[0][i], day);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        HiddenSky.dome(view, new float[] {99.9F, 88, 36, 5, -10, -90, -99.9F}, new int[] {c[0], c[0], c[1], c[2], c[3], SealPainter.mix(c[3], c[0], 0.4F), SealPainter.mix(c[3], c[0], 0.5F)});
        if (small) switch (kind) {
            case 0 -> sun(view, 70, 26, 60, 9, 0xFFF8E0, 0xFFE8A0, time);
            case 1 -> {
                HiddenSky.stars(view, time, 160, 0.5F, false);
                sun(view, -88, 12, 20, 14, 0xFFE0A0, 0xFF9850, time);
            }
            case 2 -> {
                HiddenSky.stars(view, time, 1100, 1, true);
                HiddenSky.disc(view, 40, 58, -60, 9, 0xF4F8FF, 0xC8DCFF, 1, time, false);
                HiddenSky.disc(view, 58, 46, -56, 4, 0xF8E0D0, 0xE8B8A0, 1, time, false);
            }
            default -> {
                HiddenSky.stars(view, time, 700, 0.9F, true);
                for (int i = 0; i < 4; i++) ribbon(view, i, time);
            }
        } else {
            HiddenSky.stars(view, time, 600, 0.95F * (1 - day), false);
            worlds(view, camera, time, day);
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        return true;
    }

    private static void sun(Matrix4f m, float x, float y, float z, float r, int inside, int outside, float time) {
        HiddenSky.disc(m, x, y, z, r * 3.6F, outside, outside, 0.5F, time, true);
        HiddenSky.disc(m, x, y, z, r, inside, outside, 1, time, false);
    }

    /** The worlds of others: glass balls with land, water and weather in them, near and far. */
    private static void worlds(Matrix4f m, Camera camera, float time, float day) {
        Random r = new Random(77);
        int[][] looks = {{0x6FC46A, 0x3F9CD8}, {0xE8D8A0, 0xC88850}, {0xF0F6FF, 0x88B8E8}, {0xF0A0B8, 0x7FB890}, {0x504868, 0xE86838}, {0x48B0A0, 0x186888}};
        for (int i = 0; i < 17; i++) {
            double a = i * 2.399963 + 0.3 * r.nextDouble(), high = i < 4 ? 0.28 + 0.2 * r.nextDouble() : 0.16 + 0.75 * r.nextDouble();
            float size = i < 4 ? 9 + 4 * i : 1.6F + 4.5F * r.nextFloat();
            Vec3 at = new Vec3(Math.cos(a), high, Math.sin(a)).normalize().scale(95).add(0, 1.2 * Math.sin(time * 0.004 + i), 0);
            sphere(m, camera, at, size, looks[i % looks.length], i, time, 0.35F + 0.65F * day);
        }
    }

    private static void sphere(Matrix4f m, Camera camera, Vec3 at, float size, int[] look, int seed, float time, float light) {
        var l = camera.getLookVector();
        float ahead = (float) ((at.x * l.x + at.y * l.y + at.z * l.z) / at.length());
        if (ahead < 0.05F) return; // behind the camera
        Vec3 way = at.normalize(), side = way.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(way);
        disc(m, at, side, up, size * 1.45F, 0xFFF4D8, 0.3F, 0xFFF4D8, 0); // its own light
        draw(m, at, side, up, size, look, seed, time, light);
        disc(m, at.add(side.scale(-size * 0.4)).add(up.scale(size * 0.45)), side, up, size * 0.3F, 0xFFFFFF, 0.6F * light, 0xFFFFFF, 0); // a window in it
    }

    private static final int KEEP = 10;
    private static final com.mojang.blaze3d.vertex.VertexBuffer[] KEPT = new com.mojang.blaze3d.vertex.VertexBuffer[17];
    private static final float[] MADE = new float[17];

    /** They turn so slowly that a picture of each can be kept for half a second. */
    private static void draw(Matrix4f m, Vec3 at, Vec3 side, Vec3 up, float size, int[] look, int seed, float time, float light) {
        if (KEPT[seed] == null) KEPT[seed] = new com.mojang.blaze3d.vertex.VertexBuffer(com.mojang.blaze3d.vertex.VertexBuffer.Usage.DYNAMIC);
        KEPT[seed].bind();
        if (MADE[seed] == 0 || Math.abs(time - MADE[seed]) > KEEP + seed * 0.3F) {
            KEPT[seed].upload(ball(look, seed, time, light));
            MADE[seed] = time;
        }
        Vec3 way = side.cross(up);
        Matrix4f place = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(m).mul(new Matrix4f((float) side.x * size, (float) side.y * size, (float) side.z * size, 0, (float) up.x * size, (float) up.y * size, (float) up.z * size, 0,
                (float) way.x, (float) way.y, (float) way.z, 0, (float) at.x, (float) at.y, (float) at.z, 1));
        KEPT[seed].drawWithShader(place, RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
        com.mojang.blaze3d.vertex.VertexBuffer.unbind();
    }

    private static com.mojang.blaze3d.vertex.MeshData ball(int[] look, int seed, float time, float light) {
        int rings = 9, parts = 30;
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < rings; i++) for (int k = 0; k < parts; k++) for (int q = 0; q < 4; q++) {
            float f = (float) (i + (q == 1 || q == 2 ? 1 : 0)) / rings, a = Mth.TWO_PI * (k + (q >= 2 ? 1 : 0)) / parts, x = f * Mth.cos(a), y = f * Mth.sin(a), z = Mth.sqrt(Math.max(0, 1 - f * f));
            float turn = time * 0.0012F * (seed % 2 == 0 ? 1 : -1) + seed, px = x * Mth.cos(turn) + z * Mth.sin(turn), pz = z * Mth.cos(turn) - x * Mth.sin(turn);
            float land = Mth.sin(px * 4.1F + seed) + Mth.sin(y * 5.3F + 2 * pz) + Mth.sin(pz * 6.7F + y * 3 + seed * 2), cloud = Mth.sin(px * 3 + y * 9 + seed) * Mth.sin(pz * 5 - y * 2 + time * 0.002F);
            int color = SealPainter.mix(look[1], look[0], Mth.clamp(land * 1.4F + 0.3F, 0, 1));
            color = SealPainter.mix(color, 0xFFFFFF, Mth.clamp(cloud * 1.6F - 0.5F, 0, 0.8F));
            float lit = Mth.clamp(0.62F + 0.42F * (0.6F * y - 0.45F * x + 0.5F * z), 0.25F, 1.1F) * light;
            color = SealPainter.mix(SealPainter.mix(0x1A1840, color, Mth.clamp(lit, 0, 1)), 0xFFF6E0, (float) Math.pow(f, 7) * 0.75F); // the glass is brightest at its edge
            out.addVertex(x, y, 0).setColor(SealPainter.color(color, 0.93F));
        }
        return out.buildOrThrow();
    }

    private static void disc(Matrix4f m, Vec3 at, Vec3 side, Vec3 up, float r, int inside, float alpha, int outside, float rim) {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        out.addVertex(m, (float) at.x, (float) at.y, (float) at.z).setColor(SealPainter.color(inside, alpha));
        for (int i = 0; i <= 36; i++) {
            double a = Math.PI * 2 * i / 36;
            Vec3 p = at.add(side.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
            out.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(SealPainter.color(outside, rim));
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    /** A curtain of light that moves in a wind nobody feels. */
    private static void ribbon(Matrix4f m, int i, float time) {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int low = new int[] {0x50F0A0, 0x40D8E0, 0x80F0B0, 0xA070F0}[i], high = new int[] {0x4060E0, 0x9050E0, 0x40A0E0, 0xE060B0}[i];
        double start = i * 1.7;
        for (int k = 0; k < 60; k++) for (int part = 0; part < 2; part++) for (int q = 0; q < 4; q++) {
            double t = (k + (q >= 2 ? 1 : 0)) / 60.0, a = start + 2.2 * t + 0.12 * Math.sin(9 * t + time * 0.008 + i) + 0.06 * Math.sin(23 * t - time * 0.013);
            double tall = 0.42 + 0.14 * Math.sin(7 * t + time * 0.011 + i), base = 0.3 + 0.12 * i + 0.09 * Math.sin(5 * t + time * 0.006), at = part + (q == 1 || q == 2 ? 1 : 0), h = base + tall * (at == 0 ? 0 : at == 1 ? 0.2 : 1);
            float seen = (float) (Math.sin(Math.PI * t) * (0.55 + 0.45 * Math.sin(31 * t + time * 0.02 + i * 3))) * (at == 1 ? 0.62F : 0);
            Vec3 p = new Vec3(Math.cos(a), h, Math.sin(a)).normalize().scale(93);
            out.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(SealPainter.color(at == 2 ? high : low, Math.max(0, seen)));
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
    }
}
