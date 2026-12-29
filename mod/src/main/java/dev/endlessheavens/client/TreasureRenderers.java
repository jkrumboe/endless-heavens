package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.endlessheavens.block.MonumentBlock;
import dev.endlessheavens.block.MonumentEntity;
import dev.endlessheavens.block.PedestalEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Draws items large: signs and giant blades, and what lies on a pedestal. */
final class TreasureRenderers {
    private TreasureRenderers() {}

    static class Monument implements BlockEntityRenderer<MonumentEntity> {
        Monument(BlockEntityRendererProvider.Context context) {}

        @Override
        public void render(MonumentEntity e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            BlockState state = e.getBlockState();
            if (!(state.getBlock() instanceof MonumentBlock block)) return;
            float size = block.size(state), time = (e.getLevel().getGameTime() % 72000) + partial;
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(MonumentBlock.FACING).toYRot())); // now -z is where it looks
            switch (block.shape) {
                case SIGN -> pose.translate(0, 0, 0.5 - 0.016F * size - 0.01);
                case FLOATING -> {
                    pose.translate(0, Math.sin(time / 40) * 0.12 * Math.sqrt(size), 0);
                    pose.mulPose(Axis.YP.rotationDegrees((float) Math.sin(time / 90) * 14));
                }
                case PLANTED -> {
                    pose.translate(0, size * 0.5 - 0.5 - size * 0.12, 0);
                    pose.mulPose(Axis.ZP.rotationDegrees(180));
                }
                case STANDING, STATUE -> pose.translate(0, size * 0.5 - 0.5, 0);
            }
            pose.scale(size, size, block.shape == MonumentBlock.Shape.STATUE || RelicRenderer.isGreat(block.asItem()) ? size : size * 0.5F); // signs are flat pictures
            int bright = block.shape == MonumentBlock.Shape.FLOATING ? LightTexture.FULL_BRIGHT : LightTexture.pack(Math.max(block.shape == MonumentBlock.Shape.STATUE ? 4 : 11, LightTexture.block(light)), LightTexture.sky(light));
            draw(new ItemStack(block), pose, buffers, bright, e);
            pose.popPose();
        }

        @Override
        public boolean shouldRenderOffScreen(MonumentEntity e) { return true; }
        @Override
        public int getViewDistance() { return 192; }
        @Override
        public AABB getRenderBoundingBox(MonumentEntity e) { return new AABB(e.getBlockPos()).inflate(24); }
    }

    static class Pedestal implements BlockEntityRenderer<PedestalEntity> {
        Pedestal(BlockEntityRendererProvider.Context context) {}

        @Override
        public void render(PedestalEntity e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (e.item().isEmpty()) return;
            float time = (e.getLevel().getGameTime() % 72000) + partial;
            pose.pushPose();
            pose.translate(0.5, 1.45 + Math.sin(time / 18) * 0.05, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(time * 1.6F % 360));
            pose.scale(0.8F, 0.8F, 0.8F);
            Minecraft.getInstance().getItemRenderer().renderStatic(e.item(), ItemDisplayContext.FIXED, LightTexture.pack(15, LightTexture.sky(light)), OverlayTexture.NO_OVERLAY, pose, buffers, e.getLevel(), 0);
            pose.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(PedestalEntity e) { return new AABB(e.getBlockPos()).expandTowards(0, 1.5, 0); }
    }

    private static void draw(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, MonumentEntity e) {
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers, e.getLevel(), 0);
    }
}
