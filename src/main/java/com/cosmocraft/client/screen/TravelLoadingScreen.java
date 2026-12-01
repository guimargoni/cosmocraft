package com.cosmocraft.client.screen;

import java.util.ArrayList;
import java.util.List;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.cosmocraft.client.KeyBindings;
import com.cosmocraft.core.ClientConfig;
import com.cosmocraft.core.ModRegistries;
import com.cosmocraft.entity.ArenaFighter;
import com.cosmocraft.network.Payloads;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * Shown during long trips (Athena statues, dungeons): a starry night, the destination, a tip of the game and two
 * characters of the mod fighting in Minecraft style, until the destination is loaded and drawn (never less than a
 * couple of seconds, so the tip can be read). It also hides the moment the world around the player is still empty.
 */
public class TravelLoadingScreen extends Screen {
    /** Tips: translation key suffix and the keys shown in it. */
    private static final Object[][] TIPS = {
            {"techniques", null}, {"technique_levels", null}, {"status", "status"}, {"aura", "cosmo_mode"},
            {"burst", "cosmo_mode"}, {"regen", null}, {"dash", "dash"}, {"potions", null}, {"shop", "shop"},
            {"statues", "map"}, {"respawn", null}, {"marker", null}, {"reroll", null}, {"reroll_choice", null},
            {"pity", null}, {"dungeons", null}, {"seventh_sense", "seventh_sense"}, {"crafting", "crafting"},
            {"armor", "toggle_armor"}, {"colors", null}, {"technique_menu", "techniques"}, {"regions", null},
    };
    /** Heroes: cloth style of the arena fighter and its Cosmo color. */
    private static final int[] HERO_COLORS = {0x7FD8FF, 0x3DDC84, 0xCFF4FF, 0xFF7FC8, 0xFF8A2A};
    private static final int CYCLE = 64;

    private static TravelLoadingScreen current;

    private final Payloads.TravelLoading trip;
    private final RandomSource random = RandomSource.create();
    private final int tip;
    private final int heroStyle;
    private final int foeIndex;
    private final float[][] stars = new float[90][3];
    private final List<Spark> sparks = new ArrayList<>();
    private int ticks;
    private int readyAt = -1;
    private float shake;
    private LivingEntity hero, foe;
    private Level fightLevel;
    private float heroX, foeX, heroHit, foeHit;

    private TravelLoadingScreen(Payloads.TravelLoading trip) {
        super(Component.translatable("travel.cosmocraft.title"));
        this.trip = trip;
        this.tip = random.nextInt(TIPS.length);
        this.heroStyle = random.nextInt(HERO_COLORS.length);
        this.foeIndex = random.nextInt(foes().length);
        for (float[] s : stars) {
            s[0] = random.nextFloat();
            s[1] = random.nextFloat();
            s[2] = random.nextFloat() * Mth.TWO_PI;
        }
    }

    public static void open(Payloads.TravelLoading trip) {
        if (!ClientConfig.TRAVEL_SCREEN.get()) {
            return;
        }
        current = new TravelLoadingScreen(trip);
        Minecraft.getInstance().setScreen(current);
    }

    /** The screen of the trip in progress (kept on top of the vanilla "loading terrain" screen), or null. */
    public static TravelLoadingScreen active() {
        return current != null && current.ticks < 20 * 25 ? current : null;
    }

    /** Opponents: entity type and Cosmo color. */
    private static Object[][] foes() {
        return new Object[][] {
                {ModRegistries.RENEGADE_SOLDIER.get(), 0xC9B48A}, {ModRegistries.BLACK_KNIGHT.get(), 0x8A3CFF},
                {ModRegistries.BLACK_LEADER.get(), 0xB04CFF}, {ModRegistries.SILVER_SOLDIER.get(), 0xC8D2E6},
                {ModRegistries.SILVER_SAINT_LIZARD.get(), 0xE6E6FF}, {ModRegistries.APPRENTICE_HUNTER.get(), 0xFFB060},
        };
    }

    private int heroColor() {
        return HERO_COLORS[heroStyle];
    }

    private int foeColor() {
        return (int) foes()[foeIndex][1];
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    /** Closes the screen for good. */
    private void finish() {
        current = null;
        minecraft.setScreen(null);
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
            return;
        }
        tickFight();
    }

    // ---------------- the fight ----------------

