package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.craft.RobeItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/** The armor of this mod on anybody who has arms and legs. */
class GearLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] PARTS = {"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"};

    GearLayer(RenderLayerParent<T, M> parent) { super(parent); }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T e, float swing, float amount, float partial, float age, float yaw, float pitch) {
        M model = getParentModel();
        if (model.young && e.isBaby()) return;
        ModelPart[] at = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
        boolean seated = SeatedLegs.now && e instanceof net.minecraft.client.player.AbstractClientPlayer;
        SeatedLegs.now = false;
        if (seated && model.body.visible) SeatedLegs.draw(pose, buffers, light, (net.minecraft.client.player.AbstractClientPlayer) e, model.rightLeg, model.leftLeg);
        float walk = model.riding ? 0 : Math.min(1, amount) * (0.55F + 0.45F * Math.abs(Mth.cos(swing * 0.6662F)));
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = e.getItemBySlot(slot);
            if (!(stack.getItem() instanceof ArmorItem a) || a.getEquipmentSlot() != slot || !BuiltInRegistries.ITEM.getKey(a).getNamespace().equals(EndlessHeavens.MODID)) continue;
            for (int i = 0; i < PARTS.length; i++) {
                if (seated && i >= 4 && model.body.visible) {
                    for (int half = 0; half < 2; half++) {
                        pose.pushPose();
                        SeatedLegs.bend(pose, at[i], i == 5, half == 1);
                        pose.scale(-1 / 16F, -1 / 16F, 1 / 16F);
                        RelicRenderer.worn(stack, PARTS[i], half == 0 ? RelicMesh.THIGH : RelicMesh.SHIN, pose, buffers, 0, light, OverlayTexture.NO_OVERLAY);
                        pose.popPose();
                    }
                    continue;
                }
                if (!at[i].visible) continue;
                pose.pushPose();
                at[i].translateAndRotate(pose);
                pose.scale(-1 / 16F, -1 / 16F, 1 / 16F); // the shapes are drawn with y up
                RelicRenderer.worn(stack, PARTS[i], seated && i == 1 ? RelicMesh.SEATED : RelicMesh.WHOLE, pose, buffers, walk, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
        int color = RobeItem.halo(e);
        if (color != 0 && model.body.visible) {
            float time = RelicRenderer.time();
            pose.pushPose();
            model.body.translateAndRotate(pose);
            pose.translate(0, 0.12F, 0.52F);
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(180));
            SealPainter.layer(pose, buffers, "ring_3", 0.95F, 0, time * 0.5F, SealPainter.color(color, 0.8F));
            SealPainter.layer(pose, buffers, "ring_1", 0.55F, 0.05F, -time * 0.8F, SealPainter.color(color, 0.7F));
            pose.popPose();
        }
    }
}
