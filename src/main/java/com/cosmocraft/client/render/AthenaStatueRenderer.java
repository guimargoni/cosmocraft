package com.cosmocraft.client.render;

import org.joml.Matrix4f;

import com.cosmocraft.client.ClientData;
import com.cosmocraft.client.fx3d.FxRenderTypes;
import com.cosmocraft.client.fx3d.Mesh;
import com.cosmocraft.client.fx3d.Meshes;
import com.cosmocraft.entity.AthenaStatueEntity;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Athena statue (fast travel point): a golden goddess with helmet, spear and round shield on a marble pedestal,
 * the same figure as the icon on the map. Statues the player has activated have a turning golden ring and glow;
 * the others are pale and still, so the player sees at a glance which ones still need a visit.
 */
public class AthenaStatueRenderer extends EntityRenderer<AthenaStatueEntity> {
    private static final int MARBLE = 0xE6E1D6, MARBLE_DARK = 0xBDB6A8, GOLD = 0xE8B83A, GOLD_DARK = 0xA87A1C, GOLD_LIGHT = 0xFFE08A;

    private static final Mesh PEDESTAL = Mesh.builder()
            .box(-0.85f, 0f, -0.85f, 0.85f, 0.25f, 0.85f, MARBLE_DARK)
            .box(-0.65f, 0.25f, -0.65f, 0.65f, 1.0f, 0.65f, MARBLE)
            .box(-0.7f, 0.95f, -0.7f, 0.7f, 1.02f, 0.7f, GOLD)
            .box(-0.8f, 1.02f, -0.8f, 0.8f, 1.2f, 0.8f, MARBLE_DARK)
            .box(-0.66f, 0.45f, 0.64f, 0.66f, 0.55f, 0.67f, GOLD)
            .build();

    /** The goddess, standing on the pedestal (y from 1.2). */
    private static final Mesh GODDESS = Mesh.builder()
            .translate(0, 1.2f, 0)
            // long robe, wider at the bottom
            .box(-0.42f, 0f, -0.32f, 0.42f, 0.35f, 0.32f, GOLD)
            .box(-0.36f, 0.35f, -0.28f, 0.36f, 0.8f, 0.28f, GOLD)
            .box(-0.3f, 0.8f, -0.24f, 0.3f, 1.15f, 0.24f, GOLD)
            .box(-0.31f, 0.55f, -0.29f, 0.31f, 0.6f, 0.29f, GOLD_DARK)
            // torso and belt
            .box(-0.27f, 1.15f, -0.18f, 0.27f, 1.62f, 0.18f, GOLD)
            .box(-0.28f, 1.15f, -0.19f, 0.28f, 1.2f, 0.19f, GOLD_DARK)
            // shoulders
            .box(-0.4f, 1.48f, -0.16f, 0.4f, 1.62f, 0.16f, GOLD_LIGHT)
            // right arm raised holding the spear, left arm holding the shield
            .box(0.3f, 1.2f, -0.08f, 0.42f, 1.6f, 0.08f, GOLD)
            .box(-0.42f, 1.15f, -0.08f, -0.3f, 1.6f, 0.08f, GOLD)
            // head and Greek helmet with crest
            .box(-0.14f, 1.62f, -0.14f, 0.14f, 1.92f, 0.14f, GOLD)
            .box(-0.17f, 1.82f, -0.17f, 0.17f, 1.98f, 0.17f, GOLD_DARK)
            .box(-0.04f, 1.95f, -0.22f, 0.04f, 2.18f, 0.2f, GOLD_LIGHT)
            .box(-0.04f, 2.1f, 0.18f, 0.04f, 2.16f, 0.3f, GOLD_LIGHT)
            // spear
            .box(0.4f, 0.2f, -0.03f, 0.46f, 2.75f, 0.03f, GOLD_DARK)
            .box(0.37f, 2.75f, -0.05f, 0.49f, 2.95f, 0.05f, GOLD_LIGHT)
            .box(0.41f, 2.95f, -0.02f, 0.45f, 3.05f, 0.02f, GOLD_LIGHT)
            .build();

