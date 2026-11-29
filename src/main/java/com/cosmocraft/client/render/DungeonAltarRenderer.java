package com.cosmocraft.client.render;

import org.joml.Matrix4f;

import com.cosmocraft.client.fx3d.FxRenderTypes;
import com.cosmocraft.client.fx3d.Mesh;
import com.cosmocraft.client.fx3d.Meshes;
import com.cosmocraft.entity.DungeonAltarEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The dungeon altar: a blocky black stone pedestal with gold trim, a floating purple crystal (the island's seal)
 * spinning above it and two rings of light around it. The exit altar inside the island glows gold.
 */
public class DungeonAltarRenderer extends EntityRenderer<DungeonAltarEntity> {
    private static final Mesh PEDESTAL = Mesh.builder()
            .box(-0.7f, 0f, -0.7f, 0.7f, 0.25f, 0.7f, 0x2A2433)
            .box(-0.75f, 0.25f, -0.75f, 0.75f, 0.32f, 0.75f, 0xC9A23A)
            .box(-0.45f, 0.32f, -0.45f, 0.45f, 0.95f, 0.45f, 0x342C40)
            .box(-0.6f, 0.95f, -0.6f, 0.6f, 1.08f, 0.6f, 0xC9A23A)
            .box(-0.55f, 1.08f, -0.55f, 0.55f, 1.16f, 0.55f, 0x1E1A26)
            // corner horns
            .box(-0.7f, 0.32f, -0.7f, -0.55f, 1.25f, -0.55f, 0x1E1A26)
            .box(0.55f, 0.32f, -0.7f, 0.7f, 1.25f, -0.55f, 0x1E1A26)
            .box(-0.7f, 0.32f, 0.55f, -0.55f, 1.25f, 0.7f, 0x1E1A26)
            .box(0.55f, 0.32f, 0.55f, 0.7f, 1.25f, 0.7f, 0x1E1A26)
            .build();
    private static final Mesh SEAL = Mesh.builder().crystal(6, 0.22f, 0.55f, 0.3f, true, 0xFFFFFF).build();

    public DungeonAltarRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.8f;
    }

    @Override
    public void render(DungeonAltarEntity altar, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = altar.tickCount + partial;
        int color = altar.isExit() ? 0xFFD54A : 0xA24CFF;
        Matrix4f base = pose.last().pose();
        PEDESTAL.draw(buffers.getBuffer(FxRenderTypes.OPAQUE), new Matrix4f(base), 0xFFFFFF, 1f);
        float bob = Mth.sin(time * 0.08f) * 0.08f;
        Matrix4f crystal = new Matrix4f(base).translate(0, 1.75f + bob, 0).rotateY(time * 0.05f);
        SEAL.draw(buffers.getBuffer(FxRenderTypes.SOLID), crystal, color, 0.9f);
        SEAL.draw(buffers.getBuffer(FxRenderTypes.GLOW), new Matrix4f(crystal).scale(1.35f), color, 0.35f + 0.15f * Mth.sin(time * 0.2f));
        for (int i = 0; i < 2; i++) {
            Matrix4f ring = new Matrix4f(base).translate(0, 1.75f + bob, 0)
                    .rotateY(time * (i == 0 ? 0.04f : -0.03f)).rotateX((float) Math.PI / 2 + (i == 0 ? 0.5f : -0.5f)).scale(0.75f + i * 0.15f);
            Meshes.PORTAL_RING.draw(buffers.getBuffer(FxRenderTypes.GLOW), ring, color, 0.55f);
        }
        // small motes orbiting the seal
        for (int i = 0; i < 5; i++) {
            float a = time * 0.06f + i * Mth.TWO_PI / 5;
            Matrix4f mote = new Matrix4f(base).translate(Mth.cos(a) * 0.9f, 1.4f + Mth.sin(time * 0.1f + i) * 0.3f, Mth.sin(a) * 0.9f).scale(0.12f);
            Meshes.SPHERE_LOW.draw(buffers.getBuffer(FxRenderTypes.GLOW), mote, color, 0.8f);
        }
        super.render(altar, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(DungeonAltarEntity altar) {
        return ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    }
}
