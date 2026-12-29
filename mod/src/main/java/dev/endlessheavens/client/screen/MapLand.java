package dev.endlessheavens.client.screen;

import com.mojang.blaze3d.platform.NativeImage;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.map.MapNet;
import dev.endlessheavens.map.Terrain;
import dev.endlessheavens.map.Terrain.Kind;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The land on the map, painted square by square as the server describes it. It is kept until the world is left. */
@EventBusSubscriber(modid = EndlessHeavens.MODID, value = Dist.CLIENT)
public final class MapLand {
    static final int PIXELS = 128;
    private static final Map<String, ResourceLocation> DRAWN = new HashMap<>();
    /** Asked for, but not answered yet, and those that nobody has told the player about. */
    private static final Set<String> ASKED = new HashSet<>(), WHITE = new HashSet<>();
    private static int budget;
    /** In the order of Terrain.Kind. */
    private static final int[] COLORS = {0, 0x5C8798, 0x7FA8AE, 0xE2D2A0, 0xB9C383, 0x8FA868, 0x6C8A62, 0x7FA25A, 0xE4CB8C, 0xC9BC7A, 0xC98E5E, 0x8C9468, 0xEFEFE8, 0xAFA595, 0xA4C272, 0xE6B4B8, 0xD98F52, 0xA8605A, 0x9A8F88, 0xA3AE88, 0x8FC4A4, 0x8E8CA8, 0x7C98B8, 0xD8CF8E};

