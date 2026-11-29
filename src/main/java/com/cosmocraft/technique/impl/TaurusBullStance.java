package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.kind.BuffTechnique;

/** Taurus T2 — Postura do Touro: the famous crossed-arms stance; much less damage and no knockback. */
public class TaurusBullStance extends BuffTechnique {
    public TaurusBullStance() {
        super("taurus_bull_stance", 2, false, Buff.BULL_STANCE, 120);
        auraStyle = "gold";
    }
}
