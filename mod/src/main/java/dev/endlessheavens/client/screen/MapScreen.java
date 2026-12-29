package dev.endlessheavens.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.map.MapNet.Entry;
import dev.endlessheavens.map.MapNet.MapPayload;
import dev.endlessheavens.map.Terrain;
import dev.endlessheavens.map.WorldMap;
import dev.endlessheavens.network.Network;
import dev.endlessheavens.world.Site;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Rotation;

/** One map from the market stalls of a town up to the four worlds. The wheel of the mouse goes all the way. */
public class MapScreen extends Screen implements Ui.Framed {
    private static final int WORLDS = 4, SIDE = 156;
    /** Pixels for one block: below the first the worlds appear, at the second the houses, at the third the signs. */
    private static final double FARTHEST = 0.011, HOUSES = 0.14, SIGNS = 0.75, NEAREST = 5;
    /** Where the worlds stand on the picture of all of them, as parts of the screen. */
    private static final float[][] PLACES = {{0.2F, 0.5F}, {0.42F, 0.36F}, {0.64F, 0.6F}, {0.85F, 0.36F}};
    private static final Map<String, ResourceLocation> PICTURES = new HashMap<>();
    private static final List<String> ORDER = List.of("goal", "own", "capital", "city", "dock", "land", "star", "sect", "town", "ruin", "array", "village");
    /** What is not worth a sign in the list of what a place has to offer. */
    private static final List<String> COMMON = List.of("board", "chronicle", "statue", "gate", "house", "array", "court", "parade");

    private final MapPayload map;
    private int world;
    private double x, z, zoom, goal;
    /** 0 to 1: how much of the picture of all worlds is to be seen. */
    private float worlds;
    private boolean allWorlds;
    private int selected = -1, sign = -1;
    private double pressX, pressY;
    private boolean dragged;
    /** Under the mouse this frame. */
    private int overEntry, overSign, overWorld;
    @Nullable private Component hint;

    private MapScreen(MapPayload map) {
        super(map.title());
        this.map = map;
    }

    public static void open(MapPayload map) {
        Minecraft mc = Minecraft.getInstance();
        MapLand.fresh();
        MapScreen screen = new MapScreen(map);
        if (mc.screen instanceof MapScreen old) { // something small has changed
            screen.world = old.world;
            screen.x = old.x;
            screen.z = old.z;
            screen.zoom = old.zoom;
            screen.goal = old.goal;
        }
        mc.setScreen(screen);
    }

    /** For pictures: shows a world, or all of them with -1. */
    public void show(int world, double x, double z, double zoom) {
        allWorlds = world < 0;
        worlds = allWorlds ? 1 : 0;
        if (allWorlds) {
            select(-1, -1);
            return;
        }
        this.world = world;
        this.x = x;
        this.z = z;
        this.zoom = goal = zoom;
    }
    public void select(int entry, int sign) {
        selected = entry;
        this.sign = sign;
        rebuildWidgets();
    }
    public List<Entry> entries() { return map.entries(); }

    private int mode() { return map.mode() % 16; }
    private boolean has(int flag) { return (map.mode() & flag) != 0; }
    private boolean knows(int w) { return (map.worlds() & 1 << w) != 0 || mode() == WorldMap.HELM && w == 2; }
    private static Component text(String key, Object... args) { return Component.translatable("map.endlessheavens." + key, args); }

    // --- Where to look first ---

