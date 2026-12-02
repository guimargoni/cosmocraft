package com.cosmocraft.client.fx3d;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * A small 3D model made of quads with baked flat shading (lit from above), Minecraft style.
 * Built once with {@link Builder} and drawn many times with any transform, tint and alpha.
 */
public final class Mesh {
    /** 12 floats per quad (4 vertices xyz) */
    private final float[] positions;
    /** packed RGB per quad (already shaded) */
    private final int[] colors;

    private Mesh(float[] positions, int[] colors) {
        this.positions = positions;
        this.colors = colors;
    }

    public int quads() {
        return colors.length;
    }

    /**
     * @param tint multiplied with the mesh colors (0xFFFFFF keeps them)
     */
    public void draw(VertexConsumer vc, Matrix4f m, int tint, float alpha) {
        int a = (int) (255 * Math.max(0, Math.min(1, alpha)));
        if (a <= 2) {
            return;
        }
        float tr = ((tint >> 16) & 0xFF) / 255f, tg = ((tint >> 8) & 0xFF) / 255f, tb = (tint & 0xFF) / 255f;
        Vector3f v = new Vector3f();
        for (int q = 0; q < colors.length; q++) {
            int c = colors[q];
            int r = (int) (((c >> 16) & 0xFF) * tr), g = (int) (((c >> 8) & 0xFF) * tg), b = (int) ((c & 0xFF) * tb);
            for (int k = 0; k < 4; k++) {
                int i = q * 12 + k * 3;
                m.transformPosition(positions[i], positions[i + 1], positions[i + 2], v);
                vc.addVertex(v.x, v.y, v.z).setColor(r, g, b, a);
            }
        }
    }

    /**
     * Drawn as polished metal: every face reflects a bright sky on top, a dark horizon line a little under the middle
     * and the warm ground below, by the height of each vertex in the mesh (y0 bottom .. y1 top), so flat faces read as
     * mirror-like gold or steel instead of matte paint.
     */
    public void drawMetal(VertexConsumer vc, Matrix4f m, float y0, float y1) {
        Vector3f v = new Vector3f();
        float span = Math.max(1.0E-4f, y1 - y0);
        int n = 6; // each face cut in a grid, so the horizon line shows on the big faces too
        float[] p = new float[3];
        for (int q = 0; q < colors.length; q++) {
            int c = colors[q];
            int base = q * 12;
            for (int iu = 0; iu < n; iu++) {
                for (int iv = 0; iv < n; iv++) {
                    float[][] uv = {{iu, iv}, {iu + 1, iv}, {iu + 1, iv + 1}, {iu, iv + 1}};
                    for (float[] corner : uv) {
                        float u = corner[0] / n, w = corner[1] / n;
                        // bilinear point between the 4 corners (0, 1, 2, 3 in order around the quad)
                        for (int d = 0; d < 3; d++) {
                            float c0 = positions[base + d], c1 = positions[base + 3 + d], c2 = positions[base + 6 + d], c3 = positions[base + 9 + d];
                            p[d] = (1 - u) * (1 - w) * c0 + u * (1 - w) * c1 + u * w * c2 + (1 - u) * w * c3;
                        }
                        float h = Math.max(0, Math.min(1, (p[1] - y0) / span));
                        float f = metal(h);
                        int r = Math.min(255, (int) (((c >> 16) & 0xFF) * f)), g = Math.min(255, (int) (((c >> 8) & 0xFF) * f)),
                                bl = Math.min(255, (int) ((c & 0xFF) * f));
                        m.transformPosition(p[0], p[1], p[2], v);
                        vc.addVertex(v.x, v.y, v.z).setColor(r, g, bl, 255);
                    }
                }
            }
        }
    }