    private void ensureFighters() {
        Level level = minecraft.level;
        if (level == null || level == fightLevel && hero != null) {
            return;
        }
        fightLevel = level;
        hero = null;
        foe = null;
        try {
            ArenaFighter h = ModRegistries.ARENA_FIGHTER.get().create(level);
            if (h != null) {
                h.setStyle(heroStyle);
                hero = h;
            }
            foe = (LivingEntity) ((EntityType<?>) foes()[foeIndex][0]).create(level);
        } catch (RuntimeException e) {
            hero = null;
            foe = null;
        }
    }

    /** Timeline of one round (ticks): run in, three blows, charge, blast flies, impact, back to the start. */
    private static final int RUN = 10, BLOWS = 34, CHARGE = 44, BLAST = 50, IMPACT = 50, BLOW = 8;

    private void tickFight() {
        ensureFighters();
        int t = ticks % CYCLE;
        boolean heroBlast = (ticks / CYCLE) % 2 == 0;
        heroHit = Math.max(0, heroHit - 1);
        foeHit = Math.max(0, foeHit - 1);
        shake = Math.max(0, shake - 1);
        // impacts of the blows (the two take turns)
        if (t >= RUN && t < BLOWS && (t - RUN) % BLOW == 3) {
            boolean heroStrikes = ((t - RUN) / BLOW) % 2 == 0;
            impact(heroStrikes ? foeHit() : heroHitSide(), heroStrikes ? heroColor() : foeColor(), 12, 2.4f);
            if (heroStrikes) {
                foeHit = 8;
            } else {
                heroHit = 8;
            }
            shake = 3;
        }
        // charge: Cosmo gathers around the one who will blast
        if (t >= BLOWS && t < CHARGE) {
            float cx = heroBlast ? heroX : foeX;
            int color = heroBlast ? heroColor() : foeColor();
            for (int i = 0; i < count(4); i++) {
                float a = random.nextFloat() * Mth.TWO_PI;
                float r = 30 + random.nextFloat() * 12;
                sparks.add(new Spark(cx + Mth.cos(a) * r, -32 + Mth.sin(a) * r * 1.2f, -Mth.cos(a) * 2.6f, -Mth.sin(a) * 3.0f, 10, color, 2));
            }
        }
        // the blast flies and explodes
        if (t >= CHARGE && t < BLAST) {
            float from = heroBlast ? heroX + 16 : foeX - 16, to = heroBlast ? foeX : heroX;
            float x = Mth.lerp((t - CHARGE) / (float) (BLAST - CHARGE), from, to);
            int color = heroBlast ? heroColor() : foeColor();
            for (int i = 0; i < count(6); i++) {
                sparks.add(new Spark(x + random.nextFloat() * 6 - 3, -36 + random.nextFloat() * 8 - 4,
                        (heroBlast ? -1 : 1) * random.nextFloat() * 1.8f, random.nextFloat() - 0.5f, 9, i % 4 == 0 ? 0xFFFFFF : color, 3));
            }
        }
        if (t == IMPACT) {
            impact(heroBlast ? foeX : heroX, heroBlast ? heroColor() : foeColor(), 36, 5f);
            if (heroBlast) {
                foeHit = 10;
            } else {
                heroHit = 10;
            }
            shake = 7;
        }
        sparks.removeIf(Spark::tick);
        animate(hero, t, true, heroBlast);
        animate(foe, t, false, heroBlast);
    }

    private float foeHit() {
        return (heroX + foeX) / 2 + 8;
    }

    private float heroHitSide() {
        return (heroX + foeX) / 2 - 8;
    }

    private int count(int n) {
        return Math.max(1, Math.round(n * ClientConfig.particles(true)));
    }

    private void impact(float x, int color, int n, float speed) {
        for (int i = 0; i < count(n); i++) {
            float a = random.nextFloat() * Mth.TWO_PI;
            float s = speed * (0.4f + random.nextFloat());
            sparks.add(new Spark(x, -36, Mth.cos(a) * s, Mth.sin(a) * s, 10 + random.nextInt(8), i % 3 == 0 ? 0xFFFFFF : color, 2 + random.nextInt(2)));
        }
    }

