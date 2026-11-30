package com.cosmocraft.client.render;

import java.util.HashMap;
import java.util.Map;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.entity.GoldSaintBoss;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** A Gold Saint: his own face, hair and skin (textures/entity/saint_<skin>.png) under the Gold cloth. */
public class GoldSaintRenderer<T extends GoldSaintBoss> extends NpcRenderer<T> {
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    public GoldSaintRenderer(EntityRendererProvider.Context context, float size) {
        super(context, "saint_aries", size, true);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return TEXTURES.computeIfAbsent(entity.skin(), s -> Cosmocraft.id("textures/entity/saint_" + s + ".png"));
    }
}