    private MapLand() {}

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        Minecraft mc = Minecraft.getInstance();
        for (ResourceLocation l : DRAWN.values()) mc.getTextureManager().release(l);
        DRAWN.clear();
        fresh();
    }

    /** With a newly opened map more may be known than before. */
    static void fresh() {
        ASKED.clear();
        WHITE.clear();
    }
    static void tick() { budget = 6; }

    /** The picture of a square, or null while there is none. */
    @Nullable
    static ResourceLocation get(int world, int x, int z) {
        String key = world + "_" + x + "_" + z;
        ResourceLocation there = DRAWN.get(key);
        if (there == null && budget > 0 && !WHITE.contains(key) && ASKED.add(key)) {
            budget--;
            PacketDistributor.sendToServer(new MapNet.AskPayload(world, x, z));
        }
        return there;
    }

    public static void receive(MapNet.LandPayload land) {
        String key = land.world() + "_" + land.x() + "_" + land.z();
        ASKED.remove(key);
        if (land.kinds().length != Terrain.POINTS * Terrain.POINTS || land.heights().length != land.kinds().length) {
            WHITE.add(key);
            return;
        }
        ResourceLocation name = EndlessHeavens.id("map_land/" + key.replace('-', 'm'));
        Minecraft.getInstance().getTextureManager().register(name, new DynamicTexture(paint(land)));
        DRAWN.put(key, name);
    }

    private static int hash(int x, int z) {
        int h = x * 73428767 ^ z * 912931;
        h = (h ^ h >>> 13) * 1274126177;
        return (h ^ h >>> 16) & 0x7FFFFFFF;
    }

    /** The mean of a point and those around it, so that hills do not look like worms. */
    private static float high(MapNet.LandPayload land, int x, int z) {
        int n = Terrain.POINTS;
        float sum = 0;
        for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) sum += land.heights()[Mth.clamp(z + j, 0, n - 1) * n + Mth.clamp(x + i, 0, n - 1)];
        return sum / 9;
    }

    private static NativeImage paint(MapNet.LandPayload land) {
        int n = Terrain.POINTS, ox = land.x() * PIXELS, oz = land.z() * PIXELS;
        Kind[] all = Kind.values();
        int[] kind = new int[PIXELS * PIXELS];
        float[] light = new float[kind.length];
        for (int j = 0; j < PIXELS; j++) for (int i = 0; i < PIXELS; i++) {
            int r = hash(ox + i, oz + j); // borders that no ruler has drawn
            int px = Mth.clamp((i + (r & 1)) / 2, 0, n - 1), pz = Mth.clamp((j + (r >> 1 & 1)) / 2, 0, n - 1), at = pz * n + px;
            kind[j * PIXELS + i] = Mth.clamp(land.kinds()[at], 0, COLORS.length - 1);
            float here = high(land, px, pz), slope = high(land, px - 1, pz) + high(land, px, pz - 1) - high(land, px + 1, pz) - high(land, px, pz + 1);
            light[j * PIXELS + i] = -Mth.clamp(slope * 0.011F, -0.16F, 0.14F) + (here - 40) * 0.0022F;
        }
        NativeImage img = new NativeImage(PIXELS, PIXELS, true);
        for (int j = 0; j < PIXELS; j++) for (int i = 0; i < PIXELS; i++) {
            int k = kind[j * PIXELS + i];
            boolean water = wet(k);
            if (k == 0) { // the cliff below the edge of an island
                int up = 0;
                for (int d = 1; d <= 3 && up == 0; d++) if (j - d >= 0 && kind[(j - d) * PIXELS + i] != 0) up = d;
                img.setPixelRGBA(i, j, up == 0 ? 0 : color(up == 1 ? 0x5A4A46 : 0x8A766A, 1, up == 3 ? 130 : 230));
                continue;
            }
            float shade = 1 + (water ? 0 : light[j * PIXELS + i]) + ((hash(ox + i, oz + j) >> 4 & 7) - 3.5F) * 0.008F;
            boolean shore = false;
            for (int d = 0; d < 4 && water; d++) {
                int a = i + (d == 0 ? 1 : d == 1 ? -1 : 0), b = j + (d == 2 ? 1 : d == 3 ? -1 : 0);
                shore |= a >= 0 && b >= 0 && a < PIXELS && b < PIXELS && !wet(kind[b * PIXELS + a]);
            }
            img.setPixelRGBA(i, j, shore ? color(0x5E6E6C, 1, 255) : color(paper(COLORS[k]), shade, 255));
        }
        // Little drawings on top: trees, peaks and waves
        for (int gz = 0; gz < PIXELS / 8; gz++) for (int gx = 0; gx < PIXELS / 8; gx++) {
            int r = hash(ox / 8 + gx + 5000, oz / 8 + gz - 3000), x = gx * 8 + (r & 3) + 1, y = gz * 8 + (r >> 3 & 3) + 1;
            if (x > PIXELS - 8 || y > PIXELS - 8) continue;
            Kind k = all[kind[y * PIXELS + x]];
            int high = land.heights()[Math.min(n - 1, y / 2) * n + Math.min(n - 1, x / 2)] * 2, dice = r >> 6 & 7;
            if (high > (land.world() == 0 ? 122 : 165) && k != Kind.VOID || k == Kind.ROCK || k == Kind.THUNDER && dice < 4 || k == Kind.PILLARS && dice < 3) { if (dice < 2) stamp(img, x, y, k == Kind.SNOW || high > 170 ? SNOWY : PEAK); }
            else switch (k) {
                case FOREST, JUNGLE, SWAMP, STARS -> { if (dice < 3) stamp(img, x, y, TREE); }
                case DARK -> { if (dice < 3) stamp(img, x, y, FIR); }
                case BAMBOO -> { if (dice < 3) stamp(img, x, y, REED); }
                case BLOSSOM -> { if (dice < 3) stamp(img, x, y, PINK); }
                case MAPLE -> { if (dice < 3) stamp(img, x, y, RED); }
                case DEEP -> { if (dice < 2) stamp(img, x, y, WAVE); }
                case SAVANNA, PLAINS, HEAVEN -> { if (dice == 0) stamp(img, x, y, TREE); }
                case DESERT -> { if (dice < 2) stamp(img, x, y, DUNE); }
                default -> {}
            }
        }
        return img;
    }

    /** Colours on paper are never as loud as outside. */
    private static int paper(int c) { return net.minecraft.util.FastColor.ARGB32.lerp(0.3F, 0xFF000000 | c, 0xFFE0D0AC) & 0xFFFFFF; }
    private static boolean wet(int k) { return k == Kind.DEEP.ordinal() || k == Kind.WATER.ordinal(); }
    /** d dark, l light, and one letter for every other colour. */
    private static final String[] PEAK = {"...d...", "..dld..", "..dlsd.", ".dllssd", "dllsssd"}, SNOWY = {"...d...", "..dwd..", "..dwwd.", ".dwlssd", "dllsssd"}, TREE = {".gg.", "gGGg", "gGgg", ".dg.", ".d.."},
            FIR = {"..f..", ".fff.", ".fFf.", "fffff", "..d.."}, REED = {"b.b", "bbb", "b.b", "b.b"}, PINK = {".pp.", "pPPp", "pPpp", ".d..", ".d.."}, RED = {".mm.", "mMMm", "mMmm", ".d..", ".d.."}, WAVE = {".v...v.", "v.v.v.v"}, DUNE = {"..uu..", "uu..uu"};
    private static void stamp(NativeImage img, int x, int y, String[] rows) {
        for (int j = 0; j < rows.length; j++) for (int i = 0; i < rows[j].length(); i++) {
            int c = switch (rows[j].charAt(i)) {
                case 'd' -> 0x4E4038; case 'l' -> 0xD8CCB4; case 's' -> 0x8E8274; case 'w' -> 0xFFFFFF; case 'g' -> 0x5C7A48; case 'G' -> 0x86A35E; case 'f' -> 0x44624C; case 'F' -> 0x5E7E5E;
                case 'b' -> 0x5F8A3E; case 'p' -> 0xD0808E; case 'P' -> 0xF4C8CC; case 'm' -> 0xB65A30; case 'M' -> 0xEBA55A; case 'v' -> 0x86AEB8; case 'u' -> 0xC4A468; default -> -1;
            };
            if (c >= 0 && x + i < PIXELS && y + j < PIXELS) img.setPixelRGBA(x + i, y + j, color(c, 1, 255));
        }
    }

    /** What NativeImage calls RGBA is written the other way around. */
    private static int color(int rgb, float shade, int alpha) {
        int r = Mth.clamp((int) ((rgb >> 16 & 255) * shade), 0, 255), g = Mth.clamp((int) ((rgb >> 8 & 255) * shade), 0, 255), b = Mth.clamp((int) ((rgb & 255) * shade), 0, 255);
        return alpha << 24 | b << 16 | g << 8 | r;
    }
}
