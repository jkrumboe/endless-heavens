package dev.endlessheavens.world;

import dev.endlessheavens.effect.Qi;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.cultivation.Cultivation;
import dev.endlessheavens.cultivation.CultivationLogic;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.GateGuardian;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.block.DecoBlocks;
import dev.endlessheavens.block.GateHeartBlock;
import dev.endlessheavens.block.ModBlocks;
import dev.endlessheavens.block.SealAnchorBlock;
import dev.endlessheavens.seal.Unsealing;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;

/** The sealed gate at the end of the Mortal World. */
public final class Gate {
    public static final String OPENED = "gate_opened";
    private static final ResourceKey<Structure> PLACE = ResourceKey.create(Registries.STRUCTURE, EndlessHeavens.id("sealed_gate"));

    private Gate() {}

    /** Where the four steles stand, seen from the middle of the ring: to the side, down and to the front. The same numbers are in tools/structures.py. */
    public static final BlockPos[] ANCHORS = {new BlockPos(-14, -14, 14), new BlockPos(14, -14, 14), new BlockPos(-11, -14, 34), new BlockPos(11, -14, 34)};
    /** How strong the seal on each of them is. */
    private static final int[] TIERS = {2, 3, 3, 4};
    private static final int COLOR = 0xC08CFF;

    /** Works on both sides. */
    public static boolean mayPass(Player p) {
        if (SpiritWorld.is(p.level())) return true;
        Cultivation c = p.getData(EndlessHeavens.CULTIVATION);
        return c.isBornAbove() || c.hasDiscovered(OPENED) && c.realm().ordinal() >= Realm.GOLDEN_CORE.ordinal();
    }

    public static void touch(ServerPlayer p) { touch(p, p.blockPosition()); }

    /** Someone lays a hand on the seal, or walks through the open gate. */
    public static void touch(ServerPlayer p, BlockPos at) {
        p.setPortalCooldown(60);
        if (SpiritWorld.is(p.level())) {
            SpiritWorld.descend(p, false);
            return;
        }
        Cultivation c = CultivationLogic.get(p);
        GateHeartBlock.Entity heart = heart(p.serverLevel(), at, 12);
        // Whoever comes back should not stand in the gate again
        BlockPos back = heart == null ? p.blockPosition() : p.blockPosition().relative(heart.getBlockState().getValue(GateHeartBlock.FACING), 4);
        if (c.isBornAbove()) {
            CultivationLogic.hint(p, "gate_child");
            SpiritWorld.ascend(p);
            c.mortalGate = back;
            return;
        }
        if (c.realm().ordinal() < Realm.GOLDEN_CORE.ordinal()) {
            CultivationLogic.hint(p, "gate_ignores");
            return;
        }
        if (c.hasDiscovered(OPENED)) {
            SpiritWorld.ascend(p);
            c.mortalGate = back;
            return;
        }
        if (heart != null && heart.brokenCount() < ANCHORS.length) {
            CultivationLogic.hint(p, "gate_chained", ANCHORS.length - heart.brokenCount());
            return;
        }
        if (p.serverLevel().getEntitiesOfClass(GateGuardian.class, p.getBoundingBox().inflate(60)).isEmpty()) summon(p);
    }

