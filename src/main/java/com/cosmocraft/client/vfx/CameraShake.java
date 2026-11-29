package com.cosmocraft.client.vfx;

import com.cosmocraft.core.ClientConfig;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Trauma based screen shake plus a short FOV punch used as client hit-stop. Respects the client config. */
public final class CameraShake {
    private static float trauma = 0;
    private static float prevTrauma = 0;
    private static int punchTicks = 0;
    private static float time = 0;

    private CameraShake() {}

    /** @param amount 0.1 = light, 0.5 = strong, 1 = huge */
    public static void add(float amount) {
        if (!ClientConfig.SCREEN_SHAKE.get()) {
            return;
        }
        trauma = Math.min(1.4f, trauma + amount * ClientConfig.SHAKE_STRENGTH.get().floatValue());
    }

    /** Short zoom-in that sells the impact of strong hits. */
    public static void punch(int ticks) {
        if (ClientConfig.SCREEN_SHAKE.get()) {
            punchTicks = Math.max(punchTicks, ticks);
        }
    }

    public static void tick() {
        prevTrauma = trauma;
        trauma = Math.max(0, trauma - 0.06f);
        if (punchTicks > 0) {
            punchTicks--;
        }
    }

    public static void apply(ViewportEvent.ComputeCameraAngles event) {
        float partial = (float) event.getPartialTick();
        float t = prevTrauma + (trauma - prevTrauma) * partial;
        if (t <= 0.001f) {
            return;
        }
        time = (Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0) + partial;
        float power = t * t;
        float max = 5.0f;
        event.setYaw(event.getYaw() + power * max * noise(time * 1.7f, 1));
        event.setPitch(event.getPitch() + power * max * noise(time * 1.9f, 2));
        event.setRoll(event.getRoll() + power * max * 0.6f * noise(time * 1.3f, 3));
    }

    public static double fovMultiplier() {
        return punchTicks > 0 ? 0.94 : 1.0;
    }

    private static float noise(float x, int seed) {
        return (float) (Math.sin(x * 2.1 + seed * 13.7) * 0.6 + Math.sin(x * 4.3 + seed * 7.1) * 0.4);
    }
}
