package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.kind.BuffTechnique;

/** Virgo T2 — Kahn: the sphere of Cosmo that nothing crosses; very little damage gets through. */
public class VirgoKhan extends BuffTechnique {
    public VirgoKhan() {
        super("virgo_khan", 2, false, Buff.KHAN, 80);
        auraStyle = "shield";
    }
}
