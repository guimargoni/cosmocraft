package com.cosmocraft.client;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/** Default keys from the design document (all can be changed in Controls). */
public final class KeyBindings {
    public static final String CATEGORY = "key.categories.cosmocraft";

    public static final KeyMapping[] TECHNIQUES = {
            key("technique_1", GLFW.GLFW_KEY_Z),
            key("technique_2", GLFW.GLFW_KEY_X),
            key("technique_3", GLFW.GLFW_KEY_C),
            key("technique_4", GLFW.GLFW_KEY_V),
            key("technique_5", GLFW.GLFW_KEY_B),
    };
    public static final KeyMapping TOGGLE_ARMOR = key("toggle_armor", GLFW.GLFW_KEY_R);
    public static final KeyMapping STATUS = key("status", GLFW.GLFW_KEY_K);
    public static final KeyMapping TECHNIQUE_MENU = key("techniques", GLFW.GLFW_KEY_J);
    public static final KeyMapping DASH = key("dash", GLFW.GLFW_KEY_LEFT_ALT);
    public static final KeyMapping MAP = key("map", GLFW.GLFW_KEY_M);
    public static final KeyMapping CRAFTING = key("crafting", GLFW.GLFW_KEY_N);
    public static final KeyMapping SHOP = key("shop", GLFW.GLFW_KEY_L);
    /** Tap: Cosmo Aura on/off. Hold: Cosmo Burst. */
    public static final KeyMapping COSMO_MODE = key("cosmo_mode", GLFW.GLFW_KEY_G);
    public static final KeyMapping SEVENTH_SENSE = key("seventh_sense", GLFW.GLFW_KEY_H);

    private KeyBindings() {}

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.cosmocraft." + name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    public static void register(RegisterKeyMappingsEvent event) {
        for (KeyMapping key : TECHNIQUES) {
            event.register(key);
        }
        event.register(TOGGLE_ARMOR);
        event.register(STATUS);
        event.register(TECHNIQUE_MENU);
        event.register(DASH);
        event.register(MAP);
        event.register(CRAFTING);
        event.register(SHOP);
        event.register(COSMO_MODE);
        event.register(SEVENTH_SENSE);
    }
}
