package com.cosmocraft.technique;

import com.cosmocraft.core.CosmoConfig;
import com.cosmocraft.network.VfxSender;
import com.cosmocraft.network.VfxType;

import net.minecraft.network.chat.Component;

/**
 * One Cosmo technique. Each technique is its own class registered in {@link TechniqueRegistry}.
 * <p>
 * Every technique has the 4 visual layers of the design document: {@link #prepare} (preparation, during the windup),
 * {@link #execute} (execution), impact (sent by {@link Combat} when something is hit) and trail (lingering effects).
 * Costs, cooldowns and damage come from the server config.
 */
public abstract class Technique {
    private final String id;
    private final int windup;
    private final boolean ultimate;

    protected Technique(String id, int windupTicks, boolean ultimate) {
        this.id = id;
        this.windup = windupTicks;
        this.ultimate = ultimate;
    }

    public final String id() {
        return id;
    }

    public final int windup() {
        return windup;
    }

    public final boolean isUltimate() {
        return ultimate;
    }

    /** Passive techniques are not cast with the key: they trigger by themselves. */
    public boolean isPassive() {
        return false;
    }

    public Component displayName() {
        return Component.translatable(translationKey());
    }

    public String translationKey() {
        return "technique.cosmocraft." + id;
    }

    public Component description() {
        return Component.translatable(translationKey() + ".desc");
    }

    public double cost() {
        return CosmoConfig.technique(id).cost().get();
    }

    /** Base cooldown in ticks, before mastery. */
    public int baseCooldownTicks() {
        return (int) Math.round(CosmoConfig.technique(id).cooldown().get() * 20 * CosmoConfig.TECHNIQUE_COOLDOWN_MULTIPLIER.get());
    }

    public double baseDamage() {
        return CosmoConfig.technique(id).damage().get();
    }

    /** Preparation layer. Default: aura converging and the constellation lighting up behind the player. */
    public void prepare(TechniqueContext ctx) {
        VfxSender.of(VfxType.CHARGE).entity(ctx.player()).color(ctx.color()).duration(Math.max(4, windup))
                .scale(ultimate ? 2.0f : 1.0f).text(ctx.armor().id()).send(ctx.level());
        if (ultimate) {
            VfxSender.of(VfxType.SKY_CONSTELLATION).entity(ctx.player()).color(ctx.color()).duration(60)
                    .text(ctx.armor().id()).send(ctx.level());
            VfxSender.of(VfxType.ULTIMATE_TITLE).entity(ctx.player()).color(ctx.color()).duration(50)
                    .text(translationKey()).sendTo(ctx.player());
        }
    }

    /** Execution layer, run on the server after the windup. */
    public abstract void execute(TechniqueContext ctx);
}
