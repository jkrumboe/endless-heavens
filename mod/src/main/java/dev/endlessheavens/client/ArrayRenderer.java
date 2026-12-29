package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.endlessheavens.array.ArrayEntity;
import dev.endlessheavens.array.ArrayKind;
import dev.endlessheavens.craft.Glyph;
import dev.endlessheavens.craft.Inscribing;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** The light of a running array: its figure on the ground, a ribbon of characters where its power ends, and a dome if it has one. */
class ArrayRenderer implements BlockEntityRenderer<ArrayEntity> {
    ArrayRenderer(BlockEntityRendererProvider.Context context) {}

    /** The figure that is drawn at the array table, as lines of light, in the plane of the seals. */
    static void figure(PoseStack pose, MultiBufferSource buffers, int[] path, float radius, float width, float z, int color) {
        VertexConsumer out = buffers.getBuffer(SealPainter.type("line"));
        PoseStack.Pose p = pose.last();
        int n = path.length;
        boolean closed = path[0] == path[n - 1];
        float[] x = new float[n], y = new float[n], sx = new float[n], sy = new float[n];
        for (int i = 0; i < n; i++) {
            x[i] = Inscribing.nodeX(path[i]) * radius;
            y[i] = -Inscribing.nodeY(path[i]) * radius;
        }
        for (int i = 0; i < n; i++) { // at every corner both lines end on the same slanted edge, so nothing overlaps and nothing gapes
            int from = i > 0 ? i - 1 : closed ? n - 2 : -1, to = i < n - 1 ? i + 1 : closed ? 1 : -1;
            float ax = 0, ay = 0, bx = 0, by = 0;
            if (from >= 0) {
                float l = Mth.sqrt(Mth.square(x[i] - x[from]) + Mth.square(y[i] - y[from]));
                ax = -(y[i] - y[from]) / l;
                ay = (x[i] - x[from]) / l;
            }
            if (to >= 0) {
                float l = Mth.sqrt(Mth.square(x[to] - x[i]) + Mth.square(y[to] - y[i]));
                bx = -(y[to] - y[i]) / l;
                by = (x[to] - x[i]) / l;
            }
            if (from < 0) { ax = bx; ay = by; }
            if (to < 0) { bx = ax; by = ay; }
            float mx = ax + bx, my = ay + by, l = Mth.sqrt(mx * mx + my * my);
            if (l < 0.01F) { mx = ax; my = ay; l = 1; }
            float reach = width / Math.max(0.36F, (mx * ax + my * ay) / l);
            sx[i] = mx / l * reach;
            sy[i] = my / l * reach;
        }
        for (int i = 1; i < n; i++) {
            float u0 = i == 1 && !closed ? 0 : 0.4F, u1 = i == n - 1 && !closed ? 1 : 0.6F; // loose ends fade away
            SealPainter.vertex(out, p, x[i - 1] - sx[i - 1], y[i - 1] - sy[i - 1], z, u0, 1, color);
            SealPainter.vertex(out, p, x[i] - sx[i], y[i] - sy[i], z, u1, 1, color);
            SealPainter.vertex(out, p, x[i] + sx[i], y[i] + sy[i], z, u1, 0, color);
            SealPainter.vertex(out, p, x[i - 1] + sx[i - 1], y[i - 1] + sy[i - 1], z, u0, 0, color);
        }
    }

    /** What each rank of teleportation array draws on the ground: a cross, a square, two squares, a star with eight points. */
    private static final int[][][] FIGURES = {{{1, 0, 5}, {3, 0, 7}}, {{1, 3, 5, 7, 1}}, {{1, 3, 5, 7, 1}, {2, 4, 6, 8, 2}}, {{1, 4, 7, 2, 5, 8, 3, 6, 1}}};