    /** Position (px from the center of the stage) and body animation of one fighter at this tick of the round. */
    private void animate(LivingEntity e, int t, boolean isHero, boolean heroBlast) {
        float start = isHero ? -110 : 110, close = isHero ? -24 : 24;
        boolean blaster = isHero == heroBlast;
        float x;
        boolean running = false;
        if (t < RUN) {
            x = Mth.lerp(t / (float) RUN, start, close);
            running = true;
        } else if (t < BLOWS) {
            x = close;
        } else if (t < IMPACT) {
            // the one who blasts jumps back a bit before throwing
            x = blaster ? Mth.lerp(Math.min(1, (t - BLOWS) / 4f), close, close * 2.4f) : close;
        } else {
            float knocked = blaster ? close * 2.4f : start * 0.85f;
            float hold = IMPACT + 5;
            x = t < hold ? Mth.lerp((t - IMPACT) / 5f, blaster ? close * 2.4f : close, knocked)
                    : Mth.lerp((t - hold) / (float) (CYCLE - hold), knocked, start);
            running = t >= hold;
        }
        if (isHero) {
            heroX = x;
        } else {
            foeX = x;
        }
        if (e == null) {
            return;
        }
        e.tickCount++;
        e.walkAnimation.update(running ? 1.0f : 0.0f, 0.4f);
        // swing: the blows, and the throw of the blast
        float swing = 0;
        if (t >= RUN && t < BLOWS) {
            int phase = (t - RUN) % BLOW;
            boolean mine = (((t - RUN) / BLOW) % 2 == 0) == isHero;
            swing = mine && phase < 6 ? phase / 6f : 0;
        } else if (t >= CHARGE - 2 && t < CHARGE + 4 && blaster) {
            swing = (t - CHARGE + 2) / 6f;
        }
        e.oAttackAnim = e.attackAnim;
        e.attackAnim = swing;
        e.swinging = swing > 0;
        e.swingingArm = InteractionHand.MAIN_HAND;
        e.hurtTime = (int) (isHero ? heroHit : foeHit);
        // three-quarter view: facing the other one, turned a little toward the camera
        float yaw = isHero ? 130 : 230;
        e.setYRot(yaw);
        e.yRotO = yaw;
        e.yBodyRot = yaw;
        e.yBodyRotO = yaw;
        e.yHeadRot = yaw;
        e.yHeadRotO = yaw;
        e.setXRot(0);
        e.xRotO = 0;
    }

    // ---------------- drawing ----------------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // the whole screen is drawn in render()
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float time = ticks + partialTick;
        // night sky with twinkling stars
        g.fillGradient(0, 0, width, height, 0xFF03050F, 0xFF101A3A);
        for (float[] s : stars) {
            float tw = 0.5f + 0.5f * Mth.sin(time * 0.12f + s[2]);
            int a = (int) (60 + 170 * tw);
            int x = (int) (s[0] * width), y = (int) (s[1] * height * 0.8f);
            g.fill(x, y, x + 1, y + 1, a << 24 | 0xFFF4D8);
            if (tw > 0.92f) {
                g.fill(x - 1, y, x + 2, y + 1, (a / 3) << 24 | 0xFFF4D8);
                g.fill(x, y - 1, x + 1, y + 2, (a / 3) << 24 | 0xFFF4D8);
            }
        }

        // title: where the trip goes
        Component dest = Component.translatable(trip.destination());
        Component title = Component.translatable("travel.cosmocraft.going_to", dest);
        g.pose().pushPose();
        g.pose().translate(width / 2f, height * 0.09f, 0);
        g.pose().scale(1.6f, 1.6f, 1);
        g.drawCenteredString(font, title, 0, 0, GuiDraw.GOLD);
        g.pose().popPose();

        renderFight(g, time, partialTick);
        renderTip(g, time);

