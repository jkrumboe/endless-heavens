package dev.endlessheavens.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.star.StarMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Out in the dark there is night, a band of light and thousands of stars. Every star has some air of its own, and with it a sky. The large lights are real: they lie where one can sail to. */
class StarSky extends DimensionSpecialEffects {
    /** Colours at the top, half way up, at the horizon and below, in the order of StarMap.Kind. The last one is the dark. */
    private static final int[][] SKY = {{0x142A6E, 0x3E6CB8, 0xC8D8F0, 0x4A6AA8}, {0x0E4A58, 0x2E9A88, 0xE8F4C0, 0x4AA890}, {0x1E0808, 0x702010, 0xF07028, 0x501408}, {0x123058, 0x5890C8, 0xE8F6FF, 0x90B8D8},
            {0x100E1E, 0x38304E, 0x988CA8, 0x2A263A}, {0x140828, 0x482068, 0xC070D0, 0x301048}, {0x04050F, 0x080B20, 0x121A3C, 0x06081A}};

    StarSky() { super(Float.NaN, false, SkyType.NONE, false, false); }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) { return color.scale(0.35 + 0.65 * brightness); }
    @Override
    public boolean isFoggyAt(int x, int y) { return false; }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, Matrix4f view, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
        var player = Minecraft.getInstance().player;
        if (player == null) return true;
        StarMap map = new StarMap(player.getData(EndlessHeavens.CULTIVATION).starSeed);
        Vec3 eye = camera.getPosition();
        StarMap.Star here = map.nearest(eye.x, eye.z);
        double far = here.distance(eye.x, eye.z) / here.radius();
        float air = 1 - smooth(1.05F, 1.75F, (float) far), day = Mth.clamp(Mth.cos(level.getTimeOfDay(partial) * Mth.TWO_PI) * 2 + 0.5F, 0, 1), light = air * (0.25F + 0.75F * day), time = ticks + partial;
        int[] own = SKY[here.kind().ordinal()], dark = SKY[6], c = new int[4];
        for (int i = 0; i < 4; i++) c[i] = SealPainter.mix(dark[i], own[i], light);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        HiddenSky.dome(view, new float[] {99.9F, 90, 34, 6, -10, -90, -99.9F}, new int[] {c[0], c[0], c[1], c[2], c[3], SealPainter.mix(c[3], 0, 0.5F * light), SealPainter.mix(c[3], 0, 0.6F * light)});
        band(view, 1 - 0.75F * light);
        HiddenSky.stars(view, time, 900, 1 - 0.7F * light, true);
        int below = 0;
        float land = Minecraft.getInstance().gameRenderer.getRenderDistance();
        for (StarMap.Star s : map.around(eye.x, eye.z, 3)) {
            if (s.equals(here) && far < 1.8) continue;
            double dx = s.x() - eye.x, dy = s.y() - eye.y, dz = s.z() - eye.z, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d > 3400) continue;
            float r = (float) Mth.clamp(92 * s.radius() / d * 0.62, 1.3, 26), seen = (1 - 0.35F * light) * (1 - smooth(2400, 3400, (float) d));
            float x = (float) (dx / d * 92), y = (float) (dy / d * 92) + 3 + 5 * (below++ % 4), z = (float) (dz / d * 92);
            seen *= smooth(land * 0.8F, land * 1.5F, (float) d - s.radius()); // its own land comes into sight
            if (seen <= 0.01F) continue;
            orb(view, camera, x, y, z, r * 2.6F, s.kind().color, s.kind().color, 0.3F * seen, 0);
            orb(view, camera, x, y, z, r * 0.62F, 0xFFFFFF, s.kind().color, 0.95F * seen, 0.95F * seen);
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        return true;
    }

    /** Round from wherever one looks at it, also at the edge of the picture. */
    private static void orb(Matrix4f m, Camera camera, float x, float y, float z, float r, int inside, int outside, float alpha, float rim) {
        var look = camera.getLookVector();
        float ahead = (x * look.x + y * look.y + z * look.z) / Mth.sqrt(x * x + y * y + z * z);
        if (ahead < 0.05F) return; // behind the camera
        var up = new org.joml.Vector3f(camera.getUpVector()).mul(r * ahead);
        var side = new org.joml.Vector3f(camera.getLeftVector()).mul(r * ahead);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        out.addVertex(m, x, y, z).setColor(SealPainter.color(inside, alpha));
        for (int i = 0; i <= 40; i++) {
            float a = Mth.TWO_PI * i / 40, c = Mth.cos(a), s = Mth.sin(a);
            out.addVertex(m, x + side.x * c + up.x * s, y + side.y * c + up.y * s, z + side.z * c + up.z * s).setColor(SealPainter.color(outside, rim));
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    private static float smooth(float from, float to, float v) {
        float t = Mth.clamp((v - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** The river of light that all stars swim in. */
    private static void band(Matrix4f m, float alpha) {
        Vec3 a = new Vec3(1, 0.25, 0.3).normalize(), up = new Vec3(-0.35, 0.8, 0.5), b = up.subtract(a.scale(up.dot(a))).normalize(), side = a.cross(b);
        for (int layer = 0; layer < 3; layer++) {
            BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            int color = new int[] {0x3A3C9C, 0x8A4CB0, 0xA8C8F0}[layer];
            for (int i = 0; i < 72; i++) for (int half = -1; half <= 1; half += 2) {
                for (int k = 0; k < 4; k++) {
                    boolean outer = k == 1 || k == 2;
                    double t = Math.PI * 2 * (i + (k >= 2 ? 1 : 0)) / 72, wide = (0.42 - 0.13 * layer) * (1 + 0.35 * Math.sin(3 * t + layer) + 0.2 * Math.sin(7 * t + 2 * layer)), off = 0.07 * Math.sin(5 * t + layer * 2);
                    Vec3 p = a.scale(Math.cos(t)).add(b.scale(Math.sin(t))).add(side.scale(off + (outer ? half * wide : 0))).normalize().scale(98);
                    out.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(SealPainter.color(color, outer ? 0 : alpha * (0.2F + 0.05F * layer) * (0.7F + 0.3F * (float) Math.sin(4 * t + layer * 1.7))));
                }
            }
            BufferUploader.drawWithShader(out.buildOrThrow());
        }
    }
}
