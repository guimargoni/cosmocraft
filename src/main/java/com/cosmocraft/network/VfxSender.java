package com.cosmocraft.network;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server-side helper to build and broadcast {@link Payloads.Vfx}. */
public final class VfxSender {
    /** Players farther than this do not receive the effect. */
    public static final double RANGE = 96;

    private final VfxType type;
    private int entityId = -1;
    private Vec3 pos = Vec3.ZERO;
    private Vec3 dir = Vec3.ZERO;
    private int color = 0xFFFFFF;
    private float scale = 1;
    private int duration = 20;
    private String text = "";

    private VfxSender(VfxType type) {
        this.type = type;
    }

    public static VfxSender of(VfxType type) {
        return new VfxSender(type);
    }

    public VfxSender entity(Entity entity) {
        this.entityId = entity.getId();
        this.pos = entity.position();
        return this;
    }

    public VfxSender pos(Vec3 pos) {
        this.pos = pos;
        return this;
    }

    public VfxSender dir(Vec3 dir) {
        this.dir = dir;
        return this;
    }

    public VfxSender color(int color) {
        this.color = color;
        return this;
    }

    public VfxSender scale(float scale) {
        this.scale = scale;
        return this;
    }

    public VfxSender duration(int ticks) {
        this.duration = ticks;
        return this;
    }

    public VfxSender text(String text) {
        this.text = text == null ? "" : text;
        return this;
    }

    public Payloads.Vfx build() {
        return new Payloads.Vfx(type.ordinal(), entityId, pos.x, pos.y, pos.z, (float) dir.x, (float) dir.y, (float) dir.z,
                color, scale, duration, text);
    }

    /** Sends to every player near the effect. */
    public void send(ServerLevel level) {
        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, RANGE, build());
    }

    /** Sends only to one player. */
    public void sendTo(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, build());
    }
}
