package dev.endlessheavens.client;

import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.BoneCultivator;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Bones in the rags of a robe. The picture comes from tools/skins.py. */
class BonesRenderer extends HumanoidMobRenderer<BoneCultivator, HumanoidModel<BoneCultivator>> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(EndlessHeavens.id("bone_cultivator"), "main");
    private static final ResourceLocation SKIN = EndlessHeavens.id("textures/entity/bone_cultivator.png");
    private static final RenderType EYES = RenderType.eyes(EndlessHeavens.id("textures/entity/bone_cultivator_eyes.png"));

    BonesRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(LAYER)), 0.4F);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() { return EYES; }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(BoneCultivator mob) { return SKIN; }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // A skull with a jaw, and what is left of a topknot
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -8, -4, 7, 6, 8).texOffs(30, 0).addBox(-2.5F, -2.2F, -3.8F, 5, 2, 4).texOffs(48, 0).addBox(-1.5F, -10.4F, 0, 3, 3, 3)
                .texOffs(48, 6).addBox(-4, -9.4F, 1, 8, 1, 0), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        // Ribs around a spine, a hip, and strips of cloth over one shoulder
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 14).addBox(-3.5F, 0.2F, -1.8F, 7, 7, 4).texOffs(22, 14).addBox(-0.5F, 7, -0.4F, 1, 4, 1).texOffs(26, 14).addBox(-3, 10, -1.4F, 6, 2, 3)
                .texOffs(0, 26).addBox(-4, 0, -2, 8, 12, 4, new CubeDeformation(0.35F)).texOffs(24, 26).addBox(-4, 11, -2, 8, 8, 4, new CubeDeformation(0.4F)), PartPose.ZERO);
        for (int side = 0; side < 2; side++) {
            float x = side == 0 ? -1 : 1;
            root.addOrReplaceChild(side == 0 ? "right_arm" : "left_arm", CubeListBuilder.create().texOffs(48, 14).mirror(side == 1).addBox(-0.8F, -2, -0.8F, 1.6F, 12, 1.6F).texOffs(48, 28).mirror(side == 1).addBox(-1.5F, -2.4F, -1.5F, 3, 5, 3, new CubeDeformation(0.1F)), PartPose.offset(5 * x, 2, 0));
            root.addOrReplaceChild(side == 0 ? "right_leg" : "left_leg", CubeListBuilder.create().texOffs(56, 14).mirror(side == 1).addBox(-0.9F, 0, -0.9F, 1.8F, 12, 1.8F).texOffs(48, 36).mirror(side == 1).addBox(-1.2F, 11, -2.6F, 2.4F, 1, 3.6F), PartPose.offset(2 * x, 12, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }
}
