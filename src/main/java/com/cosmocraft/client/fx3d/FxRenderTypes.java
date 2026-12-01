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

    private FxRenderTypes() {}
}
