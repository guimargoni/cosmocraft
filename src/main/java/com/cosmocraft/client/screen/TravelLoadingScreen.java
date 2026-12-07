package com.cosmocraft.client.screen;

import java.util.List;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.armor.CosmoArmors;
import com.cosmocraft.client.KeyBindings;
import com.cosmocraft.client.anim.TechniquePoses;
import com.cosmocraft.client.anim.TechniquePoses.Pose;
import com.cosmocraft.core.ClientConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.entity.ArenaFighter;
import com.cosmocraft.network.Payloads;
import com.mojang.math.Axis;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * Shown during long trips (Athena statues, dungeons): the destination, a still "splash art" scene made with the
 * models of the mod (a Bronze Saint hitting an enemy with a technique, frozen at the impact) and a tip of the game,
 * until the destination is loaded and drawn (never less than a couple of seconds, so the tip can be read).
 */
public class TravelLoadingScreen extends Screen {
    /** Tips: translation key suffix and the key shown in it. */
    private static final Object[][] TIPS = {
            {"techniques", null}, {"technique_levels", null}, {"status", "status"}, {"aura", "cosmo_mode"},
            {"burst", "cosmo_mode"}, {"regen", null}, {"dash", "dash"}, {"potions", null}, {"shop", "shop"},
            {"statues", "map"}, {"respawn", null}, {"marker", null}, {"reroll", null}, {"reroll_choice", null},
            {"pity", null}, {"dungeons", null}, {"seventh_sense", "seventh_sense"}, {"crafting", "crafting"},
            {"armor", "toggle_armor"}, {"colors", null}, {"technique_menu", "techniques"}, {"regions", null},
    };

    private enum Effect { METEOR, DRAGON, DIAMOND, CHAIN, PHOENIX }

    /** A scene: the Bronze Saint (arena fighter style + cloth), its technique and pose, the enemy, how it flies. */
    private record Scene(int style, String cloth, String technique, Pose pose, float progress, int foe, Effect effect,
            float foeLift, float foeTilt) {}

    public static final int SCENE_COUNT = 5;
    private static final Scene[] SCENES = {
            new Scene(0, "pegasus", "pegasus_meteor", Pose.PUNCH, 1f, 1, Effect.METEOR, 0f, 14f),
            new Scene(1, "dragon", "dragon_rising_dragon", Pose.UPPERCUT, 1f, 3, Effect.DRAGON, 0.13f, 30f),
            new Scene(2, "cygnus", "cygnus_diamond_dust", Pose.OVERHEAD, 1f, 4, Effect.DIAMOND, 0f, 10f),
            new Scene(3, "andromeda", "andromeda_nebula_chain", Pose.WHIP, 0.85f, 0, Effect.CHAIN, 0.05f, 12f),
            new Scene(4, "phoenix", "phoenix_phoenix_wing", Pose.OPEN_ARMS, 1f, 2, Effect.PHOENIX, 0.12f, 22f),
    };
    /** Development only: the autotest picks the scene (-1 = random). */
    public static int forceScene = -1;

    private static TravelLoadingScreen current;

    private final Payloads.TravelLoading trip;
    private final int tip;
    private final Scene scene;
    private final long seed;
    private int ticks;
    private int readyAt = -1;
    private LivingEntity hero, foe;
    private Level sceneLevel;

    private TravelLoadingScreen(Payloads.TravelLoading trip) {
        super(Component.translatable("travel.cosmocraft.title"));
        RandomSource random = RandomSource.create();
        this.trip = trip;
        this.tip = random.nextInt(TIPS.length);
        this.scene = SCENES[forceScene >= 0 ? forceScene % SCENES.length : random.nextInt(SCENES.length)];
        this.seed = random.nextLong();
    }

    public static void open(Payloads.TravelLoading trip) {
        if (!ClientConfig.TRAVEL_SCREEN.get()) {
            return;
        }
        if (current != null) {
            current.releasePoses();
        }
        current = new TravelLoadingScreen(trip);
        Minecraft.getInstance().setScreen(current);
    }

    /** The screen of the trip in progress (kept on top of the vanilla "loading terrain" screen), or null. */
    public static TravelLoadingScreen active() {
        return current != null && current.ticks < 20 * 25 ? current : null;
    }

