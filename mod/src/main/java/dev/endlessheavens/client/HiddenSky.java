package dev.endlessheavens.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.endlessheavens.hidden.HiddenKind;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Every secret realm has a sky of its own: a green dawn, an old battle's evening, a moon that fills half of the night, or a star that is still falling. */
class HiddenSky extends DimensionSpecialEffects {
    /** Colours at the top, half way up, at the horizon and below. */
    private static final int[][] SKY = {{0x3E8FB0, 0x8FD8C0, 0xF4F0C8, 0xC8E8D0}, {0x2A1420, 0x7A2C28, 0xE88A48, 0x5A2A24}, {0x060A22, 0x18285C, 0x6C8CC8, 0x28406C}, {0x100812, 0x401420, 0xD85820, 0x301014}};
    private static final float FAR = 100;

    HiddenSky() { super(Float.NaN, false, SkyType.NONE, false, false); }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) { return color; }
    @Override
    public boolean isFoggyAt(int x, int y) { return false; }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, Matrix4f view, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
        HiddenKind kind = HiddenKind.byIndex(Mth.floor(camera.getPosition().x) >> 10);
        if (dev.endlessheavens.hidden.SmallWorlds.isIn(level, camera.getPosition().z)) // the small worlds have the sky of their air
            for (HiddenKind k : HiddenKind.values()) if (level.getBiome(camera.getBlockPosition()).is(dev.endlessheavens.EndlessHeavens.id("hidden_" + k.id()))) kind = k;
        int[] c = SKY[kind.ordinal()];
        float time = ticks + partial;
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        float[] heights = {99.9F, 90, 34, 6, -10, -90, -99.9F};
        int[] colors = {c[0], c[0], c[1], c[2], c[3], SealPainter.mix(c[3], 0, 0.3F), SealPainter.mix(c[3], 0, 0.35F)};
        dome(view, heights, colors);
        if (kind != HiddenKind.GARDEN) stars(view, time, kind == HiddenKind.MOON ? 700 : 260, 1, false);
        switch (kind) {
            case MOON -> { // above the northern hall
                disc(view, 0, 34, -92, 34, 0x9FC0FF, 0x000000FF, 0.35F, time);
                disc(view, 0, 34, -91, 20, 0xF4F8FF, 0xC8DCFF, 1, time);
                for (float[] m : new float[][] {{-7, 40, 3.6F}, {5, 31, 5}, {-3, 26, 2.4F}, {9, 42, 2}, {-11, 31, 2}}) disc(view, m[0], m[1], -90, m[2], 0xB4C8E8, 0xD0E0F8, 0.7F, time);
            }
            case STAR -> {
                disc(view, -30, 44, -82, 26, 0xFF7020, 0x00401008, 0.55F, time);
                disc(view, -30, 44, -81, 6 + 0.4F * Mth.sin(time * 0.1F), 0xFFF8D8, 0xFFB040, 1, time);
                trail(view, -30, 44, -81);
            }
            case SWORDS -> disc(view, 40, 12, -88, 15, 0xFFD890, 0xF07838, 0.95F, time);
            case GARDEN -> {
                disc(view, 50, 40, -72, 26, 0xFFFFE8, 0x00FFF0B0, 0.6F, time);
                disc(view, 50, 40, -71, 8, 0xFFFFF4, 0xFFF4C8, 1, time);
            }
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        return true;
    }

    /** Everything around the camera, from the highest height to the lowest. */
    static void dome(Matrix4f view, float[] heights, int[] colors) {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 24; i++) for (int k = 0; k < heights.length - 1; k++) {
            dome(out, view, i, heights[k], colors[k]);
            dome(out, view, i + 1, heights[k], colors[k]);
            dome(out, view, i + 1, heights[k + 1], colors[k + 1]);
            dome(out, view, i, heights[k + 1], colors[k + 1]);
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    private static void dome(BufferBuilder out, Matrix4f m, int i, float y, int color) {
        double a = Math.PI * 2 * i / 24;
        float r = Mth.sqrt(Math.max(1, FAR * FAR - y * y));
        out.addVertex(m, (float) Math.cos(a) * r, y, (float) Math.sin(a) * r).setColor(0xFF000000 | color);
    }

    /** A round light that looks at the middle. If the outer colour has no alpha of its own, it fades out. */
    private static void disc(Matrix4f m, float x, float y, float z, float r, int inside, int outside, float alpha, float time) { disc(m, x, y, z, r, inside, outside, alpha, time, r >= 25); }

    static void disc(Matrix4f m, float x, float y, float z, float r, int inside, int outside, float alpha, float time, boolean fades) {
        Vec3 way = new Vec3(x, y, z).normalize(), side = way.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(way);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        out.addVertex(m, x, y, z).setColor(SealPainter.color(inside, alpha));
        for (int i = 0; i <= 40; i++) {
            double a = Math.PI * 2 * i / 40;
            Vec3 p = side.scale(Math.cos(a) * r).add(up.scale(Math.sin(a) * r));
            out.addVertex(m, x + (float) p.x, y + (float) p.y, z + (float) p.z).setColor(SealPainter.color(fades ? inside : outside, fades ? 0 : alpha));
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    /** What the star leaves behind on its way down. */
    private static void trail(Matrix4f m, float x, float y, float z) {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (float w : new float[] {5, 2.4F}) {
            int color = w > 3 ? 0xFF7828 : 0xFFE8A8;
            out.addVertex(m, x - w * 0.7F, y - w * 0.7F, z).setColor(SealPainter.color(color, 0.75F));
            out.addVertex(m, x + w * 0.7F, y + w * 0.7F, z).setColor(SealPainter.color(color, 0.75F));
            out.addVertex(m, x - 46, y + 38, z + 34).setColor(SealPainter.color(color, 0));
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    /** all: also below the horizon. */
    static void stars(Matrix4f m, float time, int count, float bright, boolean all) {
        Random r = new Random(7);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < count; i++) {
            Vec3 way = new Vec3(r.nextGaussian(), all ? r.nextGaussian() : Math.abs(r.nextGaussian()) + 0.08, r.nextGaussian()).normalize(), side = way.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(way), at = way.scale(96);
            double s = 0.12 + 0.22 * r.nextDouble();
            int color = SealPainter.color(r.nextInt(5) == 0 ? 0xFFD8A8 : 0xE8F0FF, bright * (0.45F + 0.4F * r.nextFloat() + 0.15F * Mth.sin(time * 0.06F + i)));
            for (int k = 0; k < 4; k++) {
                Vec3 p = at.add(side.scale(k == 0 || k == 3 ? -s : s)).add(up.scale(k < 2 ? -s : s));
                out.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(color);
            }
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
    }
}
