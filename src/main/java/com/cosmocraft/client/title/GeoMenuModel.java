package com.cosmocraft.client.title;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * A GeckoLib 4 model (Bedrock geo + animation json) drawn without an entity or a level, for the title screen (Hades,
 * Lancamento 1). The conversion follows GeckoLib's: x mirrored, rotations (-x, -y, z) in the order Z, Y, X around the
 * pivot, so the same files work with GeckoLib if Hades is ever used in the world. Only what the menu needs: bones,
 * cubes with per-face UV, linear keyframes of position, rotation and scale, looping.
 */
public final class GeoMenuModel {
    private static final class Channel {
        float[] times;
        float[][] values;

        void eval(float t, Vector3f out) {
            int n = times.length;
            if (n == 0) {
                return;
            }
            if (t <= times[0] || n == 1) {
                out.set(values[0][0], values[0][1], values[0][2]);
                return;
            }
            for (int i = 1; i < n; i++) {
                if (t <= times[i]) {
                    float f = (t - times[i - 1]) / Math.max(1.0E-5f, times[i] - times[i - 1]);
                    float[] a = values[i - 1], b = values[i];
                    out.set(a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f);
                    return;
                }
            }
            float[] l = values[n - 1];
            out.set(l[0], l[1], l[2]);
        }
    }

    private static final class Bone {
        String name;
        int parent = -1;
        final Vector3f pivot = new Vector3f(), rot = new Vector3f();
        /** quads in model space (blocks): per quad 4 x (x, y, z, u, v) then the normal */
        final List<float[]> quads = new ArrayList<>();
        Channel position, rotation, scale;
        final Matrix4f matrix = new Matrix4f();
        final Matrix3f normal = new Matrix3f();
    }

    private final List<Bone> bones = new ArrayList<>();
    private final Map<String, Integer> index = new HashMap<>();
    private float length = 1;

    private GeoMenuModel() {}

    /** Loads the model and its first animation; null (logged) when a file is missing or broken. */
    public static GeoMenuModel load(ResourceLocation geo, ResourceLocation animation) {
        try {
            GeoMenuModel m = new GeoMenuModel();
            var rm = Minecraft.getInstance().getResourceManager();
            try (Reader r = rm.openAsReader(geo)) {
                m.readGeo(JsonParser.parseReader(r).getAsJsonObject());
            }
            if (animation != null) {
                try (Reader r = rm.openAsReader(animation)) {
                    m.readAnimation(JsonParser.parseReader(r).getAsJsonObject());
                }
            }
            return m;
        } catch (Exception e) {
            com.cosmocraft.Cosmocraft.LOGGER.error("Could not load the menu model {}", geo, e);
            return null;
        }
    }

