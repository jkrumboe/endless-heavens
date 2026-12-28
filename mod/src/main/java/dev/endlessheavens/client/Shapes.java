package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.block.ChimeBlock;
import dev.endlessheavens.block.OrnamentBlock;
import dev.endlessheavens.block.TreasureChestBlock;
import dev.endlessheavens.entity.RiverBoat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Models from tools/wonders.py that move: lids, bells, boats and the pieces of the games. */
public final class Shapes {
    private static final Map<String, ModelResourceLocation> NAMES = new HashMap<>();
    private static final String[] PIECES = {"pawn", "knight", "bishop", "rook", "queen", "king"};

    static {
        for (TreasureChestBlock.Kind k : TreasureChestBlock.Kind.values()) for (String part : new String[] {"_body", "_lid"}) name("block/" + k.id() + "_chest" + part);
        name("block/bronze_bell_hanging");
        name("block/bronze_gong_hanging");
        name("entity/sampan");
        name("entity/dragon_boat");
        name("entity/star_ship");
        name("block/piece_stone_white");
        name("block/piece_stone_black");
        for (String p : PIECES) for (String c : new String[] {"jade", "red"}) name("block/piece_" + p + "_" + c);
    }

    private Shapes() {}

    private static void name(String path) { NAMES.put(path, ModelResourceLocation.standalone(EndlessHeavens.id(path))); }

    static void register(ModelEvent.RegisterAdditional event) { NAMES.values().forEach(event::register); }

    /** Draws a model whose corner lies at the origin. */
    public static void draw(String path, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getModelManager().getModel(NAMES.get(path));
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model, 1, 1, 1, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, RenderType.cutout());
    }

    static void turn(PoseStack pose, Direction facing) {
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        pose.translate(-0.5, 0, -0.5);
    }

    static class Chest implements BlockEntityRenderer<TreasureChestBlock.Entity> {
        Chest(BlockEntityRendererProvider.Context context) {}

        @Override
        public void render(TreasureChestBlock.Entity e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            String name = "block/" + e.kind().id() + "_chest";
            float open = 1 - e.getOpenNess(partial);
            open = 1 - open * open * open;
            pose.pushPose();
            turn(pose, e.getBlockState().getValue(TreasureChestBlock.FACING));
            draw(name + "_body", pose, buffers, light);
            if (e.seal() > 0) {
                // The body has to be on the screen before something shines on top of it
                if (buffers instanceof MultiBufferSource.BufferSource all) all.endBatch(Sheets.cutoutBlockSheet());
                float time = (e.getLevel().getGameTime() % 24000) + partial;
                pose.pushPose();
                pose.translate(0.5, 0.36, -0.03);
                pose.mulPose(Axis.YP.rotationDegrees(180));
                SealPainter.small(pose, buffers, 0.3F, time, SealPainter.VIOLET);
                pose.popPose();
            }
            pose.translate(0.5, 9 / 16F, 15 / 16F);
            pose.mulPose(Axis.XP.rotationDegrees(82 * open));
            pose.translate(-0.5, -9 / 16F, -15 / 16F);
            draw(name + "_lid", pose, buffers, light);
            pose.popPose();
        }
    }

    static class Chime implements BlockEntityRenderer<ChimeBlock.Entity> {
        Chime(BlockEntityRendererProvider.Context context) {}

        @Override
        public void render(ChimeBlock.Entity e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (!(e.getBlockState().getBlock() instanceof ChimeBlock block) || block.kind == ChimeBlock.Kind.DRUM) return;
            boolean bell = block.kind == ChimeBlock.Kind.BELL;
            float hook = (bell ? 23 : 17.8F) / 16;
            pose.pushPose();
            turn(pose, e.getBlockState().getValue(OrnamentBlock.FACING));
            pose.translate(0.5, hook, 0.5);
            pose.mulPose(Axis.XP.rotation(e.angle(partial)));
            pose.translate(-0.5, -hook + (bell ? 0.5 : 0), -0.5);
            draw(bell ? "block/bronze_bell_hanging" : "block/bronze_gong_hanging", pose, buffers, light);
            pose.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(ChimeBlock.Entity e) { return new AABB(e.getBlockPos()).expandTowards(0, 1, 0); }
    }

    static class StarShips extends EntityRenderer<dev.endlessheavens.star.StarShip> {
        StarShips(EntityRendererProvider.Context context) { super(context); }

        @Override
        public ResourceLocation getTextureLocation(dev.endlessheavens.star.StarShip ship) { return TextureAtlas.LOCATION_BLOCKS; }
        @Override
        public boolean shouldRender(dev.endlessheavens.star.StarShip ship, net.minecraft.client.renderer.culling.Frustum view, double x, double y, double z) { return true; }

        @Override
        public void render(dev.endlessheavens.star.StarShip ship, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            float time = ship.tickCount + partial;
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.031F) * 0.8F));
            draw("entity/star_ship", pose, buffers, net.minecraft.client.renderer.LightTexture.pack(13, net.minecraft.client.renderer.LightTexture.sky(light))); // lit by its own lanterns
            pose.popPose();
        }
    }

    static class Boats extends EntityRenderer<RiverBoat> {
        Boats(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius = 0.9F;
        }

        @Override
        public ResourceLocation getTextureLocation(RiverBoat boat) { return TextureAtlas.LOCATION_BLOCKS; }

        @Override
        public void render(RiverBoat boat, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            float time = boat.tickCount + partial, hurt = boat.getHurtTime() - partial, damage = Math.max(0, boat.getDamage() - partial);
            pose.translate(0, 0.24 + (boat.isInWater() ? Mth.sin(time * 0.05F) * 0.025 : 0), 0);
            pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
            if (boat.isInWater()) pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.037F) * 1.1F));
            if (hurt > 0) pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(hurt) * hurt * damage / 10 * boat.getHurtDir()));
            draw(boat.isDragon() ? "entity/dragon_boat" : "entity/sampan", pose, buffers, light);
            if (!boat.isUnderWater()) keepDry(boat.isDragon(), pose, buffers);
            pose.popPose();
            super.render(boat, yaw, partial, pose, buffers, light);
        }

        /** Hides the water that would stand inside the boat. The numbers are those of hull() in tools/wonders.py. */
        private static void keepDry(boolean dragon, PoseStack pose, MultiBufferSource buffers) {
            var out = buffers.getBuffer(RenderType.waterMask());
            float length = dragon ? 74 : 58, width = dragon ? 17 : 22;
            int n = 12;
            for (int i = 0; i < n; i++) {
                float u = -0.94F + 1.88F * i / n, v = u + 1.88F / n;
                for (float[] c : new float[][] {{-1, u}, {-1, v}, {1, v}, {1, u}}) {
                    float half = (float) (width / 2 * (1 - Math.pow(Math.abs(c[1]), 3.2) * 0.72) - 1) / 16, rise = (float) (6.6 + 5 * Math.pow(Math.abs(c[1]), 2.6)) / 16;
                    out.addVertex(pose.last(), c[0] * half, rise, c[1] * length / 32);
                }
            }
        }
    }
}
