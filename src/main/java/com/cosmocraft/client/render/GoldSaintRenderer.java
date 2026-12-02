package com.cosmocraft.client.render;

import java.util.HashMap;
import java.util.Map;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.entity.GoldSaintBoss;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * A Gold Saint: his own face, hair and skin (textures/entity/saint_<skin>.png) under the Gold cloth, his own build
 * (Aldebaran broad, Mu slender) and, for the long-haired Saints, locks of hair in 3D falling over the cape.
 */
public class GoldSaintRenderer<T extends GoldSaintBoss> extends NpcRenderer<T> {
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    public GoldSaintRenderer(EntityRendererProvider.Context context, float size) {
        super(context, "saint_aries", size, true);
        addLayer(new HairLayer<>(this, GoldSaintBoss::skin));
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        // the Grand Master in his robe and mask uses the portrait skin of the Pope
        return TEXTURES.computeIfAbsent(entity.skin(), s -> s.equals("pope") ? Cosmocraft.id("textures/entity/grand_master.png") : Cosmocraft.id("textures/entity/saint_" + s + ".png"));
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partialTick) {
        super.scale(entity, pose, partialTick);
        switch (entity.skin()) {
            case "taurus" -> pose.scale(1.16f, 1.0f, 1.12f);  // Aldebaran: a giant, broad and heavy
            case "aries", "virgo" -> pose.scale(0.95f, 1.0f, 0.95f);
            default -> {
            }
        }
    }

    /** A Saint that is not a Gold Saint (Misty...): own skin saint_<skin> and the long hair in 3D. */
    public static <T extends net.minecraft.world.entity.Mob> NpcRenderer<T> fixed(EntityRendererProvider.Context context, String skin, float size) {
        NpcRenderer<T> renderer = new NpcRenderer<>(context, "saint_" + skin, size, true);
        renderer.addHairLayer(new HairLayer<>(renderer, e -> skin));
        return renderer;
    }

    /** The Bronze Saints of the tournament: the face and hair of their Saint (saint_<cloth>), Shiryu's long hair in 3D. */
    public static NpcRenderer<com.cosmocraft.entity.ArenaFighter> bronze(EntityRendererProvider.Context context) {
        NpcRenderer<com.cosmocraft.entity.ArenaFighter> renderer = new NpcRenderer<>(context, "saint_pegasus", 1.0f, true) {
            @Override
            public ResourceLocation getTextureLocation(com.cosmocraft.entity.ArenaFighter entity) {
                return TEXTURES.computeIfAbsent(entity.cloth(), s -> Cosmocraft.id("textures/entity/saint_" + s + ".png"));
            }
        };
        renderer.addHairLayer(new HairLayer<>(renderer, com.cosmocraft.entity.ArenaFighter::cloth));
        return renderer;
    }

    /** Long hair in 3D: a mane down the back and two locks framing the face, following the head. */
    static final class HairLayer<T extends net.minecraft.world.entity.Mob> extends RenderLayer<T, PlayerModel<T>> {
        private static final Map<String, ModelPart> STYLES = new HashMap<>();
        private static final Map<String, ResourceLocation> HAIR = new HashMap<>();

        private final java.util.function.Function<T, String> skinOf;

        HairLayer(RenderLayerParent<T, PlayerModel<T>> parent, java.util.function.Function<T, String> skinOf) {
            super(parent);
            this.skinOf = skinOf;
        }

        /** Length of the mane (pixels below the top of the head), by Saint; 0 = short hair. */
        private static int length(String skin) {
            return switch (skin) {
                case "aries", "gemini", "aquarius", "misty" -> 17;
                case "pisces" -> 16;
                case "gemini_dark", "scorpio", "isaak" -> 16;
                case "virgo" -> 22;
                case "dragon" -> 23;
                case "andromeda" -> 11;
                default -> 0;
            };
        }

        private static ModelPart style(String skin) {
            return STYLES.computeIfAbsent(skin, s -> {
                int len = length(s);
                boolean wild = s.equals("gemini_dark") || s.equals("scorpio") || s.equals("pisces") || s.equals("isaak");
                MeshDefinition mesh = new MeshDefinition();
                CubeListBuilder hair = CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.6f, -8.7f, 3.3f, 9.2f, len, 2.0f)                 // mane on the back
                        .texOffs(24, 0).addBox(-5.1f, -8.0f, -3.0f, 1.2f, Math.min(len, 12), 6.5f)  // lock on the right side
                        .texOffs(40, 0).addBox(3.9f, -8.0f, -3.0f, 1.2f, Math.min(len, 12), 6.5f)   // lock on the left side
                        .texOffs(0, 22).addBox(-4.7f, -9.2f, -4.2f, 9.4f, 1.0f, 8.6f);            // volume on top
                if (wild) {
                    hair.texOffs(0, 0).addBox(-5.6f, -8.0f, 3.0f, 11.2f, len - 4, 2.6f);
                }
                mesh.getRoot().addOrReplaceChild("hair", hair, PartPose.ZERO);
                return LayerDefinition.create(mesh, 64, 32).bakeRoot().getChild("hair");
            });
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount, float partialTick,
                float ageInTicks, float netHeadYaw, float headPitch) {
            String skin = skinOf.apply(entity);
            if (length(skin) == 0 || entity.isInvisible()) {
                return;
            }
            ModelPart part = style(skin);
            part.copyFrom(getParentModel().head);
            ResourceLocation texture = HAIR.computeIfAbsent(skin, s -> Cosmocraft.id("textures/entity/saint_hair_" + s + ".png"));
            part.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY);
        }
    }
}
