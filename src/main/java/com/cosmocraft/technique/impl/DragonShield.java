package com.cosmocraft.technique.impl;

import com.cosmocraft.player.Buff;
import com.cosmocraft.technique.kind.BuffTechnique;

/** Dragon T2 — Escudo do Dragão: active block that reduces damage and reflects projectiles. */
public class DragonShield extends BuffTechnique {
    public DragonShield() {
        super("dragon_shield", 3, false, Buff.REFLECT_SHIELD, 100);
        auraStyle = "shield";
    }
}