    /** The higher the rank, the more rings there are, the higher they float, and the more crystals circle around it. */
    private static void portal(dev.endlessheavens.array.Portals.Rank rank, PoseStack pose, MultiBufferSource buffers, float r, float time, float leaving, float glow) {
        int n = rank.ordinal(), light = SealPainter.mix(rank.color, 0xFFFFFF, 0.55F);
        float inner = r * (0.6F + 0.4F * glow), spin = time * (0.35F + 0.1F * n + 5 * leaving * leaving);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        // On the ground
        pose.pushPose();
        pose.translate(0, 0.14, 0);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        if (n > 0) SealPainter.layer(pose, buffers, "veil", inner * (0.62F + 0.08F * n), 0, spin * 0.6F, SealPainter.color(rank.color, (0.2F + 0.1F * n + 0.5F * leaving) * glow));
        SealPainter.layer(pose, buffers, n == 0 ? "ring_1" : "ring_0", inner * (n == 0 ? 1.1F : 1), 0.004F, spin, SealPainter.color(rank.color, glow));
        if (n > 0) SealPainter.layer(pose, buffers, "ring_1", inner, 0.008F, -spin * 1.4F, SealPainter.color(rank.color, 0.8F * glow));
        if (n > 1) SealPainter.layer(pose, buffers, "ring_3", inner, 0.016F, spin * 1.8F, SealPainter.color(light, 0.9F * glow));
        if (n > 2) for (String s : new String[] {"ring_4", "core"}) SealPainter.layer(pose, buffers, s, inner, 0.02F, -spin * 2, SealPainter.color(light, glow));
        for (int[] f : FIGURES[n]) figure(pose, buffers, f, inner * 0.72F, 0.05F * inner / 1.9F, 0.012F, SealPainter.color(light, glow));
        if (n == 1) for (int i = 0; i < 3; i++) { // waves that run outwards
            float out = (time / 70 + i / 3F) % 1;
            SealPainter.layer(pose, buffers, "ring_4", inner * (0.4F + 2.1F * out), 0.02F + 0.05F * Mth.sin(out * Mth.PI), 0, SealPainter.color(light, 0.75F * (1 - out) * Math.min(1, out * 5) * glow));
        }
        if (n > 1) for (int i = 0; i < n; i++) { // rings that float one above the other
            float up = 1.1F + 0.95F * i + 0.12F * Mth.sin(time * 0.04F + i * 2);
            SealPainter.layer(pose, buffers, i % 2 == 0 ? "ring_2" : "ring_3", inner * (n == 2 ? 1.25F - 0.1F * i : 1.05F + 0.25F * i), up, spin * (i % 2 == 0 ? 1.2F : -1.6F), SealPainter.color(i % 2 == 0 ? rank.color : light, 0.85F * glow));
        }
        // While people wait for the journey, rings rise around them
        if (leaving > 0) for (int i = 0; i < 3 + n; i++) {
            float up = (leaving * 3 + i / (3F + n)) % 1;
            SealPainter.layer(pose, buffers, "ring_" + i % 2, inner * (1 - 0.15F * up), up * (2.2F + 0.6F * n), spin * (i % 2 == 0 ? 2 : -2), SealPainter.color(light, (1 - up) * Math.min(1, leaving * 3)));
        }
        pose.popPose();
        if (n == 3) { // two great rings turn around it like the paths of stars, and a pillar of light stands in the middle
            for (int i = 0; i < 2; i++) {
                pose.pushPose();
                pose.translate(0, 1.9, 0);
                pose.mulPose(Axis.YP.rotationDegrees(time * 0.5F * (i == 0 ? 1 : -1) + 90 * i));
                pose.mulPose(Axis.XP.rotationDegrees(24 + 8 * i));
                SealPainter.layer(pose, buffers, "ring_1", r * (1.12F + 0.12F * i), 0, spin, SealPainter.color(i == 0 ? rank.color : light, 0.8F * glow));
                pose.popPose();
            }
            pillar(pose, buffers, 0.5F, 9, SealPainter.color(rank.color, (0.3F + 0.05F * Mth.sin(time * 0.05F) + 0.4F * leaving) * glow));
            pillar(pose, buffers, 0.2F, 12, SealPainter.color(light, (0.45F + 0.4F * leaving) * glow));
        }
        // One crystal for each rank
        for (int i = 0; i <= n; i++) {
            float a = time * 0.012F + Mth.TWO_PI * i / (n + 1);
            pose.pushPose();
            pose.translate(Mth.cos(a) * r * 0.98F, 0.95F + 0.1F * Mth.sin(time * 0.05F + i * 1.7F), Mth.sin(a) * r * 0.98F);
            pose.mulPose(Axis.YP.rotation(time * 0.03F));
            crystal(pose, buffers, 0.13F + 0.015F * n, 0.26F + 0.04F * n, rank.color, glow);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void pillar(PoseStack pose, MultiBufferSource buffers, float w, float high, int color) {
        VertexConsumer out = buffers.getBuffer(SealPainter.type("disc"));
        PoseStack.Pose p = pose.last();
        int none = color & 0xFFFFFF;
        for (int i = 0; i < 4; i++) {
            float a = Mth.HALF_PI * i + Mth.PI / 4, b = a + Mth.HALF_PI, ax = Mth.cos(a) * w, az = Mth.sin(a) * w, bx = Mth.cos(b) * w, bz = Mth.sin(b) * w;
            SealPainter.vertex(out, p, ax, 0.15F, az, 0.5F, 0.5F, color);
            SealPainter.vertex(out, p, bx, 0.15F, bz, 0.5F, 0.5F, color);
            SealPainter.vertex(out, p, bx, high, bz, 0.5F, 0.5F, none);
            SealPainter.vertex(out, p, ax, high, az, 0.5F, 0.5F, none);
        }
    }

    private static void crystal(PoseStack pose, MultiBufferSource buffers, float w, float h, int rgb, float glow) {
        VertexConsumer out = buffers.getBuffer(SealPainter.type("disc"));
        PoseStack.Pose p = pose.last();
        for (int up = -1; up <= 1; up += 2) for (int i = 0; i < 4; i++) {
            float a = Mth.HALF_PI * i, b = a + Mth.HALF_PI;
            int c = SealPainter.color(SealPainter.mix(rgb, up > 0 ? 0xFFFFFF : 0x101028, up > 0 ? 0.2F + 0.2F * (i % 2) : 0.12F + 0.16F * (i % 2)), glow);
            SealPainter.vertex(out, p, Mth.cos(a) * w, 0, Mth.sin(a) * w, 0.5F, 0.5F, c);
            SealPainter.vertex(out, p, Mth.cos(b) * w, 0, Mth.sin(b) * w, 0.5F, 0.5F, c);
            SealPainter.vertex(out, p, 0, h * up, 0, 0.5F, 0.5F, c);
            SealPainter.vertex(out, p, 0, h * up, 0, 0.5F, 0.5F, c);
        }
    }

    private static int[] path(ArrayKind kind) {
        for (Glyph g : Glyph.values()) if (g.array == kind) return g.figure;
        return new int[] {0, 1};
    }

    @Override
    public void render(ArrayEntity e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float glow = Mth.lerp(partial, e.lastGlow, e.glow);
        if (glow < 0.02F) return;
        ArrayKind kind = e.kind();
        float time = e.getLevel().getGameTime() % 72000 + partial, r = e.radius(), leaving = e.leaving > 0 ? 1 - (e.leaving - partial) / ArrayEntity.LEAVING : 0;
        boolean gate = !kind.burnsStones();
        if (kind == ArrayKind.TELEPORT) {
            portal(e.rank(), pose, buffers, r, time, leaving, glow);
            return;
        }
        float inner = (gate ? r : 1.9F) * (0.6F + 0.4F * glow), spin = time * (gate ? 0.5F + 5 * leaving * leaving : 0.5F);
        int pale = SealPainter.mix(kind.color, 0xFFFFFF, 0.55F);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.pushPose();
        pose.translate(0, 0.14, 0);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        if (gate) SealPainter.layer(pose, buffers, "veil", inner * 0.8F, 0, spin * 0.6F, SealPainter.color(kind.color, (0.35F + 0.6F * leaving) * glow));
        SealPainter.layer(pose, buffers, "ring_0", inner, 0.004F, spin, SealPainter.color(kind.color, glow));
        SealPainter.layer(pose, buffers, "ring_1", inner, 0.008F, -spin * 1.4F, SealPainter.color(kind.color, 0.8F * glow));
        figure(pose, buffers, path(kind), inner * 0.72F, 0.07F * inner / 1.9F, 0.012F, SealPainter.color(pale, glow));
        // While people wait for the journey, rings rise around them
        if (leaving > 0) for (int i = 0; i < 4; i++) {
            float up = (leaving * 3 + i / 4F) % 1;
            SealPainter.layer(pose, buffers, "ring_" + i % 2, inner * (1 - 0.15F * up), up * 2.8F, spin * (i % 2 == 0 ? 2 : -2), SealPainter.color(pale, (1 - up) * Math.min(1, leaving * 3)));
        }
        pose.popPose();
        if (!gate) {
            ribbon(pose, buffers, r, time, kind, glow);
            if (kind == ArrayKind.BARRIER) dome(pose, buffers, r, time, SealPainter.color(kind.color, 0.3F * glow));
        }
        pose.popPose();
    }

    /** Characters that wander around the edge, standing on the ground. */
    private static void ribbon(PoseStack pose, MultiBufferSource buffers, float r, float time, ArrayKind kind, float glow) {
        VertexConsumer out = buffers.getBuffer(SealPainter.type("band"));
        PoseStack.Pose p = pose.last();
        int n = 64, color = SealPainter.color(SealPainter.mix(kind.color, 0xFFFFFF, 0.2F), (0.55F + 0.12F * Mth.sin(time * 0.06F)) * glow);
        float repeat = Math.max(1, Math.round(r * Mth.TWO_PI / 4.8F)), move = time * 0.0012F * repeat % 1, high = 0.6F;
        for (int i = 0; i < n; i++) {
            float a = Mth.TWO_PI * i / n, b = Mth.TWO_PI * (i + 1) / n, u0 = repeat * i / n + move, u1 = repeat * (i + 1) / n + move;
            SealPainter.vertex(out, p, Mth.cos(a) * r, 0.05F, Mth.sin(a) * r, u0, 1, color);
            SealPainter.vertex(out, p, Mth.cos(b) * r, 0.05F, Mth.sin(b) * r, u1, 1, color);
            SealPainter.vertex(out, p, Mth.cos(b) * r, 0.05F + high, Mth.sin(b) * r, u1, 0, color);
            SealPainter.vertex(out, p, Mth.cos(a) * r, 0.05F + high, Mth.sin(a) * r, u0, 0, color);
        }
    }

    private static void dome(PoseStack pose, MultiBufferSource buffers, float r, float time, int color) {
        VertexConsumer out = buffers.getBuffer(SealPainter.type("hex"));
        PoseStack.Pose p = pose.last();
        int around = 32, up = 10;
        for (int k = 0; k < up; k++) {
            float s = Mth.HALF_PI * k / up, t = Mth.HALF_PI * (k + 1) / up;
            for (int i = 0; i < around; i++) {
                float a = Mth.TWO_PI * i / around, b = Mth.TWO_PI * (i + 1) / around, u0 = 8F * i / around, u1 = 8F * (i + 1) / around, v0 = 2.5F * k / up, v1 = 2.5F * (k + 1) / up;
                int c = SealPainter.color(color, (color >>> 24) / 255F * (0.75F + 0.35F * Mth.sin(time * 0.05F + k * 0.9F + i * 0.4F)));
                SealPainter.vertex(out, p, r * Mth.cos(s) * Mth.cos(a), r * Mth.sin(s), r * Mth.cos(s) * Mth.sin(a), u0, v0, c);
                SealPainter.vertex(out, p, r * Mth.cos(s) * Mth.cos(b), r * Mth.sin(s), r * Mth.cos(s) * Mth.sin(b), u1, v0, c);
                SealPainter.vertex(out, p, r * Mth.cos(t) * Mth.cos(b), r * Mth.sin(t), r * Mth.cos(t) * Mth.sin(b), u1, v1, c);
                SealPainter.vertex(out, p, r * Mth.cos(t) * Mth.cos(a), r * Mth.sin(t), r * Mth.cos(t) * Mth.sin(a), u0, v1, c);
            }
        }
    }

    @Override
    public boolean shouldRenderOffScreen(ArrayEntity e) { return true; }
    @Override
    public int getViewDistance() { return 96; }
    @Override
    public AABB getRenderBoundingBox(ArrayEntity e) { return new AABB(e.getBlockPos()).inflate(e.radius() + 2).expandTowards(0, e.kind() == ArrayKind.TELEPORT ? 8 : 0, 0); }
}