    /** Brightness of polished metal at a height (0 bottom .. 1 top): sky, horizon line, warm ground, shadow. */
    private static float metal(float h) {
        if (h > 0.62f) {
            return 1.05f + 0.45f * (h - 0.62f) / 0.38f; // the sky, brighter to the top
        }
        if (h > 0.48f) {
            return 0.5f + 0.55f * (h - 0.48f) / 0.14f; // falling into the dark horizon
        }
        if (h > 0.4f) {
            return 0.5f + 0.42f * (0.48f - h) / 0.08f; // the horizon line
        }
        return 0.62f + 0.3f * h / 0.4f; // the ground, darker to the bottom
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Builds meshes from boxes, quads and simple solids, with a transform stack. */
    public static final class Builder {
        private static final Vector3f LIGHT = new Vector3f(0.35f, 1f, 0.55f).normalize();
        private final List<float[]> quads = new ArrayList<>();
        private final List<Integer> colors = new ArrayList<>();
        private final List<Matrix4f> stack = new ArrayList<>(List.of(new Matrix4f()));

        private Matrix4f top() {
            return stack.get(stack.size() - 1);
        }

        public Builder push() {
            stack.add(new Matrix4f(top()));
            return this;
        }

        public Builder pop() {
            stack.remove(stack.size() - 1);
            return this;
        }

        public Builder translate(float x, float y, float z) {
            top().translate(x, y, z);
            return this;
        }

        public Builder rotateX(float degrees) {
            top().rotateX((float) Math.toRadians(degrees));
            return this;
        }

        public Builder rotateY(float degrees) {
            top().rotateY((float) Math.toRadians(degrees));
            return this;
        }

        public Builder rotateZ(float degrees) {
            top().rotateZ((float) Math.toRadians(degrees));
            return this;
        }

        public Builder scale(float s) {
            top().scale(s);
            return this;
        }

        /** Quad with points in counter-clockwise order; shading from its normal. */
        public Builder quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, int color) {
            Matrix4f m = top();
            Vector3f ta = m.transformPosition(new Vector3f(a)), tb = m.transformPosition(new Vector3f(b));
            Vector3f tc = m.transformPosition(new Vector3f(c)), td = m.transformPosition(new Vector3f(d));
            Vector3f normal = new Vector3f(tb).sub(ta).cross(new Vector3f(td).sub(ta));
            float len = normal.length();
            float light = 0.85f;
            if (len > 1.0E-6f) {
                normal.div(len);
                light = 0.55f + 0.45f * Math.abs(normal.dot(LIGHT));
            }
            int r = Math.min(255, (int) (((color >> 16) & 0xFF) * light));
            int g = Math.min(255, (int) (((color >> 8) & 0xFF) * light));
            int bl = Math.min(255, (int) ((color & 0xFF) * light));
            quads.add(new float[] {ta.x, ta.y, ta.z, tb.x, tb.y, tb.z, tc.x, tc.y, tc.z, td.x, td.y, td.z});
            colors.add((r << 16) | (g << 8) | bl);
            return this;
        }

        public Builder box(float x0, float y0, float z0, float x1, float y1, float z1, int color) {
            Vector3f[] p = {
                    new Vector3f(x0, y0, z0), new Vector3f(x1, y0, z0), new Vector3f(x1, y1, z0), new Vector3f(x0, y1, z0),
                    new Vector3f(x0, y0, z1), new Vector3f(x1, y0, z1), new Vector3f(x1, y1, z1), new Vector3f(x0, y1, z1)};
            quad(p[0], p[3], p[2], p[1], color); // north
            quad(p[4], p[5], p[6], p[7], color); // south
            quad(p[0], p[4], p[7], p[3], color); // west
            quad(p[1], p[2], p[6], p[5], color); // east
            quad(p[3], p[7], p[6], p[2], color); // up
            quad(p[0], p[1], p[5], p[4], color); // down
            return this;
        }

        /** Box centered on (cx, cy, cz) with half sizes. */
        public Builder cube(float cx, float cy, float cz, float hx, float hy, float hz, int color) {
            return box(cx - hx, cy - hy, cz - hz, cx + hx, cy + hy, cz + hz, color);
        }

        /** Prism along +Y with a pointed tip on top (and optionally at the bottom): a crystal. */
        public Builder crystal(int sides, float radius, float height, float tip, boolean bottomTip, int color) {
            for (int i = 0; i < sides; i++) {
                double a0 = i * Math.PI * 2 / sides, a1 = (i + 1) * Math.PI * 2 / sides;
                Vector3f b0 = new Vector3f((float) Math.cos(a0) * radius, 0, (float) Math.sin(a0) * radius);
                Vector3f b1 = new Vector3f((float) Math.cos(a1) * radius, 0, (float) Math.sin(a1) * radius);
                Vector3f t0 = new Vector3f(b0).add(0, height, 0), t1 = new Vector3f(b1).add(0, height, 0);
                quad(b0, t0, t1, b1, color);
                Vector3f apex = new Vector3f(0, height + tip, 0);
                quad(t0, apex, apex, t1, lighten(color, 0.15f));
                Vector3f low = new Vector3f(0, bottomTip ? -tip : 0, 0);
                quad(b1, low, low, b0, color);
            }
            return this;
        }

        /** Cone along +Y (horns, spikes, beaks). */
        public Builder cone(int sides, float radius, float height, int color) {
            for (int i = 0; i < sides; i++) {
                double a0 = i * Math.PI * 2 / sides, a1 = (i + 1) * Math.PI * 2 / sides;
                Vector3f b0 = new Vector3f((float) Math.cos(a0) * radius, 0, (float) Math.sin(a0) * radius);
                Vector3f b1 = new Vector3f((float) Math.cos(a1) * radius, 0, (float) Math.sin(a1) * radius);
                Vector3f apex = new Vector3f(0, height, 0);
                quad(b0, apex, apex, b1, color);
                quad(b1, new Vector3f(), new Vector3f(), b0, color);
            }
            return this;
        }

        /** Faceted sphere (subdivided cube projected on a sphere). */
        public Builder sphere(float radius, int div, int color) {
            for (int face = 0; face < 6; face++) {
                for (int i = 0; i < div; i++) {
                    for (int j = 0; j < div; j++) {
                        Vector3f a = spherePoint(face, i, j, div, radius), b = spherePoint(face, i + 1, j, div, radius);
                        Vector3f c = spherePoint(face, i + 1, j + 1, div, radius), d = spherePoint(face, i, j + 1, div, radius);
                        quad(a, b, c, d, color);
                    }
                }
            }
            return this;
        }

        private static Vector3f spherePoint(int face, int i, int j, int div, float r) {
            float u = i / (float) div * 2 - 1, v = j / (float) div * 2 - 1;
            Vector3f p = switch (face) {
                case 0 -> new Vector3f(1, u, v);
                case 1 -> new Vector3f(-1, v, u);
                case 2 -> new Vector3f(u, 1, v);
                case 3 -> new Vector3f(v, -1, u);
                case 4 -> new Vector3f(u, v, 1);
                default -> new Vector3f(v, u, -1);
            };
            return p.normalize().mul(r);
        }

        /** Five-pointed star in the XY plane, extruded along Z. */
        public Builder star(float outer, float inner, float thickness, int color) {
            int points = 5;
            float hz = thickness / 2;
            for (int i = 0; i < points * 2; i++) {
                double a0 = Math.PI / 2 + i * Math.PI / points, a1 = Math.PI / 2 + (i + 1) * Math.PI / points;
                float r0 = i % 2 == 0 ? outer : inner, r1 = i % 2 == 0 ? inner : outer;
                Vector3f p0 = new Vector3f((float) Math.cos(a0) * r0, (float) Math.sin(a0) * r0, 0);
                Vector3f p1 = new Vector3f((float) Math.cos(a1) * r1, (float) Math.sin(a1) * r1, 0);
                Vector3f front = new Vector3f(0, 0, hz), back = new Vector3f(0, 0, -hz);
                quad(new Vector3f(p0).add(0, 0, hz), new Vector3f(p1).add(0, 0, hz), front, front, color);
                quad(new Vector3f(p1).add(0, 0, -hz), new Vector3f(p0).add(0, 0, -hz), back, back, color);
                quad(new Vector3f(p0).add(0, 0, -hz), new Vector3f(p1).add(0, 0, -hz), new Vector3f(p1).add(0, 0, hz), new Vector3f(p0).add(0, 0, hz), color);
            }
            return this;
        }

        /** Ring of boxes in the XY plane (chain link when stretched, portal ring when big). */
        public Builder ring(float rx, float ry, float thickness, int segments, int color) {
            for (int i = 0; i < segments; i++) {
                double a0 = i * Math.PI * 2 / segments, a1 = (i + 1) * Math.PI * 2 / segments;
                float x0 = (float) Math.cos(a0) * rx, y0 = (float) Math.sin(a0) * ry;
                float x1 = (float) Math.cos(a1) * rx, y1 = (float) Math.sin(a1) * ry;
                float t = thickness / 2;
                // outer and inner points of a segment, extruded in Z
                Vector3f dir = new Vector3f(x1 - x0, y1 - y0, 0).normalize();
                Vector3f nrm = new Vector3f(dir.y, -dir.x, 0).mul(t);
                Vector3f o0 = new Vector3f(x0, y0, 0).add(nrm), o1 = new Vector3f(x1, y1, 0).add(nrm);
                Vector3f i0 = new Vector3f(x0, y0, 0).sub(nrm), i1 = new Vector3f(x1, y1, 0).sub(nrm);
                quad(new Vector3f(o0).add(0, 0, t), new Vector3f(o1).add(0, 0, t), new Vector3f(i1).add(0, 0, t), new Vector3f(i0).add(0, 0, t), color);
                quad(new Vector3f(i0).add(0, 0, -t), new Vector3f(i1).add(0, 0, -t), new Vector3f(o1).add(0, 0, -t), new Vector3f(o0).add(0, 0, -t), color);
                quad(new Vector3f(o0).add(0, 0, -t), new Vector3f(o1).add(0, 0, -t), new Vector3f(o1).add(0, 0, t), new Vector3f(o0).add(0, 0, t), color);
                quad(new Vector3f(i0).add(0, 0, t), new Vector3f(i1).add(0, 0, t), new Vector3f(i1).add(0, 0, -t), new Vector3f(i0).add(0, 0, -t), color);
            }
            return this;
        }

        public Mesh build() {
            float[] pos = new float[quads.size() * 12];
            int[] col = new int[quads.size()];
            for (int i = 0; i < quads.size(); i++) {
                System.arraycopy(quads.get(i), 0, pos, i * 12, 12);
                col[i] = colors.get(i);
            }
            return new Mesh(pos, col);
        }
    }

    public static int lighten(int color, float amount) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        r = (int) (r + (255 - r) * amount);
        g = (int) (g + (255 - g) * amount);
        b = (int) (b + (255 - b) * amount);
        return (r << 16) | (g << 8) | b;
    }
}
