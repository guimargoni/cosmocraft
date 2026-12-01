package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.kind.BuffTechnique;

/** Pisces T2 — Espinhos da Rosa: a whirl of rose petals around the Saint; whoever strikes is pierced by thorns. */
public class PiscesRoseThorns extends BuffTechnique {
    public PiscesRoseThorns() {
        super("pisces_rose_thorns", 2, false, Buff.ROSE_THORNS, 160);
        auraStyle = "gold";
    }
}
