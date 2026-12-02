package com.cosmocraft.core;

import com.cosmocraft.Cosmocraft;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Cosmocraft sound events. The audio is synthesized by tools/synth-sounds.mjs (no external samples). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Cosmocraft.MODID);

    /** Music (tools/synth-music.mjs), streamed. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_RODORIO = register("music_rodorio");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_BATTLE = register("music_battle");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_SANCTUARY = register("music_sanctuary");

    public static final DeferredHolder<SoundEvent, SoundEvent> ARMOR_ASSEMBLE = register("armor_assemble");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARMOR_REMOVE = register("armor_remove");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOTH_LOCK = register("cloth_lock");
    public static final DeferredHolder<SoundEvent, SoundEvent> COSMO_AURA = register("cosmo_aura");
    public static final DeferredHolder<SoundEvent, SoundEvent> URN_LAND = register("urn_land");
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAM = register("beam");
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAM_BIG = register("beam_big");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAIN = register("chain");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHARGE = register("charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHARGE_ULTIMATE = register("charge_ultimate");
    public static final DeferredHolder<SoundEvent, SoundEvent> COSMO_BURST = register("cosmo_burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> COUNTER = register("counter");
    public static final DeferredHolder<SoundEvent, SoundEvent> DASH = register("dash");
    public static final DeferredHolder<SoundEvent, SoundEvent> DODGE = register("dodge");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAGON_ROAR = register("dragon_roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXPLOSION_COSMIC = register("explosion_cosmic");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIRE = register("fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> FREEZE = register("freeze");
    public static final DeferredHolder<SoundEvent, SoundEvent> FROST_WIND = register("frost_wind");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOLD_FANFARE = register("gold_fanfare");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARD_BLOCK = register("guard_block");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEARTBEAT = register("heartbeat");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICE = register("ice");
    public static final DeferredHolder<SoundEvent, SoundEvent> IMPACT_HEAVY = register("impact_heavy");
    public static final DeferredHolder<SoundEvent, SoundEvent> IMPACT_LIGHT = register("impact_light");
    public static final DeferredHolder<SoundEvent, SoundEvent> JUMP = register("jump");
    public static final DeferredHolder<SoundEvent, SoundEvent> LANDING = register("landing");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEVEL_UP = register("level_up");
    public static final DeferredHolder<SoundEvent, SoundEvent> MENU_OPEN = register("menu_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> METEOR_SHOT = register("meteor_shot");
    public static final DeferredHolder<SoundEvent, SoundEvent> ROULETTE_REVEAL = register("roulette_reveal");
    public static final DeferredHolder<SoundEvent, SoundEvent> ROULETTE_TICK = register("roulette_tick");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHATTER = register("shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAR_TWINKLE = register("star_twinkle");
    public static final DeferredHolder<SoundEvent, SoundEvent> STATUE = register("statue");
    public static final DeferredHolder<SoundEvent, SoundEvent> TELEPORT = register("teleport");
    public static final DeferredHolder<SoundEvent, SoundEvent> THUNDER_ZAP = register("thunder_zap");
    public static final DeferredHolder<SoundEvent, SoundEvent> ULTIMATE_STING = register("ultimate_sting");
    public static final DeferredHolder<SoundEvent, SoundEvent> WIND = register("wind");

    private ModSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Cosmocraft.id(name)));
    }

    public static void register(IEventBus bus) {
        SOUNDS.register(bus);
    }
}
