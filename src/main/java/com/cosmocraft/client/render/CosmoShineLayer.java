package com.cosmocraft.client.render;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.armor.ClothArmorItem;
import com.cosmocraft.armor.CosmoArmor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * The look of polished metal and of the burning Cosmo on the cloths:
 * <ul>
 * <li>a band of light that slides over the metal every few seconds, like the sun on the plates;</li>
 * <li>while the Cosmo burns ({@link CosmoGlow}): the edges of the plates lit like neon lines, pulsing (the flames of
 * the aura around the body are particles, see {@link CosmoGlow#tick()}).</li>
 * </ul>
 * All of it is light added on top (black adds nothing). Turned off by the option "cosmoBloom".
 */
public class CosmoShineLayer extends GeoRenderLayer<ClothArmorItem> {
    private static final ResourceLocation SHINE = Cosmocraft.id("textures/misc/armor_shine.png");
    private static final ResourceLocation WHITE = Cosmocraft.id("textures/misc/white.png");
    /** Every cloth has the polished metal and textures/armor/<id>_hd_neon.png (tools/GenCloths). */


    /** True while a screen draws the knight (flat, no camera): the outline shells are left out, the screen draws its own aura. */
    public static boolean inScreen = false;

    public CosmoShineLayer(GeoArmorRenderer<ClothArmorItem> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack pose, ClothArmorItem animatable, BakedGeoModel model, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer,
            float partial, int light, int overlay) {
        if (!com.cosmocraft.core.ClientConfig.COSMO_BLOOM.get() || !(getRenderer() instanceof GeoArmorRenderer<?> armorRenderer)) {
            return;
        }
        var stack = armorRenderer.getCurrentStack();
        Entity wearer = armorRenderer.getCurrentEntity();
        if (stack == null || wearer == null) {
            return;
        }
        String id = stack.get(com.cosmocraft.core.ModRegistries.ARMOR_ID.get());
        if (id == null) {
            return;
        }
        boolean shiny = true;
        CosmoArmor armor = ClothArmorItem.armorOf(stack);
        int cosmo = CosmoGlow.color(wearer, armor != null ? armor.color() : 0xFFD54A);
        Minecraft mc = Minecraft.getInstance();
        float time = (mc.level != null ? mc.level.getGameTime() : 0) + partial + wearer.getId() * 13;
        boolean gold = armor != null && armor.tier() == com.cosmocraft.armor.ArmorTier.GOLD;

        // the band of light sliding over the metal: it crosses in about a second, every four seconds
        float cycle = (time % 80) / 80f;
        if (shiny && cycle < 0.35f) {
            float k = (float) Math.sin(cycle / 0.35f * Math.PI) * (gold ? 0.55f : 0.4f);
            int tint = gold ? 0xFFF0C0 : 0xE8F4FF;
            draw(pose, animatable, model, buffers, RenderType.energySwirl(SHINE, cycle / 0.35f * 0.1f, 0), partial, scaled(tint, k));
        }

        float burn = CosmoGlow.strength(wearer, partial);
        if (burn <= 0.01f) {
            return;
        }
        float pulse = 0.85f + 0.15f * (float) Math.sin(time * 0.5f);
        RenderType glowType = com.cosmocraft.client.fx3d.FxRenderTypes.glowSkin(WHITE);
        // the cloth bathed in its Cosmo: an even wash of color and its edges lit
        drawHalo(pose, animatable, model, buffers, glowType, partial, scaled(cosmo, burn * 0.22f), 0, 0);
        if (inScreen) {
            if (shiny) {
                draw(pose, animatable, model, buffers, RenderType.energySwirl(Cosmocraft.id("textures/armor/" + id + "_hd_neon.png"), 0, 0), partial,
                        scaled(lighten(cosmo), burn * 0.5f));
            }
            return;
        }
        drawHalo(pose, animatable, model, buffers, glowType, partial, scaled(lighten(cosmo), burn * 0.45f * pulse), 0.004f, 1.8f);
        // the glowing outline around the silhouette: shells pushed out, bright on the rim, white near the body
        float[] push = {0.02f, 0.05f};
        float[] power = {0.4f, 0.18f};
        for (int k = 0; k < push.length; k++) {
            int color = k == 0 ? lighten(cosmo) : cosmo;
            drawHalo(pose, animatable, model, buffers, glowType, partial, scaled(color, burn * power[k] * pulse), push[k] * (0.8f + 0.2f * burn), 1.6f);
        }
        if (shiny) {
            // the neon lines of the plates
            draw(pose, animatable, model, buffers, RenderType.energySwirl(Cosmocraft.id("textures/armor/" + id + "_hd_neon.png"), 0, 0), partial,
                    scaled(lighten(cosmo), burn * 0.4f));
        }
        // the flames rising from the body and the light on the ground: CosmoGlow.tick
    }

    private void drawHalo(PoseStack pose, ClothArmorItem animatable, BakedGeoModel model, MultiBufferSource buffers, RenderType type, float partial, int color,
            float push, float rim) {
        getRenderer().reRender(model, pose, buffers, animatable, type, new HaloConsumer(buffers.getBuffer(type), push, rim), partial, 0xF000F0,
                OverlayTexture.NO_OVERLAY, color);
    }

    private void draw(PoseStack pose, ClothArmorItem animatable, BakedGeoModel model, MultiBufferSource buffers, RenderType type, float partial, int color) {
        getRenderer().reRender(model, pose, buffers, animatable, type, buffers.getBuffer(type), partial, 0xF000F0, OverlayTexture.NO_OVERLAY, color);
    }

    /** Additive light: the color scaled by k (alpha full). */
    private static int scaled(int color, float k) {
        k = Math.max(0, Math.min(1, k));
        int r = (int) (((color >> 16) & 0xFF) * k), g = (int) (((color >> 8) & 0xFF) * k), b = (int) ((color & 0xFF) * k);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int lighten(int color) {
        int r = ((color >> 16) & 0xFF), g = ((color >> 8) & 0xFF), b = color & 0xFF;
        return ((r + 255) / 2 << 16) | ((g + 255) / 2 << 8) | ((b + 255) / 2);
    }
}
