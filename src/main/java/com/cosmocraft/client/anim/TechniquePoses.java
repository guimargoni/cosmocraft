package com.cosmocraft.client.anim;

import java.util.HashMap;
import java.util.Map;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueRegistry;
import com.cosmocraft.technique.kind.BuffTechnique;
import com.cosmocraft.technique.kind.DashTechnique;
import com.cosmocraft.technique.kind.ProjectileTechnique;
import com.cosmocraft.technique.kind.VolleyTechnique;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Body animations of the techniques, for players and for the Saints that fight them: while the Cosmo gathers the
 * body takes a charging stance, and on the blow the arms take the pose of the technique of the anime (the punch of
 * the Meteor, the joined hands over the head of the Aurora Execution, the crossed arms of the Bull...). Purely
 * visual, on the client; poses blend in and out smoothly.
 */
public final class TechniquePoses {
    public enum Pose { CHARGE, CHARGE_ULTIMATE, PUNCH, BARRAGE, OVERHEAD, OPEN_ARMS, CROSSED, POINT, UPPERCUT, MEDITATE, SHIELD, BOW, DASH, POWER, WHIP }

    private record Active(Pose pose, float start, float duration) {}

    private static final Map<Integer, Active> ACTIVE = new HashMap<>();
    private static final Map<String, Pose> OVERRIDES = new HashMap<>();
    /** Poses frozen on purpose (the still scenes of the travel screen): entity id -> pose and its progress. */
    private static final Map<Integer, Held> HELD = new HashMap<>();

    private record Held(Pose pose, float progress) {}

    static {
        for (String id : new String[] {"aries_stardust_revolution", "aries_crystal_net", "phoenix_phoenix_wing", "gemini_labyrinth", "virgo_spirit_assault",
                "libra_tri_staff", "aquarius_cold_tornado", "aquarius_ice_ring", "cancer_dead_faces", "pisces_rose_garden"}) {
            OVERRIDES.put(id, Pose.OPEN_ARMS);
        }
        for (String id : new String[] {"aquarius_aurora_execution", "cygnus_aurora_execution", "gemini_galaxian_explosion", "aries_starlight_extinction",
                "leo_photon_burst", "taurus_titans_nova", "capricorn_holy_excalibur", "virgo_treasure_of_heaven"}) {
            OVERRIDES.put(id, Pose.OVERHEAD);
        }
        for (String id : new String[] {"taurus_bull_stance", "taurus_great_horn", "taurus_supreme_great_horn", "virgo_khan", "aries_crystal_wall"}) {
            OVERRIDES.put(id, Pose.CROSSED);
        }
        for (String id : new String[] {"cancer_underworld_waves", "scorpio_scarlet_needle", "scorpio_antares", "scorpio_restriction", "gemini_demon_emperor_fist",
                "gemini_another_dimension", "cancer_soul_fire", "pisces_bloody_rose"}) {
            OVERRIDES.put(id, Pose.POINT);
        }
        for (String id : new String[] {"dragon_rising_dragon", "capricorn_jumping_stone", "dragon_hundred_dragons", "libra_rozan_hundred_dragons"}) {
            OVERRIDES.put(id, Pose.UPPERCUT);
        }
        for (String id : new String[] {"virgo_demon_subjugation", "virgo_six_paths", "gemini_golden_triangle"}) {
            OVERRIDES.put(id, Pose.MEDITATE);
        }
        for (String id : new String[] {"dragon_shield", "libra_shield", "andromeda_rolling_defense"}) {
            OVERRIDES.put(id, Pose.SHIELD);
        }
        for (String id : new String[] {"sagittarius_golden_arrow", "sagittarius_arrow_rain", "sagittarius_arrow_of_justice"}) {
            OVERRIDES.put(id, Pose.BOW);
        }
        for (String id : new String[] {"andromeda_nebula_chain", "andromeda_thunder_wave", "andromeda_chain_net", "andromeda_nebula_storm", "libra_trident",
                "capricorn_excalibur", "capricorn_cross_cut"}) {
            OVERRIDES.put(id, Pose.WHIP);
        }
    }

