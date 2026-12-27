package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.QiProjectile;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Crescents of sword light and flying swords of light. */
class QiProjectileRenderer extends EntityRenderer<QiProjectile> {
    private static final ResourceLocation WAVE = EndlessHeavens.id("textures/entity/qi_wave.png"), SWORD = EndlessHeavens.id("textures/entity/qi_sword.png");

    QiProjectileRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(QiProjectile p) { return p.isNeedle() ? SWORD : WAVE; }

    @Override
    public void render(QiProjectile p, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        var way = p.getDeltaMovement();
        double flat = way.horizontalDistance();
        if (flat + Math.abs(way.y) < 1e-4) return;
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(getTextureLocation(p)));
        int color = p.color(), red = color >> 16 & 255, green = color >> 8 & 255, blue = color & 255;
        float grow = Math.min(1, (p.tickCount + partial) / 4F), size = p.isNeedle() ? 0.55F : 0.7F + 1.1F * grow;
        pose.pushPose();
        pose.translate(0, 0.25, 0);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(-way.x, -way.z)));
        pose.mulPose(Axis.XP.rotation((float) Math.atan2(way.y, flat) - Mth.HALF_PI)); // the pictures point upwards
        if (!p.isNeedle()) pose.mulPose(Axis.YP.rotationDegrees((p.getId() % 3 - 1) * 14)); // no two cuts are alike
        int planes = p.isNeedle() ? 2 : 1;
        for (int i = 0; i < planes; i++) {
            quad(buffer, pose, size, red, green, blue);
            pose.pushPose();
            pose.scale(0.8F, 0.8F, 0.8F);
            quad(buffer, pose, size, (red + 510) / 3, (green + 510) / 3, (blue + 510) / 3); // brighter inside
            pose.popPose();
            pose.mulPose(Axis.YP.rotationDegrees(90));
        }
        pose.popPose();
        super.render(p, yaw, partial, pose, buffers, light);
    }

    private static void quad(VertexConsumer b, PoseStack pose, float s, int red, int green, int blue) {
        float[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int side = 0; side < 2; side++) for (int i = 0; i < 4; i++) {
            float[] c = corners[side == 0 ? i : 3 - i];
            b.addVertex(pose.last(), c[0] * s, c[1] * s, 0).setColor(red, green, blue, 255).setUv((c[0] + 1) / 2, (1 - c[1]) / 2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
        }
    }

    @Override
    protected int getBlockLightLevel(QiProjectile p, net.minecraft.core.BlockPos pos) { return 15; }
}