    private static float[] vec(JsonElement e) {
        JsonArray a = e.getAsJsonArray();
        return new float[] {a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    private void readGeo(JsonObject root) {
        JsonObject geo = root.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        JsonObject desc = geo.getAsJsonObject("description");
        float tw = desc.get("texture_width").getAsFloat(), th = desc.get("texture_height").getAsFloat();
        JsonArray bonesJson = geo.getAsJsonArray("bones");
        for (JsonElement be : bonesJson) {
            JsonObject bj = be.getAsJsonObject();
            Bone b = new Bone();
            b.name = bj.get("name").getAsString();
            float[] p = bj.has("pivot") ? vec(bj.get("pivot")) : new float[3];
            b.pivot.set(-p[0] / 16f, p[1] / 16f, p[2] / 16f);
            if (bj.has("rotation")) {
                float[] r = vec(bj.get("rotation"));
                b.rot.set((float) Math.toRadians(-r[0]), (float) Math.toRadians(-r[1]), (float) Math.toRadians(r[2]));
            }
            index.put(b.name, bones.size());
            bones.add(b);
        }
        for (int i = 0; i < bonesJson.size(); i++) {
            JsonObject bj = bonesJson.get(i).getAsJsonObject();
            Bone b = bones.get(i);
            if (bj.has("parent")) {
                b.parent = index.getOrDefault(bj.get("parent").getAsString(), -1);
            }
            if (bj.has("cubes")) {
                for (JsonElement ce : bj.getAsJsonArray("cubes")) {
                    addCube(b, ce.getAsJsonObject(), tw, th);
                }
            }
        }
    }

    private static final String[] FACES = {"north", "east", "south", "west", "up", "down"};

    private void addCube(Bone b, JsonObject cj, float tw, float th) {
        float[] o = vec(cj.get("origin")), s = vec(cj.get("size"));
        float inf = cj.has("inflate") ? cj.get("inflate").getAsFloat() : 0;
        float x0 = (-(o[0] + s[0]) - inf) / 16f, x1 = (-o[0] + inf) / 16f;
        float y0 = (o[1] - inf) / 16f, y1 = (o[1] + s[1] + inf) / 16f;
        float z0 = (o[2] - inf) / 16f, z1 = (o[2] + s[2] + inf) / 16f;
        Matrix4f m = new Matrix4f();
        if (cj.has("rotation")) {
            float[] p = cj.has("pivot") ? vec(cj.get("pivot")) : new float[3];
            float[] r = vec(cj.get("rotation"));
            Vector3f pv = new Vector3f(-p[0] / 16f, p[1] / 16f, p[2] / 16f);
            m.translate(pv).rotateZ((float) Math.toRadians(r[2])).rotateY((float) Math.toRadians(-r[1])).rotateX((float) Math.toRadians(-r[0]))
                    .translate(-pv.x, -pv.y, -pv.z);
        }
        float[][][] corners = {
                {{x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}, {x1, y0, z0}},
                {{x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}, {x1, y0, z1}},
                {{x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {x0, y0, z1}},
                {{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {x0, y0, z0}},
                {{x1, y1, z1}, {x0, y1, z1}, {x0, y1, z0}, {x1, y1, z0}},
                {{x1, y0, z0}, {x0, y0, z0}, {x0, y0, z1}, {x1, y0, z1}}};
        JsonObject uv = cj.getAsJsonObject("uv");
        for (int f = 0; f < 6; f++) {
            if (uv == null || !uv.has(FACES[f])) {
                continue;
            }
            JsonObject fj = uv.getAsJsonObject(FACES[f]);
            JsonArray at = fj.getAsJsonArray("uv"), sz = fj.getAsJsonArray("uv_size");
            float u0 = at.get(0).getAsFloat() / tw, v0 = at.get(1).getAsFloat() / th;
            float u1 = u0 + sz.get(0).getAsFloat() / tw, v1 = v0 + sz.get(1).getAsFloat() / th;
            float[][] uvs = {{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}};
            float[] q = new float[23];
            Vector3f[] w = new Vector3f[4];
            for (int i = 0; i < 4; i++) {
                w[i] = m.transformPosition(new Vector3f(corners[f][i][0], corners[f][i][1], corners[f][i][2]));
                q[i * 5] = w[i].x;
                q[i * 5 + 1] = w[i].y;
                q[i * 5 + 2] = w[i].z;
                q[i * 5 + 3] = uvs[i][0];
                q[i * 5 + 4] = uvs[i][1];
            }
            Vector3f n = new Vector3f(w[3]).sub(w[0]).cross(new Vector3f(w[1]).sub(w[0]));
            if (n.lengthSquared() > 1.0E-12f) {
                n.normalize();
            } else {
                n.set(0, 1, 0);
            }
            q[20] = n.x;
            q[21] = n.y;
            q[22] = n.z;
            b.quads.add(q);
        }
    }

    private void readAnimation(JsonObject root) {
        JsonObject anims = root.getAsJsonObject("animations");
        if (anims == null || anims.isEmpty()) {
            return;
        }
        JsonObject anim = anims.entrySet().iterator().next().getValue().getAsJsonObject();
        length = anim.has("animation_length") ? anim.get("animation_length").getAsFloat() : 1;
        JsonObject bj = anim.getAsJsonObject("bones");
        if (bj == null) {
            return;
        }
        for (var e : bj.entrySet()) {
            Integer i = index.get(e.getKey());
            if (i == null) {
                continue;
            }
            Bone b = bones.get(i);
            JsonObject ch = e.getValue().getAsJsonObject();
            b.rotation = channel(ch.get("rotation"), 0);
            b.position = channel(ch.get("position"), 1);
            b.scale = channel(ch.get("scale"), 2);
        }
    }

    /** kind 0 rotation (degrees to radians, x and y mirrored), 1 position (pixels to blocks, x mirrored), 2 scale */
    private static Channel channel(JsonElement e, int kind) {
        if (e == null || !e.isJsonObject()) {
            return null;
        }
        List<Map.Entry<String, JsonElement>> keys = new ArrayList<>(e.getAsJsonObject().entrySet());
        keys.sort((a, b) -> Float.compare(Float.parseFloat(a.getKey()), Float.parseFloat(b.getKey())));
        Channel c = new Channel();
        c.times = new float[keys.size()];
        c.values = new float[keys.size()][];
        for (int i = 0; i < keys.size(); i++) {
            c.times[i] = Float.parseFloat(keys.get(i).getKey());
            JsonElement v = keys.get(i).getValue();
            if (v.isJsonObject()) {
                JsonObject vo = v.getAsJsonObject();
                v = vo.has("vector") ? vo.get("vector") : vo.has("post") ? vo.get("post") : vo.get("pre");
            }
            float[] f = vec(v);
            c.values[i] = switch (kind) {
                case 0 -> new float[] {(float) Math.toRadians(-f[0]), (float) Math.toRadians(-f[1]), (float) Math.toRadians(f[2])};
                case 1 -> new float[] {-f[0] / 16f, f[1] / 16f, f[2] / 16f};
                default -> f;
            };
        }
        return c;
    }

    public float length() {
        return length;
    }

    /** Poses every bone at this time of the loop (seconds); animate=false keeps the presentation pose of the geo. */
    public void pose(float seconds, boolean animate) {
        float t = animate ? seconds % length : 0;
        Vector3f r = new Vector3f(), p = new Vector3f(), s = new Vector3f();
        for (Bone b : bones) {
            r.set(b.rot);
            p.zero();
            s.set(1);
            if (animate) {
                Vector3f tmp = new Vector3f();
                if (b.rotation != null) {
                    b.rotation.eval(t, tmp);
                    r.add(tmp);
                }
                if (b.position != null) {
                    b.position.eval(t, p);
                }
                if (b.scale != null) {
                    b.scale.eval(t, s);
                }
            }
            Matrix4f m = b.parent >= 0 ? new Matrix4f(bones.get(b.parent).matrix) : new Matrix4f();
            m.translate(p).translate(b.pivot).rotateZ(r.z).rotateY(r.y).rotateX(r.x).scale(s).translate(-b.pivot.x, -b.pivot.y, -b.pivot.z);
            b.matrix.set(m);
            b.normal.set(m).invert().transpose();
        }
    }

    /** Draws the posed model (call {@link #pose} first). */
    public void draw(PoseStack ps, VertexConsumer vc, int color, int light) {
        Matrix4f base = ps.last().pose();
        Matrix3f baseN = ps.last().normal();
        Matrix4f m = new Matrix4f();
        Matrix3f n = new Matrix3f();
        Vector4f v = new Vector4f();
        Vector3f nv = new Vector3f();
        for (Bone b : bones) {
            base.mul(b.matrix, m);
            baseN.mul(b.normal, n);
            for (float[] q : b.quads) {
                n.transform(q[20], q[21], q[22], nv).normalize();
                for (int i = 0; i < 4; i++) {
                    m.transform(q[i * 5], q[i * 5 + 1], q[i * 5 + 2], 1, v);
                    vc.addVertex(v.x, v.y, v.z, color, q[i * 5 + 3], q[i * 5 + 4], OverlayTexture.NO_OVERLAY, light, nv.x, nv.y, nv.z);
                }
            }
        }
    }

    /** A point given in Bedrock pixels of the model, carried by a bone in its current pose, in model space (blocks). */
    public Vector3f point(String bone, float x, float y, float z) {
        Integer i = index.get(bone);
        Vector3f out = new Vector3f(-x / 16f, y / 16f, z / 16f);
        return i == null ? out : bones.get(i).matrix.transformPosition(out);
    }
}
