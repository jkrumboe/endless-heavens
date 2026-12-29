package dev.endlessheavens.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.GateHeartBlock;
import dev.endlessheavens.world.Gate;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Draws seals ring by ring, in the world and on screens. The pictures come from tools/seals.py. */
public final class SealPainter {
    /** Where one ring ends and the next begins, from the outside to the core. The same numbers are in tools/seals.py. */
    public static final float[] EDGES = {1, 0.84F, 0.69F, 0.54F, 0.39F, 0.22F};
    public static final int VIOLET = 0xFFC08CFF, GOLD = 0xFFFFD684;
    private static final Map<String, ResourceLocation> PICTURES = new HashMap<>();
    private static final Map<String, RenderType> TYPES = new HashMap<>();

    private SealPainter() {}

    private static ResourceLocation picture(String name) { return PICTURES.computeIfAbsent(name, n -> EndlessHeavens.id("textures/seal/" + n + ".png")); }

    /** Shines by itself, seen from both sides, and drawn smoothly. */
    private static final class Shard extends RenderStateShard {
        private Shard() { super("", () -> {}, () -> {}); }

        static RenderType create(ResourceLocation picture, boolean deep) {
            return RenderType.create(deep ? "endlessheavens_seal_deep" : "endlessheavens_seal", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false, RenderType.CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER).setTextureState(new TextureStateShard(picture, true, false)).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL).setWriteMaskState(deep ? COLOR_DEPTH_WRITE : COLOR_WRITE).setOverlayState(OVERLAY).createCompositeState(false));
        }
    }

    static RenderType type(String name) { return TYPES.computeIfAbsent(name, n -> Shard.create(picture(n), false)); }
    private static final Map<String, RenderType> DEEP = new HashMap<>();
    /** Hides what is drawn later and lies behind it: clouds, water, rain. For seals that stand in the open. Draw the layer that is farthest away first. */
    static RenderType deep(String name) { return DEEP.computeIfAbsent(name, n -> Shard.create(picture(n), true)); }

    static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float u, float v, int color) {
        out.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    /** A picture around the origin, upright, facing along z. angle is in degrees, with the clock for whoever stands in front (at +z). */
    public static void layer(PoseStack pose, MultiBufferSource buffers, String name, float radius, float z, float angle, int color) { layer(pose, buffers.getBuffer(type(name)), radius, z, angle, color); }
    /** The same, but equally bright however far it has turned. */
    static void glow(PoseStack pose, MultiBufferSource buffers, String name, float radius, float z, float angle, int color) {
        if (color >>> 24 < 4) return;
        VertexConsumer out = buffers.getBuffer(type(name));
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(-angle));
        PoseStack.Pose p = pose.last();
        for (int i = 0; i < 4; i++) {
            int u = i == 1 || i == 2 ? 1 : 0, v = i < 2 ? 1 : 0;
            out.addVertex(p, u == 1 ? radius : -radius, v == 1 ? -radius : radius, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        }
        pose.popPose();
    }
    /** The same for a seal that stands in the open. */
    public static void deepLayer(PoseStack pose, MultiBufferSource buffers, String name, float radius, float z, float angle, int color) { layer(pose, buffers.getBuffer(deep(name)), radius, z, angle, color); }

    private static void layer(PoseStack pose, VertexConsumer out, float radius, float z, float angle, int color) {
        if (color >>> 24 < 4) return;
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(-angle));
        PoseStack.Pose p = pose.last();
        vertex(out, p, -radius, -radius, z, 0, 1, color);
        vertex(out, p, radius, -radius, z, 1, 1, color);
        vertex(out, p, radius, radius, z, 1, 0, color);
        vertex(out, p, -radius, radius, z, 0, 0, color);
        pose.popPose();
    }

    public static int color(int rgb, float alpha) { return Math.round(255 * Mth.clamp(alpha, 0, 1)) << 24 | rgb & 0xFFFFFF; }

    public static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) out |= Math.round(Mth.lerp(t, a >>> shift & 255, b >>> shift & 255)) << shift;
        return out;
    }

    /** A small seal that lies on something closed. */
    public static void small(PoseStack pose, MultiBufferSource buffers, float radius, float time, int color) {
        float whole = radius / EDGES[2], glow = 0.8F + 0.2F * Mth.sin(time * 0.08F);
        layer(pose, buffers, "disc", radius, 0, 0, 0xB0140A22);
        layer(pose, buffers, "ring_2", whole, 0.004F, time * 0.9F, color(color, glow));
        layer(pose, buffers, "ring_3", whole, 0.008F, -time * 1.3F, color(color, glow));
        layer(pose, buffers, "ring_4", whole, 0.012F, time * 1.8F, color(color, glow));
        layer(pose, buffers, "core", whole, 0.016F, 0, color(mix(color, 0xFFFFFFFF, 0.5F), 1));
    }

    // --- On screens ---

    /** One picture of the seal around a point of the screen. */
    public static void draw(GuiGraphics g, String name, float x, float y, float radius, float angle, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        g.pose().scale(radius / 64, radius / 64, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, (color >>> 24) / 255F);
        g.blit(picture(name), -64, -64, 0, 0, 128, 128, 128, 128);
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
    }

    // --- The great gate ---

    static class Heart implements BlockEntityRenderer<GateHeartBlock.Entity> {
        /** Where the chains hold the ring, in parts of its radius. */
        private static final float[][] HOOKS = {{-0.98F, -0.42F}, {0.98F, -0.42F}, {-0.78F, 0.78F}, {0.78F, 0.78F}};

        Heart(BlockEntityRendererProvider.Context context) {}

        @Override
        public void render(GateHeartBlock.Entity e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            float time = (e.getLevel().getGameTime() % 24000) + partial, open = Mth.lerp(partial, e.openBefore, e.open), r = e.radius() + 0.35F, flash = Mth.sin(open * Mth.PI);
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(-e.getBlockState().getValue(GateHeartBlock.FACING).toYRot()));
            // The seal looks the same from both sides
            var eye = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(net.minecraft.world.phys.Vec3.atCenterOf(e.getBlockPos()));
            var front = e.getBlockState().getValue(GateHeartBlock.FACING).getNormal();
            float near = eye.x * front.getX() + eye.z * front.getZ() < 0 ? -1 : 1;
            // What lies behind: darkness, then a sky that turns
            deepLayer(pose, buffers, "disc", r + 0.9F, -0.05F * near, 0, mix(0xF00C0618, 0xE0103A4C, open));
            deepLayer(pose, buffers, "veil", r + 0.9F, -0.04F * near, time * (0.12F + 0.9F * open), mix(color(0x6A2CB4, 0.75F), color(0x7FE8F0, 0.95F), open));
            deepLayer(pose, buffers, "veil", r * 0.8F, -0.03F * near, -time * (0.2F + 1.4F * open), mix(color(0xA03CD8, 0.4F), color(0xFFF0C0, 0.75F), open));
            for (int i = 0; i < GateHeartBlock.Entity.RINGS; i++) {
                float angle = Mth.rotLerp(partial, e.before[i], e.angle[i]), pulse = 0.82F + 0.18F * Mth.sin(time * 0.05F + i * 1.3F);
                int color = mix(mix(color(0xB878FF, pulse), 0xFFFFD278, e.gold[i]), i % 2 == 0 ? 0xFFFFE6A8 : 0xFFA8F4EA, open);
                // The rings come forward one after the other when the way opens
                float z = open * (1.6F - 0.55F * i) + 0.02F * i;
                if (z > 0.3F) layer(pose, buffers, "ring_" + (4 - i), r, -z * near, angle, color(color, 0.7F));
                deepLayer(pose, buffers, "ring_" + (4 - i), r * (1 + 0.05F * flash), z * near, angle, color);
            }
            deepLayer(pose, buffers, "core", r * (1 + 0.6F * flash), 0.12F * near, -time * 0.4F, color(mix(0xE8CCFF, 0xFFFFFF, open) & 0xFFFFFF, 1 - 0.75F * open));
            for (int i = 0; i < 4; i++) if (e.chain[i] > 0.01F) chain(pose, buffers, i, e.chain[i], r, time);
            pose.popPose();
        }

        private static void chain(PoseStack pose, MultiBufferSource buffers, int i, float left, float r, float time) {
            BlockPos a = Gate.ANCHORS[i];
            float x0 = a.getX(), y0 = a.getY() + 1.5F, z0 = a.getZ(), x1 = HOOKS[i][0] * r, y1 = HOOKS[i][1] * r, z1 = 1.6F, length = Mth.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
            VertexConsumer out = buffers.getBuffer(deep("chain"));
            PoseStack.Pose p = pose.last();
            int n = 18;
            float fall = (1 - left) * (1 - left) * 14, half = 0.42F;
            float dx = (x1 - x0) / length, dz = (z1 - z0) / length, flat = Mth.sqrt(dx * dx + dz * dz), sx = -dz / flat * half, sz = dx / flat * half;
            for (int k = 0; k < n; k++) {
                float s = (float) k / n, t = (float) (k + 1) / n;
                float[] u = point(x0, y0, z0, x1, y1, z1, s, length, fall), v = point(x0, y0, z0, x1, y1, z1, t, length, fall);
                int c0 = color(0xD0A4FF, left * (0.6F + 0.4F * Mth.sin(s * 9 - time * 0.12F))), c1 = color(0xD0A4FF, left * (0.6F + 0.4F * Mth.sin(t * 9 - time * 0.12F)));
                float v0 = s * length / 2.2F, v1 = t * length / 2.2F;
                vertex(out, p, u[0] - sx, u[1], u[2] - sz, 0, v0, c0);
                vertex(out, p, u[0] + sx, u[1], u[2] + sz, 1, v0, c0);
                vertex(out, p, v[0] + sx, v[1], v[2] + sz, 1, v1, c1);
                vertex(out, p, v[0] - sx, v[1], v[2] - sz, 0, v1, c1);
                vertex(out, p, u[0], u[1] - half, u[2], 0, v0 + 0.25F, c0);
                vertex(out, p, u[0], u[1] + half, u[2], 1, v0 + 0.25F, c0);
                vertex(out, p, v[0], v[1] + half, v[2], 1, v1 + 0.25F, c1);
                vertex(out, p, v[0], v[1] - half, v[2], 0, v1 + 0.25F, c1);
            }
        }

        /** Chains hang through a little, and fall when they are let go. */
        private static float[] point(float x0, float y0, float z0, float x1, float y1, float z1, float t, float length, float fall) {
            float sag = 4 * t * (1 - t) * length * 0.045F;
            return new float[] {Mth.lerp(t, x0, x1), Math.max(Mth.lerp(t, y0, y1) - sag - fall * (0.3F + t), y0 - 1.4F), Mth.lerp(t, z0, z1)};
        }

        @Override
        public boolean shouldRenderOffScreen(GateHeartBlock.Entity e) { return true; }
        @Override
        public int getViewDistance() { return 224; }
        @Override
        public AABB getRenderBoundingBox(GateHeartBlock.Entity e) { return new AABB(e.getBlockPos()).inflate(42); }
    }
}
