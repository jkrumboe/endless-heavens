package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.endlessheavens.entity.PlayerDouble;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;

/** Someone who looks like a player. The inner demon is much darker. */
class DoubleRenderer extends HumanoidMobRenderer<PlayerDouble, PlayerModel<PlayerDouble>> {
    DoubleRenderer(EntityRendererProvider.Context context) {
        super(context, new Tinted(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(PlayerDouble entity) {
        UUID owner = entity.getOwner();
        var connection = Minecraft.getInstance().getConnection();
        var info = owner == null || connection == null ? null : connection.getPlayerInfo(owner);
        return info != null ? info.getSkin().texture() : owner != null ? DefaultPlayerSkin.get(owner).texture() : DefaultPlayerSkin.getDefaultTexture();
    }

    private static class Tinted extends PlayerModel<PlayerDouble> {
        private boolean demon;
        Tinted(ModelPart root) { super(root, false); }

        @Override
        public void setupAnim(PlayerDouble entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch);
            demon = entity.isDemon();
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
            super.renderToBuffer(pose, buffer, light, overlay, demon ? 0xFF6A2A3A : color);
        }
    }
}
