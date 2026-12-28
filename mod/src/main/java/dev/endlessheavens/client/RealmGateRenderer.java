package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.endlessheavens.hidden.RealmGate;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A round gate that stands in the air: closed under a great seal, or open to another sky. */
class RealmGateRenderer extends EntityRenderer<RealmGate> {
    RealmGateRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(RealmGate e) { return BeaconRenderer.BEAM_LOCATION; }

    @Override
    public void render(RealmGate e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = e.tickCount + partial, open = Mth.lerp(partial, e.lastWide, e.wide), r = 2.1F;
        int color = e.kind().color, white = SealPainter.mix(0xFF000000 | color, 0xFFFFFFFF, 0.55F);
        pose.pushPose();
        pose.translate(0, r + 0.25F + 0.06F * Mth.sin(time * 0.05F), 0);
        SealPainter.deepLayer(pose, buffers, "disc", r * 0.98F, 0, 0, SealPainter.color(SealPainter.mix(0x140A22, color, 0.35F * open), 0.93F));
        // Each side has its own rings, so that neither is seen through the other
        for (int side = 0; side < 2; side++) {
            pose.pushPose();
            if (side == 1) pose.mulPose(Axis.YP.rotationDegrees(180));
            SealPainter.deepLayer(pose, buffers, "veil", r * 0.96F, 0.02F, time * (0.25F + open), SealPainter.color(color, 0.35F + 0.6F * open));
            for (int i = 0; i < 5; i++) {
                float gone = i < 2 ? 0 : open; // the inner rings dissolve when it opens
                SealPainter.deepLayer(pose, buffers, "ring_" + i, r * (1.08F + 0.5F * gone * (i - 1) / 5), 0.04F + 0.02F * i, time * (i % 2 == 0 ? 0.5F : -0.7F) * (1 + i * 0.2F), SealPainter.color(i % 2 == 0 ? color : white, 1 - gone));
            }
            SealPainter.deepLayer(pose, buffers, "core", r * 1.08F, 0.18F, 0, SealPainter.color(white, 1 - open));
            pose.popPose();
        }
        pose.popPose();
        if (!e.isExit()) {
            pose.pushPose();
            pose.translate(-0.5F, r * 2 + 1.4F, -0.5F); // above the name
            BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partial, 1, e.level().getGameTime(), 0, 160, 0xFF000000 | color, 0.16F, 0.34F);
            pose.popPose();
        }
        if (entityRenderDispatcher.distanceToSqr(e) < 48 * 48) {
            pose.pushPose();
            // Closer to the eye than the seal, or that hides half of it from the side. It looks the same because it is smaller by as much
            float near = 0.4F;
            var to = entityRenderDispatcher.camera.getPosition().subtract(e.getPosition(partial)).subtract(0, r * 2 + 0.75, 0).scale(near);
            pose.translate(to.x, r * 2 + 0.75 + to.y, to.z);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            pose.scale(0.034F * (1 - near), -0.034F * (1 - near), 0.034F * (1 - near));
            var name = e.kind().displayName();
            var label = e.label();
            int back = 0x60000000;
            getFont().drawInBatch(name, -getFont().width(name) / 2F, -11, 0xFFFFFFFF, false, pose.last().pose(), buffers, net.minecraft.client.gui.Font.DisplayMode.NORMAL, back, LightTexture.FULL_BRIGHT);
            getFont().drawInBatch(label, -getFont().width(label) / 2F, 0, 0xFFFFFFFF, false, pose.last().pose(), buffers, net.minecraft.client.gui.Font.DisplayMode.NORMAL, back, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }
}