    private static EntityType<?> foeType(int index) {
        return switch (index) {
            case 1 -> ModRegistries.BLACK_KNIGHT.get();
            case 2 -> ModRegistries.BLACK_LEADER.get();
            case 3 -> ModRegistries.SILVER_SOLDIER.get();
            case 4 -> ModRegistries.SILVER_SAINT_LIZARD.get();
            default -> ModRegistries.RENEGADE_SOLDIER.get();
        };
    }

    private int color() {
        CosmoArmor armor = CosmoArmors.get(scene.cloth());
        return armor == null ? 0xE8C766 : armor.color() & 0xFFFFFF;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private void finish() {
        current = null;
        releasePoses();
        minecraft.setScreen(null);
    }

    private void releasePoses() {
        if (hero != null) {
            TechniquePoses.release(hero.getId());
        }
        if (foe != null) {
            TechniquePoses.release(foe.getId());
        }
    }

    @Override
    public void tick() {
        ticks++;
        var player = minecraft.player;
        boolean arrived = player != null && minecraft.level != null
                && minecraft.level.dimension().location().toString().equals(trip.dimension())
                && Mth.square(player.getX() - trip.x()) + Mth.square(player.getZ() - trip.z()) < 32 * 32
                && minecraft.level.hasChunk(player.getBlockX() >> 4, player.getBlockZ() >> 4)
                && minecraft.levelRenderer.isSectionCompiled(player.blockPosition());
        if (arrived && readyAt < 0) {
            readyAt = ticks;
        } else if (!arrived) {
            readyAt = -1;
        }
        int min = (int) Math.round(ClientConfig.TRAVEL_SCREEN_SECONDS.get() * 20);
        if (arrived && ticks >= min && ticks - readyAt >= 6 || ticks > 20 * 20) {
            finish();
        }
    }

    // ---------------- the models of the scene ----------------

    private void ensureModels() {
        Level level = minecraft.level;
        if (level == null || level == sceneLevel && hero != null) {
            return;
        }
        releasePoses();
        sceneLevel = level;
        hero = null;
        foe = null;
        try {
            ArenaFighter h = ModRegistries.ARENA_FIGHTER.get().create(level);
            if (h != null) {
                h.setStyle(scene.style());
                hero = h;
                stance(hero, 130, 0.5f);
                TechniquePoses.hold(hero.getId(), scene.pose(), scene.progress());
            }
            foe = (LivingEntity) foeType(scene.foe()).create(level);
            if (foe != null) {
                stance(foe, 230, 0.35f);
                // thrown back by the blow: the arms fly behind
                TechniquePoses.hold(foe.getId(), Pose.DASH, 1f);
            }
        } catch (RuntimeException e) {
            hero = null;
            foe = null;
        }
    }

    /** Turns the model (three-quarter view) and opens its legs in a fighting stance. */
    private static void stance(LivingEntity e, float yaw, float stride) {
        e.setYRot(yaw);
        e.yRotO = yaw;
        e.yBodyRot = yaw;
        e.yBodyRotO = yaw;
        e.yHeadRot = yaw;
        e.yHeadRotO = yaw;
        e.walkAnimation.update(stride, 1f);
    }

    // ---------------- drawing ----------------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // the whole screen is drawn in render()
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float time = ticks + partialTick;
        g.fillGradient(0, 0, width, height, 0xFF03050F, 0xFF0C1430);
        RandomSource r = RandomSource.create(seed);
        for (int i = 0; i < 70; i++) {
            int x = r.nextInt(Math.max(1, width)), y = r.nextInt(Math.max(1, height));
            g.fill(x, y, x + 1, y + 1, (60 + r.nextInt(150)) << 24 | 0xFFF4D8);
        }

        // title: where the trip goes
        Component title = Component.translatable("travel.cosmocraft.going_to", Component.translatable(trip.destination()));
        g.pose().pushPose();
        g.pose().translate(width / 2f, height * 0.04f, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.drawCenteredString(font, title, 0, 0, GuiDraw.GOLD);
        g.pose().popPose();

        int fw = Math.min(460, width - 24);
        int fh = Math.min(200, (int) (height * 0.56f));
        int fx = (width - fw) / 2, fy = (int) (height * 0.04f) + 17;
        renderScene(g, fx, fy, fw, fh);
        renderTip(g, fy + fh + 5, time);

        // slow fade in
        if (time < 8) {
            g.fill(0, 0, width, height, (int) (255 * (1 - time / 8f)) << 24);
        }
    }

    /** The still scene, inside a golden frame. */
    private void renderScene(GuiGraphics g, int fx, int fy, int fw, int fh) {
        ensureModels();
        int color = color();
        RandomSource r = RandomSource.create(seed ^ 0x5EEDL);
        float scale = fh * 0.34f;
        float heroX = fx + fw * 0.27f, heroFeet = fy + fh * 0.93f;
        float foeX = fx + fw * 0.75f, foeFeet = fy + fh * (0.9f - scene.foeLift());
        float handX = heroX + scale * 0.55f, handY = heroFeet - scale * 1.35f;
        float hitX = foeX - scale * 0.25f, hitY = foeFeet - scale * 1.15f;

        g.enableScissor(fx + 1, fy + 1, fx + fw - 1, fy + fh - 1);
        // sky: the color of the Cosmo on the side of the Saint, darkness on the side of the enemy
        g.fillGradient(fx, fy, fx + fw, fy + fh, 0xFF070A18, 0xFF121A36);
        for (int i = 0; i < fw; i += 3) {
            int a = (int) (70 * Math.pow(1 - i / (float) fw, 1.6));
            g.fill(fx + i, fy, fx + i + 3, fy + fh, a << 24 | color);
        }
        for (int i = 0; i < 60; i++) {
            int x = fx + r.nextInt(fw), y = fy + r.nextInt(fh);
            g.fill(x, y, x + 1, y + 1, (80 + r.nextInt(170)) << 24 | 0xFFFFFF);
        }
        CosmoArmor armor = CosmoArmors.get(scene.cloth());
        if (armor != null) {
            GuiDraw.constellation(g, armor.constellation(), fx + 14, fy + 10, (int) (fw * 0.36f), (int) (fh * 0.5f), color, 1f, 0);
        }
        // speed lines out of the impact
        for (int i = 0; i < 46; i++) {
            float a = r.nextFloat() * Mth.TWO_PI;
            ray(g, hitX, hitY, a, fw, 1, (18 + r.nextInt(26)) << 24 | color, scale * 0.6f);
        }
        // the Sanctuary far away: broken columns and the ground
        int ground = (int) (fy + fh * 0.93f);
        for (int i = 0; i < 9; i++) {
            int cx = fx + 10 + i * fw / 9 + r.nextInt(14);
            int ch = (int) (fh * (0.18f + r.nextFloat() * 0.28f));
            g.fill(cx, ground - ch, cx + 7, ground, 0xFF0A0E1E);
            g.fill(cx - 2, ground - ch, cx + 9, ground - ch + 3, 0xFF0A0E1E);
        }
        g.fill(fx, ground, fx + fw, fy + fh, 0xFF05070F);
        g.fill(fx, ground, fx + fw, ground + 1, 0x60E8C766);

        // aura behind the Saint
        glow(g, heroX, heroFeet - scale * 0.95f, color, (int) (scale * 1.25f));
        if (scene.effect() == Effect.PHOENIX) {
            phoenixWings(g, heroX, heroFeet - scale * 1.45f, scale, r);
        }

        // the two fighters
        drawModel(g, hero, heroX, heroFeet, scale, 0);
        drawModel(g, foe, foeX, foeFeet, scale * 0.92f, scene.foeTilt());

        // the technique, in front of the models
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        switch (scene.effect()) {
            case METEOR -> meteors(g, handX, handY, hitX, hitY, scale, color, r);
            case DRAGON -> dragon(g, handX, handY - scale * 0.5f, hitX, hitY, scale, color);
            case DIAMOND -> diamondDust(g, handX, handY, hitX, hitY, scale, r);
            case CHAIN -> chain(g, handX, handY - scale * 0.2f, hitX, hitY, scale, color);
            case PHOENIX -> fireWave(g, handX, handY, hitX, hitY, scale, r);
        }
        impact(g, hitX, hitY, scale, color, r);
        // name of the technique, like the title card of the anime
        Component name = Component.translatable("technique.cosmocraft." + scene.technique());
        g.pose().pushPose();
        g.pose().translate(fx + fw - 12, fy + 10, 0);
        g.pose().scale(1.7f, 1.7f, 1);
        int w = font.width(name);
        g.drawString(font, name, -w, 0, 0xFF000000 | mix(color, 0xFFFFFF, 0.35f), true);
        g.pose().popPose();
        g.pose().popPose();
        g.disableScissor();

        // golden frame
        GuiDraw.outline(g, fx, fy, fw, fh, GuiDraw.GOLD);
        GuiDraw.outline(g, fx + 2, fy + 2, fw - 4, fh - 4, GuiDraw.GOLD_DARK);
    }

    private void drawModel(GuiGraphics g, LivingEntity e, float x, float feetY, float scale, float tilt) {
        // While the game changes worlds it draws this screen from inside a network task. A GeckoLib armor drawn then
        // for the first time loads its glow texture by asking the render thread and waiting for it: the render thread is
        // the one waiting, and the game froze for good (seen entering the Silver Ruins). Those frames go without models.
        if (e == null || ((com.cosmocraft.mixin.EventLoopAccessor) Minecraft.getInstance()).cosmocraft$runningTask()) {
            return;
        }
        float half = e.getBbHeight() / 2f;
        Quaternionf pose = new Quaternionf().rotateZ(Mth.PI + tilt * Mth.DEG_TO_RAD);
        try {
            InventoryScreen.renderEntityInInventory(g, x, feetY - half * scale, scale, new Vector3f(0, half, 0), pose, null, e);
        } catch (RuntimeException ignored) {
            // a model that cannot be drawn in a screen: the scene goes on without it
        }
    }

    // ---------------- pieces of light ----------------

    /** A straight beam from (x, y) at an angle, starting {@code skip} px away. */
    private static void ray(GuiGraphics g, float x, float y, float angle, float length, int thickness, int argb, float skip) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotation(angle));
        g.fill((int) skip, -thickness / 2, (int) (skip + length), thickness - thickness / 2, argb);
        g.pose().popPose();
    }

    private static void square(GuiGraphics g, float x, float y, float size, float angle, int argb) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotation(angle));
        int s = Math.max(1, Math.round(size));
        g.fill(-s, -s, s, s, argb);
        g.pose().popPose();
    }

    /** A soft oval of light: rows whose width follows an ellipse, several layers from wide and faint to small. */
    private static void glow(GuiGraphics g, float x, float y, int color, int radius) {
        for (int layer = 0; layer < 5; layer++) {
            int ry = radius - layer * radius / 6, rx = ry * 3 / 5;
            for (int dy = -ry; dy <= ry; dy++) {
                int w = (int) (rx * Math.sqrt(1 - (dy / (double) ry) * (dy / (double) ry)));
                g.fill((int) x - w, (int) y + dy, (int) x + w, (int) y + dy + 1, 12 << 24 | color);
            }
        }
    }

    private static void disc(GuiGraphics g, float x, float y, float radius, int argb) {
        int rad = Math.max(1, Math.round(radius));
        for (int dy = -rad; dy <= rad; dy++) {
            int w = (int) Math.sqrt(rad * rad - dy * dy);
            g.fill((int) x - w, (int) y + dy, (int) x + w + 1, (int) y + dy + 1, argb);
        }
    }

    private static int mix(int a, int b, float t) {
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255), gr = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255), bl = (int) Mth.lerp(t, a & 255, b & 255);
        return r << 16 | gr << 8 | bl;
    }

    /** Pegasus Meteor: a rain of light streaks from the fist to the enemy. */
    private static void meteors(GuiGraphics g, float x1, float y1, float x2, float y2, float scale, int color, RandomSource r) {
        float angle = (float) Math.atan2(y2 - y1, x2 - x1);
        float nx = -Mth.sin(angle), ny = Mth.cos(angle);
        for (int i = 0; i < 60; i++) {
            float t = r.nextFloat();
            float spread = (r.nextFloat() - 0.5f) * scale * (0.3f + t * 1.3f);
            float x = Mth.lerp(t, x1, x2) + nx * spread, y = Mth.lerp(t, y1, y2) + ny * spread;
            float len = 8 + r.nextFloat() * 22;
            ray(g, x, y, angle + Mth.PI, len, 2, 0x90000000 | mix(color, 0xFFFFFF, r.nextFloat() * 0.6f), 0);
            square(g, x, y, 1.5f, Mth.PI / 4, 0xFFFFFFFF);
        }
    }

    /** Rising Dragon: a green dragon of light climbing from the fist to the enemy. */
    private static void dragon(GuiGraphics g, float x1, float y1, float x2, float y2, float scale, int color) {
        int n = 34;
        for (int i = 0; i <= n; i++) {
            float s = i / (float) n;
            float x = Mth.lerp(s, x1, x2) + Mth.sin(s * Mth.PI * 3) * scale * 0.18f;
            float y = Mth.lerp(s, y1 + scale * 0.4f, y2) - Mth.sin(s * Mth.PI) * scale * 0.7f;
            float rad = Mth.lerp(s, scale * 0.12f, scale * 0.24f);
            disc(g, x, y, rad * 1.6f, 0x30000000 | color);
            disc(g, x, y, rad, 0xA0000000 | color);
            disc(g, x, y, rad * 0.45f, 0xC0FFFFFF);
            if (i == n) {
                // the head: two horns and the eye
                ray(g, x, y, -2.4f, scale * 0.5f, 3, 0xE0000000 | color, rad * 0.6f);
                ray(g, x, y, -1.9f, scale * 0.42f, 3, 0xE0000000 | color, rad * 0.6f);
                disc(g, x - rad * 0.3f, y - rad * 0.3f, 2, 0xFFFFF27A);
            }
        }
    }

    /** Diamond Dust: a cone of ice crystals. */
    private static void diamondDust(GuiGraphics g, float x1, float y1, float x2, float y2, float scale, RandomSource r) {
        float angle = (float) Math.atan2(y2 - y1, x2 - x1);
        float nx = -Mth.sin(angle), ny = Mth.cos(angle);
        for (int i = 0; i < 26; i++) {
            float t = r.nextFloat();
            ray(g, Mth.lerp(t, x1, x2), Mth.lerp(t, y1, y2) + (r.nextFloat() - 0.5f) * scale * t, angle, scale * 0.3f, 3, 0x30CFF4FF, 0);
        }
        for (int i = 0; i < 90; i++) {
            float t = r.nextFloat();
            float spread = (r.nextFloat() - 0.5f) * scale * (0.2f + t * 1.5f);
            float x = Mth.lerp(t, x1, x2) + nx * spread, y = Mth.lerp(t, y1, y2) + ny * spread;
            int c = r.nextBoolean() ? 0xFFFFFF : 0xBFEFFF;
            square(g, x, y, 1 + r.nextFloat() * 2.2f, Mth.PI / 4, 0xD0000000 | c);
        }
    }

    /** Nebula Chain: a chain of links flying to the enemy, with the triangle at its tip. */
    private static void chain(GuiGraphics g, float x1, float y1, float x2, float y2, float scale, int color) {
        int n = 26;
        float px = x1, py = y1;
        for (int i = 1; i <= n; i++) {
            float s = i / (float) n;
            float x = Mth.lerp(s, x1, x2), y = Mth.lerp(s, y1, y2) - Mth.sin(s * Mth.PI) * scale * 0.35f;
            float a = (float) Math.atan2(y - py, x - px);
            int c = i % 2 == 0 ? color : 0xFFD6EE;
            square(g, x, y, i % 2 == 0 ? 3 : 2.2f, a + (i % 2 == 0 ? Mth.PI / 4 : 0), 0xF0000000 | c);
            if (i == n) {
                for (int k = 0; k < 7; k++) {
                    ray(g, x, y, a, 3, 9 - k, 0xFF000000 | mix(color, 0xFFFFFF, 0.5f), k * 2);
                }
            }
            px = x;
            py = y;
        }
    }

    /** Phoenix Wing: wings of fire behind the Saint. */
    private static void phoenixWings(GuiGraphics g, float x, float y, float scale, RandomSource r) {
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 11; i++) {
                float a = (side < 0 ? Mth.PI : 0) + side * (-0.25f - i * 0.11f);
                float len = scale * (0.9f + i * 0.08f) * (0.85f + r.nextFloat() * 0.3f);
                ray(g, x, y, a, len, 6, 0x70FF6A1A, 4);
                ray(g, x, y, a, len * 0.75f, 3, 0xA0FFB040, 4);
                ray(g, x, y, a, len * 0.45f, 1, 0xC0FFF2A0, 4);
            }
        }
    }

    /** The storm of fire thrown by the Phoenix. */
    private static void fireWave(GuiGraphics g, float x1, float y1, float x2, float y2, float scale, RandomSource r) {
        for (int i = 0; i < 70; i++) {
            float t = r.nextFloat();
            float x = Mth.lerp(t, x1, x2), y = Mth.lerp(t, y1, y2) + (r.nextFloat() - 0.5f) * scale * (0.2f + t);
            int c = r.nextFloat() < 0.3f ? 0xFFF2A0 : r.nextBoolean() ? 0xFF8A2A : 0xFF5A14;
            disc(g, x, y, 1 + r.nextFloat() * scale * 0.08f, 0xB0000000 | c);
        }
    }

    /** The flash of the blow on the enemy. */
    private static void impact(GuiGraphics g, float x, float y, float scale, int color, RandomSource r) {
        disc(g, x, y, scale * 0.55f, 0x40000000 | color);
        for (int i = 0; i < 16; i++) {
            float a = i * Mth.TWO_PI / 16 + r.nextFloat() * 0.2f;
            float len = scale * (0.3f + r.nextFloat() * 0.6f);
            ray(g, x, y, a, len, 2, 0xD0000000 | (i % 2 == 0 ? 0xFFFFFF : color), 2);
        }
        disc(g, x, y, scale * 0.2f, 0xE0FFFFFF);
    }

    // ---------------- the tip ----------------

    private void renderTip(GuiGraphics g, int top, float time) {
        int w = Math.min(380, width - 30);
        int x = (width - w) / 2;
        Object[] entry = TIPS[tip];
        Component key = entry[1] == null ? Component.empty() : keyName((String) entry[1]);
        Component text = entry[0].equals("techniques")
                ? Component.translatable("tip.cosmocraft.techniques", keyName(KeyBindings.TECHNIQUES[0]), keyName(KeyBindings.TECHNIQUES[1]),
                        keyName(KeyBindings.TECHNIQUES[2]), keyName(KeyBindings.TECHNIQUES[3]), keyName(KeyBindings.TECHNIQUES[4]))
                : Component.translatable("tip.cosmocraft." + entry[0], key);
        List<FormattedCharSequence> lines = font.split(text, w - 20);
        int h = 24 + lines.size() * 10 + 14;
        int y = Math.min(top, height - 4 - h);
        GuiDraw.framedPanel(g, x, y, w, h);
        g.drawCenteredString(font, Component.translatable("travel.cosmocraft.tip"), width / 2, y + 9, GuiDraw.GOLD);
        for (int i = 0; i < lines.size(); i++) {
            g.drawCenteredString(font, lines.get(i), width / 2, y + 22 + i * 10, GuiDraw.MARBLE);
        }
        // loading bar: fills up while the destination loads
        int min = (int) Math.round(ClientConfig.TRAVEL_SCREEN_SECONDS.get() * 20);
        float progress = Math.min(time / min, readyAt >= 0 ? 1f : 0.9f);
        GuiDraw.bar(g, x + 20, y + h - 12, w - 40, 3, progress, GuiDraw.GOLD_DARK, GuiDraw.GOLD);
    }

    private static Component keyName(String id) {
        for (KeyMapping k : new KeyMapping[] {KeyBindings.STATUS, KeyBindings.COSMO_MODE, KeyBindings.DASH, KeyBindings.SHOP, KeyBindings.MAP,
                KeyBindings.SEVENTH_SENSE, KeyBindings.CRAFTING, KeyBindings.TOGGLE_ARMOR, KeyBindings.TECHNIQUE_MENU}) {
            if (k.getName().equals("key.cosmocraft." + id)) {
                return keyName(k);
            }
        }
        return Component.literal(id);
    }

    private static Component keyName(KeyMapping k) {
        return Component.literal("[").append(k.getTranslatedKeyMessage()).append("]").withStyle(net.minecraft.ChatFormatting.YELLOW);
    }
}