    /** Round shield on the left side. */
    private static final Mesh SHIELD = Mesh.builder()
            .box(-0.32f, -0.32f, -0.04f, 0.32f, 0.32f, 0.04f, GOLD)
            .box(-0.22f, -0.38f, -0.04f, 0.22f, 0.38f, 0.04f, GOLD)
            .box(-0.38f, -0.22f, -0.04f, 0.38f, 0.22f, 0.04f, GOLD)
            .box(-0.1f, -0.1f, -0.08f, 0.1f, 0.1f, 0.0f, GOLD_LIGHT)
            .box(-0.28f, -0.03f, -0.06f, 0.28f, 0.03f, -0.04f, GOLD_DARK)
            .build();

    private static final float COLOSSUS_SCALE = 5f;

    @Override
    public boolean shouldRender(AthenaStatueEntity statue, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        if (statue.statueId().equals(com.cosmocraft.world.SanctuaryHub.COLOSSUS)) {
            return statue.distanceToSqr(x, y, z) < 220 * 220
                    && frustum.isVisible(statue.getBoundingBox().inflate(5, 0, 5).expandTowards(0, 16, 0));
        }
        return super.shouldRender(statue, frustum, x, y, z);
    }

    public AthenaStatueRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.9f;
    }

    private static boolean active(AthenaStatueEntity statue) {
        for (ClientData.StatueView view : ClientData.statues()) {
            if (view.id().equals(statue.statueId())) {
                return view.active();
            }
        }
        return false;
    }

    @Override
    public void render(AthenaStatueEntity statue, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = statue.tickCount + partial;
        boolean colossus = statue.statueId().equals(com.cosmocraft.world.SanctuaryHub.COLOSSUS);
        boolean active = colossus || active(statue);
        pose.pushPose();
        if (colossus) {
            pose.scale(COLOSSUS_SCALE, COLOSSUS_SCALE, COLOSSUS_SCALE);
        }
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-Mth.lerp(partial, statue.yBodyRotO, statue.yBodyRot)));
        Matrix4f m = pose.last().pose();
        int tint = active ? 0xFFFFFF : 0xB8B8B8;
        PEDESTAL.draw(buffers.getBuffer(FxRenderTypes.OPAQUE), new Matrix4f(m), 0xFFFFFF, 1f);
        GODDESS.draw(buffers.getBuffer(FxRenderTypes.OPAQUE), new Matrix4f(m), tint, 1f);
        SHIELD.draw(buffers.getBuffer(FxRenderTypes.OPAQUE), new Matrix4f(m).translate(-0.48f, 2.55f, 0.05f).rotateY((float) Math.toRadians(-70)), tint, 1f);
        if (active) {
            // turning golden ring around the pedestal and a soft glow on the goddess
            for (int i = 0; i < 2; i++) {
                Matrix4f ring = new Matrix4f(m).translate(0, 0.6f + i * 0.5f, 0).rotateY(time * (i == 0 ? 0.03f : -0.04f))
                        .rotateX((float) Math.PI / 2).scale(1.05f + i * 0.15f);
                Meshes.PORTAL_RING.draw(buffers.getBuffer(FxRenderTypes.GLOW), ring, 0xFFD54A, 0.45f);
            }
            float pulse = 0.08f + 0.04f * Mth.sin(time * 0.1f);
            Meshes.SPHERE.draw(buffers.getBuffer(FxRenderTypes.GLOW), new Matrix4f(m).translate(0, 2.2f, 0).scale(1.1f, 2.0f, 1.1f), 0xFFE8A0, pulse);
            Meshes.STAR.draw(buffers.getBuffer(FxRenderTypes.GLOW), new Matrix4f(m).translate(0.43f, 3.25f, 0).rotateY(time * 0.05f).scale(0.25f), 0xFFF6C0, 0.9f);
        }
        pose.popPose();
        super.render(statue, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(AthenaStatueEntity statue) {
        return ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    }
}
