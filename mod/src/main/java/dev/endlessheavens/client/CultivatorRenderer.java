package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.CultivatorMob;
import java.util.function.Function;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import dev.endlessheavens.block.DecoBlocks;

/** People who cultivate. Uses the player skin layout, so robes can stand out from the body. */
class CultivatorRenderer<T extends CultivatorMob> extends HumanoidMobRenderer<T, PlayerModel<T>> {
    private final Function<T, String> skin;
    private final PlayerModel<T> wide, slim;

    CultivatorRenderer(EntityRendererProvider.Context context, Function<T, String> skin) {
        super(context, new Model<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
        wide = model;
        slim = new Model<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.skin = skin;
        layers.removeIf(l -> l instanceof ItemInHandLayer);
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()) { // a lantern lights itself
            @Override
            protected void renderArmWithItem(LivingEntity e, ItemStack item, ItemDisplayContext how, HumanoidArm arm, PoseStack pose, MultiBufferSource buffers, int light) {
                super.renderArmWithItem(e, item, how, arm, pose, buffers, item.is(DecoBlocks.ALL.get("paper_lantern").get().asItem()) ? LightTexture.FULL_BRIGHT : light);
            }
        });
        addLayer(new WomanLayer<>(this, context.bakeLayer(WomanLayer.LAYER)));
        addLayer(new RankLayer<>(this, context.bakeLayer(RankLayer.LAYER)));
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) { return SKINS.computeIfAbsent(skin.apply(entity), s -> EndlessHeavens.id("textures/entity/" + s + ".png")); }
    private static final java.util.Map<String, ResourceLocation> SKINS = new java.util.HashMap<>();

    @Override
    public void render(T entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        model = WomanLayer.wears(skin.apply(entity)) ? slim : wide;
        super.render(entity, yaw, partial, pose, buffers, light);
    }

    /** Children are small people with a large head. Everything worn over the skin shrinks with them. */
    @Override
    protected void scale(T entity, PoseStack pose, float partial) {
        super.scale(entity, pose, partial);
        if (entity.isBaby()) pose.scale(0.56F, 0.56F, 0.56F);
    }

    /** Raises the right palm during the wind-up. */
    private static class Model<T extends CultivatorMob> extends PlayerModel<T> {
        Model(ModelPart root, boolean slim) { super(root, slim); }

        @Override
        public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            young = false; // the usual way only shrinks the body itself, not the clothes on it
            float big = entity.isBaby() ? 1.32F : 1;
            head.xScale = head.yScale = head.zScale = big;
            CultivatorMob.Rest rest = entity.resting();
            if (rest == CultivatorMob.Rest.SIT || rest == CultivatorMob.Rest.CAMP) riding = true;
            super.setupAnim(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch);
            if (rest == CultivatorMob.Rest.DOZE) {
                head.xRot = 0.75F + 0.05F * net.minecraft.util.Mth.sin(age * 0.06F);
                head.yRot = 0.1F;
                hat.copyFrom(head);
            } else if (rest == CultivatorMob.Rest.CAMP) { // cross-legged
                rightLeg.yRot = 0.75F;
                leftLeg.yRot = -0.75F;
                rightLeg.xRot = leftLeg.xRot = -1.5F;
                rightPants.copyFrom(rightLeg);
                leftPants.copyFrom(leftLeg);
            } else if (entity.getOffhandItem().is(DecoBlocks.ALL.get("paper_lantern").get().asItem())) { // held out in front
                leftArm.xRot = -1.05F + 0.06F * net.minecraft.util.Mth.sin(age * 0.09F);
                leftArm.zRot = -0.08F;
                leftSleeve.copyFrom(leftArm);
            }
            if (entity.isCharging()) {
                rightArm.xRot = (float) -Math.PI / 2 + head.xRot;
                rightArm.yRot = head.yRot;
                rightArm.zRot = 0;
                rightSleeve.copyFrom(rightArm);
            }
        }
    }
}
