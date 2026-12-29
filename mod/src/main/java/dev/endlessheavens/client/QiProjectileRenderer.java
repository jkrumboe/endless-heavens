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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Crescents of sword light, needles and flying swords. */
class QiProjectileRenderer extends EntityRenderer<QiProjectile> {
    private static final ResourceLocation COVER = EndlessHeavens.id("textures/particle/art.png");

    QiProjectileRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(QiProjectile p) { return COVER; }

    @Override
    public void render(QiProjectile p, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        var way = p.getDeltaMovement();
        double flat = way.horizontalDistance();
        if (flat + Math.abs(way.y) < 1e-4) return;
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutout(COVER));
        float grow = Math.min(1, (p.tickCount + partial) / 4F), size = p.isNeedle() ? p.isSword() ? 0.62F : 0.5F : 0.7F + 1.1F * grow;
        pose.pushPose();
        pose.translate(0, 0.25, 0);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(-way.x, -way.z)));
        pose.mulPose(Axis.XP.rotation((float) Math.atan2(way.y, flat) - (p.isNeedle() ? Mth.HALF_PI : 0))); // blades point upwards, and the crescent ahead
        if (p.isNeedle()) pose.mulPose(Axis.YP.rotationDegrees(p.getId() * 40 % 360));
        else pose.mulPose(Axis.ZP.rotationDegrees((p.getId() % 3 - 1) * 14)); // no two cuts are alike
        size *= 0.88F + 0.12F * p.form();
        pose.scale(size, size, size);
        ArtMesh.get(p.isSword() ? "sword" : p.isNeedle() ? "needle" : "crescent").draw(buffer, pose.last().pose(), p.form() >= 3 ? SealPainter.mix(0xFF000000 | p.color(), 0xFFFFE6A0, 0.35F) & 0xFFFFFF : p.color(), 1, 0, 0, 1, 1, true);
        pose.popPose();
        super.render(p, yaw, partial, pose, buffers, light);
    }

    @Override
    protected int getBlockLightLevel(QiProjectile p, net.minecraft.core.BlockPos pos) { return 15; }
}
