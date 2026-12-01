package com.cosmocraft.client.render;

import java.util.HashMap;
import java.util.Map;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.entity.VillagerNpc;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** The people of Rodorio: one skin per role, children smaller, guards in the Sanctuary guard costume. */
public class VillagerRenderer extends NpcRenderer<VillagerNpc> {
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    public VillagerRenderer(EntityRendererProvider.Context context) {
        super(context, "villager_elder", 1.0f, true);
    }

    public static ResourceLocation texture(String look) {
        return TEXTURES.computeIfAbsent(look, l -> Cosmocraft.id("textures/entity/" + (l.equals("guard") ? "sanctuary_guide" : "villager_" + l) + ".png"));
    }

    @Override
    protected void scale(VillagerNpc entity, PoseStack pose, float partialTick) {
        float s = entity.isChild() ? 0.7f : 0.97f;
        pose.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(VillagerNpc entity) {
        return texture(entity.look());
    }
}
