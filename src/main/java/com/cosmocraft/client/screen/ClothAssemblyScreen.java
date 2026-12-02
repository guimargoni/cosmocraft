package com.cosmocraft.client.screen;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.cosmocraft.armor.ArmorTier;
import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.core.ModSounds;
import com.mojang.math.Axis;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The cloth assembling on the body, like in the anime (V.4, user request 01/12/2026): darkness with speed lines in
 * the color of the Cosmo, the constellation of the cloth lighting up behind, the knight turning slowly in the middle
 * while the pieces fly in from the edges of the screen and lock on one by one (boots, legs, chest, helmet), a great
 * flash, and the name of the cloth. Purely a scene: the cloth was already given by the server. A click skips it.
 */
public class ClothAssemblyScreen extends Screen {
    private static final int TOTAL = 96;
    /** Tick when each piece locks on: boots, legs, chest, helmet. */
    private static final int[] ARRIVE = {26, 38, 50, 62};
    private static final int FLIGHT = 11;
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
    /** Height on the body (0 feet .. 1 head) where each piece locks on. */
    private static final float[] BODY = {0.06f, 0.35f, 0.62f, 0.92f};

    private final CosmoArmor armor;
    private final ItemStack[] pieces = new ItemStack[4];
    private final float[] fromAngle = new float[4];
    private final float[][] lines = new float[70][3];
    private int ticks = 0;

    public ClothAssemblyScreen(CosmoArmor armor) {
        super(Component.translatable("screen.cosmocraft.cloth_assembly"));
        this.armor = armor;
        var items = new net.minecraft.world.item.Item[] {ModRegistries.CLOTH_BOOTS.get(), ModRegistries.CLOTH_LEGGINGS.get(),
                ModRegistries.CLOTH_CHESTPLATE.get(), ModRegistries.CLOTH_HELMET.get()};
        RandomSource r = RandomSource.create(armor.id().hashCode());
        for (int i = 0; i < 4; i++) {
            pieces[i] = new ItemStack(items[i]);
            pieces[i].set(ModRegistries.ARMOR_ID.get(), armor.id());
            fromAngle[i] = (float) (i * Math.PI / 2 + Math.PI / 4 + (r.nextFloat() - 0.5f) * 0.6f);
        }
        for (float[] l : lines) {
            l[0] = r.nextFloat() * Mth.TWO_PI;     // angle
            l[1] = r.nextFloat();                 // phase
            l[2] = 0.4f + r.nextFloat() * 0.6f;   // length
        }
    }

    @Override
    protected void init() {
        sound(ModSounds.CHARGE_ULTIMATE.get(), 1.0f);
    }

    @Override
    public void tick() {
        ticks++;
        for (int i = 0; i < 4; i++) {
            if (ticks == ARRIVE[i]) {
                sound(ModSounds.ARMOR_ASSEMBLE.get(), 0.9f + i * 0.12f);
            }
        }
        if (ticks == ARRIVE[3] + 4) {
            sound(armor.tier() == ArmorTier.GOLD ? ModSounds.GOLD_FANFARE.get() : ModSounds.ROULETTE_REVEAL.get(), 1.0f);
        }
        var player = Minecraft.getInstance().player;
        if (player != null && ticks < TOTAL - 4) {
            com.cosmocraft.client.render.CosmoGlow.flare(player.getId(), armor.color() & 0xFFFFFF, burn(ticks), 4);
        }
        if (ticks >= TOTAL) {
            onClose();
        }
    }

    /** How strongly the Cosmo burns at a moment of the scene: it grows with each piece, bursts at the end, stays lit. */
    private static float burn(float t) {
        int arrived = 0;
        for (int at : ARRIVE) {
            if (t >= at) {
                arrived++;
            }
        }
        float s = 0.35f + 0.12f * arrived;
        float since = t - (ARRIVE[3] + 3);
        if (since >= 0) {
            s = Math.max(s, 0.75f + 0.25f * Math.max(0, 1 - since / 14f));
        }
        return Mth.clamp(s * Mth.clamp((t - 4) / 10f, 0, 1), 0, 1);
    }

