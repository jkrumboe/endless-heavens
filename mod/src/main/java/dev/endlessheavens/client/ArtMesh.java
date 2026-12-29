package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.endlessheavens.EndlessHeavens;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The shapes of techniques, made of blocks. They come from tools/arts.py and reach about one block from the middle in every direction. */
final class ArtMesh {
    private static final Map<String, ArtMesh> LOADED = new HashMap<>();
    /** The same as in tools/arts.py. The first one is replaced by the light of the technique. */
    private static final int[] PALETTE = {0x7FDCF0, 0xFFCD60, 0x2C223E, 0xFFFFFF, 0xE2363C, 0x8E7E70, 0x74BE5C, 0xFF862C, 0xB0E2FA, 0xF0E6CE, 0x5496EC, 0xFF5C1E, 0x7A5434};

    private final int quads;
    private final float[] at, normal;
    private final byte[] kind, tone, wide, high;

    private ArtMesh(int quads) {
        this.quads = quads;
        at = new float[quads * 12];
        normal = new float[quads * 3];
        kind = new byte[quads];
        tone = new byte[quads];
        wide = new byte[quads];
        high = new byte[quads];
    }

    static void forget() { LOADED.clear(); }
    static ArtMesh get(String name) { return LOADED.computeIfAbsent(name, ArtMesh::load); }

    private static ArtMesh load(String name) {
        try (var in = new DataInputStream(new BufferedInputStream(Minecraft.getInstance().getResourceManager().open(EndlessHeavens.id("arts/" + name + ".art"))))) {
            ArtMesh m = new ArtMesh(in.readInt());
            for (int q = 0; q < m.quads; q++) {
                for (int k = 0; k < 3; k++) m.normal[q * 3 + k] = in.readByte() / 127F;
                m.kind[q] = in.readByte();
                m.tone[q] = in.readByte();
                m.wide[q] = in.readByte();
                m.high[q] = in.readByte();
                for (int k = 0; k < 12; k++) m.at[q * 12 + k] = in.readShort() / 4000F;
            }
            return m;
        } catch (IOException e) {
            com.mojang.logging.LogUtils.getLogger().error("The shape {} is missing", name, e);
            return new ArtMesh(0);
        }
    }

    /**
     * It shines by itself, but its sides are not equally bright, so that one can see its form.
     * u, v: where the picture that covers every block begins, and how large it is. entity: for renderers of entities, otherwise for particles.
     */
    void draw(VertexConsumer out, Matrix4f m, int light, float alpha, float u, float v, float du, float dv, boolean entity) {
        Vector3f p = new Vector3f(), n = new Vector3f();
        int a = Mth.clamp((int) (alpha * 255), 0, 255) << 24;
        for (int q = 0; q < quads; q++) {
            m.transformDirection(normal[q * 3], normal[q * 3 + 1], normal[q * 3 + 2], n).normalize();
            float shade = 0.8F + 0.2F * n.y + 0.06F * n.x - 0.05F * Math.abs(n.z);
            int c = kind[q] == 0 ? light : PALETTE[kind[q]], t = tone[q] & 255, color = a;
            for (int shift = 0; shift < 24; shift += 8) {
                float x = c >> shift & 255;
                x = t <= 128 ? x * t / 128 : x + (255 - x) * (t - 128) / 127;
                color |= Mth.clamp((int) (x * shade), 0, 255) << shift;
            }
            float uu = u + du * wide[q] / 16F, vv = v + dv * high[q] / 16F;
            for (int i = 0; i < 4; i++) {
                int k = q * 12 + i * 3;
                m.transformPosition(at[k], at[k + 1], at[k + 2], p);
                float tu = i == 0 || i == 3 ? u : uu, tv = i < 2 ? vv : v;
                if (entity) out.addVertex(p.x, p.y, p.z, color, tu, tv, OverlayTexture.NO_OVERLAY, 0xF000F0, 0, 1, 0);
                else out.addVertex(p.x, p.y, p.z).setUv(tu, tv).setColor(color).setLight(0xF000F0);
            }
        }
    }
}
