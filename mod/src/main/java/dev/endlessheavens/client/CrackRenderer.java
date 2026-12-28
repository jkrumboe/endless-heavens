package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.rift.SpaceCrack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A tear with nothing behind it but a turning sky. It always shows itself to whoever looks at it. */
class CrackRenderer extends EntityRenderer<SpaceCrack> {
    CrackRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(SpaceCrack e) { return EndlessHeavens.id("textures/seal/crack.png"); }

    @Override
    public void render(SpaceCrack e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float wide = Mth.lerp(partial, e.lastWide, e.wide), time = e.tickCount + partial;
        if (wide < 0.02F) return;
        float high = e.getBbHeight() * (0.75F + 0.25F * wide), shake = wide < 0.95F ? 0.05F * Mth.sin(time * 2.3F) : 0.012F * Mth.sin(time * 0.31F);
        var camera = entityRenderDispatcher.camera;
        pose.pushPose();
        pose.translate(0, e.getBbHeight() / 2, 0);
        // It turns to the viewer, but stays upright
        pose.mulPose(Axis.YP.rotationDegrees(180 - camera.getYRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(e.getYRot() % 30 - 15));
        boolean exit = e.kind() == SpaceCrack.Kind.EXIT;
        int glow = exit ? 0xFFE0A0 : 0xA468FF;
        SealPainter.layer(pose, buffers, "shade", high * 1.05F, -0.03F, 0, SealPainter.color(exit ? 0x402810 : 0x12061E, 0.85F * wide));
        pose.scale(Math.max(0.05F, wide) * (0.8F + shake), 1, 1);
        SealPainter.deepLayer(pose, buffers, "crack", high * 0.78F * 1.08F, 0, 0, SealPainter.color(glow, 0.75F + 0.25F * Mth.sin(time * 0.17F)));
        SealPainter.deepLayer(pose, buffers, "crack_core", high * 0.78F, 0.01F, 0, 0xFFFFFFFF);
        // Small cracks around it come and go
        for (int i = 0; i < 3; i++) {
            float t = (time * 0.012F + i / 3F) % 1, a = Mth.sin(t * Mth.PI);
            pose.pushPose();
            pose.translate(Mth.sin(i * 2.1F + (int) (time * 0.012F + i / 3F)) * high * 0.42F, Mth.cos(i * 1.7F) * high * 0.3F, 0.02F);
            pose.scale(0.5F, 1, 1);
            SealPainter.deepLayer(pose, buffers, "crack", high * 0.2F, 0, 40 * i - 30, SealPainter.color(glow, 0.8F * a * wide));
            pose.popPose();
        }
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }
}