    /** Someone lays a hand on one of the four steles. */
    public static void touchAnchor(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        GateHeartBlock.Entity heart = heart(level, pos, 48);
        if (level.getBlockState(pos).getValue(SealAnchorBlock.BROKEN)) {
            CultivationLogic.hint(p, "anchor_broken");
            return;
        }
        if (heart == null) return;
        if (CultivationLogic.get(p).realm().ordinal() < Realm.GOLDEN_CORE.ordinal()) {
            CultivationLogic.hint(p, "gate_ignores");
            return;
        }
        int which = anchor(heart, pos);
        if (which < 0) return;
        Unsealing.start(p, pos, TIERS[which], Component.translatable("screen.endlessheavens.unseal.anchor." + which), q -> {
            BlockState state = level.getBlockState(pos);
            if (!state.is(ModBlocks.SEAL_ANCHOR.get()) || state.getValue(SealAnchorBlock.BROKEN)) return;
            level.setBlockAndUpdate(pos, state.setValue(SealAnchorBlock.BROKEN, true));
            heart.breakAnchor(which);
            int left = ANCHORS.length - heart.brokenCount();
            Vec3 middle = Vec3.atCenterOf(heart.getBlockPos());
            Qi.far(level, Qi.of(Qi.Look.BEAM, COLOR, 30, 50), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1, 0, 0, 0, 0);
            level.playSound(null, pos, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 4, 0.5F);
            level.playSound(null, heart.getBlockPos(), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 3, 0.5F);
            for (ServerPlayer near : level.players()) if (near.distanceToSqr(middle) < 80 * 80)
                near.sendSystemMessage(Component.translatable("message.endlessheavens.chain." + left, q.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
        });
    }

    private static int anchor(GateHeartBlock.Entity heart, BlockPos pos) {
        for (int i = 0; i < ANCHORS.length; i++) if (spot(heart.getBlockPos(), heart.getBlockState().getValue(GateHeartBlock.FACING), ANCHORS[i]).equals(pos)) return i;
        return -1;
    }

    private static BlockPos spot(BlockPos heart, Direction front, BlockPos local) { return heart.offset(local.rotate(turn(front))); }
    private static Rotation turn(Direction front) {
        return switch (front) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    @Nullable
    public static GateHeartBlock.Entity heart(ServerLevel level, BlockPos near, int range) {
        GateHeartBlock.Entity best = null;
        for (int x = near.getX() - range >> 4; x <= near.getX() + range >> 4; x++) for (int z = near.getZ() - range >> 4; z <= near.getZ() + range >> 4; z++) {
            var chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk != null) for (var e : chunk.getBlockEntities().values()) if (e instanceof GateHeartBlock.Entity h && h.getBlockPos().closerThan(near, range + 8)
                    && (best == null || h.getBlockPos().distSqr(near) < best.getBlockPos().distSqr(near))) best = h;
        }
        return best;
    }

    // --- Gates from worlds before 1.5 ---

    /** Gives an old gate its new look, its heart and its steles. */
    public static void renew(ServerLevel level, BlockPos seal) {
        Set<BlockPos> seen = new HashSet<>(Set.of(seal));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(seen);
        while (!next.isEmpty() && seen.size() < 700) {
            BlockPos at = next.poll();
            for (Direction d : Direction.values()) {
                BlockPos to = at.relative(d);
                if (level.isLoaded(to) && level.getBlockState(to).is(ModBlocks.GATE_SEAL.get()) && seen.add(to)) next.add(to);
            }
        }
        BoundingBox box = BoundingBox.encapsulatingPositions(seen).orElseThrow();
        boolean wide = box.getXSpan() > box.getZSpan();
        int radius = box.getYSpan() / 2;
        if (radius < 5) return;
        BlockPos middle = box.getCenter();
        Direction front = wide ? Direction.SOUTH : Direction.WEST;
        boolean above = SpiritWorld.is(level);
        if (!above) { // the steps are on the side of the arena
            for (Direction d : new Direction[] {front, front.getOpposite()}) if (level.getBlockState(middle.relative(d, 3).below(13)).getBlock() instanceof StairBlock) front = d;
            Rotation turn = turn(front);
            BlockPos a = middle.offset(new BlockPos(-27, -15, -7).rotate(turn)), b = middle.offset(new BlockPos(27, 18, 47).rotate(turn));
            if (!level.hasChunksAt(a, b)) return;
            for (BlockPos p : BlockPos.betweenClosed(a, b)) {
                BlockState old = level.getBlockState(p), now = renewed(old);
                if (now != null) level.setBlock(p, now, 2 | 16);
            }
            for (BlockPos local : ANCHORS) {
                BlockPos p = spot(middle, front, local);
                level.setBlock(p, ModBlocks.SEAL_ANCHOR.get().defaultBlockState(), 3);
                for (int i = 1; i < 4; i++) if (!level.isEmptyBlock(p.above(i))) level.setBlock(p.above(i), Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(p.below(), DecoBlocks.ALL.get("carved_sealstone").get().defaultBlockState(), 3);
            }
        }
        for (BlockPos p : seen) level.setBlock(p, ModBlocks.SEAL_VEIL.get().defaultBlockState(), 2 | 16);
        level.setBlock(middle, ModBlocks.GATE_HEART.get().defaultBlockState().setValue(GateHeartBlock.FACING, front).setValue(GateHeartBlock.OPEN, above), 3);
        if (level.getBlockEntity(middle) instanceof GateHeartBlock.Entity h) h.setRadius(radius);
    }

    private static final Map<Block, String> RENEWED = Map.ofEntries(Map.entry(Blocks.OBSIDIAN, "gate_ring"), Map.entry(Blocks.BLACKSTONE, "gate_ring"), Map.entry(Blocks.GOLD_BLOCK, "gate_ring_rune"),
            Map.entry(Blocks.POLISHED_BLACKSTONE_BRICKS, "sealstone_bricks"), Map.entry(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, "sealstone_stairs"), Map.entry(Blocks.POLISHED_BLACKSTONE_BRICK_SLAB, "sealstone_slab"),
            Map.entry(Blocks.POLISHED_BASALT, "sealstone_pillar"), Map.entry(Blocks.DEEPSLATE_TILES, "sealstone_tiles"), Map.entry(Blocks.CRACKED_DEEPSLATE_TILES, "sealstone_bricks"), Map.entry(Blocks.POLISHED_DEEPSLATE, "sealstone_tiles"),
            Map.entry(Blocks.COBBLED_DEEPSLATE, "sealstone_bricks"), Map.entry(Blocks.GILDED_BLACKSTONE, "carved_sealstone"), Map.entry(Blocks.CRYING_OBSIDIAN, "sealstone_channel"), Map.entry(Blocks.SOUL_SOIL, "bronze_brazier"));

    @Nullable
    private static BlockState renewed(BlockState old) {
        if (old.is(Blocks.SOUL_FIRE)) return Blocks.AIR.defaultBlockState();
        // In the ring this stone was one of three; on the floor it marked the circles
        String name = old.is(Blocks.POLISHED_BLACKSTONE) ? "gate_ring" : RENEWED.get(old.getBlock());
        return name == null ? null : DecoBlocks.ALL.get(name).get().withPropertiesOf(old);
    }

    public static GateGuardian summon(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        GateGuardian guardian = EndlessHeavens.GATE_GUARDIAN.get().create(level);
        Vec3 at = p.position().subtract(p.getLookAngle().multiply(1, 0, 1).normalize().scale(9)); // behind the player, in the open arena
        guardian.moveTo(at.x, at.y + 0.2, at.z, p.getYRot(), 0);
        guardian.finalizeSpawn(level, level.getCurrentDifficultyAt(p.blockPosition()), MobSpawnType.EVENT, null);
        guardian.setTarget(p);
        level.addFreshEntity(guardian);
        Qi.burst(level, at.x, at.y + 1, at.z, 0xB06CFF, 150, 0.3);
        Qi.far(level, Qi.of(Qi.Look.BEAM, 0xB06CFF, 80, 160), at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.playSound(null, p.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.HOSTILE, 1F, 0.8F);
        p.sendSystemMessage(Component.translatable("message.endlessheavens.guardian_wakes").withStyle(ChatFormatting.GOLD));
        return guardian;
    }

    /** Points the way to the nearest gate. */
    public static boolean track(ServerPlayer p) { return SectLogic.find(p, PLACE, "place.endlessheavens.sealed_gate"); }
}
