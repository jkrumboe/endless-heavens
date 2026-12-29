package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.CultivatorMob;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;

/** Pinned-up hair, wide sleeves and a long skirt. Which kind of hair it is, the picture decides: what somebody does not wear is left empty in it. */
class WomanLayer<T extends CultivatorMob> extends RenderLayer<T, PlayerModel<T>> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(EndlessHeavens.id("woman"), "main");
    private final ModelPart head, body, right, left;

    WomanLayer(RenderLayerParent<T, PlayerModel<T>> parent, ModelPart root) {
        super(parent);
        head = root.getChild("head");
        body = root.getChild("body");
        right = root.getChild("right");
        left = root.getChild("left");
    }

    private static final java.util.Map<String, RenderType> DRESSES = new java.util.HashMap<>();
    /** Too small to be seen from far away. */
    private static final String[] SMALL = {"pin", "tassel", "lock_r", "lock_l"};

    /** Skins of women have it in their name. */
    static boolean wears(String skin) { return skin.contains("woman"); }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO), body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO),
                right = root.addOrReplaceChild("right", CubeListBuilder.create(), PartPose.offset(-5, 2, 0)), left = root.addOrReplaceChild("left", CubeListBuilder.create(), PartPose.offset(5, 2, 0));
        head.addOrReplaceChild("high_bun", CubeListBuilder.create().texOffs(0, 0).addBox(-2, -11.6F, -0.5F, 4, 4, 4), PartPose.rotation(-0.22F, 0, 0));
        head.addOrReplaceChild("bun_r", CubeListBuilder.create().texOffs(0, 8).addBox(-5.4F, -10.2F, -1, 3, 3, 3), PartPose.ZERO);
        head.addOrReplaceChild("bun_l", CubeListBuilder.create().texOffs(12, 8).addBox(2.4F, -10.2F, -1, 3, 3, 3), PartPose.ZERO);
        head.addOrReplaceChild("knot", CubeListBuilder.create().texOffs(16, 0).addBox(-2.5F, -4, 3.9F, 5, 4, 3), PartPose.ZERO);
        head.addOrReplaceChild("pin", CubeListBuilder.create().texOffs(0, 14).addBox(-6, -9.8F, 1, 12, 1, 1, new CubeDeformation(-0.15F)), PartPose.rotation(0, 0, 0.12F));
        head.addOrReplaceChild("tassel", CubeListBuilder.create().texOffs(28, 8).addBox(4.6F, -9, 1, 1, 5, 1, new CubeDeformation(-0.2F)), PartPose.ZERO);
        head.addOrReplaceChild("flower", CubeListBuilder.create().texOffs(32, 0).addBox(3.2F, -8.9F, -3.2F, 2, 3, 3), PartPose.ZERO);
        head.addOrReplaceChild("lock_r", CubeListBuilder.create().texOffs(0, 16).addBox(-4.5F, -5, -4.6F, 1, 8, 1), PartPose.ZERO);
        head.addOrReplaceChild("lock_l", CubeListBuilder.create().texOffs(4, 16).addBox(3.5F, -5, -4.6F, 1, 8, 1), PartPose.ZERO);
        body.addOrReplaceChild("hair", CubeListBuilder.create().texOffs(44, 0).addBox(-4, -1.5F, 0, 8, 14, 1), PartPose.offset(0, 0, 2.3F));
        body.addOrReplaceChild("front", CubeListBuilder.create().texOffs(0, 30).addBox(-4.7F, 0, -0.5F, 9.4F, 12.6F, 1), PartPose.offset(0, 10.6F, -2.1F));
        body.addOrReplaceChild("back", CubeListBuilder.create().texOffs(22, 30).addBox(-4.7F, 0, -0.5F, 9.4F, 12.6F, 1), PartPose.offset(0, 10.6F, 2.1F));
        body.addOrReplaceChild("side_r", CubeListBuilder.create().texOffs(0, 46).addBox(-0.5F, 0, -2.6F, 1, 12.4F, 5.2F), PartPose.offsetAndRotation(-4.1F, 10.6F, 0, 0, 0, 0.1F));
        body.addOrReplaceChild("side_l", CubeListBuilder.create().texOffs(14, 46).addBox(-0.5F, 0, -2.6F, 1, 12.4F, 5.2F), PartPose.offsetAndRotation(4.1F, 10.6F, 0, 0, 0, -0.1F));
        right.addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(28, 46).addBox(-2.6F, 3.4F, -2.6F, 4.2F, 5, 5.2F), PartPose.ZERO);
        left.addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(46, 46).addBox(-1.6F, 3.4F, -2.6F, 4.2F, 5, 5.2F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T mob, float swing, float amount, float partial, float age, float yaw, float pitch) {
        String skin = getTextureLocation(mob).getPath();
        if (!wears(skin) || mob.isInvisible()) return;
        PlayerModel<T> parent = getParentModel();
        head.copyFrom(parent.head);
        body.copyFrom(parent.body);
        right.copyFrom(parent.rightArm);
        left.copyFrom(parent.leftArm);
        float step = Math.max(Math.abs(parent.rightLeg.xRot), Math.abs(parent.leftLeg.xRot)), breath = Mth.sin(age * 0.05F) * 0.015F;
        body.getChild("front").xRot = -0.12F - step * 0.9F - breath; // the skirt gives way to the legs
        body.getChild("back").xRot = 0.14F + step * 0.8F + breath;
        body.getChild("hair").xRot = 0.05F + Math.min(0.5F, amount * 0.4F) + breath - Math.min(0, parent.head.xRot * 0.3F);
        var out = buffers.getBuffer(DRESSES.computeIfAbsent(skin, s -> RenderType.entityCutoutNoCull(EndlessHeavens.id(s.replace(".png", "_dress.png")))));
        boolean near = pose.last().pose().getTranslation(new org.joml.Vector3f()).lengthSquared() < 20 * 20;
        for (String small : SMALL) head.getChild(small).visible = near;
        int overlay = LivingEntityRenderer.getOverlayCoords(mob, 0);
        for (ModelPart part : new ModelPart[] {head, body, right, left}) part.render(pose, out, light, overlay);
    }
}
