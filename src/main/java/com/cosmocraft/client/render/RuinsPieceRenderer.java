package com.cosmocraft.client.render;

import org.joml.Matrix4f;

import com.cosmocraft.client.fx3d.FxRenderTypes;
import com.cosmocraft.client.fx3d.Mesh;
import com.cosmocraft.client.fx3d.Meshes;
import com.cosmocraft.entity.RuinsPiece;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Constellation pillar: a silver column with a star on top, dark until lit, then shining white-blue.
 * Wind crystal: a pale green crystal floating and spinning in a ring of wind, cracking with each hit.
 */
public class RuinsPieceRenderer extends EntityRenderer<RuinsPiece> {
    private static final Mesh COLUMN = Mesh.builder()
            .box(-0.45f, 0f, -0.45f, 0.45f, 0.2f, 0.45f, 0xC8CCD4)
            .box(-0.3f, 0.2f, -0.3f, 0.3f, 1.6f, 0.3f, 0xE2E5EA)
            .box(-0.32f, 0.5f, -0.32f, 0.32f, 0.56f, 0.32f, 0x9AA0AA)
            .box(-0.4f, 1.6f, -0.4f, 0.4f, 1.75f, 0.4f, 0xC8CCD4)
            .build();

    public RuinsPieceRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5f;
    }

    @Override
    public void render(RuinsPiece piece, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = piece.tickCount + partial;
        Matrix4f m = pose.last().pose();
        if (piece.kind() == RuinsPiece.PILLAR) {
            COLUMN.draw(buffers.getBuffer(FxRenderTypes.OPAQUE), new Matrix4f(m), 0xFFFFFF, 1f);
            Matrix4f star = new Matrix4f(m).translate(0, 2.2f + Mth.sin(time * 0.08f) * 0.06f, 0).rotateY(time * 0.04f).scale(0.6f);
            if (piece.lit()) {
                Meshes.STAR.draw(buffers.getBuffer(FxRenderTypes.OPAQUE), star, 0xEAF6FF, 1f);
                Meshes.STAR.draw(buffers.getBuffer(FxRenderTypes.GLOW), new Matrix4f(star).scale(1.4f), 0x9FD8FF, 0.7f);
                Meshes.SPHERE.draw(buffers.getBuffer(FxRenderTypes.GLOW), new Matrix4f(m).translate(0, 2.2f, 0).scale(1.6f), 0x9FD8FF, 0.25f);
            } else {
                Meshes.STAR.draw(buffers.getBuffer(FxRenderTypes.OPAQUE), star, 0x50586A, 1f);
            }
        } else {
            float bob = Mth.sin(time * 0.1f) * 0.15f;
            float crack = piece.hits() / 3f;
            Matrix4f c = new Matrix4f(m).translate(0, 1.4f + bob, 0).rotateY(time * 0.06f).scale(1.6f - crack * 0.4f);
            Meshes.CRYSTAL.draw(buffers.getBuffer(FxRenderTypes.SOLID), c, 0xB8FFD8, 0.9f);
            Meshes.CRYSTAL.draw(buffers.getBuffer(FxRenderTypes.GLOW), new Matrix4f(c).scale(1.2f), 0x7DFFC0, 0.4f + 0.3f * (1 - crack));
            for (int i = 0; i < 2; i++) {
                Matrix4f ring = new Matrix4f(m).translate(0, 1.4f + bob, 0).rotateY(time * (i == 0 ? 0.15f : -0.12f)).rotateX(0.4f + i * 0.5f).scale(0.8f + i * 0.2f);
                Meshes.PORTAL_RING.draw(buffers.getBuffer(FxRenderTypes.GLOW), ring, 0xC8FFE8, 0.35f);
            }
        }
        super.render(piece, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(RuinsPiece piece) {
        return ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    }
}
