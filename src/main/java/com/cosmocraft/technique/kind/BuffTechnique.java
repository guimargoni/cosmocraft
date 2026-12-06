package com.cosmocraft.technique.kind;

import com.cosmocraft.core.ServerScheduler;
import com.cosmocraft.player.Buff;
import com.cosmocraft.player.PlayerProgress;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.Technique;
import com.cosmocraft.technique.TechniqueContext;

import net.minecraft.sounds.SoundEvents;

/** A temporary state on the player (Burning Cosmo, Dragon Shield, Bull Stance...). Effects of buffs are in BuffEffects. */
public abstract class BuffTechnique extends Technique {
    protected final Buff buff;
    protected int duration;
    protected String auraStyle = "flame";
    /** Run {@link #onBuffTick} every this many ticks while active (0 = never). */
    protected int tickInterval = 0;

    protected BuffTechnique(String id, int windup, boolean ultimate, Buff buff, int durationTicks) {
        super(id, windup, ultimate);
        this.buff = buff;
        this.duration = durationTicks;
    }

    /** How long the buff lasts, in ticks (read by the development showcase recorder to frame the whole buff). */
    public int durationTicks() {
        return duration;
    }

    @Override
    public void execute(TechniqueContext ctx) {
        long end = ctx.time() + duration;
        ctx.data().buffs.put(buff, end);
        PlayerProgress.applyModifiers(ctx.player());
        Fx.aura(ctx, ctx.player(), duration, auraStyle);
        Fx.sound(ctx, com.cosmocraft.core.ModSounds.COSMO_BURST.get(), 1.0f, 1.0f);
        onStart(ctx);
        if (tickInterval > 0) {
            ServerScheduler.repeat(tickInterval, tickInterval, duration / tickInterval, i -> {
                if (ctx.player().isAlive() && ctx.data().hasBuff(buff, ctx.time())) {
                    onBuffTick(ctx, i);
                }
            });
        }
        ServerScheduler.later(duration + 1, () -> {
            if (ctx.player().isAlive()) {
                PlayerProgress.applyModifiers(ctx.player());
            }
        });
    }

    protected void onStart(TechniqueContext ctx) {}

    protected void onBuffTick(TechniqueContext ctx, int index) {}
}
