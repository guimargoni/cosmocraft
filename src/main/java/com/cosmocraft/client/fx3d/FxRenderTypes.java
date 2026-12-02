package com.cosmocraft.client.fx3d;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/** Render types of the 3D effect objects: position + color, no culling, no depth write. */
public final class FxRenderTypes {
    /** Additive: energy (fists of Cosmo, dragons, bulls of light). */
    public static final RenderType GLOW = RenderType.create("cosmocraft_fx_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
            8192, false, true, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));

    /** Additive and drawn over everything (no depth test): the quest marker, seen through hills and walls. */
    public static final RenderType MARKER = RenderType.create("cosmocraft_marker", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
            1024, false, true, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));

    /** Normal translucency: matter (ice, rock, crystal). */
    public static final RenderType SOLID = RenderType.create("cosmocraft_fx_solid", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
            8192, false, true, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false));

    /** Opaque with depth: props that stand in the world (dungeon altar). */
    public static final RenderType OPAQUE = RenderType.create("cosmocraft_fx_opaque", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
            8192, false, false, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
                    .createCompositeState(false));


    private static final java.util.Map<net.minecraft.resources.ResourceLocation, RenderType> GLOW_SKINS = new java.util.HashMap<>();

    /**
     * Additive light painted with a texture over a model (the halo of the Cosmo, the light on the ground), like vanilla
     * energySwirl but without writing depth: the flames inside the halo still show through it.
     */
    public static RenderType glowSkin(net.minecraft.resources.ResourceLocation texture) {
        return GLOW_SKINS.computeIfAbsent(texture, t -> RenderType.create("cosmocraft_glow_skin", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
                1536, false, true, RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_ENERGY_SWIRL_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(t, false, false))
                        .setTexturingState(new RenderStateShard.TexturingStateShard("cosmocraft_plain_uv", () -> com.mojang.blaze3d.systems.RenderSystem.setTextureMatrix(new org.joml.Matrix4f()), com.mojang.blaze3d.systems.RenderSystem::resetTextureMatrix))
                        .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                        .setCullState(RenderStateShard.CULL)
                        .setLightmapState(RenderStateShard.LIGHTMAP)
                        .setOverlayState(RenderStateShard.OVERLAY)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false)));
    }

    private FxRenderTypes() {}
}
