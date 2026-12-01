package com.cosmocraft.client.render;

import java.util.HashMap;
import java.util.Map;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.client.ClientData;
import com.cosmocraft.entity.VillagerNpc;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.quest.Quest;
import com.cosmocraft.quest.Quests;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * The people of Rodorio: one skin per role, children smaller, guards in the Sanctuary guard costume. Over the head,
 * a golden "!" when the person has an errand for the player, a "?" when the player should come back to them.
 */
public class VillagerRenderer extends NpcRenderer<VillagerNpc> {
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    public VillagerRenderer(EntityRendererProvider.Context context) {
        super(context, "villager_elder", 1.0f, true);
    }

    public static ResourceLocation texture(String look) {
        return TEXTURES.computeIfAbsent(look, l -> Cosmocraft.id("textures/entity/" + (l.equals("guard") || l.equals("sentry") ? "sanctuary_guide" : "villager_" + l) + ".png"));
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

    @Override
    public void render(VillagerNpc entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(entity, yaw, partialTick, pose, buffers, light);
        String mark = mark(entity.role());
        if (mark == null || entityRenderDispatcher.distanceToSqr(entity) > 48 * 48) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float bob = (float) Math.sin((entity.tickCount + partialTick) * 0.1) * 0.06f;
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() * (entity.isChild() ? 0.7f : 1f) + 0.75f + bob, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(0.08f, -0.08f, 0.08f);
        Font font = mc.font;
        float x = -font.width(mark) / 2f;
        int color = mark.equals("!") ? 0xFFFFD54A : 0xFFE8F0FF;
        font.drawInBatch(mark, x, 0, color, false, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0x50000000, LightTexture.FULL_BRIGHT);
        font.drawInBatch(mark, x, 0, color, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** "!" when this person has an errand the player can take, "?" when a side quest waits for this person. */
    private static String mark(String role) {
        PlayerData data = ClientData.get();
        for (String id : data.quests.active()) {
            Quest q = Quests.get(id);
            int stage = data.quests.stage(id);
            if (q != null && q.act() < 0 && stage < q.objectives().size() && q.objectives().get(stage).type() == Quest.Type.TALK
                    && q.objectives().get(stage).target().equals(role)) {
                return "?";
            }
        }
        Quest own = Quests.givenBy(role);
        if (own != null && !data.quests.isActive(own.id()) && !data.quests.isDone(own.id()) && (own == Quests.SIDE_TAILOR || data.hasArmor())) {
            return "!";
        }
        return null;
    }
}
