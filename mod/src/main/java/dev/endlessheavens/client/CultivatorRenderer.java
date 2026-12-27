package dev.endlessheavens.client;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.CultivatorMob;
import java.util.function.Function;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** People who cultivate. Uses the player skin layout, so robes can stand out from the body. */
class CultivatorRenderer<T extends CultivatorMob> extends HumanoidMobRenderer<T, PlayerModel<T>> {
    private final Function<T, String> skin;

    CultivatorRenderer(EntityRendererProvider.Context context, Function<T, String> skin) {
        super(context, new Model<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        this.skin = skin;
        addLayer(new RankLayer<>(this, context.bakeLayer(RankLayer.LAYER)));
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) { return EndlessHeavens.id("textures/entity/" + skin.apply(entity) + ".png"); }

    /** Raises the right palm during the wind-up. */
    private static class Model<T extends CultivatorMob> extends PlayerModel<T> {
        Model(ModelPart root) { super(root, false); }

        @Override
        public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch);
            if (entity.isCharging()) {
                rightArm.xRot = (float) -Math.PI / 2 + head.xRot;
                rightArm.yRot = head.yRot;
                rightArm.zRot = 0;
                rightSleeve.copyFrom(rightArm);
            }
        }
    }
}
