package dev.endlessheavens.hidden;

import dev.endlessheavens.block.TreasureChestBlock;
import dev.endlessheavens.cultivation.Realm;
import dev.endlessheavens.entity.CultivatorMob;
import dev.endlessheavens.entity.RogueCultivator;
import dev.endlessheavens.world.Site;
import dev.endlessheavens.world.SiteStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/** Puts a realm into empty space, one chunk at a time, so that nobody notices. */
final class Builder {
    private Builder() {}

    private static ChunkPos[] area(HiddenKind kind, BlockPos middle) {
        Site s = Site.get(kind.site());
        return ChunkPos.rangeClosed(new ChunkPos(middle.offset(-s.width() / 2, 0, -s.depth() / 2)), new ChunkPos(middle.offset(s.width() / 2, 0, s.depth() / 2))).toArray(ChunkPos[]::new);
    }

    /** Builds the chunk with this number and returns the next one, or -1 at the end. */
    static int step(ServerLevel level, HiddenKind kind, BlockPos middle, Realm tier, int number) {
        ChunkPos[] all = area(kind, middle);
        // The second round looks after the people, when everything around them stands
        if (number >= all.length * 2) return -1;
        ChunkPos chunk = all[number % all.length];
        level.setChunkForced(chunk.x, chunk.z, true);
        // Finished chunks have forgotten these, and the plans ask for them
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            var c = level.getChunk(chunk.x + x, chunk.z + z);
            if (!c.hasPrimedHeightmap(Heightmap.Types.WORLD_SURFACE_WG)) Heightmap.primeHeightmaps(c, java.util.EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG));
        }
        BoundingBox box = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getMaxBlockZ());
        if (number < all.length) SiteStructure.build(level, kind.site(), middle, box, chunk);
        else settle(level, kind, tier, box, chunk);
        return number + 1 >= all.length * 2 ? -1 : number + 1;
    }

    /** Guards and seals are as strong as those for whom the gate opened. */
    private static void settle(ServerLevel level, HiddenKind kind, Realm tier, BoundingBox box, ChunkPos chunk) {
        for (CultivatorMob m : level.getEntitiesOfClass(CultivatorMob.class, AABB.of(box))) {
            m.setRealm(Realm.byIndex(Mth.clamp(tier.ordinal() - 1 + m.getRealm().ordinal(), 0, 5))); // in the plan: 0 for the weaker ones, 1 for the strong
            if (m instanceof RogueCultivator r) kind.dress(r);
            m.setHealth(m.getMaxHealth());
        }
        for (var e : level.getChunk(chunk.x, chunk.z).getBlockEntities().values()) if (e instanceof TreasureChestBlock.Entity c) c.setSeal(Mth.clamp(tier.ordinal() - 1, 0, 4));
    }

    /** Nobody will come here again. */
    static void release(ServerLevel level, int number) { for (ChunkPos c : area(HiddenKind.byIndex(number), HiddenRealms.middle(number))) level.setChunkForced(c.x, c.z, false); }
}
