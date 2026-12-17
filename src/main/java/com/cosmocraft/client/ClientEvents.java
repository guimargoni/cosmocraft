package com.cosmocraft.client;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.client.screen.KnightMenuScreen;
import com.cosmocraft.client.vfx.CameraShake;
import com.cosmocraft.client.vfx.VfxManager;
import com.cosmocraft.core.ClientConfig;
import com.cosmocraft.network.Payloads;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;

/** Client game events: keys, universal movements input, camera shake, vanilla HUD hiding. */
@EventBusSubscriber(modid = Cosmocraft.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    /** Answers of the server to the album (message.cosmocraft.collection.*) also show inside the open menu (audit E03). */
    @SubscribeEvent
    static void onSystemChat(net.neoforged.neoforge.client.event.ClientChatReceivedEvent.System event) {
        if (event.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                && t.getKey().startsWith("message.cosmocraft.collection.")) {
            com.cosmocraft.client.screen.KnightMenuScreen.onCollectionAnswer(event.getMessage(), t.getKey().endsWith(".worn"));
        }
    }

    /** Development only (ClientAutoTest, left out of the release JAR): never touch that class unless this is set. */
    private static final boolean DEV_AUTOTEST = Boolean.getBoolean("cosmocraft.autotest");
    private static boolean jumpWasDown = false;
    private static boolean sneakWasDown = false;
    private static int lastSneakTap = -100;
    private static int ticks = 0;
    private static boolean guarding = false;
    private static int wallRunTicks = 0;
    private static int modeHold = 0;
    private static boolean modeFired = false;

    private ClientEvents() {}

    @SubscribeEvent
    static void onScreenOpen(net.neoforged.neoforge.client.event.ScreenEvent.Opening event) {
        // a trip to another dimension: keep the travel loading screen instead of the vanilla "loading terrain" one
        if (event.getNewScreen() != null && event.getNewScreen().getClass() == net.minecraft.client.gui.screens.TitleScreen.class
                && com.cosmocraft.core.ClientConfig.CUSTOM_TITLE.get()) {
            event.setNewScreen(new com.cosmocraft.client.screen.CosmoTitleScreen());
        }
        var travel = com.cosmocraft.client.screen.TravelLoadingScreen.active();
        if (travel != null && event.getNewScreen() instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen) {
            event.setNewScreen(travel);
        }
        if (DEV_AUTOTEST && event.getNewScreen() != null) {
            com.cosmocraft.Cosmocraft.LOGGER.info("[AutoTest] screen {} '{}'", event.getNewScreen().getClass().getName(), event.getNewScreen().getTitle().getString());
            // the one-time "experimental settings" warning of worlds with the dungeon dimension: accept it alone
            if (event.getNewScreen() instanceof net.minecraft.client.gui.screens.BackupConfirmScreen backup) {
                try {
                    var field = net.minecraft.client.gui.screens.BackupConfirmScreen.class.getDeclaredField("onProceed");
                    field.setAccessible(true);
                    var listener = (net.minecraft.client.gui.screens.BackupConfirmScreen.Listener) field.get(backup);
                    event.setCanceled(true);
                    Minecraft.getInstance().execute(() -> listener.proceed(false, false));
                } catch (ReflectiveOperationException e) {
                    com.cosmocraft.Cosmocraft.LOGGER.error("[AutoTest] could not accept the warning", e);
                }
            }
        }
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ticks++;
        com.cosmocraft.client.vfx.P.tick();
        VfxManager.tick();
        com.cosmocraft.client.vfx.BeamRenderer.tick();
        com.cosmocraft.client.vfx.WorldFx.tick();
        com.cosmocraft.client.fx3d.FxObjects.tick();
        com.cosmocraft.client.render.CosmoGlow.tick();
        com.cosmocraft.client.vfx.ScreenFx.tick();
        if (ClientData.pendingAssembly != null && mc.player != null && mc.screen == null) {
            var cloth = com.cosmocraft.armor.CosmoArmors.get(ClientData.pendingAssembly);
            ClientData.pendingAssembly = null;
            if (cloth != null && com.cosmocraft.core.ClientConfig.ARMOR_CUTSCENE.get() && (!DEV_AUTOTEST || "assembly".equals(System.getProperty("cosmocraft.autotest.only")))) {
                mc.setScreen(new com.cosmocraft.client.screen.ClothAssemblyScreen(cloth));
            }
        }
        CameraShake.tick();
        if (DEV_AUTOTEST) {
            ClientAutoTest.tick(); // development only: the class is left out of the release JAR
        }
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        ClientData.shownCosmo += (ClientData.get().cosmo() - ClientData.shownCosmo) * 0.35f;
        ClientData.shownStamina += (ClientData.get().stamina() - ClientData.shownStamina) * 0.5f;
        ClientData.shownHealth += (player.getHealth() - ClientData.shownHealth) * 0.3f;

        if (mc.screen != null) {
            return;
        }
        for (int i = 0; i < KeyBindings.TECHNIQUES.length; i++) {
            while (KeyBindings.TECHNIQUES[i].consumeClick()) {
                PacketDistributor.sendToServer(new Payloads.UseTechnique(i));
            }
        }
        while (KeyBindings.TOGGLE_ARMOR.consumeClick()) {
            PacketDistributor.sendToServer(Payloads.ToggleArmor.INSTANCE);
        }
        while (KeyBindings.STATUS.consumeClick()) {
            mc.setScreen(new KnightMenuScreen(KnightMenuScreen.Page.STATUS));
        }
        while (KeyBindings.TECHNIQUE_MENU.consumeClick()) {
            mc.setScreen(new KnightMenuScreen(KnightMenuScreen.Page.TECHNIQUES));
        }
        while (KeyBindings.DASH.consumeClick()) {
            dash(player);
        }

        // G: tap = aura, hold = burst
        while (KeyBindings.COSMO_MODE.consumeClick()) {
            // handled by the hold timer below
        }
        if (KeyBindings.COSMO_MODE.isDown() && mc.screen == null) {
            modeHold++;
            if (modeHold == 12 && !modeFired) {
                modeFired = true;
                PacketDistributor.sendToServer(new Payloads.CosmoMode(1));
            }
        } else {
            if (modeHold > 0 && !modeFired) {
                PacketDistributor.sendToServer(new Payloads.CosmoMode(0));
            }
            modeHold = 0;
            modeFired = false;
        }
        while (KeyBindings.SEVENTH_SENSE.consumeClick()) {
            PacketDistributor.sendToServer(new Payloads.CosmoMode(2));
        }
        while (KeyBindings.CRAFTING.consumeClick()) {
            mc.setScreen(new com.cosmocraft.client.screen.CraftScreen());
        }
        while (KeyBindings.SHOP.consumeClick()) {
            mc.setScreen(new com.cosmocraft.client.screen.ShopScreen());
        }
        while (KeyBindings.MAP.consumeClick()) {
            PacketDistributor.sendToServer(new Payloads.Movement(Payloads.Movement.OPEN_MAP, 0, 0));
        }
        movements(mc, player);

        // double tap sneak = dash (in the air, sneak is the Cosmo landing instead)
        boolean sneakDown = mc.options.keyShift.isDown();
        if (sneakDown && !sneakWasDown && !player.onGround() && landingAllowed(mc, player)) {
            PacketDistributor.sendToServer(new Payloads.Movement(Payloads.Movement.LANDING, 0, 0));
        } else if (sneakDown && !sneakWasDown && ClientConfig.DOUBLE_TAP_SNEAK_DASH.get()) {
            if (ticks - lastSneakTap <= 6) {
                dash(player);
                lastSneakTap = -100;
            } else {
                lastSneakTap = ticks;
            }
        }
        sneakWasDown = sneakDown;

        // jump pressed in the air = Cosmo jump
        boolean jumpDown = mc.options.keyJump.isDown();
        if (jumpDown && !jumpWasDown && !player.onGround() && !player.getAbilities().flying && !player.isInWater()
                && !player.onClimbable() && !player.isPassenger() && player.getDeltaMovement().y < 0.35) {
            PacketDistributor.sendToServer(new Payloads.Movement(Payloads.Movement.COSMO_JUMP, 0, 0));
        }
        jumpWasDown = jumpDown;
    }

    /** Guard (right click with an empty hand) and wall run. */
    private static void movements(Minecraft mc, LocalPlayer player) {
        var data = ClientData.get();
        boolean wantGuard = mc.options.keyUse.isDown() && player.getMainHandItem().isEmpty()
                && !(mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult)
                && data.level() >= com.cosmocraft.core.CosmoConfig.GUARD_LEVEL.get() && data.stamina() > 5;
        if (wantGuard != guarding) {
            guarding = wantGuard;
            PacketDistributor.sendToServer(new Payloads.Guard(guarding));
        }
        if (player.onGround()) {
            wallRunTicks = 0;
        }
        boolean wallRun = player.horizontalCollision && mc.options.keyUp.isDown() && !player.onGround() && !player.getAbilities().flying
                && data.level() >= com.cosmocraft.core.CosmoConfig.WALL_RUN_LEVEL.get() && data.stamina() > 4 && wallRunTicks < 30;
        if (wallRun) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, 0.3, motion.z);
            if (wallRunTicks++ % 4 == 0) {
                PacketDistributor.sendToServer(new Payloads.Movement(Payloads.Movement.WALL_RUN, 0, 0));
            }
        }
    }

    private static boolean landingAllowed(Minecraft mc, LocalPlayer player) {
        if (ClientData.get().level() < com.cosmocraft.core.CosmoConfig.LANDING_LEVEL.get() || player.getAbilities().flying || player.isInWater()) {
            return false;
        }
        Vec3 from = player.position();
        var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(from, from.add(0, -3, 0),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.ANY, player));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    private static void dash(LocalPlayer player) {
        float forward = player.input.forwardImpulse;
        float strafe = player.input.leftImpulse;
        Vec3 dir = Vec3.ZERO;
        if (Math.abs(forward) > 0.01f || Math.abs(strafe) > 0.01f) {
            float yaw = (float) Math.toRadians(player.getYRot());
            double sin = Math.sin(yaw), cos = Math.cos(yaw);
            dir = new Vec3(strafe * cos - forward * sin, 0, forward * cos + strafe * sin);
        }
        PacketDistributor.sendToServer(new Payloads.Movement(Payloads.Movement.DASH, (float) dir.x, (float) dir.z));
    }

    @SubscribeEvent
    static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        CameraShake.apply(event);
    }

    @SubscribeEvent
    static void onFov(ViewportEvent.ComputeFov event) {
        event.setFOV(event.getFOV() * CameraShake.fovMultiplier());
    }

    @SubscribeEvent
    static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (!ClientConfig.HIDE_VANILLA_HEALTH.get()) {
            return;
        }
        if (event.getName().equals(VanillaGuiLayers.PLAYER_HEALTH) || event.getName().equals(VanillaGuiLayers.ARMOR_LEVEL)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientData.reset();
        FireClockHud.start = FireClockHud.HIDDEN;
        com.cosmocraft.client.anim.TechniquePoses.clear();
        VfxManager.clear();
        com.cosmocraft.client.vfx.BeamRenderer.clear();
        com.cosmocraft.client.vfx.WorldFx.clear();
        com.cosmocraft.client.fx3d.FxObjects.clear();
    }
}
