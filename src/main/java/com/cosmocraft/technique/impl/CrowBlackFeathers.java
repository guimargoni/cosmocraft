package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.kind.VolleyTechnique;

/** Crow T1 — Penas Negras: a fan of black feathers, sharp as daggers. */
public class CrowBlackFeathers extends VolleyTechnique {
    public CrowBlackFeathers() {
        super("crow_black_feathers", 5, false);
        count = 4;
        interval = 2;
        perShot = 3;
        spreadDegrees = 14;
        speed = 2.0;
        size = 0.4f;
        style = CosmoProjectile.ICE_SHARD;
        impactStrength = 0.6f;
    }
}
