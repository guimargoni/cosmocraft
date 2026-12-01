package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.kind.DashTechnique;

/** Lizard T3 — Agilidade do Lagarto: a quick low slide that cuts through the enemies on the way. */
public class LizardAgility extends DashTechnique {
    public LizardAgility() {
        super("lizard_agility", 3, false);
        ticks = 5;
        speed = 2.0;
        hitRadius = 1.4;
        knockback = 0.8;
        lift = 0.2;
        trailStyle = "dash";
    }
}
