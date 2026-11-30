package com.cosmocraft.client;

import com.cosmocraft.Cosmocraft;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Shaka of Virgo takes the senses away: no sound (hearing), no HUD (touch). Both come back by themselves. */
@EventBusSubscriber(modid = Cosmocraft.MODID, value = Dist.CLIENT)
public final class ClientSenses {
    private static long deafUntil = -1, numbUntil = -1;

    private ClientSenses() {}

    public static void take(int sense, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long until = mc.level.getGameTime() + ticks;
        if (sense == 1) {
            deafUntil = until;
            mc.getSoundManager().stop();
        } else if (sense == 2) {
            numbUntil = until;
        }
    }

    private static boolean active(long until) {
        Minecraft mc = Minecraft.getInstance();
        return until >= 0 && mc.level != null && mc.level.getGameTime() < until;
    }

    @SubscribeEvent
    static void onSound(PlaySoundEvent event) {
        if (active(deafUntil)) {
            event.setSound(null);
        }
    }

    @SubscribeEvent
    static void onLayer(RenderGuiLayerEvent.Pre event) {
        if (active(numbUntil) && !event.getName().equals(VanillaGuiLayers.CHAT) && !event.getName().equals(VanillaGuiLayers.TITLE)) {
            event.setCanceled(true);
        }
    }
}
