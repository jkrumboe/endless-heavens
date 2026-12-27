package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.SkyDragon;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Draws the dragon piece by piece along the path it has flown, so it winds through the air. */
class DragonRenderer extends EntityRenderer<SkyDragon> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(EndlessHeavens.id("sky_dragon"), "main");
    private static final ResourceLocation TEXTURE = EndlessHeavens.id("textures/entity/sky_dragon.png");
    private static final int PIECES = 34;
    private static final float SCALE = 2.4F;
    private final ModelPart head, jaw, body, legs, tail;

    DragonRenderer(EntityRendererProvider.Context context) {
        super(context);
        ModelPart root = context.bakeLayer(LAYER);
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        body = root.getChild("body");
        legs = root.getChild("legs");
        tail = root.getChild("tail");
    }

    /** Forward is +z here. */
    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -5, -4, 10, 9, 10)            // skull
                .texOffs(0, 20).addBox(-3.5F, -2, 6, 7, 4, 10)          // snout
                .texOffs(40, 0).addBox(-4, -4, 13, 2, 2, 2).texOffs(40, 0).addBox(2, -4, 13, 2, 2, 2) // nostrils
                .texOffs(48, 0).addBox(-5.5F, -6, 3, 3, 2, 4).texOffs(48, 0).addBox(2.5F, -6, 3, 3, 2, 4), PartPose.ZERO); // brows
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(36, 20).addBox(-3, 0, 0, 6, 2, 9), PartPose.offsetAndRotation(0, 2.5F, 5, -0.2F, 0, 0));
        for (int side = -1; side <= 1; side += 2) {
            String s = side < 0 ? "left" : "right";
            head.addOrReplaceChild("horn_" + s, CubeListBuilder.create().texOffs(64, 0).addBox(-1, -1, -13, 2, 2, 13).texOffs(64, 0).addBox(-0.5F, -5, -9, 1, 4, 1), PartPose.offsetAndRotation(3 * side, -4, -2, -0.45F, -0.3F * side, 0));
            head.addOrReplaceChild("whisker_" + s, CubeListBuilder.create().texOffs(64, 20).addBox(-0.5F, -0.5F, -18, 1, 1, 18), PartPose.offsetAndRotation(3.5F * side, 1, 14, 0.25F, -0.5F * side, 0));
            head.addOrReplaceChild("mane_" + s, CubeListBuilder.create().texOffs(0, 36).addBox(-0.5F, -6, -10, 1, 12, 10), PartPose.offsetAndRotation(4.5F * side, 0, -2, 0, -0.35F * side, 0));
        }
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(24, 36).addBox(-4, -4, -4, 8, 8, 8).texOffs(56, 40).addBox(-0.5F, -8, -4, 1, 4, 8), PartPose.ZERO);
        root.addOrReplaceChild("legs", CubeListBuilder.create().texOffs(0, 60).addBox(-7, 1, -2, 3, 8, 3).texOffs(0, 60).addBox(4, 1, -2, 3, 8, 3)
                .texOffs(14, 60).addBox(-7.5F, 9, -1, 4, 2, 5).texOffs(14, 60).addBox(3.5F, 9, -1, 4, 2, 5), PartPose.ZERO);
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(36, 56).addBox(-0.5F, -7, -14, 1, 14, 16), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ResourceLocation getTextureLocation(SkyDragon dragon) { return TEXTURE; }

    @Override
    public void render(SkyDragon dragon, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(dragon, yaw, partial, pose, buffers, light);
        if (dragon.trail[0] == null) return;
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int bright = LightTexture.pack(Math.max(8, LightTexture.block(light)), LightTexture.sky(light));
        int overlay = OverlayTexture.pack(0, dragon.hurtTime > 0 || dragon.deathTime > 0 ? 3 : 10);
        jaw.xRot = -0.2F - 0.15F * Mth.sin(dragon.tickCount * 0.1F);
        Vec3 origin = point(dragon, 0, partial);
        for (int i = 0; i < PIECES; i++) {
            Vec3 at = point(dragon, i * 2, partial), before = point(dragon, Math.max(0, i * 2 - 1), partial), after = point(dragon, i * 2 + 1, partial);
            Vec3 forward = before.subtract(after);
            if (forward.lengthSqr() < 1e-6) forward = new Vec3(0, 0, 1);
            float size = i < 4 ? 0.75F + 0.07F * i : i > 20 ? Math.max(0.3F, 1 - 0.055F * (i - 20)) : 1;
            pose.pushPose();
            pose.translate(at.x - origin.x, at.y - origin.y + dragon.getBbHeight() / 2, at.z - origin.z);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(forward.x, forward.z)));
            pose.mulPose(Axis.XP.rotation((float) -Math.atan2(forward.y, forward.horizontalDistance())));
            pose.scale(-SCALE, -SCALE, SCALE);
            if (i == 0) head.render(pose, buffer, bright, overlay);
            else {
                pose.scale(size, size, 1.15F);
                (i == PIECES - 1 ? tail : body).render(pose, buffer, bright, overlay);
                if (i == 7 || i == 18) legs.render(pose, buffer, bright, overlay);
            }
            pose.popPose();
        }
    }

    private static Vec3 point(SkyDragon d, int k, float partial) {
        k = Math.min(k, SkyDragon.LENGTH - 2);
        return d.trail[k + 1].lerp(d.trail[k], partial);
    }
}
