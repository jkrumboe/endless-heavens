package dev.endlessheavens.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.SpiritBeast;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** One model class for every beast. The shapes come from the files that tools/beasts.py writes, together with matching textures. */
public class BeastModel extends HierarchicalModel<SpiritBeast> {
    private static final int TAILS = 9;
    private final ModelPart root;
    private final Map<String, ModelPart> parts = new HashMap<>();

    public BeastModel(ModelPart root, SpiritBeast.Kind kind) {
        this.root = root;
        for (JsonElement e : read(kind).getAsJsonArray("parts")) {
            String name = e.getAsJsonObject().get("name").getAsString();
            parts.put(name, root.getChild(name));
        }
    }

    public static ModelLayerLocation layer(SpiritBeast.Kind kind) { return new ModelLayerLocation(EndlessHeavens.id(kind.id()), "main"); }

    private static JsonObject read(SpiritBeast.Kind kind) {
        String path = "/assets/" + EndlessHeavens.MODID + "/beast_models/" + kind.id() + ".json";
        try (var in = new InputStreamReader(BeastModel.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(in).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static LayerDefinition create(SpiritBeast.Kind kind) {
        JsonObject model = read(kind);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (JsonElement e : model.getAsJsonArray("parts")) {
            JsonObject part = e.getAsJsonObject();
            CubeListBuilder cubes = CubeListBuilder.create();
            for (JsonElement c : part.getAsJsonArray("cubes")) {
                float[] n = numbers(c.getAsJsonArray()); // u, v, x, y, z, width, height, depth
                cubes.texOffs((int) n[0], (int) n[1]).addBox(n[2], n[3], n[4], n[5], n[6], n[7]);
            }
            float[] p = numbers(part.getAsJsonArray("pivot")), r = numbers(part.getAsJsonArray("rotation"));
            root.addOrReplaceChild(part.get("name").getAsString(), cubes, PartPose.offsetAndRotation(p[0], p[1], p[2], r[0], r[1], r[2]));
        }
        float[] size = numbers(model.getAsJsonArray("texture"));
        return LayerDefinition.create(mesh, (int) size[0], (int) size[1]);
    }

    private static float[] numbers(JsonArray array) {
        float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++) out[i] = array.get(i).getAsFloat();
        return out;
    }

    private static final String[] LEGS = {"leg_front_left", "leg_front_right", "leg_back_left", "leg_back_right"};
    /** Not every beast has four legs. */
    private void turn(String name, float angle) {
        ModelPart part = parts.get(name);
        if (part != null) part.xRot += angle;
    }

    @Override
    public ModelPart root() { return root; }

    @Override
    public void setupAnim(SpiritBeast beast, float walk, float speed, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        ModelPart head = parts.get("head");
        head.yRot += headYaw * Mth.DEG_TO_RAD;
        head.xRot += headPitch * Mth.DEG_TO_RAD + (beast.isCharging() ? 0.5F : 0);
        float swing = Mth.cos(walk * 0.6662F) * 1.2F * speed;
        boolean air = !beast.onGround() && !beast.isInWater(), lies = beast.isLying(), crane = beast.kind() == SpiritBeast.Kind.CLOUD_CRANE;
        if (beast.kind() == SpiritBeast.Kind.MOON_HARE) { // hops: both legs of a pair at once
            turn("leg_front_left", swing);
            turn("leg_front_right", swing);
            turn("leg_back_left", -swing);
            turn("leg_back_right", -swing);
        } else {
            turn("leg_front_left", swing);
            turn("leg_back_right", swing);
            turn("leg_front_right", -swing);
            turn("leg_back_left", -swing);
        }
        if (beast.isCharging()) turn("leg_front_left", -Math.max(0, Mth.sin(age * 0.9F)) * 0.8F);
        ModelPart left = parts.get("wing_left"), right = parts.get("wing_right"), folded = parts.get("folded");
        if (left != null && right != null && folded != null) {
            left.visible = right.visible = air;
            folded.visible = !air;
            boolean climbs = beast.getDeltaMovement().y > -0.03;
            float beat = climbs ? Mth.sin(age * 0.45F) * 0.7F : -0.15F + Mth.sin(age * 0.08F) * 0.08F;
            left.zRot += beat;
            right.zRot -= beat;
        }
        if (beast.kind().drifts() && left != null && right != null) { // its wings never fold, they only grow slower
            float beat = Mth.sin(age * (air ? 0.16F : 0.07F)) * (air ? 0.42F : 0.14F);
            left.zRot += beat;
            right.zRot -= beat;
        }
        if ((crane || beast.kind() == SpiritBeast.Kind.VERMILION_BIRD) && air) for (String leg : LEGS) turn(leg, 1.3F); // stretched out behind
        if (beast.kind() == SpiritBeast.Kind.MARSH_SERPENT || beast.kind() == SpiritBeast.Kind.BLACK_TORTOISE) for (int i = 0; i < 7; i++) {
            ModelPart seg = parts.get("seg" + i);
            if (seg != null) seg.x += Mth.sin(walk * 0.5F + age * 0.05F - i * 0.9F) * (0.5F + 0.35F * i) * (0.4F + Math.min(1, speed));
        }
        if (lies && !air) {
            float down = beast.kind() == SpiritBeast.Kind.STAR_DEER || beast.kind() == SpiritBeast.Kind.QILIN || crane ? 8 : beast.kind() == SpiritBeast.Kind.MOON_HARE || beast.kind() == SpiritBeast.Kind.MARSH_SERPENT || beast.kind() == SpiritBeast.Kind.MIRROR_TORTOISE || beast.kind() == SpiritBeast.Kind.BLACK_TORTOISE ? 1 : 5;
            parts.forEach((name, part) -> {
                if (!name.startsWith("leg")) part.y += down;
                else {
                    part.y = Math.min(part.y + down, 22.5F);
                    part.xRot = name.startsWith("leg_front") ? -1.5F : 1.5F;
                }
            });
        }
        int tails = Math.min(TAILS, 1 + 2 * beast.getRealm().ordinal());
        for (int i = 0; i < TAILS; i++) {
            ModelPart tail = parts.get("tail" + i);
            if (tail == null) break;
            tail.visible = i < tails || beast.kind().isDivine();
            tail.yRot += Mth.sin(age * 0.09F + i * 0.8F) * 0.12F;
            tail.xRot += Mth.cos(age * 0.07F + i) * 0.08F;
        }
    }
}