    @Override
    protected void init() {
        if (zoom == 0) begin(mode() == WorldMap.HELM && map.here() != 2 && map.here() != 3 ? 2 : Math.max(0, map.here()), true);
        Entry e = chosen();
        int px = width - SIDE + 8, w = SIDE - 16, y = height - 28;
        if (e != null) {
            boolean goal = e.is(WorldMap.GOAL);
            if (sign < 0 && e.price() >= 0) {
                InkButton go = new InkButton(px, y, w, 20, e.price() == 0 ? text(mode() == WorldMap.HELM ? "sail" : "go") : text(mode() == WorldMap.HELM ? "sail_price" : "go_price", e.price()), InkButton.Look.MAIN, () -> {
                    onClose();
                    Network.send(Network.Action.MAP_GO, selected, 0);
                });
                go.active = map.stones() >= e.price() || minecraft.player.isCreative();
                addRenderableWidget(go);
                y -= 23;
            }
            if (sign >= 0 && has(WorldMap.TALISMAN) && e.world() == map.here() && e.is(WorldMap.SEEN)) {
                addRenderableWidget(new InkButton(px, y, w, 20, text("step"), InkButton.Look.MAIN, () -> {
                    int s = sign;
                    onClose();
                    Network.send(Network.Action.MAP_STEP, selected, s);
                })).active = Math.hypot(turn(e, sign(e))[0] - minecraft.player.getX(), turn(e, sign(e))[1] - minecraft.player.getZ()) <= dev.endlessheavens.map.SpatialTravel.REACH;
                y -= 23;
            }
            addRenderableWidget(new InkButton(px, y, w, 20, text(goal ? "unmark" : "mark"), () -> {
                Network.send(Network.Action.MAP_POINT, selected, sign + 1);
                Network.send(Network.Action.MAP, 0, 0);
                if (mode() != WorldMap.VIEW) onClose();
            }));
        } else if (has(WorldMap.MASTER)) addRenderableWidget(new InkButton(width - 128, height - 28, 120, 20, text(has(WorldMap.OPEN) ? "close" : "open"), () -> Network.send(Network.Action.MAP_LOCK, 0, 0)));
    }

    private void begin(int w, boolean first) {
        world = w;
        boolean here = w == map.here() && minecraft.player != null;
        x = here ? minecraft.player.getX() : 0;
        z = here ? minecraft.player.getZ() : 0;
        double far = 0;
        Entry in = null, nearest = null;
        for (Entry e : map.entries()) {
            if (e.world() != w) continue;
            if (e.is(WorldMap.HERE) && !e.site().isEmpty()) in = e;
            if (nearest == null || Math.hypot(e.x() - x, e.z() - z) < Math.hypot(nearest.x() - x, nearest.z() - z)) nearest = e;
            if (e.price() >= 0) far = Math.max(far, Math.hypot(e.x() - x, e.z() - z));
        }
        if (!here && nearest != null) {
            x = nearest.x();
            z = nearest.z();
        }
        goal = w >= 2 ? 0.075 : 0.08;
        if (first && mode() == WorldMap.VIEW && in != null) goal = 0.8 * height / Site.get(in.site()).width();
        else if (first && mode() == WorldMap.ARRAY && far > 0) goal = Mth.clamp(0.44 * height / far, 0.02, 0.12);
        zoom = goal;
    }

    @Nullable
    private Entry chosen() { return selected >= 0 && selected < map.entries().size() ? map.entries().get(selected) : null; }

    @Override
    public void tick() { MapLand.tick(); }

    @Override
    public boolean isPauseScreen() { return false; }
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {}

    private double sx(double wx) { return (wx - x) * zoom + mapWidth() / 2.0; }
    private double sy(double wz) { return (wz - z) * zoom + height / 2.0; }
    private int mapWidth() { return chosen() == null ? width : width - SIDE; }

    // --- Drawing ---

    private static ResourceLocation picture(String path) { return PICTURES.computeIfAbsent(path, p -> EndlessHeavens.id("textures/" + p + ".png")); }

