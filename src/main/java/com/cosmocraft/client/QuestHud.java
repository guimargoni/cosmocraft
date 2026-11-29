package com.cosmocraft.client;

import org.joml.Matrix4f;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.ClientConfig;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.quest.Quest;
import com.cosmocraft.quest.Quests;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Quest tracker in the top-right corner and the golden diamond marker in the world, with distance
 * (DESIGN: "Marcador de missão"). The marker shows when the player looks towards it; otherwise an arrow
 * points to it from the screen edge (optional).
 */
@EventBusSubscriber(modid = Cosmocraft.MODID, value = Dist.CLIENT)
public final class QuestHud {
    private QuestHud() {}

    // ---------------- tracker (GUI layer) ----------------

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen)) {
            return;
        }
        PlayerData data = ClientData.get();
        Quest quest = Quests.get(data.quests.tracked());
        if (quest == null) {
            return;
        }
        Font font = mc.font;
        int stage = Math.min(data.quests.stage(quest.id()), quest.objectives().size() - 1);
        Quest.Objective objective = quest.objectives().get(stage);
        Component act = Component.translatable(quest.act() == 0 ? "quest.cosmocraft.act.prologue" : "quest.cosmocraft.act", quest.act());
        Component title = quest.title();
        Component text = quest.objectiveText(stage);
        if (objective.count() > 1) {
            text = text.copy().append(" (" + data.quests.progress(quest.id()) + "/" + objective.count() + ")");
        }
        BlockPos marker = ClientData.marker();
        Component distance = marker == null ? null
                : Component.literal((int) Math.sqrt(marker.distToCenterSqr(mc.player.position())) + "m");

        int width = Math.max(font.width(title), Math.max(font.width(text) + 8, font.width(act))) + 12;
        width = Math.min(width, 200);
        int x = g.guiWidth() - width - 6;
        // below the boss bar inside the dungeons
        int y = mc.level != null && mc.level.dimension().equals(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION) ? 26 : 6;
        int h = distance != null ? 46 : 36;
        g.fillGradient(x, y, x + width, y + h, 0xB00B1226, 0xB0162246);
        g.fill(x, y, x + 2, y + h, 0xFFE8C766);
        g.drawString(font, act, x + 6, y + 4, 0xFF8FA3C8, false);
        g.drawString(font, title, x + 6, y + 14, 0xFFFFE066, true);
        g.drawString(font, Component.literal("› ").append(text), x + 6, y + 25, 0xFFF2EEE6, false);
        if (distance != null) {
            g.drawString(font, Component.literal("◆ ").append(distance), x + 6, y + 35, 0xFFE8B020, false);
        }

        if (marker != null && ClientConfig.MARKER_EDGE_ARROW.get()) {
            edgeArrow(g, mc, marker);
        }
    }

    /** Arrow at the edge of the screen pointing to the destination when it is behind or to the side. */
    private static void edgeArrow(GuiGraphics g, Minecraft mc, BlockPos marker) {
        Vec3 to = Vec3.atCenterOf(marker).subtract(mc.player.getEyePosition());
        double targetYaw = Math.toDegrees(Math.atan2(-to.x, to.z));
        double diff = Mth.wrapDegrees(targetYaw - mc.player.getYRot());
        if (Math.abs(diff) < 35) {
            return; // in view: the world marker shows it
        }
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        double angle = Math.toRadians(diff);
        int radius = Math.min(cx, cy) - 24;
        int ax = cx + (int) (Math.sin(angle) * radius);
        int ay = cy - (int) (Math.cos(angle) * radius);
        g.pose().pushPose();
        g.pose().translate(ax, ay, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float) diff));
        for (int i = 0; i < 7; i++) {
            g.fill(-i, i, i + 1, i + 1, 0xE0E8B020);
        }
        g.pose().popPose();
    }

    // ---------------- world marker ----------------

    @SubscribeEvent
    static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        BlockPos marker = ClientData.marker();
        if (marker == null || mc.player == null || mc.options.hideGui) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        Vec3 target = Vec3.atBottomCenterOf(marker).add(0, 3.2, 0);
        Vec3 rel = target.subtract(cam);
        double dist = rel.length();
        if (dist < 4) {
            return;
        }
        // only when looking towards it (DESIGN)
        Vec3 look = Vec3.directionFromRotation(event.getCamera().getXRot(), event.getCamera().getYRot());
        if (rel.normalize().dot(look) < 0.75) {
            return;
        }
        // keep a constant size on screen: place it at most 40 blocks away, scaled with distance
        double shown = Math.min(dist, 40);
        Vec3 pos = rel.normalize().scale(shown);
        float size = (float) (shown * 0.045);
        long time = mc.level.getGameTime();
        float bob = (float) Math.sin((time + event.getPartialTick().getGameTimeDeltaPartialTick(false)) * 0.12) * size * 0.15f;

        PoseStack pose = new PoseStack();
        pose.translate(pos.x, pos.y + bob, pos.z);
        pose.mulPose(event.getCamera().rotation());
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        // diamond (two triangles as a quad) with the lightning render type: glows and is drawn on top of the sky
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        diamond(vc, m, size, 0xE8, 0xB0, 0x20, 230);
        diamond(vc, m, size * 0.55f, 0xFF, 0xF2, 0xB0, 255);
        buffers.endBatch(RenderType.lightning());

        // distance text under it, always readable through walls
        String text = (int) dist + "m";
        Font font = mc.font;
        pose.pushPose();
        pose.translate(0, -size * 1.3, 0);
        float textScale = size * 0.09f;
        pose.scale(-textScale, -textScale, textScale);
        font.drawInBatch(text, -font.width(text) / 2f, 0, 0xFFFFE066, false, pose.last().pose(), buffers,
                Font.DisplayMode.SEE_THROUGH, 0x60000000, LightTexture.FULL_BRIGHT);
        pose.popPose();
        buffers.endBatch();
    }

    private static void diamond(VertexConsumer vc, Matrix4f m, float s, int r, int g, int b, int a) {
        // front and back faces
        vc.addVertex(m, 0, s, 0).setColor(r, g, b, a);
        vc.addVertex(m, -s * 0.6f, 0, 0).setColor(r, g, b, a);
        vc.addVertex(m, 0, -s, 0).setColor(r, g, b, a);
        vc.addVertex(m, s * 0.6f, 0, 0).setColor(r, g, b, a);

        vc.addVertex(m, 0, s, 0).setColor(r, g, b, a);
        vc.addVertex(m, s * 0.6f, 0, 0).setColor(r, g, b, a);
        vc.addVertex(m, 0, -s, 0).setColor(r, g, b, a);
        vc.addVertex(m, -s * 0.6f, 0, 0).setColor(r, g, b, a);
    }
}
