package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.kind.BuffTechnique;

/** Aries T2 — Parede de Cristal (Crystal Wall): invisible wall that sends every attack back. */
public class AriesCrystalWall extends BuffTechnique {
    public AriesCrystalWall() {
        super("aries_crystal_wall", 3, false, Buff.REFLECT_SHIELD, 120);
        auraStyle = "crystal";
    }
}
