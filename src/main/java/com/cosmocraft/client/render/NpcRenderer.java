package com.cosmocraft.client.render;

import com.cosmocraft.Cosmocraft;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** Player-shaped NPC with a fixed texture and size (guide, Athena statue). */
public class NpcRenderer<T extends Mob> extends HumanoidMobRenderer<T, PlayerModel<T>> {
    private final ResourceLocation texture;
    private final float size;

    public NpcRenderer(EntityRendererProvider.Context context, String texture, float size) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f * size);
        this.texture = Cosmocraft.id("textures/entity/" + texture + ".png");
        this.size = size;
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partialTick) {
        pose.scale(size, size, size);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
