package com.cosmocraft.technique.impl;

import com.cosmocraft.entity.CosmoProjectile;
import com.cosmocraft.technique.kind.VolleyTechnique;

/** Eagle T1 — Garras da Águia: Marin strikes again and again, fast as the talons of an eagle. */
public class EagleClaw extends VolleyTechnique {
    public EagleClaw() {
        super("eagle_claw", 4, false);
        count = 8;
        interval = 1;
        spreadDegrees = 9;
        speed = 2.5;
        size = 0.32f;
        style = CosmoProjectile.METEOR;
        impactStrength = 0.5f;
    }
}
