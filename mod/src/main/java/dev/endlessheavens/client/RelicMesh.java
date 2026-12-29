package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.endlessheavens.EndlessHeavens;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** The shape of a weapon or a piece of armor, made by tools/relic.py. */
final class RelicMesh {
    /** The same order as in tools/relic.py. */
    static final int METAL = 0, TRIM = 1, GRIP = 2, CLOTH = 3, GEM = 4, RUNE = 5, SWAY = 6;
    /** The whole thing, or the part of it that is drawn on its own when somebody sits. */
    static final int WHOLE = 0, THIGH = 1, SHIN = 2, SEATED = 3;
    private static final Map<String, RelicMesh> LOADED = new HashMap<>();
    private static final RelicMesh NOTHING = new RelicMesh();

    final Map<String, Part> parts = new LinkedHashMap<>();
    /** The middle of the whole thing, and its longest side. */
    float midX, midY, midZ, size = 1;

    static final class Part {
        float x, y, z;
        int quads;
        byte[] material, color;
        float[] at, normal, uv;
        private Part[] cuts;

        /** Only what lies between two heights, for those who sit. What crosses a border ends there. */
        Part cut(int which) {
            if (which == WHOLE) return this;
            if (cuts == null) cuts = new Part[4];
            if (cuts[which] != null) return cuts[which];
            float low = which == THIGH ? -7.2F : which == SEATED ? -13 : which == SHIN ? -11.5F : -99, high = which == SHIN ? -4.8F : 99;
            Part p = new Part();
            p.x = x;
            p.y = y;
            p.z = z;
            int n = 0;
            int[] kept = new int[quads];
            for (int q = 0; q < quads; q++) {
                float least = 99, most = -99;
                for (int i = 0; i < 4; i++) {
                    float h = at[(q * 4 + i) * 3 + 1];
                    least = Math.min(least, h);
                    most = Math.max(most, h);
                }
                if (most > low && least < high) kept[n++] = q;
            }
            p.quads = n;
            p.material = new byte[n];
            p.at = new float[n * 12];
            p.normal = new float[n * 12];
            p.uv = new float[n * 8];
            p.color = new byte[n * 12];
            for (int i = 0; i < n; i++) {
                int q = kept[i];
                p.material[i] = material[q];
                System.arraycopy(at, q * 12, p.at, i * 12, 12);
                System.arraycopy(normal, q * 12, p.normal, i * 12, 12);
                System.arraycopy(uv, q * 8, p.uv, i * 8, 8);
                System.arraycopy(color, q * 12, p.color, i * 12, 12);
                for (int v = i * 12 + 1; v < i * 12 + 12; v += 3) p.at[v] = Mth.clamp(p.at[v], low, high);
            }
            return cuts[which] = p;
        }
    }

    /** What it looks like at the moment. Colours are 0xRRGGBB, a glow of 0 means none. */
    record Look(float[][] tint, int glow, float light, float shine) {}

    private RelicMesh() {}

    static void forget() { LOADED.clear(); }

    static RelicMesh get(String name) { return LOADED.computeIfAbsent(name, RelicMesh::load); }

    private static RelicMesh load(String name) {
        try (var in = new DataInputStream(new BufferedInputStream(Minecraft.getInstance().getResourceManager().open(EndlessHeavens.id("relics/" + name + ".mesh"))))) {
            RelicMesh m = new RelicMesh();
            float[] low = {99, 99, 99}, high = {-99, -99, -99};
            for (int i = in.readByte(); i > 0; i--) {
                String key = new String(in.readNBytes(in.readByte()), java.nio.charset.StandardCharsets.UTF_8);
                Part p = new Part();
                p.x = in.readFloat();
                p.y = in.readFloat();
                p.z = in.readFloat();
                p.quads = in.readInt();
                int n = p.quads * 4;
                p.material = new byte[p.quads];
                p.at = new float[n * 3];
                p.normal = new float[n * 3];
                p.uv = new float[n * 2];
                p.color = new byte[n * 3];
                for (int v = 0; v < n; v++) {
                    if (v % 4 == 0) p.material[v / 4] = in.readByte();
                    for (int k = 0; k < 3; k++) p.at[v * 3 + k] = in.readShort() / 1000F;
                    for (int k = 0; k < 3; k++) p.normal[v * 3 + k] = in.readByte() / 127F;
                    for (int k = 0; k < 2; k++) p.uv[v * 2 + k] = in.readShort() / 32767F;
                    for (int k = 0; k < 3; k++) p.color[v * 3 + k] = in.readByte();
                    float[] at = {p.at[v * 3] + p.x, p.at[v * 3 + 1] + p.y, p.at[v * 3 + 2] + p.z};
                    for (int k = 0; k < 3; k++) {
                        low[k] = Math.min(low[k], at[k]);
                        high[k] = Math.max(high[k], at[k]);
                    }
                }
                m.parts.put(key, p);
            }
            m.midX = (low[0] + high[0]) / 2;
            m.midY = (low[1] + high[1]) / 2;
            m.midZ = (low[2] + high[2]) / 2;
            m.size = Math.max(high[0] - low[0], Math.max(high[1] - low[1], high[2] - low[2]));
            return m;
        } catch (IOException e) {
            com.mojang.logging.LogUtils.getLogger().error("The shape {} is missing", name, e);
            return NOTHING;
        }
    }

