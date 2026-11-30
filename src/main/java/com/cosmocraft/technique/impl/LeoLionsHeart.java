package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.kind.BuffTechnique;

/** Leo T2 — Coração de Leão: the golden lion roars behind Aiolia; stronger hits for a while. */
public class LeoLionsHeart extends BuffTechnique {
    public LeoLionsHeart() {
        super("leo_lions_heart", 6, false, Buff.LIONS_HEART, 160);
        auraStyle = "gold";
    }

    @Override
    protected void onStart(com.cosmocraft.technique.TechniqueContext ctx) {
        com.cosmocraft.technique.Fx.sound(ctx, net.minecraft.sounds.SoundEvents.RAVAGER_ROAR, 1.0f, 1.3f);
    }
}
