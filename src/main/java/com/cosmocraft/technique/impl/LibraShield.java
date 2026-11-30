package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.kind.BuffTechnique;

/** Libra T2 — Escudo de Libra: the round shield of Libra, the hardest object of the 88 cloths, reflects the attacks. */
public class LibraShield extends BuffTechnique {
    public LibraShield() {
        super("libra_shield", 2, false, Buff.REFLECT_SHIELD, 100);
        auraStyle = "shield";
    }
}
