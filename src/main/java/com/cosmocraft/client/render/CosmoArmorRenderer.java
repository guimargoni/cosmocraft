package com.cosmocraft.client.render;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.armor.ClothArmorItem;
import com.cosmocraft.armor.CosmoArmor;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;

/**
 * GeckoLib renderer of the cloths. One placeholder model ({@code geo/armor/cloth.geo.json}) is shared by every armor;
 * the texture comes from the armor id of the worn piece. A per-armor model can replace it later.
 */
public class CosmoArmorRenderer extends GeoArmorRenderer<ClothArmorItem> {
    public CosmoArmorRenderer() {
        super(new Model());
        // gems, crest and trims glow in the dark (textures/armor/<id>_glowmask.png)
        addRenderLayer(new software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer<>(this));
        // polished metal and the burning Cosmo (aura and neon lines)
        addRenderLayer(new CosmoShineLayer(this));
    }

    private static final class Model extends GeoModel<ClothArmorItem> {
        private static final ResourceLocation GEO = Cosmocraft.id("geo/armor/cloth.geo.json");
        private static final ResourceLocation ANIMATION = Cosmocraft.id("animations/armor/cloth.animation.json");
        private static final ResourceLocation FALLBACK = Cosmocraft.id("textures/armor/pegasus.png");

        @Override
        public ResourceLocation getModelResource(ClothArmorItem animatable) {
            return GEO;
        }

        /** Id of the worn cloth when it has its own model (geo/armor/<id>.geo.json), else null. */
        private static String ownModel(GeoRenderer<ClothArmorItem> renderer) {
            if (renderer instanceof GeoArmorRenderer<?> armorRenderer && armorRenderer.getCurrentStack() != null) {
                String id = armorRenderer.getCurrentStack().get(com.cosmocraft.core.ModRegistries.ARMOR_ID.get());
                if (id != null && !id.isEmpty() && software.bernie.geckolib.cache.GeckoLibCache.getBakedModels().containsKey(Cosmocraft.id("geo/armor/" + id + ".geo.json"))) {
                    return id;
                }
            }
            return null;
        }

        @Override
        public ResourceLocation getModelResource(ClothArmorItem animatable, GeoRenderer<ClothArmorItem> renderer) {
            String own = ownModel(renderer);
            return own != null ? Cosmocraft.id("geo/armor/" + own + ".geo.json") : GEO;
        }

        @Override
        public ResourceLocation getTextureResource(ClothArmorItem animatable) {
            return FALLBACK;
        }

        @Override
        public ResourceLocation getTextureResource(ClothArmorItem animatable, GeoRenderer<ClothArmorItem> renderer) {
            String own = ownModel(renderer);
            if (own != null) {
                return Cosmocraft.id("textures/armor/" + own + "_hd.png");
            }
            if (renderer instanceof GeoArmorRenderer<?> armorRenderer && armorRenderer.getCurrentStack() != null) {
                CosmoArmor armor = ClothArmorItem.armorOf(armorRenderer.getCurrentStack());
                if (armor != null) {
                    return armor.armorTexture();
                }
                // cloths of enemies that are not playable armors (Black Knights...)
                String id = armorRenderer.getCurrentStack().get(com.cosmocraft.core.ModRegistries.ARMOR_ID.get());
                if (id != null && !id.isEmpty()) {
                    return Cosmocraft.id("textures/armor/" + id + ".png");
                }
            }
            return FALLBACK;
        }

        @Override
        public ResourceLocation getAnimationResource(ClothArmorItem animatable) {
            return ANIMATION;
        }
    }
}
