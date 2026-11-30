package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.Combat;
import com.cosmocraft.technique.Fx;
import com.cosmocraft.technique.TechniqueContext;
import com.cosmocraft.technique.kind.BuffTechnique;

import net.minecraft.world.entity.LivingEntity;

/** Cancer T2 — Rostos dos Mortos: the faces of the dead circle the Saint, draining life from enemies close by. */
public class CancerDeadFaces extends BuffTechnique {
    public CancerDeadFaces() {
        super("cancer_dead_faces", 6, false, Buff.DEAD_FACES, 160);
        auraStyle = "phantom";
        tickInterval = 20;
    }

    @Override
    protected void onBuffTick(TechniqueContext ctx, int index) {
        float healed = 0;
        for (LivingEntity target : Combat.inRadius(ctx, ctx.player().position(), 4.5)) {
            if (Combat.hit(ctx, target, ctx.damage(0.35), ctx.player().position(), 0, 0, 0.4f)) {
                healed += 1.5f;
            }
        }
        if (healed > 0) {
            ctx.player().heal(healed);
            Fx.sound(ctx, net.minecraft.sounds.SoundEvents.SOUL_ESCAPE.value(), 0.6f, 0.6f);
        }
    }
}
