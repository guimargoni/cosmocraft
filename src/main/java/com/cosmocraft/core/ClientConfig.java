package com.cosmocraft.core;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client-only visual options. */
public final class ClientConfig {
    public enum ParticleQuality {
        LOW(0.3f), MEDIUM(0.65f), HIGH(1.0f);

        public final float factor;

        ParticleQuality(float factor) {
            this.factor = factor;
        }
    }

    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.EnumValue<ParticleQuality> PARTICLE_QUALITY = B
            .comment("Particle amount of the techniques")
            .defineEnum("particleQuality", ParticleQuality.HIGH);
    public static final ModConfigSpec.BooleanValue SCREEN_SHAKE = B
            .comment("Screen shake on impacts")
            .define("screenShake", true);
    public static final ModConfigSpec.DoubleValue SHAKE_STRENGTH = B
            .defineInRange("shakeStrength", 1.0, 0.0, 3.0);
    public static final ModConfigSpec.BooleanValue REDUCE_OTHERS_EFFECTS = B
            .comment("Fewer particles for techniques of other players")
            .define("reduceOtherPlayersEffects", false);
    public static final ModConfigSpec.BooleanValue SHOW_ULTIMATE_TITLE = B
            .comment("Big technique name on screen when using an ultimate")
            .define("showUltimateTitle", true);
    public static final ModConfigSpec.BooleanValue HIDE_VANILLA_HEALTH = B
            .comment("Hide vanilla hearts and armor (the Cosmocraft HUD shows health)")
            .define("hideVanillaHealth", true);
    public static final ModConfigSpec.BooleanValue DOUBLE_TAP_SNEAK_DASH = B
            .comment("Dash by tapping sneak twice")
            .define("doubleTapSneakDash", true);

    public static final ModConfigSpec.BooleanValue COSMO_BLOOM = B
            .comment("Soft glow (bloom) around the Cosmo effects. Turn off on weak computers.")
            .define("cosmoBloom", true);

    public static final ModConfigSpec.BooleanValue SCREEN_FLASH = B
            .comment("Screen flashes, colored vignette and darker world during ultimates")
            .define("screenFlash", true);

    public static final ModConfigSpec.BooleanValue SHOW_MOB_HEALTH = B
            .comment("Health bar with name above hostile mobs")
            .define("showMobHealth", true);
    public static final ModConfigSpec.BooleanValue MARKER_EDGE_ARROW = B
            .comment("Arrow at the screen edge when the quest destination is out of view")
            .define("markerEdgeArrow", true);

    public static final ModConfigSpec.BooleanValue ARMOR_CUTSCENE = B
            .comment("Scene of the cloth assembling on the body when you get a new cloth")
            .define("armorCutscene", true);

    public static final ModConfigSpec.BooleanValue MUSIC = B
            .comment("Music of the mod: Rodorio, the Sanctuary and the 12 Houses, and the boss fights (volume: the Music slider)")
            .define("music", true);

    public static final ModConfigSpec.BooleanValue TRAVEL_SCREEN = B
            .comment("Loading screen with tips and a little fight during long trips (statues, dungeons)")
            .define("travelLoadingScreen", true);
    public static final ModConfigSpec.DoubleValue TRAVEL_SCREEN_SECONDS = B
            .comment("Shortest time the travel loading screen stays, in seconds (time to read the tip)")
            .defineInRange("travelLoadingScreenSeconds", 3.0, 0.0, 15.0);

    public static final ModConfigSpec.BooleanValue CUSTOM_TITLE = B
            .comment("The Cosmocraft title screen (the Sanctuary at night and the golden logo)")
            .define("customTitle", true);
    /** Lancamento 1: the Hades scene of the title screen (FULL, REDUCED: less aura, OFF: Hades still in his pose). */
    public enum TitleAnimation { FULL, REDUCED, OFF }

    public static final ModConfigSpec.EnumValue<TitleAnimation> TITLE_ANIMATION = B
            .comment("Animation of Hades on the title screen: FULL, REDUCED (less aura) or OFF (still, in his presentation pose)")
            .defineEnum("titleAnimation", TitleAnimation.FULL);
    public static final ModConfigSpec.ConfigValue<String> SUPPORT_URL = B
            .comment("Link of the \"Support the mod\" button on the title screen (Ko-fi, Patreon...); empty hides it")
            .define("supportUrl", "");
    public static final ModConfigSpec.ConfigValue<String> DISCORD_URL = B
            .comment("Link of the Discord button on the title screen; empty hides it")
            .define("discordUrl", "");
    // 02/12/2026 (audit Q03): replaces "showServerNotice"; the line no longer speaks of an official server
    public static final ModConfigSpec.BooleanValue SHOW_TITLE_NOTICE = B
            .comment("Line at the top of the title screen describing the campaign (singleplayer or with friends)")
            .define("showTitleNotice", true);

    public static final ModConfigSpec SPEC = B.build();

    private ClientConfig() {}

    /** Particle multiplier, with the reduction for other players' effects. */
    public static float particles(boolean ownEffect) {
        float f = PARTICLE_QUALITY.get().factor;
        if (!ownEffect && REDUCE_OTHERS_EFFECTS.get()) {
            f *= 0.4f;
        }
        return f;
    }
}