    /** So many surfaces a frame may have. In a crowd people get their simple forms earlier, a little at a time so that nothing flickers. */
    private static final int MOST = 30000;
    private static final String[] FORMS = {"", "_far", "_tiny"};
    private static int drawn;
    private static float patience = 1;

    static void nextFrame() {
        if (drawn > MOST) patience = Math.max(0.15F, patience * 0.94F);
        else if (drawn < MOST * 0.6F) patience = Math.min(1, patience * 1.02F);
        drawn = 0;
    }

    /** 0: every detail, 1: from about 8 blocks, 2: from about 16, where a whole person is not much more than a few dots. */
    static int form(PoseStack.Pose pose, float units) {
        Matrix4f m = pose.pose();
        float size = Mth.sqrt(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02()) * units, far = (m.m30() * m.m30() + m.m31() * m.m31() + m.m32() * m.m32()) / (size * size);
        if (com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix().m33() != 0) return far > 56 ? 1 : 0; // on pages everything is close
        return far > 256 * Math.max(0.5F, patience) ? 2 : far > 56 * patience ? 1 : 0;
    }
    static RelicMesh get(String name, int form) { return get(name + FORMS[form]); }

    /** How large one block looks from here. Far things need no small details. */
    static boolean isFar(PoseStack.Pose pose, float units) {
        Matrix4f m = pose.pose();
        float size = Mth.sqrt(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02()) * units;
        return m.m30() * m.m30() + m.m31() * m.m31() + m.m32() * m.m32() > 56 * size * size;
    }

    /** Where the viewer is, seen from the shape. Null on pages, where everything is seen straight from the front. */
    private static float[] eye(Matrix4f m) {
        if (com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix().m33() != 0) return null;
        Matrix4f back = new Matrix4f(m).invert();
        return new float[] {back.m30(), back.m31(), back.m32()};
    }
    /** Nobody sees the back of a closed shape. */
    private static boolean isTurnedAway(Part p, int v, float[] eye) {
        float x = eye[0] - p.at[v * 3], y = eye[1] - p.at[v * 3 + 1], z = eye[2] - p.at[v * 3 + 2], near = -0.12F * Mth.sqrt(x * x + y * y + z * z);
        for (int i = v * 3; i < v * 3 + 12; i += 3) if (p.normal[i] * x + p.normal[i + 1] * y + p.normal[i + 2] * z > near) return false;
        return true;
    }

