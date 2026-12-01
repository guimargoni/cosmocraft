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
        this(context, texture, size, false);
    }

    /** @param armor draw worn armor (the GeckoLib cloths of the Black Knights) */
    public NpcRenderer(EntityRendererProvider.Context context, String texture, float size, boolean armor) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f * size);
        if (armor) {
            addLayer(new net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<>(this,
                    new net.minecraft.client.model.HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                    new net.minecraft.client.model.HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
        }
        this.texture = Cosmocraft.id("textures/entity/" + texture + ".png");
        this.size = size;
    }

    /** Extra layer (the 3D hair of the Saints). */
    public void addHairLayer(net.minecraft.client.renderer.entity.layers.RenderLayer<T, PlayerModel<T>> layer) {
        addLayer(layer);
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
