package com.cosmocraft.technique.impl;

import com.cosmocraft.technique.kind.DashTechnique;

/** Crow T3 — Voo do Corvo: Jamian glides forward in a whirl of black feathers. */
public class CrowFlight extends DashTechnique {
    public CrowFlight() {
        super("crow_flight", 3, false);
        ticks = 6;
        speed = 1.8;
        hitRadius = 1.5;
        knockback = 1.0;
        lift = 0.3;
        trailStyle = "feather";
    }
}
