package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.endlessheavens.hidden.Veil;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Rings in the air that turn towards the eye. For most people there is nothing at all. */
class VeilRenderer extends EntityRenderer<Veil> {
    VeilRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(Veil e) { return BeaconRenderer.BEAM_LOCATION; }

    @Override
    public void render(Veil e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float seen = Mth.lerp(partial, e.lastSeen, e.seen), time = e.tickCount + partial, r = 1.45F;
        if (seen < 0.02F) return;
        int color = e.color(), white = SealPainter.mix(0xFF000000 | color, 0xFFFFFFFF, 0.6F);
        pose.pushPose();
        pose.translate(0, r + 0.2F + 0.05F * Mth.sin(time * 0.05F), 0);
        var to = entityRenderDispatcher.camera.getPosition().subtract(e.getPosition(partial));
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(to.x, to.z)));
        if (seen > 0.7F) SealPainter.deepLayer(pose, buffers, "disc", r * 0.96F, 0, 0, SealPainter.color(SealPainter.mix(0x140A22, color, 0.4F), (seen - 0.7F) * 2.6F));
        SealPainter.glow(pose, buffers, "veil", r * 0.95F, 0.03F, time * 0.8F, SealPainter.color(color, 0.8F * seen));
        SealPainter.glow(pose, buffers, "ring_0", r * 1.05F, 0.06F, time * 0.6F, SealPainter.color(white, seen));
        SealPainter.glow(pose, buffers, "ring_2", r * 1.2F, 0.08F, -time * 0.9F, SealPainter.color(color, 0.9F * seen));
        SealPainter.glow(pose, buffers, "ring_4", r * (1.32F + 0.05F * Mth.sin(time * 0.08F)), 0.1F, time * 0.4F, SealPainter.color(white, 0.6F * seen));
        pose.popPose();
    }
}