    private void sound(net.minecraft.sounds.SoundEvent s, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, pitch));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        onClose();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        float t = ticks + partial;
        int color = armor.color() & 0xFFFFFF;
        int cx = width / 2, cy = height / 2;
        float in = Mth.clamp(t / 8f, 0, 1), out = Mth.clamp((TOTAL - t) / 8f, 0, 1);
        int dark = (int) (252 * Math.min(in, out));
        g.fill(0, 0, width, height, dark << 24 | 0x04030C);

        // speed lines rushing towards the knight, like the anime
        float reach = (float) Math.hypot(width, height) / 2;
        for (float[] l : lines) {
            float p = (l[1] + t * 0.045f) % 1f;
            float r0 = reach * (1 - p), len = reach * 0.35f * l[2];
            int a = (int) (200 * Math.min(in, out) * (1 - p * 0.6f));
            int c = (l[2] > 0.75f ? 0xFFFFFF : color);
            ray(g, cx, cy, l[0], r0, len, (a << 24) | c);
        }
        // the constellation of the cloth, lighting up behind
        int size = (int) (Math.min(width, height) * 0.8f);
        GuiDraw.constellation(g, armor.constellation(), cx - size / 2, cy - size / 2, size, size, color, Mth.clamp((t - 4) / 20f, 0, 1),
                Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0);

        // the knight in the middle, turning slowly, wearing the pieces that already arrived
        Player player = Minecraft.getInstance().player;
        float modelScale = height * 0.26f;
        float feetY = cy + height * 0.30f;
        if (player != null) {
            float bodyPx = player.getBbHeight() * modelScale;
            float fade = Math.min(in, out);
            GuiAura.draw(g, cx, feetY + bodyPx * 0.14f, modelScale * 2.7f, bodyPx * 1.8f, color, Math.min(1, burn(t) * 1.5f) * fade, t);
            ItemStack[] saved = new ItemStack[4];
            for (int i = 0; i < 4; i++) {
                saved[i] = player.getItemBySlot(SLOTS[i]);
                player.setItemSlot(SLOTS[i], t >= ARRIVE[i] ? pieces[i] : ItemStack.EMPTY);
            }
            float half = player.getBbHeight() / 2f;
            Quaternionf pose = new Quaternionf().rotateZ(Mth.PI).rotateY(Mth.PI + (float) Math.sin(t * 0.04) * 0.6f);
            com.cosmocraft.client.render.CosmoShineLayer.inScreen = true;
            try {
                InventoryScreen.renderEntityInInventory(g, cx, feetY - half * modelScale, modelScale, new Vector3f(0, half, 0), pose, null, player);
            } catch (RuntimeException ignored) {
                // a model that cannot be drawn in a screen: the scene goes on without it
            } finally {
                com.cosmocraft.client.render.CosmoShineLayer.inScreen = false;
                for (int i = 0; i < 4; i++) {
                    player.setItemSlot(SLOTS[i], saved[i]);
                }
            }
        }

        // the pieces flying in, and the flash where each one locks on
        float bodyH = player != null ? player.getBbHeight() * modelScale : height * 0.5f;
        for (int i = 0; i < 4; i++) {
            float k = (t - (ARRIVE[i] - FLIGHT)) / FLIGHT;
            float tx = cx, ty = feetY - bodyH * BODY[i];
            if (k > 0 && k < 1) {
                float ease = 1 - (1 - k) * (1 - k);
                float sx = cx + (float) Math.cos(fromAngle[i]) * reach * 1.1f, sy = cy + (float) Math.sin(fromAngle[i]) * reach * 1.1f;
                float px = Mth.lerp(ease, sx, tx), py = Mth.lerp(ease, sy, ty);
                float angle = (float) Math.atan2(ty - sy, tx - sx);
                // the trail of light behind the piece
                ray(g, px, py, angle + Mth.PI, 0, reach * 0.5f * (1 - ease), 0xB0000000 | color);
                piece(g, px, py, angle + t * 0.3f, 1.4f - 0.5f * ease, color);
            }
            float since = t - ARRIVE[i];
            if (since >= 0 && since < 8) {
                ring(g, tx, ty, 6 + since * 7, (int) (230 * (1 - since / 8f)), color);
            }
        }

        // the great flash and the name of the cloth
        float flash = t - (ARRIVE[3] + 3);
        if (flash >= 0 && flash < 10) {
            int a = (int) (220 * (1 - flash / 10f));
            g.fill(0, 0, width, height, (a << 24) | 0xFFFFFF);
        }
        if (t > ARRIVE[3] + 6) {
            float a = Mth.clamp((t - ARRIVE[3] - 6) / 6f, 0, 1) * out;
            int alpha = Math.max(4, (int) (255 * a)) << 24;
            Component name = armor.displayName().copy().withStyle(armor.tier().formatting(), ChatFormatting.BOLD);
            g.pose().pushPose();
            g.pose().translate(cx, height * 0.07f, 0);
            g.pose().scale(2.6f, 2.6f, 1);
            g.drawCenteredString(font, name, 0, 0, alpha | 0xFFFFFF);
            g.pose().popPose();
            g.drawCenteredString(font, armor.knightName(), cx, (int) (height * 0.07f) + 28, alpha | 0xE8EEF8);
            g.drawCenteredString(font, Component.translatable(armor.tier().translationKey()), cx, (int) (height * 0.07f) + 40, alpha | (armor.tier().color() & 0xFFFFFF));
        }
    }

    /** A thin beam from (x, y) along an angle, from distance r0 for len pixels. */
    private static void ray(GuiGraphics g, float x, float y, float angle, float r0, float len, int argb) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotation(angle));
        g.fill((int) r0, 0, (int) (r0 + len), 1, argb);
        g.pose().popPose();
    }

    /** A piece of cloth in flight: a bright plate with an edge in the color of the Cosmo. */
    private static void piece(GuiGraphics g, float x, float y, float angle, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotation(angle));
        g.pose().scale(scale, scale, 1);
        g.fill(-14, -9, 14, 9, 0xFF000000 | color);
        g.fill(-11, -6, 11, 6, 0xFFF4F6FA);
        g.fill(-11, -6, 11, -3, 0xFFFFFFFF);
        g.fill(-6, 6, 6, 11, 0xFF000000 | color);
        g.pose().popPose();
    }

    /** An expanding ring of light where a piece locks on. */
    private static void ring(GuiGraphics g, float x, float y, float radius, int alpha, int color) {
        int n = 28;
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            int px = Math.round(x + (float) Math.cos(a) * radius), py = Math.round(y + (float) Math.sin(a) * radius);
            g.fill(px - 1, py - 1, px + 2, py + 2, (alpha << 24) | (i % 2 == 0 ? 0xFFFFFF : color));
        }
    }
}
