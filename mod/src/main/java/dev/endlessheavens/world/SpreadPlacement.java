package dev.endlessheavens.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.endlessheavens.EndlessHeavens;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryFileCodec;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/** Like the game's random spread, but keeps out of the way of several others, and a very large place can begin in nine chunks at once. */
public class SpreadPlacement extends RandomSpreadStructurePlacement {
    /** Where something stands: one place in every square of "spacing" chunks. With a step it has nine starts, that many chunks apart. */
    public record Grid(int spacing, int separation, int salt, int step) {
        public static final MapCodec<Grid> MAP = RecordCodecBuilder.mapCodec(i -> i.group(Codec.intRange(1, 4096).fieldOf("spacing").forGetter(Grid::spacing), Codec.intRange(0, 4096).fieldOf("separation").forGetter(Grid::separation),
                Codec.INT.fieldOf("salt").forGetter(Grid::salt), Codec.intRange(0, 9).optionalFieldOf("step", 0).forGetter(Grid::step)).apply(i, Grid::new));

        /** The middle start of the place that also begins in this chunk, or null. */
        @Nullable
        public ChunkPos middle(long seed, int x, int z) {
            RandomSpreadStructurePlacement plain = new RandomSpreadStructurePlacement(spacing, separation, RandomSpreadType.LINEAR, salt);
            for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
                ChunkPos p = plain.getPotentialStructureChunk(seed, x + i * step, z + k * step);
                if (fits(x - p.x) && fits(z - p.z)) return p;
            }
            return null;
        }

        private boolean fits(int distance) { return distance == 0 || Math.abs(distance) == step; }
    }

    public record Avoid(Holder<StructureSet> other, int distance) {
        static final Codec<Avoid> CODEC = RecordCodecBuilder.create(i -> i.group(RegistryFileCodec.create(Registries.STRUCTURE_SET, StructureSet.DIRECT_CODEC, false).fieldOf("other_set").forGetter(Avoid::other),
                Codec.intRange(1, 64).fieldOf("chunk_count").forGetter(Avoid::distance)).apply(i, Avoid::new));
    }

    public static final MapCodec<SpreadPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Grid.MAP.forGetter(p -> p.grid), Avoid.CODEC.listOf().optionalFieldOf("avoid", List.of()).forGetter(p -> p.avoid)).apply(i, SpreadPlacement::new));

    private final Grid grid;
    private final List<Avoid> avoid;

    public SpreadPlacement(Grid grid, List<Avoid> avoid) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1, grid.salt, Optional.empty(), grid.spacing, grid.separation, RandomSpreadType.LINEAR);
        this.grid = grid;
        this.avoid = avoid;
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) { return grid.middle(state.getLevelSeed(), x, z) != null; }

    /** All nine starts must agree, so only the middle one counts. */
    @Override
    public boolean applyInteractionsWithOtherStructures(ChunkGeneratorStructureState state, int x, int z) {
        ChunkPos middle = grid.middle(state.getLevelSeed(), x, z);
        if (middle == null) return false;
        for (Avoid a : avoid) if (isNear(state, middle, a)) return false;
        return true;
    }

    private static boolean isNear(ChunkGeneratorStructureState state, ChunkPos middle, Avoid a) {
        if (!(a.other.value().placement() instanceof RandomSpreadStructurePlacement other)) return state.hasStructureChunkInRange(a.other, middle.x, middle.z, a.distance);
        int reach = a.distance / other.spacing() + 1;
        for (int i = -reach; i <= reach; i++) for (int k = -reach; k <= reach; k++) {
            ChunkPos p = other.getPotentialStructureChunk(state.getLevelSeed(), middle.x + i * other.spacing(), middle.z + k * other.spacing());
            if (Math.max(Math.abs(p.x - middle.x), Math.abs(p.z - middle.z)) <= a.distance && other.isStructureChunk(state, p.x, p.z)) return true;
        }
        return false;
    }

    @Override
    public StructurePlacementType<?> type() { return EndlessHeavens.SPREAD.get(); }
}
