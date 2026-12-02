package com.cosmocraft.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Draws a model a little bigger than it is, each face pushed out along its own normal, with its light stronger where
 * the face turns away from the eye (the rim) and weak where it faces the eye: re-rendering a model through this
 * several times gives the glowing outline of the Cosmo hugging the silhouette, as in the anime. Positions arrive
 * relative to the camera (GeckoLib transforms them before adding), so the eye is at the origin.
 */
public final class HaloConsumer implements VertexConsumer {
    private final VertexConsumer delegate;
    private final float push;
    private final float rimPower;

    /** push: how far out (blocks); rimPower: how much the light gathers on the edges (0 = even). */
    public HaloConsumer(VertexConsumer delegate, float push, float rimPower) {
        this.delegate = delegate;
        this.push = push;
        this.rimPower = rimPower;
    }

    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
        float px = x + nx * push, py = y + ny * push, pz = z + nz * push;
        float len = (float) Math.sqrt(px * px + py * py + pz * pz);
        float facing = len < 1.0E-4f ? 1 : Math.abs(-(px * nx + py * ny + pz * nz) / len);
        float rim = rimPower <= 0 ? 1 : (float) Math.pow(1 - facing, rimPower) * 0.85f + 0.15f;
        int a = (color >>> 24) & 0xFF;
        int r = (int) (((color >> 16) & 0xFF) * rim), g = (int) (((color >> 8) & 0xFF) * rim), b = (int) ((color & 0xFF) * rim);
        delegate.addVertex(px, py, pz, (a << 24) | (r << 16) | (g << 8) | b, u, v, overlay, light, nx, ny, nz);
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        return delegate.addVertex(x, y, z);
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        return delegate.setColor(r, g, b, a);
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        return delegate.setUv(u, v);
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return delegate.setUv1(u, v);
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        return delegate.setUv2(u, v);
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        return delegate.setNormal(x, y, z);
    }
}