    /** walk: how far the wearer's steps swing what hangs down. */
    static void draw(Part part, PoseStack.Pose pose, VertexConsumer out, Look look, float time, float walk, int light, int overlay) {
        Matrix4f m = pose.pose();
        Matrix3f r = pose.normal();
        int gr = look.glow >> 16 & 255, gg = look.glow >> 8 & 255, gb = look.glow & 255;
        float[] eye = eye(m);
        boolean distant = eye != null && part.at.length > 0 && eye[0] * eye[0] + eye[1] * eye[1] + eye[2] * eye[2] > 384 * 384; // 24 blocks for a person
        float breath = 0.86F + 0.14F * Mth.sin(time * 0.09F);
        drawn += part.quads;
        for (int q = 0, v = 0; q < part.quads; q++) {
            int kind = part.material[q];
            if (distant && (kind == TRIM || kind == GEM)) {
                v += 4;
                continue;
            }
            if (kind != CLOTH && kind != RUNE && kind != SWAY) {
                if (eye != null && isTurnedAway(part, v, eye)) {
                    v += 4;
                    continue;
                }
            }
            boolean lit = kind == RUNE || kind == GEM ? look.light > 0 : false;
            float[] tint = look.tint[kind];
            for (int i = 0; i < 4; i++, v++) {
                float x = part.at[v * 3], y = part.at[v * 3 + 1], z = part.at[v * 3 + 2], a = part.normal[v * 3], b = part.normal[v * 3 + 1], c = part.normal[v * 3 + 2];
                if (kind == SWAY) {
                    float loose = Math.min(1, Math.abs(y - (y < 8 ? 3 : 8)) * 0.16F);
                    x += loose * 0.55F * Mth.sin(time * 0.07F + y * 0.35F);
                    z += loose * 0.4F * Mth.cos(time * 0.053F + y * 0.3F);
                } else if (walk > 0 && kind == CLOTH && y < -12) z += Math.signum(z) * (-12 - y) * walk * 0.55F;
                float px = m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), py = m.m01() * x + m.m11() * y + m.m21() * z + m.m31(), pz = m.m02() * x + m.m12() * y + m.m22() * z + m.m32();
                float nx = r.m00() * a + r.m10() * b + r.m20() * c, ny = r.m01() * a + r.m11() * b + r.m21() * c, nz = r.m02() * a + r.m12() * b + r.m22() * c;
                float n = Mth.invSqrt(nx * nx + ny * ny + nz * nz + 1e-9F);
                nx *= n;
                ny *= n;
                nz *= n;
                float cr = (part.color[v * 3] & 255) * tint[0], cg = (part.color[v * 3 + 1] & 255) * tint[1], cb = (part.color[v * 3 + 2] & 255) * tint[2];
                if (kind == METAL || kind == TRIM || kind == GEM) { // light runs over it when it moves
                    float d = Mth.invSqrt(px * px + py * py + pz * pz + 1e-6F), hx = 0.3F - px * d, hy = 0.85F - py * d, hz = 0.35F - pz * d;
                    float s = Math.max(0, (nx * hx + ny * hy + nz * hz) * Mth.invSqrt(hx * hx + hy * hy + hz * hz + 1e-6F));
                    s *= s;
                    s *= s;
                    s *= s;
                    float shine = 0.82F + look.shine * 0.3F * s, white = 150 * look.shine * s * s;
                    cr = cr * shine + white;
                    cg = cg * shine + white;
                    cb = cb * shine + white;
                }
                if (lit) {
                    float t = kind == RUNE ? look.light : look.light * 0.35F;
                    cr = Mth.lerp(t, cr, gr * breath + 30);
                    cg = Mth.lerp(t, cg, gg * breath + 30);
                    cb = Mth.lerp(t, cb, gb * breath + 30);
                }
                int color = 0xFF000000 | clamp(cr) << 16 | clamp(cg) << 8 | clamp(cb);
                if (lit) out.addVertex(px, py, pz, color, part.uv[v * 2], part.uv[v * 2 + 1], overlay, LightTexture.FULL_BRIGHT, 0, 1, 0);
                else out.addVertex(px, py, pz, color, part.uv[v * 2], part.uv[v * 2 + 1], overlay, light, nx, ny, nz);
            }
        }
    }

    /** A skin of light around it, brightest at the edges. */
    static void aura(Part part, PoseStack.Pose pose, VertexConsumer out, int color, float strength, float wide, float time, float walk) {
        Matrix4f m = pose.pose();
        Matrix3f r = pose.normal();
        float[] eye = eye(m);
        int cr = color >> 16 & 255, cg = color >> 8 & 255, cb = color & 255;
        drawn += part.quads / 2;
        for (int q = 0, v = 0; q < part.quads; q++) {
            int kind = part.material[q];
            if (kind != METAL && kind != CLOTH || kind == METAL && eye != null && isTurnedAway(part, v, eye)) {
                v += 4;
                continue;
            }
            for (int i = 0; i < 4; i++, v++) {
                float a = part.normal[v * 3], b = part.normal[v * 3 + 1], c = part.normal[v * 3 + 2], x = part.at[v * 3] + a * wide, y = part.at[v * 3 + 1] + b * wide, z = part.at[v * 3 + 2] + c * wide;
                if (walk > 0 && kind == CLOTH && y < -12) z += Math.signum(z) * (-12 - y) * walk * 0.55F;
                float px = m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), py = m.m01() * x + m.m11() * y + m.m21() * z + m.m31(), pz = m.m02() * x + m.m12() * y + m.m22() * z + m.m32();
                float nx = r.m00() * a + r.m10() * b + r.m20() * c, ny = r.m01() * a + r.m11() * b + r.m21() * c, nz = r.m02() * a + r.m12() * b + r.m22() * c;
                float facing = Math.abs(nx * px + ny * py + nz * pz) * Mth.invSqrt((px * px + py * py + pz * pz + 1e-6F) * (nx * nx + ny * ny + nz * nz + 1e-6F));
                float s = strength * (0.1F + 0.9F * (1 - facing) * (1 - facing));
                int lit = 0xFF000000 | clamp(cr * s) << 16 | clamp(cg * s) << 8 | clamp(cb * s);
                out.addVertex(px, py, pz, lit, (x + z) * 0.09F + time * 0.0016F, y * 0.055F - time * 0.0085F, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, 0, 1, 0);
            }
        }
    }

    private static int clamp(float v) { return v < 0 ? 0 : v > 255 ? 255 : (int) v; }
}
