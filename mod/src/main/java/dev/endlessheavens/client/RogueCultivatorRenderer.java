package dev.endlessheavens.client;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.RogueCultivator;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

class RogueCultivatorRenderer extends HumanoidMobRenderer<RogueCultivator, HumanoidModel<RogueCultivator>> {
    private static final ResourceLocation TEXTURE = EndlessHeavens.id("textures/entity/rogue_cultivator.png");

    RogueCultivatorRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(RogueCultivator entity) {
        return TEXTURE;
    }

    /** Uses the normal player skin layout, and raises the right palm during the wind-up. */
    private static class Model extends HumanoidModel<RogueCultivator> {
        Model(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(RogueCultivator entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch);
            if (entity.isCharging()) {
                rightArm.xRot = (float) -Math.PI / 2 + head.xRot;
                rightArm.yRot = head.yRot;
                rightArm.zRot = 0;
            }
        }
    }
}
