package dev.endlessheavens.client;

import dev.endlessheavens.EndlessHeavens;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.common.util.TriState;

/** Ore with crystals that stand out of the rock. The crystals belong to the side they grow on: where the side is covered, they are not drawn. Without this a mountain full of ore would cost a lot. */
final class OreModel extends BakedModelWrapper<BakedModel> {
    private static final Set<String> ORES = Set.of("spirit_stone_ore", "deepslate_spirit_stone_ore", "radiant_spirit_stone_ore", "star_iron_ore");
    /** Sorted by side, found again by the first quad of the loose ones, as every turn of the model has its own. */
    private final Map<BakedQuad, List<List<BakedQuad>>> sorted = new ConcurrentHashMap<>();

    private OreModel(BakedModel model) { super(model); }

    static void wrap(ModelEvent.ModifyBakingResult event) {
        event.getModels().replaceAll((where, model) -> where.id().getNamespace().equals(EndlessHeavens.MODID) && ORES.contains(where.id().getPath()) ? new OreModel(model) : model);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data, @Nullable RenderType type) {
        if (side == null) return List.of();
        long seed = random.nextLong();           // both questions have to be answered by the same turn of the model
        List<BakedQuad> rock = super.getQuads(state, side, RandomSource.create(seed), data, type), loose = super.getQuads(state, null, RandomSource.create(seed), data, type);
        if (loose.isEmpty()) return rock;
        List<BakedQuad> crystals = sorted.computeIfAbsent(loose.getFirst(), q -> sort(loose)).get(side.ordinal());
        if (rock.isEmpty()) return crystals;
        List<BakedQuad> all = new ArrayList<>(rock);
        all.addAll(crystals);
        return all;
    }
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) { return getQuads(state, side, random, ModelData.EMPTY, null); }

    /** Ore gives a little light, and for such blocks the game leaves out the soft shadows. Then the rock would stand out from the rock beside it. */
    @Override
    public TriState useAmbientOcclusion(BlockState state, ModelData data, RenderType type) { return TriState.TRUE; }

    private static List<List<BakedQuad>> sort(List<BakedQuad> loose) {
        List<List<BakedQuad>> out = new ArrayList<>();
        for (int i = 0; i < 6; i++) out.add(new ArrayList<>());
        for (BakedQuad quad : loose) {
            int[] v = quad.getVertices();
            int step = v.length / 4;
            float x = -2, y = -2, z = -2;
            for (int i = 0; i < 4; i++) { x += Float.intBitsToFloat(v[i * step]); y += Float.intBitsToFloat(v[i * step + 1]); z += Float.intBitsToFloat(v[i * step + 2]); }
            Direction side = Direction.getNearest(x, y, z);
            int axis = side.getAxis().ordinal();
            float face = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.002F : -0.002F;
            boolean flat = true;                 // the cracks lie on the rock and share its shadows, the crystals shine by themselves
            for (int i = 0; i < 4; i++) flat &= Math.abs(Float.intBitsToFloat(v[i * step + axis]) - face) < 0.004F;
            if (flat) {                          // a turned model is off by a hair, and then the game takes the cracks for something inside the rock, where it is dark
                v = v.clone();
                for (int i = 0; i < 4; i++) v[i * step + axis] = Float.floatToRawIntBits(face);
            }
            out.get(side.ordinal()).add(new BakedQuad(v, quad.getTintIndex(), flat ? side : quad.getDirection(), quad.getSprite(), quad.isShade(), flat));
        }
        return out;
    }
}
