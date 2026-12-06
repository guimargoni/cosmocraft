package com.cosmocraft.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;

/**
 * Development only (Lancamento 1 showcase): a fixed observer camera beside the player. The camera is an invisible
 * armor stand that exists only on this client (never added to the level, never sent to the server); the game simply
 * looks through it, so the player and every effect are drawn exactly as other players would see them.
 */
public final class ShowcaseCamera {
    private static ArmorStand camera;

    private ShowcaseCamera() {}

    /** Looks from the eye position (x, y, z) with the given yaw and pitch (degrees, Minecraft convention). */
    public static void begin(double x, double y, double z, float yaw, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (camera == null || camera.level() != mc.level) {
            camera = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            camera.setInvisible(true);
            camera.setNoGravity(true);
        }
        camera.moveTo(x, y - camera.getEyeHeight(), z, yaw, pitch);
        camera.setOldPosAndRot();
        camera.setYHeadRot(yaw);
        camera.yHeadRotO = yaw;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setCameraEntity(camera);
    }

    public static boolean active() {
        return camera != null && Minecraft.getInstance().getCameraEntity() == camera;
    }

    /** Back to the player's own eyes. */
    public static void end() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.setCameraEntity(mc.player);
        }
    }
}
