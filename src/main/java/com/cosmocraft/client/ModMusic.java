package com.cosmocraft.client;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.core.ClientConfig;
import com.cosmocraft.core.ModSounds;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/**
 * The music of the mod (DESIGN: "Música"): the battle theme near a boss or in a tournament fight, the Rodorio theme
 * in the village, the solemn theme at the Sanctuary and in the dungeons. Elsewhere, the music of Minecraft.
 */
@EventBusSubscriber(modid = Cosmocraft.MODID, value = Dist.CLIENT)
public final class ModMusic {
    private static Music battle, rodorio, sanctuary;

    private ModMusic() {}

    @SubscribeEvent
    static void onSelectMusic(SelectMusicEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !ClientConfig.MUSIC.get()) {
            return;
        }
        if (battle == null) {
            battle = new Music(ModSounds.MUSIC_BATTLE, 0, 0, true);
            rodorio = new Music(ModSounds.MUSIC_RODORIO, 200, 1200, true);
            sanctuary = new Music(ModSounds.MUSIC_SANCTUARY, 200, 1200, true);
        }
        if (bossNear(mc)) {
            event.setMusic(battle);
            return;
        }
        if (mc.level.dimension().equals(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION)) {
            event.setMusic(sanctuary);
            return;
        }
        for (ClientData.StatueView statue : ClientData.statues()) {
            double d = statue.pos().distToCenterSqr(mc.player.position());
            if (statue.id().equals("rodorio") && d < 60 * 60) {
                event.setMusic(rodorio);
                return;
            }
            if (statue.id().equals("sanctuary") && d < 70 * 70) {
                event.setMusic(sanctuary);
                return;
            }
        }
    }

    /** A boss (or a tournament opponent awake) fighting near the player. */
    private static boolean bossNear(Minecraft mc) {
        return !mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(32), e -> e.isAlive()
                && (e instanceof com.cosmocraft.entity.BlackLeader || e instanceof com.cosmocraft.entity.GoldSaintBoss
                        || e instanceof com.cosmocraft.entity.SilverSaintBoss || e instanceof com.cosmocraft.entity.KrakenBoss || e instanceof com.cosmocraft.entity.ArenaFighter
                        || e.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES))).isEmpty();
    }
}