        // slow fade in
        if (time < 8) {
            int a = (int) (255 * (1 - time / 8f));
            g.fill(0, 0, width, height, a << 24);
        }
    }

    private void renderFight(GuiGraphics g, float time, float partialTick) {
        int cx = width / 2;
        int ground = (int) (height * 0.56f);
        int ox = 0, oy = 0;
        if (shake > 0 && ClientConfig.SCREEN_SHAKE.get()) {
            float s = (float) (shake * 0.6f * ClientConfig.SHAKE_STRENGTH.get());
            ox = Math.round((random.nextFloat() - 0.5f) * 2 * s);
            oy = Math.round((random.nextFloat() - 0.5f) * 2 * s);
        }
        // the stage: a marble floor fading into the dark
        int half = Math.min(170, width / 2 - 10);
        for (int i = 0; i < 10; i++) {
            int a = 150 - i * 14;
            g.fill(cx - half + ox, ground + i + oy, cx + half + ox, ground + i + 1 + oy, a << 24 | 0xBFB6A6);
        }
        g.fill(cx - half + ox, ground + oy, cx + half + ox, ground + 1 + oy, 0xFFE8C766);
        // soft Cosmo glow behind each fighter
        glow(g, cx + (int) heroX + ox, ground - 36 + oy, heroColor(), 44);
        glow(g, cx + (int) foeX + ox, ground - 36 + oy, foeColor(), 44);

        float scale = 38;
        drawFighter(g, hero, cx + heroX + ox, ground + oy, scale);
        drawFighter(g, foe, cx + foeX + ox, ground + oy, scale);

        // sparks over the fighters
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        for (Spark s : sparks) {
            float life = s.life / (float) s.max;
            int a = (int) (255 * Mth.clamp(life * 1.4f, 0, 1));
            int x = Math.round(cx + s.x + s.vx * partialTick) + ox, y = Math.round(ground + s.y + s.vy * partialTick) + oy;
            g.fill(x, y, x + s.size, y + s.size, a << 24 | (s.color & 0xFFFFFF));
        }
        g.pose().popPose();
    }

    /** A soft oval of light: rows whose width follows an ellipse, several layers from wide and faint to small. */
    private static void glow(GuiGraphics g, int x, int y, int color, int r) {
        for (int layer = 0; layer < 4; layer++) {
            int ry = r - layer * r / 5, rx = ry * 3 / 5;
            for (int dy = -ry; dy <= ry; dy++) {
                int w = (int) (rx * Math.sqrt(1 - (dy / (double) ry) * (dy / (double) ry)));
                g.fill(x - w, y + dy, x + w, y + dy + 1, 9 << 24 | (color & 0xFFFFFF));
            }
        }
    }

    private void drawFighter(GuiGraphics g, LivingEntity e, float x, float feetY, float scale) {
        if (e == null) {
            return;
        }
        float half = e.getBbHeight() / 2f;
        Quaternionf pose = new Quaternionf().rotateZ(Mth.PI);
        try {
            InventoryScreen.renderEntityInInventory(g, x, feetY - half * scale, scale, new Vector3f(0, half, 0), pose, null, e);
        } catch (RuntimeException ignored) {
            // a model that cannot be drawn in a screen: the fight goes on with the other one
        }
    }

    private void renderTip(GuiGraphics g, float time) {
        int w = Math.min(340, width - 30);
        int x = (width - w) / 2;
        Object[] entry = TIPS[tip];
        Component key = entry[1] == null ? Component.empty() : keyName((String) entry[1]);
        Component text = entry[0].equals("techniques")
                ? Component.translatable("tip.cosmocraft.techniques", keyName(KeyBindings.TECHNIQUES[0]), keyName(KeyBindings.TECHNIQUES[1]),
                        keyName(KeyBindings.TECHNIQUES[2]), keyName(KeyBindings.TECHNIQUES[3]), keyName(KeyBindings.TECHNIQUES[4]))
                : Component.translatable("tip.cosmocraft." + entry[0], key);
        List<FormattedCharSequence> lines = font.split(text, w - 20);
        int h = 26 + lines.size() * 10 + 16;
        int y = (int) (height * 0.66f);
        if (y + h > height - 4) {
            y = height - 4 - h;
        }
        GuiDraw.framedPanel(g, x, y, w, h);
        g.drawCenteredString(font, Component.translatable("travel.cosmocraft.tip"), width / 2, y + 10, GuiDraw.GOLD);
        for (int i = 0; i < lines.size(); i++) {
            g.drawCenteredString(font, lines.get(i), width / 2, y + 24 + i * 10, GuiDraw.MARBLE);
        }
        // loading bar: fills up while the destination loads
        int min = (int) Math.round(ClientConfig.TRAVEL_SCREEN_SECONDS.get() * 20);
        float progress = Math.min(time / min, readyAt >= 0 ? 1f : 0.9f);
        int bw = w - 40;
        GuiDraw.bar(g, x + 20, y + h - 13, bw, 3, progress, GuiDraw.GOLD_DARK, GuiDraw.GOLD);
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

    /** A square of light that flies and fades (positions in px from the stage center and the floor). */
    private static final class Spark {
        float x, y, vx, vy;
        int life;
        final int max, color, size;

        Spark(float x, float y, float vx, float vy, int life, int color, int size) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.life = life;
            this.max = life;
            this.color = color;
            this.size = size;
        }

        /** Moves one tick; true when it is gone. */
        boolean tick() {
            x += vx;
            y += vy;
            vx *= 0.9f;
            vy *= 0.9f;
            return --life <= 0;
        }
    }
}
