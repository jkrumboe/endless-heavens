package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.road.Traveller;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

/** People on the way. Whoever camps has a small fire in front of them, which leaves nothing behind in the world. */
class TravellerRenderer extends CultivatorRenderer<Traveller> {
    TravellerRenderer(EntityRendererProvider.Context context) { super(context, Traveller::skin); }

    @Override
    public void render(Traveller e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, e.resting() == CultivatorMob.Rest.CAMP ? LightTexture.pack(Math.max(13, LightTexture.block(light)), LightTexture.sky(light)) : light);
        if (e.resting() != CultivatorMob.Rest.CAMP) return;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot)));
        pose.translate(-0.45, 0, 1.05);
        pose.scale(0.9F, 0.9F, 0.9F);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.CAMPFIRE.defaultBlockState(), pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
