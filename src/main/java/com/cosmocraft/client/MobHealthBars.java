package com.cosmocraft.client;

import org.joml.Matrix4f;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.client.fx3d.FxRenderTypes;
import com.cosmocraft.core.ClientConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/**
 * Small health bar with the name and the numbers above hostile mobs near the player (DESIGN: interface).
 * Bosses with a boss bar at the top of the screen are skipped. Can be turned off in the settings.
 */
@EventBusSubscriber(modid = Cosmocraft.MODID, value = Dist.CLIENT)
public final class MobHealthBars {
    private static final double RANGE = 24;
    private static final float WIDTH = 30;

    private MobHealthBars() {}

    @SubscribeEvent
    static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        if (!ClientConfig.SHOW_MOB_HEALTH.get() || mc.player == null || mc.options.hideGui || !show(entity)
                || entity.distanceToSqr(mc.player) > RANGE * RANGE) {
            return;
        }
        float health = Math.max(0, entity.getHealth()), max = Math.max(1, entity.getMaxHealth());
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() + 0.55, 0);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(0.02f, -0.02f, 0.02f);
        Matrix4f m = pose.last().pose();

        // bar: dark frame, empty part, filled part (green -> yellow -> red)
        float ratio = health / max;
        int fill = ratio > 0.6f ? 0x4CD964 : ratio > 0.3f ? 0xFFC83D : 0xFF4A3D;
        float half = WIDTH / 2;
        VertexConsumer vc = buffers.getBuffer(FxRenderTypes.OPAQUE);
        quad(vc, m, -half - 1, -1, half + 1, 5, 0f, 0x101014);
        quad(vc, m, -half, 0, half, 4, 0f, 0x3A2A2A);
        quad(vc, m, -half, 0, -half + WIDTH * ratio, 4, 0f, fill);

        // name and numbers above the bar
        Font font = mc.font;
        Integer mobLevel = ClientData.MOB_LEVELS.get(entity.getId());
        Component text = (mobLevel != null
                ? Component.translatable("hud.cosmocraft.mob_level", mobLevel).withStyle(net.minecraft.ChatFormatting.GOLD).append(" ")
                : Component.empty()).append(entity.getDisplayName().copy().withStyle(net.minecraft.ChatFormatting.WHITE))
                .append(Component.literal(" " + Math.round(health) + "/" + Math.round(max)).withStyle(net.minecraft.ChatFormatting.WHITE));
        float scale = 0.9f;
        pose.pushPose();
        pose.scale(scale, scale, scale);
        float x = -font.width(text) / 2f;
        font.drawInBatch(text, x, -12, 0xFFFFFFFF, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0x55000000, LightTexture.FULL_BRIGHT);
        pose.popPose();
        pose.popPose();
    }

    private static boolean show(LivingEntity entity) {
        if (!entity.isAlive() || entity.isInvisible() || entity instanceof Player || entity instanceof com.cosmocraft.entity.NpcBase) {
            return false;
        }
        if (entity instanceof com.cosmocraft.entity.BlackLeader || entity instanceof com.cosmocraft.entity.SilverSaintBoss || entity instanceof com.cosmocraft.entity.KrakenBoss || entity instanceof com.cosmocraft.entity.GoldSaintBoss || entity instanceof EnderDragon || entity instanceof WitherBoss) {
            return false; // they have the bar at the top of the screen
        }
        return entity instanceof Enemy || entity.getHealth() < entity.getMaxHealth();
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float z, int color) {
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        vc.addVertex(m, x0, y0, z).setColor(r, g, b, 255);
        vc.addVertex(m, x0, y1, z).setColor(r, g, b, 255);
        vc.addVertex(m, x1, y1, z).setColor(r, g, b, 255);
        vc.addVertex(m, x1, y0, z).setColor(r, g, b, 255);
    }
}
