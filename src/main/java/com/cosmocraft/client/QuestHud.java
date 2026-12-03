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
        Component act = Component.translatable(quest.act() < 0 ? "quest.cosmocraft.act.side" : quest.act() == 0 ? "quest.cosmocraft.act.prologue" : "quest.cosmocraft.act", quest.act());
        Component title = quest.title();
        Component text = quest.objectiveText(stage);
        if (objective.count() > 1) {
            text = text.copy().append(" (" + data.quests.progress(quest.id()) + "/" + objective.count() + ")");
        }
        BlockPos marker = ClientData.marker();
        if (marker != null) {
            screenMarker(g, mc, marker, delta.getGameTimeDeltaPartialTick(false));
        }
        Component distance = marker == null ? null
                : Component.literal((int) Math.sqrt(marker.distToCenterSqr(mc.player.position())) + "m");

        // long texts (Portuguese, big GUI scale) wrap instead of leaving the panel or the screen
        int maxWidth = Math.min(200, Math.max(120, g.guiWidth() * 45 / 100));
        java.util.List<net.minecraft.util.FormattedCharSequence> titleLines = font.split(title, maxWidth - 12);
        java.util.List<net.minecraft.util.FormattedCharSequence> textLines = font.split(Component.literal("› ").append(text), maxWidth - 12);
        int width = font.width(act);
        for (var line : titleLines) {
            width = Math.max(width, font.width(line));
        }
        for (var line : textLines) {
            width = Math.max(width, font.width(line));
        }
        width = Math.min(width + 12, maxWidth);
        int x = g.guiWidth() - width - 6;
        int h = 4 + 10 + titleLines.size() * 11 + textLines.size() * 10 + (distance != null ? 10 : 0) + 2;
        int y = Math.round(trackerY(mc, g, x, delta));
        lastRect[0] = x;
        lastRect[1] = y;
        lastRect[2] = width;
        lastRect[3] = h;
        g.fillGradient(x, y, x + width, y + h, 0xB00B1226, 0xB0162246);
        g.fill(x, y, x + 2, y + h, 0xFFE8C766);
        g.drawString(font, act, x + 6, y + 4, 0xFF8FA3C8, false);
        int ly = y + 14;
        for (var line : titleLines) {
            g.drawString(font, line, x + 6, ly, text(), true);
            ly += 11;
        }
        for (var line : textLines) {
            g.drawString(font, line, x + 6, ly, 0xFFF2EEE6, false);
            ly += 10;
        }
        if (distance != null) {
            g.drawString(font, Component.literal("◆ ").append(distance), x + 6, ly, body(), false);
        }

        if (marker != null && ClientConfig.MARKER_EDGE_ARROW.get()) {
            edgeArrow(g, mc, marker);
        }
    }

    /** Last place of the tracker on the GUI (x, y, width, height): read by the automated layout check. */
    public static final int[] lastRect = new int[4];
    private static float shownY = -1;

    /**
     * Top of the tracker (audit Q04): under the Minecraft toasts (tutorial, advancements, recipes) and under the boss
     * bars when they would meet it, gliding there instead of jumping. Inside the dungeons it keeps the boss bar room.
     */
    private static float trackerY(Minecraft mc, GuiGraphics g, int x, DeltaTracker delta) {
        int want = mc.level != null && mc.level.dimension().equals(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION) ? 26 : 6;
        java.util.BitSet slots = ((com.cosmocraft.mixin.ToastComponentAccessor) mc.getToasts()).cosmocraft$occupiedSlots();
        if (!slots.isEmpty()) {
            want = Math.max(want, slots.length() * 32 + 4); // a toast slot is 32 GUI pixels high
        }
        int bosses = ((com.cosmocraft.mixin.BossHealthOverlayAccessor) mc.gui.getBossOverlay()).cosmocraft$events().size();
        if (bosses > 0 && x < g.guiWidth() / 2 + 91 + 4) {
            want = Math.max(want, 12 + Math.min(bosses - 1, (g.guiHeight() / 3 - 12) / 19) * 19 + 9);
        }
        if (shownY < 0 || Math.abs(shownY - want) < 0.5f) {
            shownY = want;
        } else {
            shownY += (want - shownY) * Math.min(1f, 0.35f * Math.max(0.2f, delta.getRealtimeDeltaTicks()));
        }
        return shownY;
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
            g.fill(-i, i, i + 1, i + 1, (body() & 0x00FFFFFF | 0xE0000000));
        }
        g.pose().popPose();
    }

    // ---------------- marker on the screen ----------------

    /**
     * The golden diamond over the place of the quest, drawn on the screen where the place is, so walls and hills
     * never hide it; when the place is off the screen it waits at the edge, pointing the way.
     */
    private static void screenMarker(GuiGraphics g, Minecraft mc, BlockPos marker, float partial) {
        net.minecraft.client.Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 rel = Vec3.atBottomCenterOf(marker).add(0, 3.2, 0).subtract(camera.getPosition());
        double dist = rel.length();
        if (dist < 4) {
            return;
        }
        org.joml.Vector3f f = camera.getLookVector(), u = camera.getUpVector(), l = camera.getLeftVector();
        double z = rel.x * f.x() + rel.y * f.y() + rel.z * f.z();
        double x = -(rel.x * l.x() + rel.y * l.y() + rel.z * l.z());
        double y = rel.x * u.x() + rel.y * u.y() + rel.z * u.z();
        int w = g.guiWidth(), h = g.guiHeight();
        double scale = (h / 2.0) / Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        double sx = 0, sy = 0;
        boolean inside = false;
        if (z > 0.1) {
            sx = w / 2.0 + x / z * scale;
            sy = h / 2.0 - y / z * scale;
            inside = sx > 14 && sx < w - 14 && sy > 14 && sy < h - 40;
        }
        double dx = 0, dy = 0;
        if (!inside) {
            // at the edge of the screen, in the direction to turn
            dx = z > 0.1 ? x : (x >= 0 ? 1 : -1);
            dy = z > 0.1 ? -y : 0;
            double len = Math.sqrt(dx * dx + dy * dy);
            if (len < 1.0E-4) {
                dx = 1;
                len = 1;
            }
            dx /= len;
            dy /= len;
            double t = Math.min((w / 2.0 - 18) / Math.max(1.0E-4, Math.abs(dx)), (h / 2.0 - 44) / Math.max(1.0E-4, Math.abs(dy)));
            sx = w / 2.0 + dx * t;
            sy = h / 2.0 + dy * t;
        }
        float time = mc.level.getGameTime() + partial;
        int cx = (int) Math.round(sx), cy = (int) Math.round(sy + Math.sin(time * 0.12) * 1.5);
        // the diamond: dark outline, gold body, bright core
        for (int i = 0; i <= 7; i++) {
            int half = 7 - i;
            g.fill(cx - half - 1, cy - i - 1, cx + half + 2, cy - i + 1, 0xC0302008);
            g.fill(cx - half - 1, cy + i - 1, cx + half + 2, cy + i + 1, 0xC0302008);
        }
        for (int i = 0; i <= 6; i++) {
            int half = 6 - i;
            g.fill(cx - half, cy - i, cx + half + 1, cy - i + 1, body());
            g.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, body());
        }
        for (int i = 0; i <= 3; i++) {
            int half = 3 - i;
            g.fill(cx - half, cy - i, cx + half + 1, cy - i + 1, core());
            g.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, core());
        }
        if (!inside) {
            // a small arrow beyond the diamond, toward the place
            for (int k = 0; k < 4; k++) {
                int ax = (int) Math.round(cx + dx * (11 + k)), ay = (int) Math.round(cy + dy * (11 + k));
                int s = 3 - k;
                g.fill(ax - s, ay - s, ax + s + 1, ay + s + 1, body());
            }
        }
        String text = (int) dist + "m";
        g.drawCenteredString(mc.font, text, cx, cy + 10, text());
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
        MultiBufferSource.BufferSource beamBuffers = mc.renderBuffers().bufferSource();
        // a golden column of light rising from the place, above the hills, seen from far
        if (dist < 400) {
            VertexConsumer beam = beamBuffers.getBuffer(RenderType.lightning());
            Vec3 base = Vec3.atBottomCenterOf(marker).subtract(cam);
            Vec3 right = new Vec3(-rel.z, 0, rel.x).normalize().scale(0.35 + dist * 0.004);
            for (int k = 0; k < 2; k++) {
                Vec3 w = k == 0 ? right : right.scale(0.45);
                int alpha = k == 0 ? 70 : 150;
                beam.addVertex((float) (base.x - w.x), (float) base.y, (float) (base.z - w.z)).setColor(side() ? 0xC8 : 0xFF, side() ? 0xD8 : 0xD5, side() ? 0xF0 : 0x4A, alpha);
                beam.addVertex((float) (base.x + w.x), (float) base.y, (float) (base.z + w.z)).setColor(side() ? 0xC8 : 0xFF, side() ? 0xD8 : 0xD5, side() ? 0xF0 : 0x4A, alpha);
                beam.addVertex((float) (base.x + w.x), (float) base.y + 90, (float) (base.z + w.z)).setColor(0xFF, 0xF0, side() ? 0xFF : 0xB0, 0);
                beam.addVertex((float) (base.x - w.x), (float) base.y + 90, (float) (base.z - w.z)).setColor(0xFF, 0xF0, side() ? 0xFF : 0xB0, 0);
            }
            beamBuffers.endBatch(RenderType.lightning());
        }
        // the diamond only when looking towards it (DESIGN), but seen through walls and hills
        Vec3 look = Vec3.directionFromRotation(event.getCamera().getXRot(), event.getCamera().getYRot());
        if (rel.normalize().dot(look) < 2) {
            return; // the diamond is drawn on the screen (screenMarker), always over everything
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
        VertexConsumer vc = buffers.getBuffer(com.cosmocraft.client.fx3d.FxRenderTypes.MARKER);
        Matrix4f m = pose.last().pose();
        diamond(vc, m, size, side() ? 0xC8 : 0xE8, side() ? 0xD4 : 0xB0, side() ? 0xE0 : 0x20, 230);
        diamond(vc, m, size * 0.55f, 0xFF, side() ? 0xFF : 0xF2, side() ? 0xFF : 0xB0, 255);
        buffers.endBatch(com.cosmocraft.client.fx3d.FxRenderTypes.MARKER);

        // distance text under it, always readable through walls
        String text = (int) dist + "m";
        Font font = mc.font;
        pose.pushPose();
        pose.translate(0, -size * 1.3, 0);
        float textScale = size * 0.09f;
        pose.scale(-textScale, -textScale, textScale);
        font.drawInBatch(text, -font.width(text) / 2f, 0, text(), false, pose.last().pose(), buffers,
                Font.DisplayMode.SEE_THROUGH, 0x60000000, LightTexture.FULL_BRIGHT);
        pose.popPose();
        buffers.endBatch();
    }

    /** Side quests are marked in silver, the story in gold (DESIGN: "Marcador de missão"). */
    private static boolean side() {
        Quest q = Quests.get(ClientData.get().quests.tracked());
        return q != null && q.act() < 0;
    }

    private static int body() {
        return side() ? 0xFFC8D4E0 : 0xFFE8B020;
    }

    private static int core() {
        return side() ? 0xFFFFFFFF : 0xFFFFF2B0;
    }

    private static int text() {
        return side() ? 0xFFE8F0FF : 0xFFFFE066;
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
