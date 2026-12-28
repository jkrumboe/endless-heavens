package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.Disciple;
import dev.endlessheavens.entity.SectMember;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** What people wear to show their rank. Pictures come from tools/regalia.py. */
class RankLayer<T extends CultivatorMob> extends RenderLayer<T, PlayerModel<T>> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(EndlessHeavens.id("regalia"), "main");
    private static final int TOKENS = 4;

    /** Which sign somebody wears, and how high they stand. */
    enum Rank { NONE, DISCIPLE, ELDER, MASTER, LORD }

    private final ModelPart head, body, right, left;

    RankLayer(RenderLayerParent<T, PlayerModel<T>> parent, ModelPart root) {
        super(parent);
        head = root.getChild("head");
        body = root.getChild("body");
        right = root.getChild("right");
        left = root.getChild("left");
    }

    static Rank rank(CultivatorMob m) {
        return switch (m) {
            case SectMember s -> switch (s.getRole()) {
                case DISCIPLE -> Rank.DISCIPLE;
                case ELDER -> Rank.ELDER;
                case MASTER -> Rank.MASTER;
            };
            case dev.endlessheavens.clan.ClanMember c -> switch (c.role()) {
                case PATRIARCH -> Rank.MASTER;
                case HEIR -> Rank.ELDER;
                default -> Rank.DISCIPLE;
            };
            case Disciple d -> Rank.DISCIPLE;
            case Citizen c when c.getKind() == Citizen.Kind.LORD -> Rank.LORD;
            default -> Rank.NONE;
        };
    }

    private static String sign(CultivatorMob m) { return m instanceof dev.endlessheavens.clan.ClanMember c ? c.clan().id() : m instanceof SectMember s ? s.getSect().getSerializedName() : m instanceof Disciple ? "own" : "city"; }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO), body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO),
                right = root.addOrReplaceChild("right", CubeListBuilder.create(), PartPose.offset(-5, 2, 0)), left = root.addOrReplaceChild("left", CubeListBuilder.create(), PartPose.offset(5, 2, 0));
        // An elder: a small crown with a long pin
        head.addOrReplaceChild("elder", CubeListBuilder.create().texOffs(0, 44).addBox(-2, -11.4F, -1, 4, 3, 4).texOffs(18, 44).addBox(-5, -10.4F, 0.5F, 10, 1, 1), PartPose.ZERO);
        // A master: a tall crown with wings and a jewel
        head.addOrReplaceChild("master", CubeListBuilder.create().texOffs(0, 54).addBox(-3, -10.2F, -3, 6, 2, 6).texOffs(26, 54).addBox(-2, -15.6F, -2, 4, 6, 4)
                .texOffs(52, 54).addBox(-0.5F, -12, -3.6F, 1, 3, 1).texOffs(18, 44).addBox(-5, -12.4F, -0.5F, 10, 1, 1), PartPose.ZERO)
                .addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(44, 54).addBox(-2, -4, -0.5F, 2, 4, 1), PartPose.offsetAndRotation(-2.6F, -10, -1.5F, 0, 0, -0.45F));
        head.getChild("master").addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(44, 54).mirror().addBox(0, -4, -0.5F, 2, 4, 1), PartPose.offsetAndRotation(2.6F, -10, -1.5F, 0, 0, 0.45F));
        // The lord of a city: a board with strings of beads in front and behind
        head.addOrReplaceChild("lord", CubeListBuilder.create().texOffs(24, 88).addBox(-3, -11.4F, -3, 6, 3, 6).texOffs(0, 68).addBox(-5, -12.4F, -7.5F, 10, 1, 15)
                .texOffs(0, 88).addBox(-5, -11.4F, -7.2F, 10, 5, 0).texOffs(0, 88).addBox(-5, -11.4F, 7.2F, 10, 5, 0), PartPose.rotation(0.05F, 0, 0));

        body.addOrReplaceChild("cape_elder", CubeListBuilder.create().texOffs(32, 0).addBox(-5, 0, 0, 10, 20, 1), PartPose.offset(0, 0, 2.4F));
        body.addOrReplaceChild("cape_master", CubeListBuilder.create().texOffs(0, 0).addBox(-7, 0, 0, 14, 23, 1), PartPose.offset(0, -0.4F, 2.5F));
        body.addOrReplaceChild("stole", CubeListBuilder.create().texOffs(56, 44).addBox(-3.7F, 0, -3, 2, 15, 1, new CubeDeformation(-0.12F)).texOffs(56, 44).addBox(1.7F, 0, -3, 2, 15, 1, new CubeDeformation(-0.12F)), PartPose.ZERO);
        for (int i = 0; i < TOKENS; i++) body.addOrReplaceChild("token" + i, CubeListBuilder.create().texOffs(100, 64).addBox(1.7F, 8.6F, -3, 1, 3, 1, new CubeDeformation(-0.2F))
                .texOffs(56 + i * 10, 64).addBox(0.7F, 11, -3.3F, 3, 4, 1, new CubeDeformation(-0.1F)), PartPose.ZERO);
        // The badge on the back. Its picture is only drawn on the side that looks away from the body.
        body.addOrReplaceChild("badge", CubeListBuilder.create().texOffs(-8, 100).addBox(-4, 1.6F, 2.62F, 8, 8, 0), PartPose.ZERO);

        for (int side = 0; side < 2; side++) {
            PartDefinition arm = side == 0 ? right : left;
            float x = side == 0 ? -4.2F : -1.8F;
            arm.addOrReplaceChild("elder", CubeListBuilder.create().texOffs(0, 30).mirror(side == 1).addBox(x, -3, -3, 6, 3, 6, new CubeDeformation(0.05F)), PartPose.ZERO);
            arm.addOrReplaceChild("master", CubeListBuilder.create().texOffs(26, 30).mirror(side == 1).addBox(x - (side == 0 ? 1.2F : -0.2F), -3.2F, -4, 7, 3, 8, new CubeDeformation(0.05F))
                    .texOffs(58, 30).mirror(side == 1).addBox(x - (side == 0 ? 0.4F : -1.4F), -5, -3, 5, 2, 6), PartPose.rotation(0, 0, side == 0 ? -0.12F : 0.12F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T mob, float swing, float amount, float partial, float age, float yaw, float pitch) {
        Rank rank = rank(mob);
        if (rank == Rank.NONE || mob.isInvisible()) return;
        PlayerModel<T> parent = getParentModel();
        head.copyFrom(parent.head);
        body.copyFrom(parent.body);
        right.copyFrom(parent.rightArm);
        left.copyFrom(parent.leftArm);
        boolean disciple = rank == Rank.DISCIPLE, elder = rank == Rank.ELDER, high = rank.ordinal() >= Rank.MASTER.ordinal();
        head.getChild("elder").visible = elder;
        head.getChild("master").visible = rank == Rank.MASTER;
        head.getChild("lord").visible = rank == Rank.LORD;
        body.getChild("cape_elder").visible = elder;
        body.getChild("cape_master").visible = high;
        body.getChild("stole").visible = !disciple;
        body.getChild("badge").visible = disciple && mob instanceof SectMember;
        for (int i = 0; i < TOKENS; i++) body.getChild("token" + i).visible = disciple && i == Math.min(TOKENS - 1, mob.getRealm().ordinal()); // the metal tells the realm
        for (ModelPart arm : new ModelPart[] {right, left}) {
            arm.getChild("elder").visible = elder;
            arm.getChild("master").visible = high;
        }
        float wave = 0.08F + Math.min(0.75F, amount * 0.7F) + Mth.sin(age * 0.06F) * 0.025F; // the cape flies when they run
        body.getChild("cape_elder").xRot = body.getChild("cape_master").xRot = wave;

        String sign = sign(mob);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(EndlessHeavens.id("textures/entity/regalia/" + sign + ".png")));
        int overlay = net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(mob, 0);
        for (ModelPart part : new ModelPart[] {head, body, right, left}) part.render(pose, out, light, overlay);
        if (rank == Rank.MASTER) halo(pose, buffers, EndlessHeavens.id("textures/entity/regalia/halo_" + sign + ".png"), age);
    }

    /** The sign of the sect glows and turns slowly behind a master. */
    private void halo(PoseStack pose, MultiBufferSource buffers, ResourceLocation picture, float age) {
        pose.pushPose();
        body.translateAndRotate(pose);
        pose.translate(0, -0.32F, 0.62F);
        pose.mulPose(Axis.ZP.rotation(Mth.sin(age * 0.02F) * 0.12F));
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(picture));
        float r = 0.72F + Mth.sin(age * 0.05F) * 0.02F;
        PoseStack.Pose p = pose.last();
        for (int[] c : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) out.addVertex(p, (c[0] * 2 - 1) * r, (c[1] * 2 - 1) * r, 0).setColor(255, 255, 255, 150).setUv(c[0], c[1])
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 0, -1);
        pose.popPose();
    }
}
