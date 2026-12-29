package dev.endlessheavens.cultivation;

import dev.endlessheavens.Config;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.entity.Citizen;
import dev.endlessheavens.item.ModItems;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.sect.SectLogic;
import dev.endlessheavens.technique.Techniques;
import dev.endlessheavens.world.Settlement;
import dev.endlessheavens.world.SiteStructure;
import dev.endlessheavens.world.SpiritWorld;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The first moment of a new character: who they are, what they own, and where they stand. */
public final class Births {
    private static final List<String> KINDS = List.of("village", "town", "city", "capital");

    private Births() {}

    static void welcome(Cultivation c) {
        if (Config.BIRTH.get() != Config.BirthMode.OFF) c.birth = Birth.PENDING;
    }

    /** Asks on every visit until the player has decided. */
    static void tick(ServerPlayer p, Cultivation c) {
        if (p.tickCount != 30 || !c.birth.equals(Birth.PENDING)) return;
        if (Config.BIRTH.get() == Config.BirthMode.RANDOM) begin(p, -1);
        else Network.send(p, new Network.BirthPayload());
    }

    /** -1 leaves it to heaven. */
    public static void begin(ServerPlayer p, int choice) {
        Cultivation c = CultivationLogic.get(p);
        if (!c.birth.equals(Birth.PENDING) || !p.isAlive() || choice >= Birth.values().length) return;
        Birth birth = choice < 0 ? Birth.random(p.getRandom()) : Birth.values()[choice];
        c.birth = birth.id();
        c.markChanged();
        if (c.realm().ordinal() < birth.realm.ordinal() || c.realm() == birth.realm && c.stage() < birth.stage) CultivationLogic.advance(p, birth.realm, birth.stage);
        c.setBody(Math.max(c.body(), birth.body));
        c.setInsight(Math.max(c.insight(), birth.insight));
        if (birth.knows != null && !c.knows(birth.knows)) Techniques.learn(p, birth.knows);
        CultivationLogic.applyBonuses(p);
        if (birth == Birth.SMITH) c.artisan.skill(dev.endlessheavens.craft.Craft.SMITHING).rank = Math.max(1, c.artisan.skill(dev.endlessheavens.craft.Craft.SMITHING).rank); // learned at home
        if (birth == Birth.HEALER) c.artisan.skill(dev.endlessheavens.craft.Craft.ALCHEMY).rank = Math.max(1, c.artisan.skill(dev.endlessheavens.craft.Craft.ALCHEMY).rank);
        for (ItemStack stack : birth.goods()) SectLogic.give(p, stack.copy());
        dev.endlessheavens.item.Purse.give(p, birth.purse(p.getRandom()));

        Settlement home = goHome(p, birth);
        if (home == null) p.sendSystemMessage(Component.translatable("message.endlessheavens.birth.lost").withStyle(ChatFormatting.GRAY));
        Component place = home == null ? Component.translatable("screen.endlessheavens.birth.here") : Component.translatable("birth.endlessheavens.place", home.name());
        Network.sync(p, c);
        Network.send(p, new Network.StoryPayload(birth.displayName(), home == null ? birth.wealth.displayName() : home.line(), List.of(birth.story(place))));
    }

    private static final int WIDE = 2400;

    /** Everybody begins somewhere else: looks from a random place, then from the middle of the world, and in the end takes any settlement there is. */
    @Nullable
    private static Settlement goHome(ServerPlayer p, Birth birth) {
        ServerLevel level = birth.above ? p.server.getLevel(SpiritWorld.KEY) : p.server.overworld();
        if (level == null) return null;
        BlockPos from = birth.above ? BlockPos.ZERO : level.getSharedSpawnPos();
        Settlement.Found found = null;
        var random = p.getRandom();
        BlockPos start = from.offset(random.nextInt(2 * WIDE) - WIDE, 0, random.nextInt(2 * WIDE) - WIDE);
        for (String kind : birth.homes(random)) if (found == null) found = Settlement.find(level, start, 4, List.of(kind));
        if (found == null) found = Settlement.find(level, start, 10, KINDS);
        if (found == null) found = Settlement.find(level, from, 20, KINDS);
        if (found == null) return null;
        var home = level.getChunk(found.chunk().x, found.chunk().z, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values().stream().filter(s -> found(s, birth)).findFirst().orElse(null);
        if (home == null || !(home.getPieces().getFirst() instanceof SiteStructure.Land land)) return null;
        Vec3 front = land.front();
        BlockPos at = land.centre().offset((int) Math.round(front.x * (land.reach() - 24)), 0, (int) Math.round(front.z * (land.reach() - 24)));
        BlockPos spot = standing(level, at);
        float yaw = (float) Math.toDegrees(Math.atan2(front.x, -front.z)); // into the town
        if (birth.above) {
            SpiritWorld.gate(level); // the way down has to exist
        }
        CultivationLogic.standUp(p);
        p.teleportTo(level, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, yaw, 0);
        p.resetFallDistance();
        p.setRespawnPosition(level.dimension(), spot, yaw, true, false);
        family(level, birth, spot, front);
        return found.settlement();
    }

    private static boolean found(net.minecraft.world.level.levelgen.structure.StructureStart start, Birth birth) {
        return start.isValid() && start.getStructure() instanceof SiteStructure s && !s.kind().isEmpty() && s.isAbove() == birth.above;
    }

    /** The nearest place on the street with room for a person. */
    private static BlockPos standing(ServerLevel level, BlockPos at) {
        for (BlockPos q : BlockPos.spiralAround(at, 7, Direction.EAST, Direction.SOUTH)) {
            level.getChunk(q);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q.getX(), q.getZ());
            BlockPos feet = new BlockPos(q.getX(), y, q.getZ());
            if (Math.abs(y - 1 - at.getY()) <= 1 && level.getBlockState(feet.below()).isCollisionShapeFullBlock(level, feet.below()) && level.isEmptyBlock(feet) && level.isEmptyBlock(feet.above())) return feet;
        }
        return at.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()));
    }

    /** Whoever raised the player lives here. Players with the same birth share them. */
    private static void family(ServerLevel level, Birth birth, BlockPos spot, Vec3 front) {
        if (!level.getEntitiesOfClass(Citizen.class, new AABB(spot).inflate(40), e -> birth.id().equals(e.birth())).isEmpty()) return;
        BlockPos beside = standing(level, spot.offset((int) Math.round(-3 * front.x), -1, (int) Math.round(-3 * front.z)));
        Citizen parent = EndlessHeavens.CITIZEN.get().create(level);
        parent.moveTo(beside.getX() + 0.5, beside.getY(), beside.getZ() + 0.5, 0, 0);
        parent.finalizeSpawn(level, level.getCurrentDifficultyAt(beside), MobSpawnType.EVENT, null);
        parent.raise(birth);
        level.addFreshEntity(parent);
    }
}