    private TechniquePoses() {}

    private static float now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime() + mc.getTimer().getGameTimeDeltaPartialTick(false);
    }

    /** The Cosmo is gathering (preparation of a technique). */
    public static void charge(int entityId, int ticks, boolean ultimate) {
        if (entityId >= 0) {
            ACTIVE.put(entityId, new Active(ultimate ? Pose.CHARGE_ULTIMATE : Pose.CHARGE, now(), Math.max(6, ticks)));
        }
    }

    /** The blow of a technique (id of the technique; ignored if it is not one). */
    public static void strike(int entityId, String techniqueId) {
        if (entityId < 0) {
            return;
        }
        Pose pose = OVERRIDES.get(techniqueId);
        Technique technique = null;
        try {
            technique = TechniqueRegistry.REGISTRY.get(Cosmocraft.id(techniqueId));
        } catch (Exception ignored) {
            // not a technique id
        }
        if (pose == null) {
            if (technique == null) {
                return;
            }
            pose = technique instanceof VolleyTechnique ? Pose.BARRAGE
                    : technique instanceof DashTechnique ? Pose.DASH
                    : technique instanceof BuffTechnique ? Pose.POWER
                    : technique instanceof ProjectileTechnique ? Pose.PUNCH
                    : technique.isUltimate() ? Pose.OVERHEAD : Pose.PUNCH;
        }
        float duration = pose == Pose.BARRAGE ? 26 : pose == Pose.POWER || pose == Pose.CROSSED || pose == Pose.MEDITATE ? 30 : 18;
        ACTIVE.put(entityId, new Active(pose, now(), duration));
    }

    public static void clear() {
        ACTIVE.clear();
    }

    /** Freezes an entity in a pose (progress 0..1 of its motion) until {@link #release}. */
    public static void hold(int entityId, Pose pose, float progress) {
        HELD.put(entityId, new Held(pose, progress));
    }

    public static void release(int entityId) {
        HELD.remove(entityId);
    }

    private static void set(ModelPart part, float x, float y, float z, float w) {
        part.xRot = Mth.lerp(w, part.xRot, x);
        part.yRot = Mth.lerp(w, part.yRot, y);
        part.zRot = Mth.lerp(w, part.zRot, z);
    }

    /** Called at the end of HumanoidModel.setupAnim: overrides the arms (and a little the body) during a pose. */
    public static void apply(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        Held held = HELD.get(entity.getId());
        Pose pose;
        float t, w, p;
        if (held != null) {
            pose = held.pose();
            t = 20;
            w = 1;
            p = held.progress();
        } else {
            Active a = ACTIVE.get(entity.getId());
            if (a == null) {
                return;
            }
            pose = a.pose();
            t = now() - a.start();
            if (t > a.duration() || t < -2) {
                ACTIVE.remove(entity.getId());
                return;
            }
            // blend in fast, out slowly
            w = Math.min(1, Math.min(t / 3f, (a.duration() - t) / 6f));
            if (w <= 0) {
                return;
            }
            p = Mth.clamp(t / Math.min(8, a.duration()), 0, 1); // progress of the motion itself
        }
        ModelPart r = model.rightArm, l = model.leftArm;
        float pi = (float) Math.PI;
        switch (pose) {
            case CHARGE -> {
                // fists pulled to the hips, elbows out, Cosmo burning
                set(r, -0.4f, 0.3f, 0.35f, w);
                set(l, -0.4f, -0.3f, -0.35f, w);
                set(model.rightLeg, model.rightLeg.xRot, 0, 0.12f, w);
                set(model.leftLeg, model.leftLeg.xRot, 0, -0.12f, w);
            }
            case CHARGE_ULTIMATE -> {
                // arms rising over the head to gather the Cosmo of the whole body
                float up = Mth.lerp(Math.min(1, t / 14f), -0.5f, -2.9f);
                set(r, up, 0, -0.35f, w);
                set(l, up, 0, 0.35f, w);
                set(model.rightLeg, model.rightLeg.xRot, 0, 0.15f, w);
                set(model.leftLeg, model.leftLeg.xRot, 0, -0.15f, w);
            }
            case PUNCH -> {
                set(r, Mth.lerp(p, -0.5f, -pi / 2) + model.head.xRot, Mth.lerp(p, 0.5f, -0.1f), 0, w);
                set(l, 0.5f, 0.2f, -0.1f, w);
                set(model.body, model.body.xRot, Mth.lerp(p, 0.3f, -0.25f), 0, w);
            }
            case BARRAGE -> {
                float s = Mth.sin(ageInTicks * 2.2f);
                set(r, -pi / 2 + 0.4f * Math.max(0, s) + model.head.xRot, -0.15f, 0, w);
                set(l, -pi / 2 + 0.4f * Math.max(0, -s) + model.head.xRot, 0.15f, 0, w);
                set(model.body, model.body.xRot, 0.12f * s, 0, w);
            }
            case OVERHEAD -> {
                // joined hands over the head, then thrown forward
                float x = Mth.lerp(p, -3.0f, -pi / 2) + model.head.xRot * p;
                set(r, x, 0.1f, Mth.lerp(p, -0.3f, 0.15f), w);
                set(l, x, -0.1f, Mth.lerp(p, 0.3f, -0.15f), w);
            }
            case OPEN_ARMS -> {
                set(r, -1.3f, 0, Mth.lerp(p, 0.2f, 1.1f), w);
                set(l, -1.3f, 0, Mth.lerp(p, -0.2f, -1.1f), w);
            }
            case CROSSED -> {
                set(r, -1.25f, -0.75f, 0, w);
                set(l, -1.25f, 0.75f, 0, w);
            }
            case POINT -> {
                set(r, -pi / 2 - 0.15f + model.head.xRot, -0.05f + model.head.yRot * 0.5f, 0, w);
                set(l, 0.2f, 0, -0.15f, w);
            }
            case UPPERCUT -> {
                set(r, Mth.lerp(p, 0.4f, -2.9f), 0.1f, 0, w);
                set(l, 0.3f, 0, -0.2f, w);
                set(model.body, Mth.lerp(p, 0.25f, -0.1f), 0, 0, w);
            }
            case MEDITATE -> {
                // the hands joined in front of the chest, like Shaka
                set(r, -1.0f, -0.55f, 0, w);
                set(l, -1.0f, 0.55f, 0, w);
            }
            case SHIELD -> {
                set(l, -1.45f, 0.35f, 0, w);
                set(r, -0.4f, 0.2f, 0.2f, w);
            }
            case BOW -> {
                // the left arm holds the golden bow, the right pulls the string to the cheek
                set(l, -pi / 2 + model.head.xRot, 0.1f + model.head.yRot, 0, w);
                set(r, -pi / 2 + model.head.xRot, Mth.lerp(p, -0.1f, -0.85f) + model.head.yRot, 0, w);
            }
            case DASH -> {
                // the arms thrown back by the speed
                set(r, 1.1f, 0, 0.2f, w);
                set(l, 1.1f, 0, -0.2f, w);
                set(model.body, 0.35f, 0, 0, w);
            }
            case POWER -> {
                // the Cosmo bursts: arms open and down, chest out
                set(r, 0.15f, 0, Mth.lerp(p, 0.2f, 0.75f), w);
                set(l, 0.15f, 0, Mth.lerp(p, -0.2f, -0.75f), w);
                set(model.body, -0.12f, 0, 0, w);
                set(model.rightLeg, model.rightLeg.xRot, 0, 0.15f, w);
                set(model.leftLeg, model.leftLeg.xRot, 0, -0.15f, w);
            }
            case WHIP -> {
                // the arm swings from behind the head to the front
                set(r, Mth.lerp(p, -3.0f, -1.2f), Mth.lerp(p, 0.4f, -0.3f), 0, w);
                set(l, 0.3f, 0, -0.15f, w);
            }
        }
    }
}
