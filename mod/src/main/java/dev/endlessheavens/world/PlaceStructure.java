package dev.endlessheavens.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.endlessheavens.EndlessHeavens;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** A large walled place. Its gate, on the south side of the template, is turned towards the most even ground. */
public class PlaceStructure extends Structure {
    public static final MapCodec<PlaceStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
            ResourceLocation.CODEC.fieldOf("template").forGetter(s -> s.template),
            Codec.INT.optionalFieldOf("height", 0).forGetter(s -> s.height)).apply(i, PlaceStructure::new));
    /** With more of a step than this in front of the gate, nobody would get in. */
    private static final int MAX_STEP = 12;

    private final ResourceLocation template;
    /** Moves the building up or down compared to the ground. */
    private final int height;

    public PlaceStructure(StructureSettings settings, ResourceLocation template, int height) {
        super(settings);
        this.template = template;
        this.height = height;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        for (int i = 0; i < 5; i++) { // a step to the side may be enough to get away from a mountain
            BlockPos middle = c.chunkPos().getMiddleBlockPosition(0);
            Optional<GenerationStub> stub = at(c, i == 0 ? middle : middle.relative(net.minecraft.core.Direction.from2DDataValue(i - 1), 32));
            if (stub.isPresent()) return stub;
        }
        return Optional.empty();
    }

    private Optional<GenerationStub> at(GenerationContext c, BlockPos middle) {
        Vec3i size = c.structureTemplateManager().getOrCreate(template).getSize();
        int[] sides = new int[4];
        List<Rotation> rotations = Util.toShuffledList(Arrays.stream(Rotation.values()), c.random());
        for (Rotation r : rotations) sides[r.ordinal()] = ground(c, middle.offset(new BlockPos(0, 0, size.getZ() / 2 + 4).rotate(r)));
        int[] all = {sides[0], sides[1], sides[2], sides[3], ground(c, middle)};
        Arrays.sort(all);
        if (all[0] <= c.heightAccessor().getMinBuildHeight() + 20) return Optional.empty(); // half of it would hang in the air
        int base = all[2];
        for (int i = 0; i < 16; i++) { // all around and halfway to the middle
            double a = Math.PI * i / 8, far = i % 2 == 0 ? 0.55 : 0.3;
            int h = ground(c, middle.offset((int) (Math.cos(a) * size.getX() * far * 1.2), 0, (int) (Math.sin(a) * size.getZ() * far * 1.2)));
            if (Math.abs(h - base) > MAX_STEP) return Optional.empty();
        }
        Rotation best = rotations.getFirst();
        for (Rotation r : rotations) if (Math.abs(sides[r.ordinal()] - base) < Math.abs(sides[best.ordinal()] - base)) best = r;
        if (Math.abs(sides[best.ordinal()] - base) > MAX_STEP) return Optional.empty();
        BlockPos corner = middle.offset(-size.getX() / 2, base + height, -size.getZ() / 2);
        Rotation rotation = best;
        return Optional.of(new GenerationStub(middle.atY(base), builder -> builder.addPiece(new Piece(c.structureTemplateManager(), template, rotation, corner))));
    }

    private static int ground(GenerationContext c, BlockPos pos) {
        return c.chunkGenerator().getFirstOccupiedHeight(pos.getX(), pos.getZ(), Heightmap.Types.WORLD_SURFACE_WG, c.heightAccessor(), c.randomState());
    }

    @Override
    public StructureType<?> type() { return EndlessHeavens.PLACE_STRUCTURE.get(); }

    public static class Piece extends TemplateStructurePiece {
        Piece(StructureTemplateManager manager, ResourceLocation template, Rotation rotation, BlockPos corner) {
            super(EndlessHeavens.PLACE_PIECE.get(), 0, manager, template, template.toString(), settings(manager, template, rotation), corner);
        }

        public Piece(StructurePieceSerializationContext context, CompoundTag tag) {
            super(EndlessHeavens.PLACE_PIECE.get(), tag, context.structureTemplateManager(),
                    template -> settings(context.structureTemplateManager(), template, Rotation.valueOf(tag.getString("Rot"))));
        }

        private static StructurePlaceSettings settings(StructureTemplateManager manager, ResourceLocation template, Rotation rotation) {
            StructureTemplate t = manager.getOrCreate(template);
            return new StructurePlaceSettings().setRotation(rotation).setRotationPivot(new BlockPos(t.getSize().getX() / 2, 0, t.getSize().getZ() / 2)).setFinalizeEntities(true);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            super.addAdditionalSaveData(context, tag);
            tag.putString("Rot", placeSettings.getRotation().name());
        }

        @Override
        protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {}
    }
}