    /** A picture with its middle at a place that does not have to be a whole pixel. */
    private static void put(GuiGraphics g, ResourceLocation tex, double cx, double cy, double w, double h) {
        RenderSystem.enableBlend(); // text and boxes switch it off
        g.pose().pushPose();
        g.pose().translate(cx - w / 2, cy - h / 2, 0);
        g.pose().scale((float) w / 64, (float) h / 64, 1);
        g.blit(tex, 0, 0, 0, 0, 64, 64, 64, 64);
        g.pose().popPose();
    }
    private static void tint(int rgb, float alpha) { RenderSystem.setShaderColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, alpha); }
    private static void icon(GuiGraphics g, String name, double cx, double cy, double size, float alpha) {
        tint(0xFFFFFF, alpha);
        put(g, picture("gui/map/" + name), cx, cy, size, size);
        tint(0xFFFFFF, 1);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        float delta = Math.min(3, minecraft.getTimer().getRealtimeDeltaTicks());
        if (Math.abs(goal - zoom) > goal * 0.002) { // towards what is under the mouse
            double wx = (mouseX - mapWidth() / 2.0) / zoom + x, wz = (mouseY - height / 2.0) / zoom + z, t = 1 - Math.pow(0.55, delta);
            zoom = Math.exp(Mth.lerp(t, Math.log(zoom), Math.log(goal)));
            if (!dragged && Ui.over(mouseX, mouseY, 0, 0, mapWidth(), height)) {
                x = wx - (mouseX - mapWidth() / 2.0) / zoom;
                z = wz - (mouseY - height / 2.0) / zoom;
            }
        }
        worlds = Mth.clamp(worlds + (allWorlds ? 0.12F : -0.12F) * delta, 0, 1);
        overEntry = overSign = overWorld = -1;
        hint = null;
        g.fill(0, 0, width, height, 0xFF1A1418);
        if (worlds < 1) land(g, mouseX, mouseY);
        if (worlds > 0) worlds(g, mouseX, mouseY);
        frame(g, mouseX, mouseY);
        g.pose().pushPose();
        g.pose().translate(0, 0, 80); // buttons lie on top of the side
        super.render(g, mouseX, mouseY, partial);
        g.pose().popPose();
        if (hint != null) g.renderTooltip(font, hint, mouseX, mouseY);
    }

    private void land(GuiGraphics g, int mouseX, int mouseY) {
        int wide = mapWidth();
        g.enableScissor(0, 0, wide, height);
        // Paper, night or clouds, moving a little slower than the land
        ResourceLocation ground = picture("gui/map/ground_" + world);
        int tile = 128, ox = Math.floorMod((int) (-x * zoom * 0.8), tile), oy = Math.floorMod((int) (-z * zoom * 0.8), tile);
        for (int i = ox - tile; i < wide; i += tile) for (int j = oy - tile; j < height; j += tile) g.blit(ground, i, j, 0, 0, tile, tile, tile, tile);
        if (world < 2 && zoom > 0.012) {
            int s = Terrain.SIZE, x1 = Mth.floor((x - wide / 2.0 / zoom) / s), x2 = Mth.floor((x + wide / 2.0 / zoom) / s), z1 = Mth.floor((z - height / 2.0 / zoom) / s), z2 = Mth.floor((z + height / 2.0 / zoom) / s);
            int mx = Mth.floor(x / s), mz = Mth.floor(z / s);
            for (int ring = 0; ring <= Math.max(Math.max(x2 - mx, mx - x1), Math.max(z2 - mz, mz - z1)); ring++) // from the middle outwards
                for (int i = Math.max(x1, mx - ring); i <= Math.min(x2, mx + ring); i++) for (int k = Math.max(z1, mz - ring); k <= Math.min(z2, mz + ring); k++) {
                    if (Math.max(Math.abs(i - mx), Math.abs(k - mz)) != ring) continue;
                    ResourceLocation t = MapLand.get(world, i, k);
                    if (t == null) continue;
                    double size = s * zoom + 0.5;
                    tint(0xFFFFFF, (float) Mth.clampedLerp(1, 0.45, (zoom - 0.3) / 1.2)); // near houses it is only a hint
                    put(g, t, sx(i * (double) s) + size / 2, sy(k * (double) s) + size / 2, size, size);
                    tint(0xFFFFFF, 1);
                }
        }
        List<Integer> shown = new ArrayList<>();
        for (int i = 0; i < map.entries().size(); i++) if (map.entries().get(i).world() == world) shown.add(i);
        shown.sort(Comparator.comparingInt(i -> -ORDER.indexOf(map.entries().get(i).kind()))); // the important ones last, so that they lie on top
        // Discs of stars and islands, and houses
        for (int i : shown) {
            Entry e = map.entries().get(i);
            double cx = sx(e.x()), cy = sy(e.z());
            if (e.radius() > 0) {
                double d = 2 * e.radius() * zoom;
                tint(e.color(), e.is(WorldMap.NEWS) ? 0.6F : 1);
                put(g, picture(e.kind().equals("star") ? "gui/map/disc_star" : "gui/map/disc_land"), cx, cy, d * 1.25, d * 1.25);
                tint(0xFFFFFF, 1);
            } else if (!e.site().isEmpty() && zoom > HOUSES) houses(g, e, cx, cy);
        }
        Entry from = mode() == WorldMap.ARRAY && map.here() == world ? here() : null;
        if (mode() == WorldMap.ARRAY && map.here() == world && minecraft.player != null) for (int i : shown) if (map.entries().get(i).price() >= 0)
            way(g, sx(from == null ? minecraft.player.getX() : from.x()), sy(from == null ? minecraft.player.getZ() : from.z()), sx(map.entries().get(i).x()), sy(map.entries().get(i).z()));
        List<int[]> taken = new ArrayList<>();
        if (zoom > SIGNS) for (int i : shown) signs(g, i, mouseX, mouseY, taken);
        for (int i : shown) symbol(g, i, mouseX, mouseY);
        for (int k = shown.size() - 1; k >= 0; k--) label(g, shown.get(k), taken);
        if (map.here() == world && minecraft.player != null) {
            double px = sx(minecraft.player.getX()), py = sy(minecraft.player.getZ());
            float pulse = System.currentTimeMillis() % 1600 / 1600F;
            icon(g, "pulse", px, py, 12 + 22 * pulse, 0.8F * (1 - pulse));
            g.pose().pushPose();
            g.pose().translate(px, py, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(minecraft.player.getYRot() + 180));
            icon(g, "you", 0, 0, 13, 1);
            g.pose().popPose();
        }
        g.disableScissor();
    }

    @Nullable
    private Entry here() {
        for (Entry e : map.entries()) if (e.is(WorldMap.HERE)) return e;
        return null;
    }

    /** A line of light with a spark that runs along it. */
    private static void way(GuiGraphics g, double ax, double ay, double bx, double by) {
        double far = Math.hypot(bx - ax, by - ay);
        g.pose().pushPose();
        g.pose().translate(ax, ay, 0);
        g.pose().mulPose(Axis.ZP.rotation((float) Math.atan2(by - ay, bx - ax)));
        for (int i = 10; i < far - 8; i += 7) g.fill(i, 0, i + 4, 1, 0xB05A3FA0);
        int at = (int) (System.currentTimeMillis() / 12 % 400 / 400.0 * far);
        g.fill(at, -1, at + 5, 2, 0xE0E8D0FF);
        g.pose().popPose();
    }

    private void houses(GuiGraphics g, Entry e, double cx, double cy) {
        Site s = Site.get(e.site());
        double w = s.width() * zoom, h = s.depth() * zoom;
        if (cx + w < 0 || cy + h < 0 || cx - w > width || cy - h > height) return;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(90 * e.turned()));
        tint(0xFFFFFF, (float) Mth.clamp((zoom - HOUSES) / 0.05, 0, 1) * (e.is(WorldMap.NEWS) ? 0.55F : 1));
        put(g, picture("map/" + e.site()), zoom / 2, zoom / 2, w, h);
        tint(0xFFFFFF, 1);
        g.pose().popPose();
    }

    private static double[] turn(Entry e, Site.Mark m) {
        BlockPos p = new BlockPos(m.x(), 0, m.z()).rotate(Rotation.values()[e.turned() & 3]);
        return new double[] {e.x() + p.getX() + 0.5, e.z() + p.getZ() + 0.5};
    }

    private void signs(GuiGraphics g, int index, int mouseX, int mouseY, List<int[]> taken) {
        Entry e = map.entries().get(index);
        if (e.site().isEmpty()) return;
        List<Site.Mark> marks = Site.get(e.site()).marks();
        double size = Mth.clamp(9 + 3 * zoom, 11, 18);
        for (int i = 0; i < marks.size(); i++) {
            double[] at = turn(e, marks.get(i));
            double cx = sx(at[0]), cy = sy(at[1]);
            if (cx < -20 || cy < -20 || cx > width + 20 || cy > height + 20) continue;
            boolean over = Math.hypot(mouseX - cx, mouseY - cy) < size / 2 + 1 && free(mouseX, mouseY), on = selected == index && sign == i;
            icon(g, "mark/" + marks.get(i).kind(), cx, cy, over || on ? size * 1.3 : size, 1);
            if (on) icon(g, "pulse", cx, cy, size * 1.9, 0.9F);
            if (!over) continue;
            overEntry = index;
            overSign = i;
            hint = Component.translatable("mark.endlessheavens." + marks.get(i).kind());
        }
    }

    /** Smaller places are only dots from far away. */
    private double size(Entry e) {
        double full = switch (e.kind()) { case "capital" -> 24; case "city", "goal" -> 20; case "sect", "own", "dock" -> 18; case "town" -> 16; case "star", "land" -> 0; default -> 13; };
        double need = switch (e.kind()) { case "village", "array", "ruin" -> 0.05; case "town" -> 0.03; default -> 0.01; };
        return full * Mth.clamp(zoom / need, 0.5, 1) * (zoom > SIGNS && !e.site().isEmpty() ? 0 : 1);
    }

    private boolean free(int mouseX, int mouseY) { return !dragged && worlds < 0.5F && mouseX < mapWidth() && !Ui.over(mouseX, mouseY, 0, height - 30, 100, 30) && !Ui.over(mouseX, mouseY, 0, 30, 34, 130); }

    private void symbol(GuiGraphics g, int index, int mouseX, int mouseY) {
        Entry e = map.entries().get(index);
        double cx = sx(e.x()), cy = sy(e.z()), size = size(e), reach = e.radius() > 0 ? Math.max(7, e.radius() * zoom) : size / 2 + 1;
        boolean over = reach > 1.5 && Math.hypot(mouseX - cx, mouseY - cy) < reach && free(mouseX, mouseY);
        if (over) {
            overEntry = index;
            overSign = -1;
            hint = null;
        }
        boolean picks = mode() != WorldMap.VIEW, able = e.price() >= 0;
        if (index == selected && sign < 0 && reach > 1.5) icon(g, "pulse", cx, cy, reach * 3, 1);
        else if (picks && able && size > 0) icon(g, "glow", cx, cy, size * 1.7, 0.45F + 0.2F * Mth.sin(System.currentTimeMillis() / 320F));
        if (size > 0) {
            icon(g, e.kind(), cx, cy, over ? size * 1.2 : size, picks && !able && !e.is(WorldMap.HERE | WorldMap.GOAL) ? 0.55F : e.is(WorldMap.NEWS) && !able ? 0.7F : 1);
            if (e.is(WorldMap.BROKEN)) icon(g, "broken", cx + size * 0.35, cy - size * 0.35, size * 0.6, 1);
        }
    }

    /** Below the last houses. */
    private double edge(Entry e) {
        Site s = Site.get(e.site());
        return ((e.turned() & 1) == 0 ? s.depth() : s.width()) * zoom / 2 - 14 * zoom + 2;
    }

    private void label(GuiGraphics g, int index, List<int[]> taken) {
        Entry e = map.entries().get(index);
        double need = switch (e.kind()) { case "goal", "capital", "own" -> 0; case "city", "dock", "star" -> 0.02; case "sect", "land" -> 0.028; case "town" -> 0.04; default -> 0.07; };
        boolean named = index == selected || index == overEntry && overSign < 0;
        if (!named && (zoom < need || zoom > SIGNS && !e.site().isEmpty() && zoom > 1.6)) return;
        int w = (int) (font.width(e.name()) * 0.75F) + 4, cx = (int) sx(e.x()), y = (int) (sy(e.z()) + (e.radius() > 0 ? e.radius() * zoom * 0.35 : size(e) == 0 ? edge(e) : size(e) / 2 + 1));
        if (cx < -60 || cx > width + 60 || y < -20 || y > height + 20) return;
        int[] box = {cx - w / 2, y, w, 9};
        if (!named) for (int[] o : taken) if (box[0] < o[0] + o[2] && o[0] < box[0] + box[2] && box[1] < o[1] + o[3] && o[1] < box[1] + box[3]) return;
        taken.add(box);
        g.pose().pushPose();
        g.pose().translate(0, 0, named ? 20 : 5);
        g.fill(box[0], y, box[0] + w, y + 9, named ? 0xE0241A20 : 0xA0241A20);
        Ui.small(g, e.name(), cx, y + 1.6F, e.is(WorldMap.NEWS) ? 0xFFC8BCA4 : 0xFFF6E8C8, true);
        g.pose().popPose();
    }

    private void worlds(GuiGraphics g, int mouseX, int mouseY) {
        float a = Mth.sin(worlds * Mth.HALF_PI);
        tint(0xFFFFFF, a);
        put(g, picture("gui/map/heavens"), width / 2.0, height / 2.0, Math.max(width, height * 16 / 9.0), Math.max(height, width * 9 / 16.0));
        double size = Math.min(width * 0.21, height * 0.42);
        for (int i = 0; i + 1 < WORLDS; i++) { // a path of stars from one to the next
            for (int k = 1; k < 12; k++) {
                float t = k / 12F, bend = Mth.sin(t * Mth.PI) * -0.07F;
                boolean open = knows(i + 1);
                icon(g, "glow", width * Mth.lerp(t, PLACES[i][0], PLACES[i + 1][0]), height * (Mth.lerp(t, PLACES[i][1], PLACES[i + 1][1]) + bend), open ? 7 : 4, a * (open ? 0.9F : 0.35F));
            }
        }
        for (int i = 0; i < WORLDS; i++) {
            double cx = width * PLACES[i][0], cy = height * PLACES[i][1] + 3 * Math.sin(System.currentTimeMillis() / 900.0 + i * 1.7);
            boolean over = worlds > 0.7F && Math.hypot(mouseX - cx, mouseY - cy) < size / 2, known = knows(i);
            if (over) overWorld = i;
            double d = size * (over && known ? 1.08 : 1) * (0.6 + 0.4 * a);
            tint(known ? 0xFFFFFF : 0x4A4658, a);
            put(g, picture("gui/map/world_" + i), cx, cy, d, d);
            tint(0xFFFFFF, 1);
            if (a < 0.6F) continue;
            g.drawCenteredString(font, text("world." + i), (int) cx, (int) (cy + size / 2 + 6), known ? over ? 0xFFFFF4D6 : Ui.GOLD : 0xFF8A8494);
            int w = i;
            Component line = !known ? text("world.unknown") : i == map.here() ? text("world.here") : text("world.places", map.entries().stream().filter(e -> e.world() == w && e.is(WorldMap.SEEN) && !e.is(WorldMap.GOAL)).count());
            Ui.small(g, line, (float) cx, (float) (cy + size / 2 + 17), i == map.here() ? 0xFF9FD8FF : 0xFF8A8494, true);
        }
        tint(0xFFFFFF, 1);
    }

    private void frame(GuiGraphics g, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 60);
        // The edge of the map
        g.renderOutline(0, 0, width, height, 0xFF1A1218);
        g.renderOutline(1, 1, width - 2, height - 2, 0xFF8A6A36);
        g.renderOutline(3, 3, width - 6, height - 6, 0x808A6A36);
        Ui.plate(g, allWorlds ? text("worlds") : title, mapWidth() / 2, 5);
        if (!map.line().getString().isEmpty() && !allWorlds && font.width(map.line()) * 0.75F < mapWidth() - 60) {
            int w = Math.min(mapWidth() - 40, (int) (font.width(map.line()) * 0.75F) + 12);
            g.fill(mapWidth() / 2 - w / 2, 23, mapWidth() / 2 + w / 2, 33, 0xE0140F16);
            Ui.small(g, map.line(), mapWidth() / 2F, 25, 0xFFE8DCC0, true);
        }
        if (mode() != WorldMap.VIEW || has(WorldMap.TALISMAN)) {
            Component s = Component.literal(String.format("%,d", map.stones()));
            int w = font.width(s) + 24;
            Ui.sprite(g, "purse", 8, 7, w, 16);
            g.renderItem(new net.minecraft.world.item.ItemStack(dev.endlessheavens.item.ModItems.SPIRIT_STONE.get()), 10, 7);
            g.drawString(font, s, 27, 11, Ui.TEXT);
        }
        for (int i = 0; i < WORLDS; i++) {
            int bx = 8, by = 32 + (WORLDS - 1 - i) * 27;
            boolean over = Ui.over(mouseX, mouseY, bx, by, 24, 24), on = !allWorlds && i == world;
            Ui.sprite(g, on ? "card_selected" : over && knows(i) ? "card_lit" : "card", bx, by, 24, 24);
            int w = i;
            if (mode() != WorldMap.VIEW && i != map.here() && map.entries().stream().anyMatch(e -> e.world() == w && e.price() >= 0)) icon(g, "glow", bx + 12, by + 12, 40, 0.5F + 0.4F * Mth.sin(System.currentTimeMillis() / 320F)); // a way leads there
            tint(knows(i) ? 0xFFFFFF : 0x4A4658, 1);
            put(g, picture("gui/map/world_" + i), bx + 12, by + 12, 20, 20);
            tint(0xFFFFFF, 1);
            if (over) hint = knows(i) ? text("world." + i) : text("world.unknown");
        }
        String[] tools = {"+", "\u2212", "\u25ce", "\u2756"};
        for (int i = 0; i < tools.length; i++) {
            int bx = 8 + i * 23, by = height - 28;
            boolean over = Ui.over(mouseX, mouseY, bx, by, 20, 20);
            Ui.sprite(g, over || i == 3 && allWorlds ? "button_lit" : "button", bx, by, 20, 20);
            g.drawCenteredString(font, tools[i], bx + 10, by + 6, over ? 0xFFFFF4D6 : Ui.TEXT);
            if (over) hint = text("tool." + i);
        }
        Entry e = chosen();
        if (e != null) side(g, e, mouseX, mouseY);
        g.pose().popPose();
        RenderSystem.enableBlend();
    }

    private void side(GuiGraphics g, Entry e, int mouseX, int mouseY) {
        int px = width - SIDE, x = px + 10, y = 12, w = SIDE - 20;
        Ui.panel(g, px, 4, SIDE - 4, height - 8);
        boolean picture = !e.kind().equals("star") && !e.kind().equals("land");
        if (picture) icon(g, sign >= 0 ? "mark/" + sign(e).kind() : e.kind(), px + SIDE / 2.0 - 2, y + 14, 28, 1);
        else {
            tint(e.color(), 1);
            put(g, picture(e.kind().equals("star") ? "gui/map/disc_star" : "gui/map/disc_land"), px + SIDE / 2.0 - 2, y + 14, 34, 34);
            tint(0xFFFFFF, 1);
        }
        y += 32;
        Component name = sign >= 0 ? Component.translatable("mark.endlessheavens." + sign(e).kind()) : e.name();
        for (var line : font.split(name, w)) {
            g.drawCenteredString(font, line, px + SIDE / 2 - 2, y, Ui.GOLD);
            y += 10;
        }
        Ui.small(g, sign >= 0 ? e.name() : e.kind().equals("star") || e.kind().equals("land") ? e.note() : text("kind." + e.kind()), px + SIDE / 2F - 2, y + 1, Ui.MUTED, true);
        y += 13;
        if (sign >= 0) {
            y = Ui.smallParagraph(g, Component.translatable("mark.endlessheavens." + sign(e).kind() + ".text"), x, y, w, Ui.TEXT) + 4;
            distance(g, e, turn(e, sign(e)), x, y, w);
            return;
        }
        if (e.is(WorldMap.HERE)) Ui.small(g, text("you_are_here"), x, y, 0xFF9FD8FF, false);
        else if (e.is(WorldMap.NEWS)) Ui.small(g, text("never_there"), x, y, Ui.MUTED, false);
        else y -= 9;
        y += 9;
        y = distance(g, e, new double[] {e.x(), e.z()}, x, y, w);
        if (e.is(WorldMap.BROKEN)) y = Ui.smallParagraph(g, text("broken_text"), x, y, w, Ui.BAD) + 3;
        else if (!e.note().getString().isEmpty() && picture) y = Ui.smallParagraph(g, e.note(), x, y, w, e.price() >= 0 ? Ui.QI : 0xFFE0A860) + 3;
        if (e.site().isEmpty()) return;
        Map<String, Integer> kinds = new LinkedHashMap<>();
        for (Site.Mark m : Site.get(e.site()).marks()) if (!COMMON.contains(m.kind())) kinds.merge(m.kind(), 1, Integer::sum);
        if (kinds.isEmpty()) return;
        Ui.heading(g, text("offers"), x, y + 2, w);
        y += 14;
        int column = 0;
        for (var k : kinds.entrySet()) {
            int bx = x + column * (w / 2);
            if (y > height - 74) break;
            boolean over = Ui.over(mouseX, mouseY, bx, y, w / 2, 14);
            icon(g, "mark/" + k.getKey(), bx + 6, y + 6, 12, 1);
            Component label = Component.translatable("mark.endlessheavens." + k.getKey());
            Ui.small(g, net.minecraft.network.chat.Component.literal(font.plainSubstrByWidth(label.getString(), (int) ((w / 2 - 15) / 0.75F))), bx + 14, y + 3, over ? 0xFFFFF4D6 : Ui.TEXT, false);
            if (over) hint = Component.translatable("mark.endlessheavens." + k.getKey() + ".text");
            column = 1 - column;
            if (column == 0) y += 14;
        }
    }

    private Site.Mark sign(Entry e) { return Site.get(e.site()).marks().get(sign); }

    private int distance(GuiGraphics g, Entry e, double[] at, int x, int y, int w) {
        if (e.world() != map.here() || minecraft.player == null || e.is(WorldMap.HERE) && sign < 0) return y;
        long far = Math.round(Math.hypot(at[0] - minecraft.player.getX(), at[1] - minecraft.player.getZ()));
        Ui.small(g, text("distance", String.format("%,d", far)), x, y, Ui.MUTED, false);
        if (sign >= 0 && has(WorldMap.TALISMAN) && e.is(WorldMap.SEEN)) { // what a step costs
            boolean reach = far <= dev.endlessheavens.map.SpatialTravel.REACH;
            int stones = dev.endlessheavens.map.SpatialTravel.price(far);
            Component cost = !reach ? text("talisman_far", dev.endlessheavens.map.SpatialTravel.REACH) : stones == 0 ? text("talisman_qi", dev.endlessheavens.map.SpatialTravel.qi(far)) : text("talisman_both", dev.endlessheavens.map.SpatialTravel.qi(far), stones);
            return Ui.smallParagraph(g, cost, x, y + 10, w, reach ? Ui.QI : Ui.MUTED);
        }
        return y + 10;
    }

    // --- Hands on it ---

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        for (int i = 0; i < WORLDS; i++) if (Ui.over(mx, my, 8, 32 + (WORLDS - 1 - i) * 27, 24, 24)) {
            enter(i);
            return true;
        }
        for (int i = 0; i < 4; i++) if (Ui.over(mx, my, 8 + i * 23, height - 28, 20, 20)) {
            click();
            if (i < 2) wheel(i == 0 ? 2 : -2);
            else if (i == 3) all(!allWorlds);
            else {
                allWorlds = false;
                begin(Math.max(0, map.here()), false);
            }
            return true;
        }
        if (chosen() != null && mx >= width - SIDE) return true;
        pressX = mx;
        pressY = my;
        dragged = false;
        return true;
    }

    private void click() { minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1)); }

    private void enter(int w) {
        if (!knows(w)) return;
        click();
        allWorlds = false;
        if (w == world && worlds < 0.5F) return;
        select(-1, -1);
        begin(w, false);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (super.mouseDragged(mx, my, button, dx, dy)) return true;
        if (allWorlds || mx >= mapWidth()) return false;
        if (Math.hypot(mx - pressX, my - pressY) > 3) dragged = true;
        if (dragged) {
            x -= dx / zoom;
            z -= dy / zoom;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (super.mouseReleased(mx, my, button)) return true;
        boolean was = dragged;
        dragged = false;
        if (was || Math.hypot(mx - pressX, my - pressY) > 3) return true;
        if (allWorlds) {
            if (overWorld >= 0) enter(overWorld);
            return true;
        }
        if (mx >= mapWidth() || !free((int) mx, (int) my)) return true;
        if (overEntry != selected || overSign != sign) {
            double shift = (overEntry >= 0 ? 1 : 0) - (chosen() != null ? 1 : 0); // the land stays where it is when the side opens
            x -= shift * SIDE / 2.0 / zoom;
            if (overEntry >= 0) click();
            select(overEntry, overSign);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sideways, double up) {
        if (chosen() != null && mx >= width - SIDE) return false;
        if (allWorlds && up > 0) {
            if (overWorld >= 0) enter(overWorld);
            else allWorlds = false;
            return true;
        }
        wheel(up);
        return true;
    }

    private void all(boolean on) {
        allWorlds = on;
        if (on && chosen() != null) select(-1, -1);
    }

    private void wheel(double up) {
        double next = goal * Math.pow(1.28, up);
        if (next < FARTHEST != allWorlds) all(next < FARTHEST);
        goal = Mth.clamp(next, FARTHEST, NEAREST);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (dev.endlessheavens.client.EndlessHeavensClient.isMapKey(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
