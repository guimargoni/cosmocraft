package com.cosmocraft.client.render;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.entity.MasterEntity;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** The Grand Master uses the player model with a placeholder skin (robe and golden helmet). */
public class MasterRenderer extends HumanoidMobRenderer<MasterEntity, PlayerModel<MasterEntity>> {
    private static final ResourceLocation TEXTURE = Cosmocraft.id("textures/entity/grand_master.png");

    public MasterRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(MasterEntity entity) {
        return TEXTURE;
    }
}
