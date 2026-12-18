package com.cosmocraft.client;

import java.util.ArrayList;
import java.util.List;

import com.cosmocraft.Cosmocraft;
import com.cosmocraft.armor.ArmorManager;
import com.cosmocraft.armor.CosmoArmor;
import com.cosmocraft.armor.CosmoArmors;
import com.cosmocraft.client.screen.KnightMenuScreen;
import com.cosmocraft.client.screen.MasterDialogScreen;
import com.cosmocraft.client.screen.RouletteScreen;
import com.cosmocraft.network.Payloads;
import com.cosmocraft.player.PlayerData;
import com.cosmocraft.player.PlayerProgress;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Development only: with {@code -Dcosmocraft.autotest=true} the client plays a scripted session in singleplayer
 * (armors, every technique, screens) and saves screenshots to {@code run/screenshots}, then quits.
 * Used to check the visuals without a person at the keyboard.
 */
public final class ClientAutoTest {
    public static final boolean ENABLED = Boolean.getBoolean("cosmocraft.autotest");

    private record Step(int delay, Runnable action) {}

    private static final List<Step> STEPS = new ArrayList<>();
    private static int index = 0;
    private static int wait = 200;
    private static boolean built = false;

    private static float balanceStart, balanceTaken;

    private ClientAutoTest() {}

    private static void add(int delay, Runnable action) {
        STEPS.add(new Step(delay, action));
    }

    /** Set by a step that must run again (see {@link #waitFor}). */
    private static boolean repeat = false;

    /** Repeats (every second) until the condition holds, at most maxSeconds; then records a failed check. */
    private static void waitFor(String what, java.util.function.BooleanSupplier condition, int maxSeconds) {
        int[] tries = {0};
        add(20, () -> {
            if (condition.getAsBoolean()) {
                Cosmocraft.LOGGER.info("[AutoTest] ready: {} after {} s", what, tries[0]);
            } else if (++tries[0] < maxSeconds) {
                repeat = true;
            } else {
                check("wait " + what, false, "not ready after " + maxSeconds + " s");
            }
        });
    }

    private static final java.util.concurrent.atomic.AtomicInteger checks = new java.util.concurrent.atomic.AtomicInteger();
    /** Failed checks, failed steps and failed server actions (render and server threads both write here). */
    private static final List<String> failures = java.util.Collections.synchronizedList(new ArrayList<>());
    /** The last step of the script started: a run that crashes or is closed before it is INCOMPLETE, never PASS. */
    private static volatile boolean completed = false;

    /** A step that could not do its work: the run is FAIL even if every check passed. */
    private static void stepFailed(String what, Throwable error) {
        failures.add(what + ": " + error);
        Cosmocraft.LOGGER.error("[AutoTest] STEP FAIL {}", what, error);
    }

    /**
     * The verdict of the run, written to autotest-result.txt in the game directory when the game closes (also after a
     * crash). PASS needs the whole script run, no failed step and at least one check; a run with no check at all
     * (screenshots only) is NO_CHECKS. build.gradle fails runClientAutotest when the file is not PASS or NO_CHECKS.
     */
    private static String verdict() {
        if (!completed) {
            return "INCOMPLETE";
        }
        if (!failures.isEmpty()) {
            return "FAIL";
        }
        return checks.get() > 0 ? "PASS" : "NO_CHECKS";
    }

    private static boolean resultInstalled = false;

    /** Clears the verdict of an older run and writes this run's verdict when the game closes. */
    private static void installResult() {
        if (resultInstalled) {
            return;
        }
        resultInstalled = true;
        try {
            java.nio.file.Files.deleteIfExists(Minecraft.getInstance().gameDirectory.toPath().resolve("autotest-result.txt"));
        } catch (java.io.IOException e) {
            Cosmocraft.LOGGER.error("[AutoTest] could not clear the old result", e);
        }
        Runtime.getRuntime().addShutdownHook(new Thread(ClientAutoTest::writeResult, "cosmocraft-autotest-result"));
    }

    private static void writeResult() {
        java.nio.file.Path file = Minecraft.getInstance().gameDirectory.toPath().resolve("autotest-result.txt");
        StringBuilder text = new StringBuilder(verdict()).append('\n')
                .append("scenario=").append(System.getProperty("cosmocraft.autotest.only")).append('\n')
                .append("checks=").append(checks.get()).append('\n')
                .append("steps=").append(index).append('/').append(STEPS.size()).append('\n');
        synchronized (failures) {
            failures.forEach(failure -> text.append("failure=").append(failure).append('\n'));
        }
        try {
            java.nio.file.Files.writeString(file, text.toString());
        } catch (java.io.IOException e) {
            Cosmocraft.LOGGER.error("[AutoTest] could not write {}", file, e);
        }
    }

    /** An assertion of the scripted scenario: logged as CHECK PASS/FAIL and counted in the final result. */
    private static void check(String name, boolean ok, Object detail) {
        checks.incrementAndGet();
        if (ok) {
            Cosmocraft.LOGGER.info("[AutoTest] CHECK PASS {} ({})", name, detail);
        } else {
            failures.add(name + ": " + detail);
            Cosmocraft.LOGGER.error("[AutoTest] CHECK FAIL {} ({})", name, detail);
        }
    }

    private static boolean musicPlaying(String id) {
        var holder = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.getHolder(Cosmocraft.id(id)).orElseThrow();
        return Minecraft.getInstance().getMusicManager().isPlayingMusic(new net.minecraft.sounds.Music(holder, 0, 0, false));
    }

    private static void server(java.util.function.Consumer<ServerPlayer> action) {
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) {
            stepFailed("server step", new IllegalStateException("no server or no player"));
            return;
        }
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (player == null) {
                stepFailed("server step", new IllegalStateException("player not on the server"));
                return;
            }
            try {
                action.accept(player);
            } catch (RuntimeException e) {
                stepFailed("server step", e);
            }
        });
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "autotest_" + name + ".png", mc.getMainRenderTarget(), msg -> {});
        Cosmocraft.LOGGER.info("[AutoTest] screenshot {} ({} fx objects)", name, com.cosmocraft.client.fx3d.FxObjects.count());
    }

    /**
     * Visual pass of the techniques (V.7): for each of the 5 techniques of one cloth, three zombies in a diagonal, the
     * technique fired in first person and again in third person (from behind), three pictures each.
     * AUTOTEST_ONLY=moves AUTOTEST_ARMOR=pegasus [AUTOTEST_SLOTS=0,2] AUTOTEST_SIZE=1280x720
     */
    private static void movesSteps(CosmoArmor armor) {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> setupArmor(armor));
        String slots = System.getProperty("cosmocraft.autotest.slots", "0,1,2,3,4");
        Vec3[] start = new Vec3[1];
        int[] when = {2, 6, 14, 24};
        for (String slotText : slots.split(",")) {
            int slot = Integer.parseInt(slotText.trim());
            for (boolean third : new boolean[] {false, true}) {
                add(10, () -> server(p -> {
                    p.setInvulnerable(true);
                    p.serverLevel().setDayTime(6000);
                    p.serverLevel().getEntitiesOfClass(Zombie.class, p.getBoundingBox().inflate(30)).forEach(z -> z.discard());
                    p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(30)).forEach(z -> z.discard());
                    if (start[0] == null) {
                        start[0] = p.position();
                        // on the open lawn of the hub, away from its lamps and columns
                        var hub = com.cosmocraft.world.SanctuaryHub.center(p.server);
                        if (hub != null && com.cosmocraft.world.WorldData.get(p.server).flag(com.cosmocraft.world.SanctuaryHub.FLAG)) {
                            start[0] = new Vec3(hub.getX() - 23.5, hub.getY(), hub.getZ() - 5.5);
                        }
                    }
                    p.getAbilities().flying = false;
                    p.onUpdateAbilities();
                    p.teleportTo(p.serverLevel(), start[0].x, start[0].y, start[0].z, -50, 5);
                    p.setDeltaMovement(Vec3.ZERO);
                    // the fourth technique is often a grab or a close strike: one zombie close in front
                    double[][] spots = slot == 3 ? new double[][] {{8, 7}, {2.4, 2.0}, {11, 3}} : new double[][] {{8, 7}, {4, 9}, {11, 3}};
                    for (int i = 0; i < 3; i++) {
                        Zombie z = EntityType.ZOMBIE.create(p.serverLevel());
                        com.cosmocraft.entity.MobLevels.mark(z, 1);
                        z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET));
                        z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
                        z.setHealth(500);
                        z.moveTo(start[0].x + spots[i][0], start[0].y, start[0].z + spots[i][1], 180, 0);
                        z.setNoAi(true);
                        p.serverLevel().addFreshEntity(z);
                    }
                    PlayerProgress.data(p).setCosmo(PlayerProgress.maxCosmo(PlayerProgress.data(p)));
                    PlayerProgress.data(p).clearCooldowns();
                }));
                add(5, () -> {
                    mc.options.setCameraType(third ? net.minecraft.client.CameraType.THIRD_PERSON_BACK : net.minecraft.client.CameraType.FIRST_PERSON);
                    mc.options.hideGui = true;
                });
                // passive techniques (Phoenix rebirth) cannot be cast: their object script is played as the game would
                add(10, () -> server(p -> {
                    var technique = com.cosmocraft.technique.TechniqueRegistry.of(armor, slot);
                    if (technique.isPassive()) {
                        com.cosmocraft.network.VfxSender.of(com.cosmocraft.network.VfxType.REVIVE).entity(p).color(armor.color()).duration(40).send(p.serverLevel());
                        com.cosmocraft.network.VfxSender.of(com.cosmocraft.network.VfxType.OBJECT).entity(p).pos(p.getEyePosition()).dir(p.getLookAngle())
                                .color(armor.color()).duration(40).text(technique.id()).send(p.serverLevel());
                    } else {
                        com.cosmocraft.technique.TechniqueManager.tryUse(p, slot);
                    }
                }));
                int last = 0;
                // long charges (ultimates) also get a picture of the preparation, just before the strike
                int windup = com.cosmocraft.technique.TechniqueRegistry.of(armor, slot).windup();
                if (windup >= 12) {
                    String name = armor.id() + "_t" + (slot + 1) + (third ? "_3p_" : "_1p_") + "w";
                    add(windup - 3, () -> shot(name));
                    last = windup - 3;
                }
                for (int k = 0; k < when.length; k++) {
                    int at = when[k] + windup;
                    String name = armor.id() + "_t" + (slot + 1) + (third ? "_3p_" : "_1p_") + (char) ('a' + k);
                    add(at - last, () -> shot(name));
                    last = at;
                }
                add(60, () -> {});
            }
        }
        add(20, () -> mc.stop());
    }

    /** The world boss: the announcement, the look of Isaak and his three attacks, with the damage each one did. */
    private static void krakenSteps() {
        Minecraft mc = Minecraft.getInstance();
        com.cosmocraft.entity.KrakenBoss[] boss = new com.cosmocraft.entity.KrakenBoss[1];
        float[] health = new float[1];
        // a fresh level 25 knight (no points spent), so the damage measured is what a real player of that level takes
        add(5, () -> server(p -> {
            com.cosmocraft.armor.ArmorManager.unequip(p, false);
            PlayerData data = PlayerProgress.data(p);
            data.reset();
            data.setGreeted(true);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
            p.setInvulnerable(false);
            PlayerProgress.applyModifiers(p);
        }));
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(5, () -> server(p -> { com.cosmocraft.armor.ArmorManager.equip(p); p.setHealth(p.getMaxHealth()); }));
        add(10, () -> server(p -> {
            p.serverLevel().setDayTime(5000);
            p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(60)).forEach(m -> m.discard());
            boolean ok = com.cosmocraft.world.WorldBoss.spawn(p.server, p);
            Cosmocraft.LOGGER.info("[AutoTest] kraken spawn {}", ok);
            boss[0] = com.cosmocraft.world.WorldBoss.active(p.server);
        }));
        add(40, () -> shot("kraken_spawn"));
        add(5, () -> server(p -> {
            var b = boss[0];
            Vec3 f = Vec3.directionFromRotation(0, p.getYRot());
            b.moveTo(p.getX() + f.x * 6, p.getY(), p.getZ() + f.z * 6, p.getYRot() + 180, 0);
            b.setNoAi(true);
            Cosmocraft.LOGGER.info("[AutoTest] kraken health {} player max health {}", b.getMaxHealth(), p.getMaxHealth());
        }));
        add(5, () -> { mc.options.hideGui = false; mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); });
        add(30, () -> shot("kraken_look"));
        String[] names = {"beam", "tentacles", "ring"};
        int[][] shots = {{10, 22, 34}, {10, 30, 38}, {2, 6, 12}};
        for (int a = 0; a < 3; a++) {
            final int attack = a;
            add(10, () -> server(p -> {
                var b = boss[0];
                Vec3 f = Vec3.directionFromRotation(0, p.getYRot());
                double d = attack == 2 ? 3 : 8;
                p.setHealth(p.getMaxHealth());
                p.removeAllEffects();
                b.moveTo(p.getX() + f.x * d, p.getY(), p.getZ() + f.z * d, p.getYRot() + 180, 0);
                b.setNoAi(false);
                b.setTarget(p);
                health[0] = p.getHealth();
                b.forceAttack(attack);
            }));
            int last = 0;
            for (int k = 0; k < 3; k++) {
                final int at = shots[a][k];
                final String name = "kraken_" + names[a] + "_" + (char) ('a' + k);
                add(at - last, () -> shot(name));
                last = at;
                if (attack == 1 && k == 0) {
                    // the player steps out of the circle and watches the tentacle come out
                    add(1, () -> server(p -> {
                        Vec3 back = Vec3.directionFromRotation(0, p.getYRot()).scale(-4);
                        p.teleportTo(p.serverLevel(), p.getX() + back.x, p.getY(), p.getZ() + back.z, p.getYRot(), 15);
                    }));
                    last += 1;
                }
            }
            float[] low = {Float.MAX_VALUE};
            for (int k = 0; k < 25; k++) {
                add(2, () -> server(p -> low[0] = Math.min(low[0], p.getHealth())));
            }
            add(1, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] kraken {} damage {} (player health {}/{})", names[attack], health[0] - low[0],
                    p.getHealth(), p.getMaxHealth())));
        }
        add(5, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        add(5, () -> server(p -> { p.setHealth(p.getMaxHealth()); boss[0].forceAttack(1); }));
        add(31, () -> shot("kraken_tentacles_3p"));
        add(5, () -> server(p -> boss[0].forceAttack(3)));
        add(40, () -> shot("kraken_enraged"));
        add(5, () -> server(p -> { p.setInvulnerable(true); boss[0].hurt(p.damageSources().playerAttack(p), 100000); }));
        add(40, () -> shot("kraken_defeated"));
        add(20, () -> mc.stop());
    }

    private static void setupArmor(CosmoArmor armor) {
        server(p -> {
            PlayerData data = PlayerProgress.data(p);
            data.resetUnlocks(armor.id());
            ArmorManager.switchArmor(p, armor, true);
            for (int slot = 0; slot < 5; slot++) {
                data.unlock(armor.id(), slot);
            }
            PlayerProgress.setLevel(p, 25, false);
            p.setYRot(0);
            p.setXRot(0);
            p.connection.teleport(p.getX(), p.getY(), p.getZ(), 0, 5);
            PlayerProgress.sync(p);
        });
    }

    private static void dummies() {
        server(p -> {
            p.serverLevel().getEntitiesOfClass(Zombie.class, p.getBoundingBox().inflate(40)).forEach(z -> z.discard());
            for (int i = -1; i <= 1; i++) {
                Zombie z = EntityType.ZOMBIE.create(p.serverLevel());
                z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
                z.setHealth(500);
                z.setNoAi(true);
                z.setSilent(true);
                z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET));
                Vec3 at = p.position().add(i * 2.5, 0, 6);
                z.moveTo(at.x, at.y, at.z, 180, 0);
                p.serverLevel().addFreshEntity(z);
            }
        });
    }

    private static void technique(CosmoArmor armor, int slot, int shotDelay) {
        add(10, () -> server(p -> {
            PlayerData data = PlayerProgress.data(p);
            data.setCosmo(PlayerProgress.maxCosmo(data));
            data.clearCooldowns();
            PlayerProgress.sync(p);
        }));
        add(4, () -> PacketDistributor.sendToServer(new Payloads.UseTechnique(slot)));
        add(shotDelay, () -> shot(armor.id() + "_t" + (slot + 1)));
        add(55 - shotDelay, () -> {});
    }

    private static void build() {
        built = true;
        Minecraft mc = Minecraft.getInstance();
        installResult();
        mc.options.pauseOnLostFocus = false;
        add(0, () -> server(p -> {
            p.serverLevel().setDayTime(13000); // dusk: particles read better
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        }));
        add(60, () -> shot("first_join"));
        if ("showcase".equals(System.getProperty("cosmocraft.autotest.only"))) {
            showcaseSteps();
            return;
        }
        if ("marker".equals(System.getProperty("cosmocraft.autotest.only"))) {
            markerSteps();
            return;
        }
        if ("colosseum".equals(System.getProperty("cosmocraft.autotest.only"))) {
            add(10, () -> server(p -> {
                p.setInvulnerable(true);
                p.serverLevel().setDayTime(5000);
                com.cosmocraft.world.act1.Act1.buildNow(p.server);
            }));
            add(900, () -> {});
            Object[][] views = {{"colosseum_inside", 0.0, 1.0, 6.0, 180f, -10f}, {"colosseum_air", 30.0, 26.0, 30.0, 135f, 35f}, {"colosseum_gate_out", 34.0, 2.0, 0.0, 90f, 0f}};
            for (Object[] v : views) {
                add(10, () -> server(p -> {
                    var col = com.cosmocraft.world.WorldData.get(p.server).anchor("colosseum").pos();
                    p.getAbilities().mayfly = true;
                    p.getAbilities().flying = true;
                    p.onUpdateAbilities();
                    p.teleportTo(p.serverLevel(), col.getX() + 0.5 + (double) v[1], col.getY() + (double) v[2], col.getZ() + 0.5 + (double) v[3], (float) v[4], (float) v[5]);
                }));
                add(100, () -> shot((String) v[0]));
            }
            add(20, () -> Minecraft.getInstance().stop());
            return;
        }
        if ("seventh".equals(System.getProperty("cosmocraft.autotest.only"))) {
            add(5, () -> setupArmor(CosmoArmors.LEO));
            add(10, () -> server(p -> {
                PlayerProgress.data(p).setSeventhSense(true);
                PlayerProgress.data(p).setCooldownEnd(com.cosmocraft.cosmo.SeventhSense.COOLDOWN_ID, 0);
                p.setInvulnerable(true);
                com.cosmocraft.cosmo.SeventhSense.activate(p);
            }));
            add(4, () -> shot("seventh_flash"));
            add(40, () -> shot("seventh_glow"));
            add(20, () -> Minecraft.getInstance().stop());
            return;
        }
        if ("sanctuary".equals(System.getProperty("cosmocraft.autotest.only"))) {
            Object[][] views = {{"sanctuary_arch", -24.0, 2.0, 0.0, -90f, 5f}, {"sanctuary_temple", 2.0, 2.0, 0.0, -90f, -12f}, {"sanctuary_air", -30.0, 22.0, 22.0, -125f, 30f}};
            for (Object[] v : views) {
                add(10, () -> server(p -> {
                    p.setInvulnerable(true);
                    p.serverLevel().setDayTime(5000);
                    var s = com.cosmocraft.world.WorldData.get(p.server).statue("sanctuary").pos().pos();
                    p.getAbilities().mayfly = true;
                    p.getAbilities().flying = true;
                    p.onUpdateAbilities();
                    p.teleportTo(p.serverLevel(), s.getX() + 0.5 + (double) v[1], s.getY() + (double) v[2], s.getZ() + 0.5 + (double) v[3], (float) v[4], (float) v[5]);
                }));
                add(80, () -> shot((String) v[0]));
            }
            add(20, () -> Minecraft.getInstance().stop());
            return;
        }
        if ("hub".equals(System.getProperty("cosmocraft.autotest.only"))) {
            // each view: name, eye offset from the statue, and the point looked at (offsets too)
            double[][] at = {{-55, 50, 0, 0, 0, 0}, {0, 75, 1, 0, 0, 0}, {8, 4, -8, 23, 6, -23}, {10, 4, 8, 26, 1, 20}, {3, 4, 12, 10, 1, 31},
                    {-2, 4, 12, -9, 1, 32}, {-10, 4, 7, -27, 4, 19}, {-10, 4, -7, -27, 2, -19}, {-2, 4, -12, -6, 2, -32}, {2, 6, 0, 40, 18, 0},
                    {0, 3, -7, 0, 4, -16}, {-30, 30, -30, 23, 6, -23}};
            String[] names = {"hub_air", "hub_top", "hub_master", "hub_arena", "hub_training", "hub_market", "hub_dungeons", "hub_forge", "hub_orders",
                    "hub_stairs", "hub_boards", "hub_master_air"};
            add(5, () -> setupArmor(CosmoArmors.PEGASUS));
            add(5, () -> server(p -> com.cosmocraft.world.SanctuaryHub.rebuild(p.server)));
            for (int i = 0; i < at.length; i++) {
                final double[] v = at[i];
                final String name = names[i];
                add(10, () -> server(p -> {
                    p.setInvulnerable(true);
                    p.serverLevel().setDayTime(5000);
                    var s = com.cosmocraft.world.WorldData.get(p.server).statue("sanctuary").pos().pos();
                    p.getAbilities().mayfly = true;
                    p.getAbilities().flying = true;
                    p.onUpdateAbilities();
                    double dx = v[3] - v[0], dy = v[4] - v[1], dz = v[5] - v[2];
                    float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                    float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
                    p.teleportTo(p.serverLevel(), s.getX() + 0.5 + v[0], s.getY() + v[1], s.getZ() + 0.5 + v[2], yaw, pitch);
                }));
                add(90, () -> shot(name));
            }
            // the Oracle spins the roulette for a Destiny Stone
            add(5, () -> server(p -> {
                var oracles = p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.VillagerNpc.class, p.getBoundingBox().inflate(80),
                        npc -> npc.role().equals("hub_oracle"));
                if (oracles.isEmpty()) {
                    Cosmocraft.LOGGER.warn("[AutoTest] hub: no oracle");
                    return;
                }
                var o = oracles.get(0);
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
                p.teleportTo(p.serverLevel(), o.getX() - 3, o.getY(), o.getZ() + 3, 0, 0);
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, o.getEyePosition());
                p.getInventory().add(new net.minecraft.world.item.ItemStack(com.cosmocraft.core.ModRegistries.DESTINY_STONE.get()));
                Cosmocraft.LOGGER.info("[AutoTest] hub: oracle at {}", o.blockPosition());
                com.cosmocraft.world.Rodorio.talk(p, o);
            }));
            add(40, () -> shot("hub_oracle_dialog"));
            add(5, () -> {
                if (mc.screen != null) {
                    mc.screen.onClose();
                }
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.cosmocraft.network.Payloads.HubAction("reroll"));
            });
            add(30, () -> shot("hub_oracle_spin"));
            add(120, () -> shot("hub_oracle_result"));
            add(20, () -> mc.stop());
            return;
        }
        if ("market".equals(System.getProperty("cosmocraft.autotest.only"))) {
            add(5, () -> setupArmor(CosmoArmors.PEGASUS));
            add(5, () -> server(p -> {
                var data = com.cosmocraft.economy.MarketData.get(p.server);
                for (var l : new java.util.ArrayList<>(data.listings().values())) {
                    data.remove(l.id());
                }
                java.util.UUID other = java.util.UUID.nameUUIDFromBytes("seller".getBytes());
                com.cosmocraft.economy.Market.listForTest(p.server, other, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 5), 750);
                com.cosmocraft.economy.Market.listForTest(p.server, other, new net.minecraft.world.item.ItemStack(com.cosmocraft.core.ModRegistries.XP_POTIONS.get(2).get(), 3), 900);
                com.cosmocraft.economy.Market.listForTest(p.server, other, com.cosmocraft.economy.GearManager.random(p.getRandom(), 3), 2500);
                com.cosmocraft.economy.Market.listForTest(p.server, p.getUUID(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 16), 40);
                data.send(p.getUUID(), net.minecraft.world.item.ItemStack.EMPTY, 380, "market.cosmocraft.mail.sold", "Seiya", System.currentTimeMillis());
                PlayerProgress.data(p).setDracmas(5000);
                PlayerProgress.sync(p);
            }));
            add(10, () -> mc.setScreen(new com.cosmocraft.client.screen.MarketScreen()));
            String[] tabs = {"buy", "sell", "mine", "mail"};
            for (int i = 0; i < tabs.length; i++) {
                final int index = i;
                add(15, () -> {
                    if (mc.screen instanceof com.cosmocraft.client.screen.MarketScreen m) {
                        m.openTab(com.cosmocraft.client.screen.MarketScreen.Tab.values()[index]);
                    }
                });
                add(15, () -> shot("market_" + tabs[index]));
            }
            add(20, () -> mc.stop());
            return;
        }
        if ("orders".equals(System.getProperty("cosmocraft.autotest.only"))) {

            add(5, () -> setupArmor(CosmoArmors.PEGASUS));
            add(5, () -> server(p -> {
                var data = com.cosmocraft.social.OrderData.get(p.server);
                if (data.of(p.getUUID()) != null) {
                    data.disband(data.of(p.getUUID()));
                }
                data.create("Cavaleiros de Atena", 3, p.getUUID(), p.getGameProfile().getName());
                com.cosmocraft.social.Pvp.enable(p);
            }));
            add(60, () -> mc.player.connection.sendChat("Ola, Cavaleiros!"));
            add(10, () -> mc.player.connection.sendCommand("ordem info"));
            add(10, () -> mc.player.connection.sendCommand("oc Encontro no Santuario"));
            add(20, () -> shot("orders_chat"));
            add(5, () -> mc.options.keyPlayerList.setDown(true));
            add(10, () -> shot("orders_tab"));
            add(5, () -> mc.options.keyPlayerList.setDown(false));
            add(20, () -> mc.stop());
            return;
        }
        if ("kraken".equals(System.getProperty("cosmocraft.autotest.only"))) {
            krakenSteps();
            return;
        }
        if ("silver".equals(System.getProperty("cosmocraft.autotest.only"))) {
            for (CosmoArmor a : new CosmoArmor[] {CosmoArmors.LIZARD, CosmoArmors.EAGLE, CosmoArmors.CROW}) {
                add(5, () -> setupArmor(a));
                add(10, () -> server(p -> {
                    com.cosmocraft.armor.ArmorManager.equip(p);
                    p.setInvulnerable(true);
                    p.serverLevel().setDayTime(13000);
                    PlayerProgress.data(p).setCosmo(PlayerProgress.maxCosmo(PlayerProgress.data(p)));
                    for (int i = 0; i < 3; i++) {
                        Zombie z = EntityType.ZOMBIE.create(p.serverLevel());
                        com.cosmocraft.entity.MobLevels.mark(z, 1);
                        z.moveTo(p.getX() + (i - 1) * 2, p.getY(), p.getZ() + 5, 180, 0);
                        z.setNoAi(true);
                        p.serverLevel().addFreshEntity(z);
                    }
                }));
                add(5, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
                add(40, () -> shot("silver_" + a.id() + "_cloth"));
                add(5, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
                add(5, () -> server(p -> com.cosmocraft.technique.TechniqueManager.tryUse(p, 4)));
                add(28, () -> shot("silver_" + a.id() + "_ultimate"));
                add(60, () -> server(p -> p.serverLevel().getEntitiesOfClass(Zombie.class, p.getBoundingBox().inflate(20)).forEach(z -> z.discard())));
            }
            add(20, () -> Minecraft.getInstance().stop());
            return;
        }
        if ("music".equals(System.getProperty("cosmocraft.autotest.only"))) {
            add(5, () -> server(p -> {
                p.setInvulnerable(true);
                var r = com.cosmocraft.world.WorldData.get(p.server).statue("rodorio").pos().pos();
                p.teleportTo(p.serverLevel(), r.getX() + 2.5, r.getY(), r.getZ() + 2.5, 0, 0);
            }));
            add(200, () -> Cosmocraft.LOGGER.info("[AutoTest] music in Rodorio: rodorio {} battle {} sanctuary {}", musicPlaying("music_rodorio"), musicPlaying("music_battle"), musicPlaying("music_sanctuary")));
            add(5, () -> server(p -> {
                var b = com.cosmocraft.core.ModRegistries.BLACK_LEADER.get().create(p.serverLevel());
                b.moveTo(p.getX() + 6, p.getY(), p.getZ());
                b.setNoAi(true);
                p.serverLevel().addFreshEntity(b);
            }));
            add(120, () -> Cosmocraft.LOGGER.info("[AutoTest] music near a boss: rodorio {} battle {}", musicPlaying("music_rodorio"), musicPlaying("music_battle")));
            add(5, () -> server(p -> act1KillAll(p, com.cosmocraft.entity.BlackLeader.class)));
            add(120, () -> Cosmocraft.LOGGER.info("[AutoTest] music after the boss: rodorio {} battle {}", musicPlaying("music_rodorio"), musicPlaying("music_battle")));
            add(20, () -> Minecraft.getInstance().stop());
            return;
        }
        if ("meteor".equals(System.getProperty("cosmocraft.autotest.only"))) {
            meteorSteps();
            return;
        }
        if ("hudlayout".equals(System.getProperty("cosmocraft.autotest.only"))) {
            hudLayoutSteps();
            return;
        }
        if ("hubterrain".equals(System.getProperty("cosmocraft.autotest.only"))) {
            hubTerrainSteps();
            return;
        }
        if ("collection".equals(System.getProperty("cosmocraft.autotest.only"))) {
            collectionSteps();
            return;
        }
        if ("album".equals(System.getProperty("cosmocraft.autotest.only"))) {
            add(5, () -> setupArmor(CosmoArmors.PEGASUS));
            add(5, () -> setupArmor(CosmoArmors.LEO));
            add(20, () -> Minecraft.getInstance().setScreen(new com.cosmocraft.client.screen.KnightMenuScreen(com.cosmocraft.client.screen.KnightMenuScreen.Page.ALBUM)));
            add(80, () -> shot("menu_album"));
            add(5, () -> Minecraft.getInstance().setScreen(new com.cosmocraft.client.screen.KnightMenuScreen(com.cosmocraft.client.screen.KnightMenuScreen.Page.QUESTS)));
            add(80, () -> shot("menu_quests"));
            add(20, () -> Minecraft.getInstance().stop());
            return;
        }
        if ("pace".equals(System.getProperty("cosmocraft.autotest.only"))) {
            paceSteps();
            return;
        }
        if ("upgrade".equals(System.getProperty("cosmocraft.autotest.only"))) {
            upgradeSteps();
            return;
        }
        if ("assembly".equals(System.getProperty("cosmocraft.autotest.only"))) {
            add(5, () -> setupArmor(CosmoArmors.PEGASUS));
            add(40, () -> setupArmor(CosmoArmors.LEO));
            for (int k : new int[] {12, 22, 16, 14, 10}) {
                add(k, () -> shot("assembly_" + Minecraft.getInstance().level.getGameTime()));
            }
            // the urn opening the Knight menu
            add(40, () -> Minecraft.getInstance().setScreen(new KnightMenuScreen(KnightMenuScreen.Page.STATUS)));
            add(4, () -> shot("assembly_urn_1"));
            add(4, () -> shot("assembly_urn_2"));
            add(6, () -> shot("assembly_urn_3"));
            add(4, () -> shot("assembly_urn_4"));
            add(5, () -> shot("assembly_urn_5"));
            add(20, () -> Minecraft.getInstance().setScreen(null));
            add(5, () -> setupArmor(CosmoArmors.PEGASUS));
            add(130, () -> Minecraft.getInstance().setScreen(new KnightMenuScreen(KnightMenuScreen.Page.STATUS)));
            add(9, () -> shot("assembly_urn_silver"));
            add(30, () -> Minecraft.getInstance().stop());
            return;
        }
        if ("moves".equals(System.getProperty("cosmocraft.autotest.only"))) {
            movesSteps(CosmoArmors.get(System.getProperty("cosmocraft.autotest.armor", "pegasus")));
            return;
        }
        if ("chains".equals(System.getProperty("cosmocraft.autotest.only"))) {
            add(5, () -> setupArmor(CosmoArmors.ANDROMEDA));
            Object[][] moves = {{0, "chain_a", 3}, {0, "chain_b", 6}, {0, "chain_c", 12}, {2, "thunder_a", 4}, {2, "thunder_b", 9}, {3, "net_a", 8}, {3, "net_b", 20}};
            for (Object[] m : moves) {
                add(10, () -> server(p -> {
                    p.setInvulnerable(true);
                    p.serverLevel().setDayTime(6000);
                    com.cosmocraft.armor.ArmorManager.equip(p);
                    p.serverLevel().getEntitiesOfClass(Zombie.class, p.getBoundingBox().inflate(30)).forEach(z -> z.discard());
                    p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), -50, 5);
                    double[][] spots = {{8, 7}, {4, 9}, {11, 3}};
                    for (int i = 0; i < 3; i++) {
                        Zombie z = EntityType.ZOMBIE.create(p.serverLevel());
                        com.cosmocraft.entity.MobLevels.mark(z, 1);
                        z.moveTo(p.getX() + spots[i][0], p.getY(), p.getZ() + spots[i][1], 180, 0);
                        z.setNoAi(true);
                        p.serverLevel().addFreshEntity(z);
                    }
                    PlayerProgress.data(p).setCosmo(PlayerProgress.maxCosmo(PlayerProgress.data(p)));
                    PlayerProgress.data(p).clearCooldowns();
                }));
                add(5, () -> { Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON); Minecraft.getInstance().options.hideGui = true; });
                add(10, () -> server(p -> com.cosmocraft.technique.TechniqueManager.tryUse(p, (int) m[0])));
                add((int) m[2], () -> shot((String) m[1]));
                add(40, () -> {});
            }
            add(20, () -> Minecraft.getInstance().stop());
            return;
        }
        if ("promo".equals(System.getProperty("cosmocraft.autotest.only"))) {
            promoSteps();
            return;
        }
        if ("people".equals(System.getProperty("cosmocraft.autotest.only"))) {
            peopleSteps();
            return;
        }
        if ("faces".equals(System.getProperty("cosmocraft.autotest.only"))) {
            facesSteps();
            return;
        }
        if ("rodorio".equals(System.getProperty("cosmocraft.autotest.only"))) {
            rodorioSteps();
            return;
        }
        if ("fortress".equals(System.getProperty("cosmocraft.autotest.only"))) {
            fortressSteps();
            return;
        }
        if ("lag".equals(System.getProperty("cosmocraft.autotest.only"))) {
            // a brand new world (AUTOTEST_SEED): how long the server stops for each place it builds
            // the longest gap between two server ticks while the places are built (a freeze shows here)
            long[] last = {0}, worst = {0};
            add(200, () -> server(p -> {
                com.cosmocraft.core.ServerScheduler.repeat(0, 1, 20 * 120, i -> {
                    long now = System.nanoTime();
                    if (last[0] != 0) {
                        worst[0] = Math.max(worst[0], now - last[0]);
                    }
                    last[0] = now;
                });
                com.cosmocraft.world.act1.Act1.ensureBuilt(p.server);
            }));
            add(1000, () -> server(p -> com.cosmocraft.world.act2.Act2.ensureBuilt(p.server)));
            add(1000, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] lag: longest server tick {} ms, act1 {}, act2 {}", worst[0] / 1000000,
                    com.cosmocraft.world.WorldData.get(p.server).anchor(com.cosmocraft.world.act1.Act1.HOST) != null,
                    com.cosmocraft.world.WorldData.get(p.server).anchor(com.cosmocraft.world.act2.Act2.OUTPOST) != null)));
            add(20, () -> Minecraft.getInstance().stop());
            return;
        }
        if ("newworld".equals(System.getProperty("cosmocraft.autotest.only"))) {
            newWorldSteps();
            return;
        }
        if ("firstlook".equals(System.getProperty("cosmocraft.autotest.only"))) {
            firstLookSteps();
            return;
        }
        if ("cloths".equals(System.getProperty("cosmocraft.autotest.only"))) {
            clothsSteps();
            return;
        }
        if ("respawn".equals(System.getProperty("cosmocraft.autotest.only"))) {
            respawnSteps();
            return;
        }
        if ("shine".equals(System.getProperty("cosmocraft.autotest.only"))) {
            shineSteps();
            return;
        }
        if ("models".equals(System.getProperty("cosmocraft.autotest.only"))) {
            modelsSteps();
            return;
        }
        if ("houses5".equals(System.getProperty("cosmocraft.autotest.only"))) {
            houses5Steps();
            return;
        }
        if ("houses4".equals(System.getProperty("cosmocraft.autotest.only"))) {
            houses4Steps();
            return;
        }
        if ("houses3".equals(System.getProperty("cosmocraft.autotest.only"))) {
            houses3Steps();
            return;
        }
        if ("houses2".equals(System.getProperty("cosmocraft.autotest.only"))) {
            houses2Steps();
            return;
        }
        if ("resume".equals(System.getProperty("cosmocraft.autotest.only"))) {
            resumeSteps();
            return;
        }
        if ("houses".equals(System.getProperty("cosmocraft.autotest.only"))) {
            housesSteps();
            return;
        }
        if ("act2".equals(System.getProperty("cosmocraft.autotest.only"))) {
            act2Steps();
            return;
        }
        if ("ruins".equals(System.getProperty("cosmocraft.autotest.only"))) {
            ruinsSteps();
            return;
        }
        if ("start".equals(System.getProperty("cosmocraft.autotest.only"))) {
            startSteps();
            return;
        }
        if ("act1".equals(System.getProperty("cosmocraft.autotest.only"))) {
            act1Steps();
            return;
        }
        if ("dungeon".equals(System.getProperty("cosmocraft.autotest.only"))) {
            add(5, () -> setupArmor(CosmoArmors.PEGASUS));
            add(20, () -> server(p -> com.cosmocraft.world.FastTravel.travel(p, "sanctuary")));
            add(40, () -> {});
            dungeonSteps();
            return;
        }
        // prologue: tracker, guide dialog, map, menu pages
        add(5, () -> server(p -> com.cosmocraft.quest.QuestManager.onTalk(p, "guide")));
        add(5, () -> mc.setScreen(new com.cosmocraft.client.screen.NpcDialogScreen("guide", "dialog.cosmocraft.guide.welcome")));
        add(60, () -> shot("guide_dialog"));
        add(5, () -> mc.setScreen(null));
        add(20, () -> shot("quest_tracker"));
        add(5, () -> mc.setScreen(new com.cosmocraft.client.screen.TravelMapScreen("rodorio")));
        add(20, () -> shot("travel_map"));
        add(5, () -> mc.setScreen(null));
        add(40, () -> mc.setScreen(new KnightMenuScreen(KnightMenuScreen.Page.QUESTS)));
        add(4, () -> shot("menu_urn"));
        add(20, () -> shot("menu_quests"));
        add(5, () -> mc.setScreen(new KnightMenuScreen(KnightMenuScreen.Page.SETTINGS)));
        add(10, () -> shot("menu_settings"));
        add(5, () -> mc.setScreen(null));
        add(5, () -> server(p -> com.cosmocraft.world.FastTravel.travel(p, "sanctuary")));
        add(60, () -> shot("arrived_sanctuary"));
        add(5, () -> mc.setScreen(new MasterDialogScreen(-1, false)));
        add(60, () -> shot("master_dialog"));
        add(5, () -> mc.setScreen(new RouletteScreen(new Payloads.RouletteResult("cygnus", false, "", false))));
        add(40, () -> shot("roulette_spin"));
        add(120, () -> shot("roulette_reveal"));
        add(5, () -> mc.setScreen(null));

        for (CosmoArmor armor : List.of(CosmoArmors.PEGASUS, CosmoArmors.DRAGON, CosmoArmors.CYGNUS, CosmoArmors.ANDROMEDA,
                CosmoArmors.PHOENIX, CosmoArmors.ARIES, CosmoArmors.TAURUS, CosmoArmors.GEMINI)) {
            add(5, () -> setupArmor(armor));
            add(40, ClientAutoTest::dummies);
            add(5, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            add(30, () -> shot(armor.id() + "_equipped"));
            add(2, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
            int[] delays = armor == CosmoArmors.PEGASUS ? new int[] {13, 10, 22, 14, 18} : new int[] {13, 10, 15, 12, 24};
            for (int slot = 0; slot < 5; slot++) {
                technique(armor, slot, delays[slot]);
            }
            if (armor == CosmoArmors.PEGASUS) {
                add(5, () -> mc.setScreen(new KnightMenuScreen(KnightMenuScreen.Page.STATUS)));
                add(20, () -> shot("menu_status"));
                add(5, () -> mc.setScreen(new KnightMenuScreen(KnightMenuScreen.Page.TECHNIQUES)));
                add(20, () -> shot("menu_techniques"));
                add(5, () -> mc.setScreen(null));
            }
        }
        // enemies of the world (Phase 4)
        add(5, () -> server(p -> {
            p.serverLevel().getEntitiesOfClass(Zombie.class, p.getBoundingBox().inflate(40)).forEach(z -> z.discard());
            Vec3 front = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(5));
            var types = java.util.List.of(com.cosmocraft.core.ModRegistries.RENEGADE_SOLDIER.get(), com.cosmocraft.core.ModRegistries.APPRENTICE_HUNTER.get(),
                    com.cosmocraft.core.ModRegistries.BLACK_KNIGHT.get());
            for (int i = 0; i < types.size(); i++) {
                var mob = types.get(i).create(p.serverLevel());
                Vec3 at = front.add(p.getLookAngle().yRot((float) Math.PI / 2).multiply(1, 0, 1).normalize().scale((i - 1) * 2.0));
                mob.moveTo(at.x, at.y, at.z, p.getYRot() + 180, 0);
                mob.setNoAi(true);
                p.serverLevel().addFreshEntity(mob);
            }
        }));
        add(5, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        add(30, () -> shot("enemies"));
        add(5, () -> server(p -> p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.BlackKnight.class, p.getBoundingBox().inflate(20)).forEach(k -> {
            k.setNoAi(false);
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            k.setTarget(p);
        })));
        add(40, () -> shot("black_knight_attack"));
        add(5, () -> server(p -> p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, p.getBoundingBox().inflate(30)).forEach(m -> m.discard())));
        // economy (Phase 4.3-4.4)
        add(5, () -> server(p -> {
            PlayerProgress.data(p).setDracmas(1250);
            p.getInventory().add(new net.minecraft.world.item.ItemStack(com.cosmocraft.core.ModRegistries.STAR_FRAGMENT.get(), 7));
            p.getInventory().add(new net.minecraft.world.item.ItemStack(com.cosmocraft.core.ModRegistries.SHADOW_FRAGMENT.get(), 2));
            p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD, 3));
            PlayerProgress.sync(p);
        }));
        add(10, () -> mc.setScreen(new com.cosmocraft.client.screen.ShopScreen()));
        add(20, () -> shot("shop"));
        add(5, () -> mc.setScreen(new com.cosmocraft.client.screen.CraftScreen()));
        add(20, () -> shot("crafting"));
        add(5, () -> mc.setScreen(null));
        add(5, () -> mc.setScreen(new RouletteScreen(new Payloads.RouletteResult("gemini", true, "pegasus", true))));
        add(140, () -> shot("reroll_gold"));
        add(5, () -> mc.setScreen(null));
        dungeonSteps();
    }

    /** First dungeon (Phase 4.6): altar at the Sanctuary, the island, waves, boss, treasure; then quits. */
    private static void dungeonSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> server(p -> {
            var anchor = com.cosmocraft.world.WorldData.get(p.server).anchor("dungeon_altar");
            if (anchor != null) {
                var a = anchor.pos();
                p.teleportTo(p.server.getLevel(anchor.dimension()), a.getX() + 0.5, a.getY(), a.getZ() + 4.5, 180, 15);
            }
        }));
        add(5, () -> server(p -> { PlayerProgress.data(p).resetUnlocks("pegasus"); PlayerProgress.setLevel(p, 7, false); PlayerProgress.sync(p); }));
        add(10, () -> mc.setScreen(new KnightMenuScreen(KnightMenuScreen.Page.TECHNIQUES)));
        add(20, () -> shot("techniques_by_level"));
        add(5, () -> mc.setScreen(null));
        add(5, () -> server(p -> { PlayerProgress.setLevel(p, 25, false); PlayerProgress.sync(p); }));
        add(40, () -> shot("dungeon_altar"));
        add(5, () -> mc.setScreen(new com.cosmocraft.client.screen.AltarScreen(new Payloads.OpenAltar(1, true, "Dev\nSeiya_BR", 12, 22, 32))));
        add(15, () -> shot("altar_screen"));
        add(5, () -> mc.setScreen(null));
        add(5, () -> server(p -> {
            for (int i = 0; i < 2; i++) {
                var mob = (i == 0 ? com.cosmocraft.core.ModRegistries.RENEGADE_SOLDIER.get() : com.cosmocraft.core.ModRegistries.BLACK_KNIGHT.get()).create(p.serverLevel());
                Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(5)).add(i * 2.5 - 1.25, 0, 0);
                mob.moveTo(at.x, at.y, at.z, p.getYRot() + 180, 0);
                mob.setNoAi(true);
                mob.setHealth(mob.getMaxHealth() * (i == 0 ? 0.5f : 0.2f));
                p.serverLevel().addFreshEntity(mob);
            }
        }));
        add(20, () -> shot("mob_health_bars"));
        add(5, () -> server(p -> p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, p.getBoundingBox().inflate(20)).forEach(m -> m.discard())));
        add(5, () -> server(p -> com.cosmocraft.world.dungeon.DungeonManager.start(java.util.List.of(p),
                p.server.getLevel(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION))));
        add(80, () -> shot("dungeon_entrance"));
        add(5, () -> server(p -> dungeonGo(p, com.cosmocraft.world.dungeon.IslandBuilder.ARENA_1, 0, 3)));
        add(50, () -> shot("dungeon_wave1"));
        add(5, () -> server(ClientAutoTest::clearRunMobs));
        add(30, () -> server(p -> dungeonGo(p, com.cosmocraft.world.dungeon.IslandBuilder.ARENA_2, 0, 3)));
        add(50, () -> shot("dungeon_wave2"));
        // try to skip the wave past the closed gate: must be sent back
        add(5, () -> server(p -> dungeonGo(p, com.cosmocraft.world.dungeon.IslandBuilder.BOSS, 0, 0)));
        add(15, () -> server(p -> {
            var run = com.cosmocraft.world.dungeon.DungeonManager.runOf(p);
            Cosmocraft.LOGGER.info("[AutoTest] skip check: player z {} (must be > {})", p.getZ() - run.origin.getZ(), com.cosmocraft.world.dungeon.IslandBuilder.GATE_3_Z);
        }));
        add(5, () -> mc.setScreen(new KnightMenuScreen(KnightMenuScreen.Page.SETTINGS)));
        add(10, () -> shot("menu_settings_dungeon"));
        add(5, () -> mc.setScreen(null));
        add(5, () -> server(ClientAutoTest::clearRunMobs));
        add(30, () -> server(p -> {
            dungeonGo(p, com.cosmocraft.world.dungeon.IslandBuilder.BOSS, 0, 6);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
            p.setHealth(400);
        }));
        add(70, () -> shot("dungeon_boss"));
        // balance: a level 12 player (recommended for Normal) stands still in front of the boss for 30 s
        add(5, () -> server(p -> {
            PlayerData d = PlayerProgress.data(p);
            PlayerProgress.setLevel(p, com.cosmocraft.world.dungeon.DungeonDifficulty.NORMAL.recommendedLevel(), false);
            for (var attr : com.cosmocraft.player.CosmoAttribute.VALUES) {
                d.setAttribute(attr, 0);
            }
            int pts = 3 * (d.level() - 1);
            d.setAttribute(com.cosmocraft.player.CosmoAttribute.COSMO_DAMAGE, pts * 4 / 10);
            d.setAttribute(com.cosmocraft.player.CosmoAttribute.HEALTH, pts * 3 / 10);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
            PlayerProgress.applyModifiers(p);
            p.setHealth(p.getMaxHealth());
            balanceStart = p.getHealth();
            balanceTaken = 0;
            PlayerProgress.sync(p);
        }));
        for (int i = 0; i < 30; i++) {
            add(20, () -> server(p -> {
                balanceTaken += p.getMaxHealth() - p.getHealth();
                p.setHealth(p.getMaxHealth());
            }));
        }
        add(1, () -> server(p -> {
            Cosmocraft.LOGGER.info("[Balance] boss Normal vs player lv {} ({} HP, armor {}): {} damage in 30 s = {}/s -> survives {} s standing still",
                    PlayerProgress.data(p).level(), String.format("%.0f", balanceStart), String.format("%.0f", p.getAttributeValue(Attributes.ARMOR)),
                    String.format("%.0f", balanceTaken), String.format("%.2f", balanceTaken / 30.0), String.format("%.0f", balanceStart / Math.max(0.01, balanceTaken / 30.0)));
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
            p.setHealth(400);
        }));
        add(60, () -> shot("dungeon_boss_attack"));
        // throw the boss off the island: he must come back to the arena
        add(5, () -> server(p -> {
            var run = com.cosmocraft.world.dungeon.DungeonManager.runOf(p);
            var boss = run == null || run.boss == null ? null : p.serverLevel().getEntity(run.boss);
            if (boss != null) {
                boss.teleportTo(boss.getX() + 40, boss.getY() - 10, boss.getZ());
            }
        }));
        add(30, () -> server(p -> {
            var run = com.cosmocraft.world.dungeon.DungeonManager.runOf(p);
            var boss = run == null || run.boss == null ? null : p.serverLevel().getEntity(run.boss);
            Cosmocraft.LOGGER.info("[AutoTest] boss after throw: {} (arena {})", boss == null ? null : boss.blockPosition(), run == null ? null : run.at(com.cosmocraft.world.dungeon.IslandBuilder.BOSS));
        }));
        add(5, () -> server(p -> {
            var run = com.cosmocraft.world.dungeon.DungeonManager.runOf(p);
            if (run != null && run.boss != null && p.serverLevel().getEntity(run.boss) instanceof net.minecraft.world.entity.LivingEntity boss) {
                boss.setHealth(boss.getMaxHealth() * 0.3f);
            }
        }));
        add(80, () -> shot("dungeon_boss_phase3"));
        add(5, () -> mc.setScreen(new com.cosmocraft.client.screen.DungeonDeathScreen()));
        add(15, () -> shot("dungeon_death_choice"));
        add(5, () -> mc.setScreen(null));
        add(5, () -> server(p -> com.cosmocraft.player.XpPotionItem.dropFor(p, 1260)));
        add(20, () -> shot("xp_potions_drop"));
        add(5, () -> server(p -> {
            var run = com.cosmocraft.world.dungeon.DungeonManager.runOf(p);
            if (run != null && run.boss != null && p.serverLevel().getEntity(run.boss) instanceof net.minecraft.world.entity.LivingEntity boss) {
                boss.hurt(p.damageSources().playerAttack(p), 100000);
            }
        }));
        add(40, () -> shot("dungeon_boss_defeated"));
        add(5, () -> server(p -> {
            var run = com.cosmocraft.world.dungeon.DungeonManager.runOf(p);
            if (run != null) {
                var door = run.origin.offset(com.cosmocraft.world.dungeon.IslandBuilder.TREASURE_DOOR_X - 4, 1, com.cosmocraft.world.dungeon.IslandBuilder.TREASURE.getZ());
                p.teleportTo(p.serverLevel(), door.getX() - 2.5, door.getY(), door.getZ() + 0.5, -90, -5);
            }
        }));
        add(45, () -> shot("dungeon_treasure_door"));
        add(5, () -> server(p -> com.cosmocraft.world.dungeon.DungeonManager.useTreasureKey(p)));
        add(50, () -> shot("dungeon_treasure"));
        add(5, () -> server(com.cosmocraft.world.dungeon.DungeonManager::leave));
        add(40, () -> shot("dungeon_back_home"));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    private static void dungeonGo(ServerPlayer p, net.minecraft.core.BlockPos part, int dx, int dz) {
        var run = com.cosmocraft.world.dungeon.DungeonManager.runOf(p);
        if (run != null) {
            var at = run.at(part).offset(dx, 0, dz);
            p.teleportTo(p.serverLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 10);
        }
    }

    private static void clearRunMobs(ServerPlayer p) {
        var run = com.cosmocraft.world.dungeon.DungeonManager.runOf(p);
        if (run != null) {
            run.mobs.forEach(id -> {
                var e = p.serverLevel().getEntity(id);
                if (e != null) {
                    e.discard();
                }
            });
        }
    }

    private static String act1State(ServerPlayer p) {
        var q = PlayerProgress.data(p).quests;
        return "active=" + q.active() + " done=" + q.done().size() + " tournament=" + q.progress("act1_tournament")
                + " fighters=" + p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.ArenaFighter.class, p.getBoundingBox().inflate(80)).stream()
                        .map(e -> (e.isNoAi() ? "still" : "awake") + (e.isInvulnerable() ? "/invulnerable" : "")).toList();
    }

    private static void act1Host(ServerPlayer p) {
        var hosts = p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.HostEntity.class, p.getBoundingBox().inflate(60));
        if (!hosts.isEmpty()) {
            com.cosmocraft.world.act1.Act1.talkToHost(p, hosts.get(0));
        }
    }

    private static void act1KillAll(ServerPlayer p, Class<? extends net.minecraft.world.entity.LivingEntity> type) {
        p.serverLevel().getEntitiesOfClass(type, p.getBoundingBox().inflate(80)).forEach(e -> e.hurt(p.damageSources().playerAttack(p), 100000));
    }

private static void look(ServerPlayer p, String anchor, double dx, double dy, double dz, float yaw, float pitch) {
        var a = com.cosmocraft.world.WorldData.get(p.server).anchor(anchor);
        if (a != null) {
            int x = (int) Math.floor(a.pos().getX() + 0.5 + dx), z = (int) Math.floor(a.pos().getZ() + 0.5 + dz);
            int ground = com.cosmocraft.world.act1.Act1Builder.ground(p.serverLevel(), x, z);
            double y = Math.max(a.pos().getY() + dy, ground + dy);
            p.teleportTo(p.serverLevel(), x + 0.5, y, z + 0.5, yaw, pitch);
        }
    }

    /** The start of the game (user feedback 30/11): Rodorio, road, Sanctuary, bandit camp and the training quest. */
    private static void startSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> {
            if (mc.player != null && mc.player.isDeadOrDying()) {
                mc.player.respawn();
                mc.setScreen(null);
            }
        });
        add(40, () -> mc.setScreen(null));
        add(5, () -> server(p -> {
            p.server.overworld().setDayTime(3000);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        }));
        add(5, () -> server(p -> look(p, "guide", -16, 10, -16, -45, 25)));
        add(80, () -> shot("start_rodorio"));
        add(5, () -> server(p -> {
            var st = com.cosmocraft.world.WorldData.get(p.server).statue("rodorio");
            var pos = st.pos().pos();
            int y = com.cosmocraft.world.act1.Act1Builder.ground(p.serverLevel(), pos.getX(), pos.getZ() + 5);
            p.teleportTo(p.serverLevel(), pos.getX() + 0.5, y + 1, pos.getZ() + 5.5, 180, 5);
            var g = com.cosmocraft.world.WorldData.get(p.server).anchor("guide");
            Cosmocraft.LOGGER.info("[AutoTest] guide anchor {} statue {}", g, pos);
        }));
        add(60, () -> shot("statue_3d"));
        add(5, () -> mc.setScreen(new com.cosmocraft.client.screen.TravelMapScreen("rodorio")));
        add(30, () -> shot("travel_map_new"));
        add(5, () -> mc.setScreen(null));
        add(5, () -> server(p -> {
            var col = com.cosmocraft.world.WorldData.get(p.server).anchor("colosseum");
            if (col != null) {
                var c = col.pos();
                int y = com.cosmocraft.world.act1.Act1Builder.ground(p.serverLevel(), c.getX() + 30, c.getZ());
                p.teleportTo(p.serverLevel(), c.getX() + 30.5, y + 1, c.getZ() + 0.5, 90, 5);
            }
        }));
        add(80, () -> shot("colosseum_gate"));
        // 3D urn opening the menu: frames at 0.3 s, 0.7 s and 0.95 s
        add(20, () -> mc.setScreen(new KnightMenuScreen(KnightMenuScreen.Page.STATUS)));
        add(6, () -> shot("urn_1"));
        add(8, () -> shot("urn_2"));
        add(5, () -> shot("urn_3"));
        add(20, () -> shot("urn_4_menu"));
        add(5, () -> mc.setScreen(null));
        add(5, () -> server(p -> look(p, "guide", 30, 14, 0, -90, 35)));
        add(60, () -> shot("start_road_east"));
        add(5, () -> server(p -> look(p, "guide", 40, 25, -30, 90, 30)));
        add(80, () -> shot("start_road"));
        add(5, () -> server(p -> look(p, "master", -30, 6, 0, -90, 10)));
        add(80, () -> shot("start_sanctuary"));
        add(5, () -> server(p -> {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            PlayerData d = PlayerProgress.data(p);
            var q = d.quests;
            if (q.isDone("training_hunt") || q.isActive("training_hunt")) {
                q.finish("training_hunt");
            }
            Cosmocraft.LOGGER.info("[AutoTest] start: restarting the training quest");
        }));
        add(5, () -> server(p -> {
            PlayerData d = PlayerProgress.data(p);
            d.quests.restartForTest("training_hunt");
            com.cosmocraft.quest.QuestManager.start(p, com.cosmocraft.quest.Quests.HUNT);
            look(p, "bandit_camp", 0, 12, 16, 180, 40);
        }));
        add(80, () -> shot("start_bandit_camp"));
        add(5, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] start: quest {} stage {} pos {} camp {} tick {}", PlayerProgress.data(p).quests.active(), PlayerProgress.data(p).quests.stage("training_hunt"), p.blockPosition(), com.cosmocraft.world.WorldData.get(p.server).anchor("bandit_camp"), p.tickCount)));
        add(5, () -> server(p -> act1KillAll(p, com.cosmocraft.entity.RenegadeSoldier.class)));
        add(40, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] start: after the bandits stage {}", PlayerProgress.data(p).quests.stage("training_hunt"))));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

private static void ruinsGo(ServerPlayer p, net.minecraft.core.BlockPos rel, float yaw, float pitch) {
        var o = com.cosmocraft.world.dungeon.RuinsManager.debugOrigin(p);
        if (o != null) {
            var at = o.offset(rel);
            p.teleportTo(p.serverLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, pitch);
        }
    }

    private static void ruinsLog(ServerPlayer p, String when) {
        Cosmocraft.LOGGER.info("[AutoTest] ruins {}: {}", when, com.cosmocraft.world.dungeon.RuinsManager.debugStage(p));
    }

private static void housesGo(ServerPlayer p, net.minecraft.core.BlockPos rel, float yaw, float pitch) {
        var o = com.cosmocraft.world.dungeon.HousesManager.debugOrigin(p);
        if (o != null) {
            var at = o.offset(rel);
            p.teleportTo(p.serverLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, pitch);
        }
    }

    private static void housesLog(ServerPlayer p, String when) {
        Cosmocraft.LOGGER.info("[AutoTest] houses {}: {} seventh={}", when, com.cosmocraft.world.dungeon.HousesManager.debug(p), PlayerProgress.data(p).seventhSense());
    }



    private static net.minecraft.world.entity.Entity housesBoss(ServerPlayer p) {
        var list = p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.GoldSaintBoss.class, p.getBoundingBox().inflate(40));
        return list.isEmpty() ? null : list.get(0);
    }

    private static void housesBossTo(ServerPlayer p, float fraction) {
        if (housesBoss(p) instanceof com.cosmocraft.entity.GoldSaintBoss boss) {
            float target = boss.getMaxHealth() * fraction;
            for (int k = 0; k < 60 && boss.isAlive() && boss.getHealth() > target; k++) {
                boss.invulnerableTime = 0;
                boss.hurt(p.damageSources().playerAttack(p), Math.max(5, (boss.getHealth() - target) * 0.5f));
            }
            Cosmocraft.LOGGER.info("[AutoTest] boss {} health {} / {}", boss.cloth(), boss.getHealth(), boss.getMaxHealth());
        }
    }

    /** The 7 Gold Saints side by side, facing the camera, to judge their looks. */
    private static void saintsLineup(ServerPlayer p, double distance, int first, int count) {
        net.minecraft.world.entity.EntityType<?>[] types = {com.cosmocraft.core.ModRegistries.GOLD_ARIES.get(), com.cosmocraft.core.ModRegistries.GOLD_TAURUS.get(), com.cosmocraft.core.ModRegistries.GOLD_GEMINI.get(),
                com.cosmocraft.core.ModRegistries.GOLD_GEMINI.get(), com.cosmocraft.core.ModRegistries.GOLD_CANCER.get(), com.cosmocraft.core.ModRegistries.GOLD_LEO.get(), com.cosmocraft.core.ModRegistries.GOLD_VIRGO.get()};
        for (int i = 0; i < count; i++) {
            int t = first + i;
            var e = (com.cosmocraft.entity.GoldSaintBoss) types[t].create(p.serverLevel());
            if (t == 3) {
                e.setSkin("gemini_dark");
            }
            double x = p.getX() + (i - (count - 1) / 2.0) * 1.6;
            e.moveTo(x, p.getY(), p.getZ() - distance, 0, 0);
            e.setYHeadRot(0);
            e.setYBodyRot(0);
            e.setNoAi(true);
            e.addTag("lineup");
            p.serverLevel().addFreshEntity(e);
        }
    }

    private static void clearLineup(ServerPlayer p) {
        for (var e : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(30), x -> x.getTags().contains("lineup"))) {
            e.discard();
        }
    }






    private static void lookAt(ServerPlayer p, net.minecraft.core.BlockPos from, net.minecraft.core.BlockPos to) {
        double dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        p.serverLevel().getChunk(from.getX() >> 4, from.getZ() >> 4);
        int y = p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, from.getX(), from.getZ());
        p.setHealth(p.getMaxHealth());
        p.fallDistance = 0;
        p.teleportTo(p.serverLevel(), from.getX() + 0.5, y, from.getZ() + 0.5, yaw, 5);
    }

    /** The quest marker seen through what is in front of it (look straight at it). */
    private static void markerSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(80, () -> {
            var m = ClientData.marker();
            Cosmocraft.LOGGER.info("[AutoTest] marker {} player {}", m, mc.player.blockPosition());
            if (m != null) {
                double dx = m.getX() + 0.5 - mc.player.getX(), dz = m.getZ() + 0.5 - mc.player.getZ();
                float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                server(p -> p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), yaw, -8));
            }
        });
        add(20, () -> shot("marker_far"));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** A brand new world (AUTOTEST_SEED): the campaign must begin on land, the first NPCs and the quest marker. */
    /** Level pace of Act 1: XP of the monsters by level, XP of the quests, kills needed to reach the level asked. */
    private static void paceSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(20, () -> server(p -> {
            StringBuilder sb = new StringBuilder();
            for (String id : new String[] {"renegade_soldier", "apprentice_hunter", "black_knight"}) {
                for (int level : new int[] {2, 4, 6, 8, 10, 13}) {
                    var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(Cosmocraft.id(id));
                    var m = (net.minecraft.world.entity.Mob) type.create(p.serverLevel());
                    com.cosmocraft.entity.MobLevels.apply(m, level);
                    sb.append(id).append(" lv").append(level).append(" hp ").append((int) m.getMaxHealth()).append(" xp ").append(com.cosmocraft.core.CommonEvents.xpFor(m)).append("; ");
                }
            }
            Cosmocraft.LOGGER.info("[AutoTest] pace mobs: {}", sb);
            long quests = 0;
            StringBuilder qs = new StringBuilder();
            for (var q : com.cosmocraft.quest.Quests.all()) {
                if (q.act() >= 0 && q.act() <= 1) {
                    quests += q.rewardXp();
                    qs.append(q.id()).append("=").append(q.rewardXp()).append(" ");
                }
            }
            long need = 0;
            StringBuilder lv = new StringBuilder();
            for (int l = 1; l < 13; l++) {
                need += PlayerProgress.xpForNextLevel(l);
                lv.append(l + 1).append(":").append(need).append(" ");
            }
            Cosmocraft.LOGGER.info("[AutoTest] pace quests act0-1: {} total {} | XP to reach level: {}", qs, quests, lv);
        }));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** An older world getting the new village, people and fortress (the user's world): nothing doubled, nobody buried. */
    private static void upgradeSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(10, () -> server(p -> {
            com.cosmocraft.world.act1.Act1.buildNow(p.server);
            var data = com.cosmocraft.world.WorldData.get(p.server);
            for (String f : new String[] {com.cosmocraft.world.RodorioBuilder.FLAG, com.cosmocraft.world.Rodorio.FLAG, "camp_fortress"}) {
                data.clearFlag(f);
            }
            var r = data.statue("rodorio").pos().pos();
            p.teleportTo(p.serverLevel(), r.getX() + 0.5, r.getY(), r.getZ() + 2.5, 180, 0);
        }));
        add(900, () -> {});
        add(20, () -> server(p -> {
            long t = System.currentTimeMillis();
            com.cosmocraft.world.PrologueBuilder.ensureRodorio(p.server);
            com.cosmocraft.world.Rodorio.ensurePeople(p.server);
            com.cosmocraft.world.act1.Act1.repair(p.server, com.cosmocraft.world.WorldData.get(p.server));
            Cosmocraft.LOGGER.info("[AutoTest] upgrade took {} ms", System.currentTimeMillis() - t);
        }));
        add(600, () -> server(p -> {
            var data = com.cosmocraft.world.WorldData.get(p.server);
            var r = data.statue("rodorio").pos().pos();
            var box = new net.minecraft.world.phys.AABB(r).inflate(80, 30, 80);
            var camp = data.anchor("black_camp").pos();
            Cosmocraft.LOGGER.info("[AutoTest] upgrade: villagers {} statues near {} guides {} player {} in {} urns {}",
                    p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.VillagerNpc.class, box).size(),
                    p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.AthenaStatueEntity.class, box).stream().map(e -> e.blockPosition().toShortString()).toList(),
                    p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.GuideEntity.class, box).stream().map(e -> e.blockPosition().toShortString() + " " + p.serverLevel().getBlockState(e.blockPosition())).toList(),
                    p.blockPosition().toShortString(), p.serverLevel().getBlockState(p.blockPosition()),
                    p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class, new net.minecraft.world.phys.AABB(camp).inflate(30), e -> e.getTags().contains("cosmocraft_stolen_urn")).size());
        }));
        add(20, () -> shot("upgrade_plaza"));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** Promotional screenshots for the release page (no HUD): places at golden hour and at night, and ultimates. */
    private static void promoSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(10, () -> server(p -> {
            p.setInvulnerable(true);
            com.cosmocraft.world.act1.Act1.buildNow(p.server);
        }));
        add(900, () -> {});
        add(5, () -> mc.options.hideGui = true);
        // anchor, dx, dy, dz, yaw, pitch, time of day, name
        Object[][] views = {
                {"rodorio", -30.0, 24.0, 30.0, -135f, 30f, 12300L, "promo_rodorio"},
                {"rodorio", -8.0, 2.0, 6.0, -130f, 6f, 12000L, "promo_plaza"},
                {"colosseum", 0.0, 1.0, 6.0, 180f, -10f, 6000L, "promo_colosseum"},
                {"black_camp", 0.0, 7.0, -46.0, 0f, 8f, 13300L, "promo_fortress_night"},
                {"sanctuary", 2.0, 2.0, 0.0, -90f, -12f, 12500L, "promo_temple"},
        };
        for (Object[] v : views) {
            add(10, () -> server(p -> {
                var data = com.cosmocraft.world.WorldData.get(p.server);
                String a = (String) v[0];
                var pos = a.equals("rodorio") || a.equals("sanctuary") ? data.statue(a).pos().pos() : data.anchor(a).pos();
                p.serverLevel().setDayTime((long) v[6]);
                p.getAbilities().mayfly = true;
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.teleportTo(p.serverLevel(), pos.getX() + 0.5 + (double) v[1], pos.getY() + (double) v[2], pos.getZ() + 0.5 + (double) v[3], (float) v[4], (float) v[5]);
            }));
            add(120, () -> shot((String) v[7]));
        }
        // ultimates seen from behind, at dusk, on a few dummies
        Object[][] ultimates = {{CosmoArmors.PEGASUS, 0, "promo_pegasus_meteor", 24}, {CosmoArmors.GEMINI, 4, "promo_galaxian_explosion", 30},
                {CosmoArmors.CROW, 4, "promo_crow_storm", 30}, {CosmoArmors.DRAGON, 0, "promo_rising_dragon", 12},
                {CosmoArmors.DRAGON, 4, "promo_hundred_dragons", 22}, {CosmoArmors.PHOENIX, 0, "promo_phoenix_wing", 14},
                {CosmoArmors.ANDROMEDA, 4, "promo_nebula_storm", 26}, {CosmoArmors.CYGNUS, 4, "promo_aurora_execution", 20},
                {CosmoArmors.SAGITTARIUS, 4, "promo_arrow_of_justice", 12}, {CosmoArmors.LEO, 3, "promo_lightning_plasma", 14},
                {CosmoArmors.CANCER, 4, "promo_underworld_waves", 22}, {CosmoArmors.VIRGO, 4, "promo_treasure_of_heaven", 26},
                {CosmoArmors.LIBRA, 4, "promo_rozan_hundred_dragons", 22}, {CosmoArmors.CAPRICORN, 0, "promo_excalibur", 10},
                {CosmoArmors.AQUARIUS, 3, "promo_ice_ring", 22}, {CosmoArmors.PISCES, 3, "promo_rose_garden", 30},
                {CosmoArmors.SCORPIO, 4, "promo_antares", 16}, {CosmoArmors.ARIES, 4, "promo_starlight_extinction", 20}};
        for (Object[] u : ultimates) {
            add(5, () -> setupArmor((CosmoArmor) u[0]));
            add(10, () -> server(p -> {
                com.cosmocraft.armor.ArmorManager.equip(p);
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
                var col = com.cosmocraft.world.WorldData.get(p.server).anchor("colosseum").pos();
                p.serverLevel().setDayTime(12800);
                p.teleportTo(p.serverLevel(), col.getX() + 0.5, col.getY(), col.getZ() - 4.5, 0, 0);
                PlayerProgress.data(p).setCosmo(PlayerProgress.maxCosmo(PlayerProgress.data(p)));
                PlayerProgress.data(p).clearCooldowns();
                for (int i = 0; i < 3; i++) {
                    Zombie z = EntityType.ZOMBIE.create(p.serverLevel());
                    com.cosmocraft.entity.MobLevels.mark(z, 1);
                    z.moveTo(p.getX() + (i - 1) * 2, p.getY(), p.getZ() + 6, 180, 0);
                    z.setNoAi(true);
                    p.serverLevel().addFreshEntity(z);
                }
            }));
            add(5, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
            add(20, () -> server(p -> com.cosmocraft.technique.TechniqueManager.tryUse(p, (int) u[1])));
            add((int) u[3], () -> shot((String) u[2]));
            add(80, () -> server(p -> p.serverLevel().getEntitiesOfClass(Zombie.class, p.getBoundingBox().inflate(30)).forEach(z -> z.discard())));
        }
        add(5, () -> mc.options.hideGui = false);
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** The people of Rodorio (feedback 01/12: few NPCs): where they are by day and night, their lines, the side quests. */
    /** The faces of the characters, close up: rows of people standing still in front of the camera. AUTOTEST_ONLY=faces */
    private static void facesSteps() {
        Minecraft mc = Minecraft.getInstance();
        String[][] rows = {{"hub_oracle", "girl", "elder", "priestess", "smith"}, {"gold_virgo", "gold_aries", "grand_master", "gold_cancer", "gold_scorpio"},
                {"sanctuary_guide", "renegade_soldier", "apprentice_hunter", "tournament_host", "hub_gatekeeper"}};
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        for (int r = 0; r < rows.length; r++) {
            final String[] row = rows[r];
            final int ri = r;
            add(10, () -> server(p -> {
                p.setInvulnerable(true);
                p.serverLevel().setDayTime(6000);
                p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(10), m -> m.getTags().contains("faces"))
                        .forEach(net.minecraft.world.entity.Entity::discard);
                for (int i = 0; i < row.length; i++) {
                    String id = row[i];
                    net.minecraft.world.entity.Mob m;
                    var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(Cosmocraft.id(id));
                    if (type.isPresent()) {
                        m = (net.minecraft.world.entity.Mob) type.get().create(p.serverLevel());
                    } else {
                        var v = com.cosmocraft.core.ModRegistries.VILLAGER.get().create(p.serverLevel());
                        v.setup(id, p.blockPosition(), p.blockPosition(), 0, false);
                        m = v;
                    }
                    if (m == null) {
                        continue;
                    }
                    m.addTag("faces");
                    m.setNoAi(true);
                    m.setInvulnerable(true);
                    m.moveTo(p.getX() + ((row.length - 1) / 2.0 - i) * 1.1, p.getY(), p.getZ() + 2.9, 180, 0);
                    m.setYHeadRot(180);
                    m.yBodyRot = 180;
                    p.serverLevel().addFreshEntity(m);
                }
                p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), 0, 4);
            }));
            add(40, () -> mc.options.hideGui = true);
            add(5, () -> shot("faces_" + ri));
        }
        add(5, () -> mc.options.hideGui = false);
        add(20, () -> mc.stop());
    }

    private static void peopleSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(10, () -> server(p -> {
            p.setInvulnerable(true);
            p.serverLevel().setDayTime(3000);
            PlayerProgress.setLevel(p, 5, false);
            peopleLog(p, "morning");
        }));
        Object[][] views = {
                {"people_plaza", -8.0, 2.0, 6.0, -130f, 8f},
                {"people_market", 22.0, 1.0, 2.0, -40f, 8f},
                {"people_smithy", 12.0, 0.0, -9.0, 180f, 10f},
                {"people_guards", 33.0, 1.0, 4.0, -90f, 5f},
                {"people_temple", 0.0, 1.0, -12.0, 180f, 5f},
        };
        add(400, () -> server(p -> peopleLog(p, "after 20 s")));
        for (Object[] v : views) {
            add(5, () -> server(p -> {
                var r = com.cosmocraft.world.WorldData.get(p.server).statue("rodorio").pos().pos();
                p.teleportTo(p.serverLevel(), r.getX() + 0.5 + (double) v[1], r.getY() + (double) v[2], r.getZ() + 0.5 + (double) v[3], (float) v[4], (float) v[5]);
            }));
            add(50, () -> shot((String) v[0]));
        }
        add(5, () -> server(p -> p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.VillagerNpc.class, p.getBoundingBox().inflate(80), v -> v.role().equals("baker")).stream().findFirst()
                .ifPresent(v -> p.teleportTo(p.serverLevel(), v.getX() + 4, v.getY() + 1, v.getZ() + 4, 135, 10))));
        add(40, () -> shot("people_quest_marks"));
        // talking: the smith offers his quest, the old man tells his stories in order
        add(5, () -> server(p -> peopleTalk(p, "smith")));
        add(30, () -> shot("people_smith_offer"));
        add(5, () -> mc.setScreen(null));
        add(5, () -> server(p -> peopleTalk(p, "elder")));
        add(30, () -> shot("people_elder"));
        add(5, () -> mc.setScreen(null));
        add(5, () -> server(p -> peopleTalk(p, "elder")));
        add(5, () -> mc.setScreen(null));
        // the smith's quest: six renegades, then back to him
        add(5, () -> server(p -> {
            for (int i = 0; i < 6; i++) {
                var m = com.cosmocraft.core.ModRegistries.RENEGADE_SOLDIER.get().create(p.serverLevel());
                m.moveTo(p.getX() + 3, p.getY(), p.getZ());
                p.serverLevel().addFreshEntity(m);
                m.hurt(p.damageSources().playerAttack(p), 100000);
            }
        }));
        add(20, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] people: smith quest after 6 kills: stage {} active {}", PlayerProgress.data(p).quests.stage("side_smith"), PlayerProgress.data(p).quests.active())));
        add(5, () -> server(p -> {
            long before = PlayerProgress.data(p).dracmas();
            peopleTalk(p, "smith");
            Cosmocraft.LOGGER.info("[AutoTest] people: smith done {} dracmas +{} potions {}", PlayerProgress.data(p).quests.isDone("side_smith"), PlayerProgress.data(p).dracmas() - before,
                    com.cosmocraft.economy.Economy.count(p.getInventory(), com.cosmocraft.core.ModRegistries.XP_POTIONS.get(0).get()));
        }));
        add(30, () -> shot("people_smith_thanks"));
        add(5, () -> mc.setScreen(null));
        // the tailor's errand: tailor -> innkeeper -> tailor
        add(5, () -> server(p -> peopleTalk(p, "tailor")));
        add(5, () -> mc.setScreen(null));
        add(5, () -> server(p -> {
            var r = com.cosmocraft.world.WorldData.get(p.server).statue("rodorio").pos().pos();
            p.teleportTo(p.serverLevel(), r.getX() + 4.5, r.getY(), r.getZ() + 0.5, 90, 0);
        }));
        add(40, () -> shot("people_side_marker"));
        add(5, () -> server(p -> peopleTalk(p, "innkeeper")));
        add(30, () -> shot("people_innkeeper_delivery"));
        add(5, () -> mc.setScreen(null));
        add(5, () -> server(p -> {
            peopleTalk(p, "tailor");
            Cosmocraft.LOGGER.info("[AutoTest] people: tailor done {}", PlayerProgress.data(p).quests.isDone("side_tailor"));
        }));
        add(5, () -> mc.setScreen(null));
        add(5, () -> server(p -> peopleTalk(p, "baker")));
        add(5, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] people: baker quest active {}", PlayerProgress.data(p).quests.isActive("side_baker"))));
        add(5, () -> mc.setScreen(null));
        // night: everyone goes home (except the guards, the innkeeper and the priestess)
        add(5, () -> server(p -> p.serverLevel().setDayTime(14000)));
        add(600, () -> server(p -> peopleLog(p, "night")));
        add(5, () -> server(p -> {
            var r = com.cosmocraft.world.WorldData.get(p.server).statue("rodorio").pos().pos();
            p.teleportTo(p.serverLevel(), r.getX() - 7.5, r.getY() + 2, r.getZ() + 6.5, -130, 8);
        }));
        add(50, () -> shot("people_night"));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    private static void peopleTalk(ServerPlayer p, String role) {
        p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.VillagerNpc.class, p.getBoundingBox().inflate(80), v -> v.role().equals(role)).stream().findFirst().ifPresent(v -> {
            p.teleportTo(p.serverLevel(), v.getX() + 1.5, v.getY(), v.getZ() + 1.5, 135, 5);
            com.cosmocraft.world.Rodorio.talk(p, v);
        });
    }

    private static void peopleLog(ServerPlayer p, String when) {
        var r = com.cosmocraft.world.WorldData.get(p.server).statue("rodorio").pos().pos();
        var all = p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.VillagerNpc.class, new net.minecraft.world.phys.AABB(r).inflate(80, 30, 80));
        Cosmocraft.LOGGER.info("[AutoTest] people {}: {} -> {}", when, all.size(), all.stream().map(v -> v.role() + "@" + (v.getBlockX() - r.getX()) + "," + (v.getBlockY() - r.getY()) + "," + (v.getBlockZ() - r.getZ())).toList());
    }

    /** Rodorio (feedback 01/12: lifeless buildings): the plaza, the street, the houses inside, from the player's eyes. */
    private static void rodorioSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(10, () -> server(p -> {
            p.setInvulnerable(true);
            p.serverLevel().setDayTime(5000);
            var r = com.cosmocraft.world.WorldData.get(p.server).statue("rodorio").pos().pos();
            Cosmocraft.LOGGER.info("[AutoTest] rodorio: player born at {} in block {} statue {} flag {}", p.blockPosition(), p.serverLevel().getBlockState(p.blockPosition()),
                    r, com.cosmocraft.world.WorldData.get(p.server).flag(com.cosmocraft.world.RodorioBuilder.FLAG));
        }));
        add(40, () -> shot("rodorio_born"));
        Object[][] views = {
                {"rodorio_plaza", -8.0, 2.0, 6.0, -130f, 8f},
                {"rodorio_fountain", 0.0, 1.0, 3.0, 180f, 10f},
                {"rodorio_street", 9.0, 1.0, 1.0, -90f, 5f},
                {"rodorio_market", 23.0, 1.0, 2.0, -60f, 8f},
                {"rodorio_air", -30.0, 30.0, 30.0, -135f, 35f},
                {"rodorio_air_east", 50.0, 26.0, -24.0, 60f, 30f},
                {"rodorio_temple", 0.0, 1.0, -8.0, 180f, -5f},
                {"rodorio_inn_front", -9.0, 1.0, 0.0, 90f, 5f},
                {"rodorio_inn_inside", -15.0, 0.0, 0.0, 90f, 10f},
                {"rodorio_home_inside", 0.0, 0.0, 18.0, 180f, 15f},
                {"rodorio_smith_inside", 12.0, 0.0, -12.0, 180f, 15f},
                {"rodorio_garden", -16.0, 3.0, -8.0, 110f, 20f},
                {"rodorio_pen", -18.0, 2.0, 13.0, 90f, 15f},
        };
        for (Object[] v : views) {
            add(5, () -> server(p -> {
                var r = com.cosmocraft.world.WorldData.get(p.server).statue("rodorio").pos().pos();
                double dy = (double) v[2];
                p.getAbilities().mayfly = true;
                p.getAbilities().flying = dy > 1.5;
                p.onUpdateAbilities();
                p.teleportTo(p.serverLevel(), r.getX() + 0.5 + (double) v[1], r.getY() + dy, r.getZ() + 0.5 + (double) v[3], (float) v[4], (float) v[5]);
            }));
            add(50, () -> shot((String) v[0]));
        }
        add(5, () -> server(p -> {
            p.serverLevel().setDayTime(14000);
            var r = com.cosmocraft.world.WorldData.get(p.server).statue("rodorio").pos().pos();
            p.teleportTo(p.serverLevel(), r.getX() - 7.5, r.getY() + 2, r.getZ() + 6.5, -130, 8);
        }));
        add(80, () -> shot("rodorio_night"));
        add(5, () -> server(p -> {
            var r = com.cosmocraft.world.WorldData.get(p.server).statue("rodorio").pos().pos();
            var box = new net.minecraft.world.phys.AABB(r).inflate(50, 20, 50);
            Cosmocraft.LOGGER.info("[AutoTest] rodorio: cats {} chickens {} sheep {} goods {} guide {}",
                    p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Cat.class, box).size(),
                    p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Chicken.class, box).size(),
                    p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.Sheep.class, box).size(),
                    p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class, box).size(),
                    p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.GuideEntity.class, box).stream().map(g -> g.blockPosition().toShortString() + " in " + p.serverLevel().getBlockState(g.blockPosition())).toList());
        }));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** The fortress of the Black Knights (feedback 01/12): its look from the road, the air and inside, and the fights. */
    private static void fortressSteps() {
        Minecraft mc = Minecraft.getInstance();
        int playerLevel = Integer.getInteger("cosmocraft.autotest.level", 10);
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(10, () -> server(p -> {
            com.cosmocraft.world.act1.Act1.buildNow(p.server);
            PlayerProgress.setLevel(p, playerLevel, false);
            com.cosmocraft.quest.QuestManager.start(p, com.cosmocraft.quest.Quests.ACT1_CHASE);
            PlayerProgress.sync(p);
            p.setInvulnerable(true);
            p.serverLevel().setDayTime(6000);
        }));
        add(10, () -> server(p -> fortressView(p, 0, 30, -70, 0, 20)));
        add(400, () -> {});
        add(20, () -> server(p -> fortressView(p, 0, 7, -46, 0, 8)));
        add(100, () -> shot("fortress_road"));
        add(5, () -> server(p -> fortressView(p, 0, 1, -30, 0, -4)));
        add(60, () -> shot("fortress_gate"));
        add(1, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] fortress at the gate: leaders {} stage {}", p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.BlackLeader.class, p.getBoundingBox().inflate(80)).stream().map(l -> l.blockPosition().toShortString()).toList(), PlayerProgress.data(p).quests.stage("act1_chase"))));
        // balance: the player in his cloth, standing still in front of the gate, against the two guards
        add(5, () -> server(p -> {
            com.cosmocraft.armor.ArmorManager.equip(p);
            fortressView(p, 0, 0, -24, 0, 0);
            p.setInvulnerable(false);
            p.setHealth(p.getMaxHealth());
            var guards = p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(40), m -> m.getTags().contains("cosmocraft_camp_guard"));
            guards.forEach(g -> g.setTarget(p));
            Cosmocraft.LOGGER.info("[AutoTest] fortress guards: {} hp {} level {} | player level {} hp {} armor {}", guards.size(),
                    guards.isEmpty() ? 0 : guards.get(0).getMaxHealth(), guards.isEmpty() ? 0 : guards.get(0).getData(com.cosmocraft.core.ModRegistries.MOB_LEVEL),
                    PlayerProgress.data(p).level(), p.getMaxHealth(), p.getAttributeValue(Attributes.ARMOR));
        }));
        add(30, () -> shot("fortress_guards_fight"));
        add(70, () -> server(p -> {
            Cosmocraft.LOGGER.info("[AutoTest] fortress guards: player hp after 5 s standing still: {} / {}", p.getHealth(), p.getMaxHealth());
            p.setInvulnerable(true);
        }));
        // the leader and his escort, inside by the altar
        add(5, () -> server(p -> {
            p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(60), m -> m.getTags().contains("cosmocraft_camp_guard"))
                    .forEach(e -> e.hurt(p.damageSources().playerAttack(p), 100000));
            fortressView(p, 0, 0, -10, 0, 0);
        }));
        add(40, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] fortress inside: quests {} stage {}", PlayerProgress.data(p).quests.active(), PlayerProgress.data(p).quests.stage("act1_chase"))));
        add(40, () -> shot("fortress_leader_arrives"));
        add(5, () -> server(p -> fortressView(p, 0, 0, 4, 0, 0)));
        add(5, () -> server(p -> {
            p.setInvulnerable(false);
            p.setHealth(p.getMaxHealth());
            var leaders = p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.BlackLeader.class, p.getBoundingBox().inflate(30));
            var knights = p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.BlackKnight.class, p.getBoundingBox().inflate(30));
            leaders.forEach(l -> l.setTarget(p));
            knights.forEach(k -> k.setTarget(p));
            Cosmocraft.LOGGER.info("[AutoTest] fortress leader: {} hp {} escorts {} escort hp {} level {}", leaders.size(), leaders.isEmpty() ? 0 : leaders.get(0).getMaxHealth(),
                    knights.size(), knights.isEmpty() ? 0 : knights.get(0).getMaxHealth(), knights.isEmpty() ? 0 : knights.get(0).getData(com.cosmocraft.core.ModRegistries.MOB_LEVEL));
        }));
        add(30, () -> shot("fortress_leader_fight"));
        add(70, () -> server(p -> {
            Cosmocraft.LOGGER.info("[AutoTest] fortress leader: player hp after 5 s standing still: {} / {}", p.getHealth(), p.getMaxHealth());
            p.setInvulnerable(true);
        }));
        // the monsters met around the fortress (region level), one at a time
        for (String mob : new String[] {"renegade_soldier", "apprentice_hunter"}) {
            add(5, () -> server(p -> {
                act1KillAll(p, com.cosmocraft.entity.BlackLeader.class);
                act1KillAll(p, com.cosmocraft.entity.BlackKnight.class);
                fortressView(p, 0, 0, -40, 0, 0);
                var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(Cosmocraft.id(mob));
                var m = (net.minecraft.world.entity.Mob) type.create(p.serverLevel());
                m.moveTo(p.getX(), p.getY(), p.getZ() + 3, 180, 0);
                p.serverLevel().addFreshEntity(m);
                m.setTarget(p);
            }));
            add(10, () -> server(p -> {
                p.setInvulnerable(false);
                p.setHealth(p.getMaxHealth());
                var m = p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(8), e -> e instanceof net.minecraft.world.entity.monster.Enemy);
                Cosmocraft.LOGGER.info("[AutoTest] fortress area {}: {}", mob, m.stream().map(e -> e.getType().toShortString() + " lv" + e.getData(com.cosmocraft.core.ModRegistries.MOB_LEVEL) + " hp" + e.getMaxHealth()).toList());
            }));
            add(100, () -> server(p -> {
                Cosmocraft.LOGGER.info("[AutoTest] fortress area {}: player hp after 5 s standing still: {} / {}", mob, p.getHealth(), p.getMaxHealth());
                p.setInvulnerable(true);
                p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(10), e -> e instanceof net.minecraft.world.entity.monster.Enemy).forEach(e -> e.discard());
            }));
        }
        // the rest of the look, with nobody around
        add(5, () -> server(p -> {
            act1KillAll(p, com.cosmocraft.entity.BlackLeader.class);
            act1KillAll(p, com.cosmocraft.entity.BlackKnight.class);
            fortressView(p, 0, 0, -9, 0, 0);
        }));
        add(60, () -> shot("fortress_altar"));
        add(5, () -> server(p -> fortressView(p, 34, 30, -34, 45, 35)));
        add(60, () -> shot("fortress_air"));
        add(5, () -> server(p -> fortressView(p, -34, 26, 30, -135, 32)));
        add(60, () -> shot("fortress_air_back"));
        add(5, () -> server(p -> fortressView(p, -3, 0, 0, 90, 5)));
        add(40, () -> shot("fortress_barracks"));
        add(5, () -> server(p -> fortressView(p, 4, 0, -2, -90, 5)));
        add(40, () -> shot("fortress_forge"));
        add(5, () -> server(p -> fortressView(p, 5, 1, -9, -110, 10)));
        add(40, () -> shot("fortress_cage"));
        add(5, () -> server(p -> {
            p.serverLevel().setDayTime(14500);
            fortressView(p, 0, 7, -46, 0, 8);
        }));
        add(80, () -> shot("fortress_night"));
        add(5, () -> server(p -> {
            var camp = com.cosmocraft.world.WorldData.get(p.server).anchor("black_camp").pos();
            var urns = p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class, new net.minecraft.world.phys.AABB(camp).inflate(30));
            Cosmocraft.LOGGER.info("[AutoTest] fortress: urn displays {} camp {} spawn {} distance {} region level at camp {}", urns.size(), camp, p.serverLevel().getSharedSpawnPos(),
                    (int) Math.sqrt(camp.distSqr(p.serverLevel().getSharedSpawnPos())), com.cosmocraft.entity.MobLevels.levelAt(p.serverLevel(), net.minecraft.world.phys.Vec3.atCenterOf(camp)));
        }));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    private static void fortressView(ServerPlayer p, double dx, double dy, double dz, float yaw, float pitch) {
        p.getAbilities().mayfly = true;
        p.getAbilities().flying = dy > 2;
        p.onUpdateAbilities();
        var camp = com.cosmocraft.world.WorldData.get(p.server).anchor("black_camp").pos();
        p.setHealth(p.getMaxHealth());
        p.fallDistance = 0;
        p.teleportTo(p.serverLevel(), camp.getX() + 0.5 + dx, camp.getY() + dy, camp.getZ() + 0.5 + dz, yaw, pitch);
    }

    /**
     * Q01: a cloth of the collection is worn through the real album screen (mouse click on its cell). Fixture: the Leo
     * cloth is put in the collection as if won in the Houses (marked in the log); everything after is the normal UI.
     * Outside the Sanctuary the click is refused; in the hub it works; going back to Pegasus works; level and mastery kept.
     * AUTOTEST_ONLY=collection (needs the Sanctuary hub: a fresh AUTOTEST_SEED world waits for it).
     */
    private static void collectionSteps() {
        Minecraft mc = Minecraft.getInstance();
        CosmoArmor gold = CosmoArmors.LEO;
        int[] before = new int[2];
        waitFor("sanctuary hub", () -> {
            MinecraftServer s = mc.getSingleplayerServer();
            return s != null && com.cosmocraft.world.WorldData.get(s).flag(com.cosmocraft.world.SanctuaryHub.FLAG);
        }, 180);
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(10, () -> server(p -> {
            PlayerData data = PlayerProgress.data(p);
            PlayerProgress.setLevel(p, 14, false);
            data.addMasteryUse("pegasus_meteor");
            data.collection().remove(gold.id());
            before[0] = data.level();
            before[1] = data.masteryUses("pegasus_meteor");
            p.setInvulnerable(true);
            p.serverLevel().setDayTime(5000);
            // far from the Sanctuary: Rodorio
            var rodorio = com.cosmocraft.world.WorldData.get(p.server).statue(com.cosmocraft.world.PrologueSetup.RODORIO).pos().pos();
            p.teleportTo(p.serverLevel(), rodorio.getX() + 2.5, rodorio.getY(), rodorio.getZ() + 2.5, 0, 0);
            Cosmocraft.LOGGER.info("[AutoTest] collection: FIXTURE Leo cloth added to the collection (as if won in the Houses)");
            data.collection().add(gold.id());
            PlayerProgress.sync(p);
        }));
        // 1) outside the Sanctuary: refused
        add(40, () -> mc.setScreen(new KnightMenuScreen(KnightMenuScreen.Page.ALBUM)));
        add(45, () -> clickAlbum(gold));
        add(20, () -> shot("collection_refused_album"));
        add(5, () -> server(p -> check("collection refused outside the Sanctuary", PlayerProgress.data(p).armor() == CosmoArmors.PEGASUS,
                PlayerProgress.data(p).armorId())));
        // 2) in the Sanctuary hub: worn
        add(5, () -> {
            mc.setScreen(null);
            server(p -> {
                var c = com.cosmocraft.world.SanctuaryHub.center(p.server);
                p.teleportTo(p.serverLevel(), c.getX() + 0.5, c.getY(), c.getZ() + 6.5, 180, 5);
            });
        });
        add(60, () -> mc.setScreen(new KnightMenuScreen(KnightMenuScreen.Page.ALBUM)));
        add(45, () -> clickAlbum(gold));
        add(30, () -> shot("collection_worn_album"));
        add(5, () -> server(p -> {
            PlayerData data = PlayerProgress.data(p);
            check("collection worn in the Sanctuary", data.armor() == gold && data.armorEquipped(), data.armorId() + " equipped " + data.armorEquipped());
            check("collection kept level and mastery", data.level() == before[0] && data.masteryUses("pegasus_meteor") == before[1],
                    "level " + data.level() + " mastery " + data.masteryUses("pegasus_meteor"));
            check("collection Leo pieces on the body", p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() instanceof com.cosmocraft.armor.ClothArmorItem
                    && com.cosmocraft.armor.ClothArmorItem.armorOf(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)) == gold, "chest");
        }));
        add(5, () -> {
            mc.setScreen(null);
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        });
        add(40, () -> shot("collection_worn_3p"));
        add(5, () -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.setScreen(new KnightMenuScreen(KnightMenuScreen.Page.ALBUM));
        });
        // 3) back to the first cloth
        add(45, () -> clickAlbum(CosmoArmors.PEGASUS));
        add(20, () -> shot("collection_back_album"));
        add(5, () -> server(p -> {
            PlayerData data = PlayerProgress.data(p);
            check("collection back to Pegasus", data.armor() == CosmoArmors.PEGASUS && data.collection().contains(gold.id()), data.armorId() + " owns Leo " + data.collection().contains(gold.id()));
        }));
        add(20, () -> finish());
    }

    /**
     * Q13: how the Sanctuary hub sits on the land of this seed. Measures (server) floating ground, natural ground left
     * above the lawn, cliff cells and steps on the walks to the seven places and on the road, holes under the stairway;
     * then pictures from above and from the lawn (HUD off, noon). The hub is not rebuilt: this is the world as made.
     * AUTOTEST_ONLY=hubterrain AUTOTEST_SEED=n
     */
    private static void hubTerrainSteps() {
        Minecraft mc = Minecraft.getInstance();
        String seed = System.getProperty("cosmocraft.autotest.seed", "world");
        waitFor("sanctuary hub", () -> {
            MinecraftServer s = mc.getSingleplayerServer();
            return s != null && com.cosmocraft.world.WorldData.get(s).flag(com.cosmocraft.world.SanctuaryHub.FLAG);
        }, 240);
        add(300, () -> server(p -> { // 15 s: the light of the reshaped land settles
            p.setInvulnerable(true);
            p.serverLevel().setDayTime(6000);
            p.serverLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, p.server);
            var c = com.cosmocraft.world.SanctuaryHub.center(p.server);
            var m = hubTerrainMetrics(p.serverLevel(), c);
            Cosmocraft.LOGGER.info("[AutoTest] TERRAIN seed {} center {} {}", seed, c, m);
            check("hub: no floating natural ground", m.get("floating") == 0, m.get("floating"));
            check("hub: no natural ground over the lawn", m.get("overLawn") == 0, m.get("overLawn"));
            check("hub: walks to the places without steps of 2+", m.get("walkSteps") == 0, m.get("walkSteps"));
            check("hub: road into the hub without steps of 2+", m.get("roadSteps") == 0, m.get("roadSteps"));
            check("hub: stairway of the Houses without holes under it", m.get("stairHoles") == 0, m.get("stairHoles"));
        }));
        hideHud(true);
        // name, eye offset from the center, point looked at (offsets)
        double[][] views = {{0, 95, 0.01, 0, 0, 0}, {-55, 40, -55, 0, 0, 0}, {55, 40, -55, 0, 0, 0}, {55, 40, 55, 0, 0, 0}, {-55, 40, 55, 0, 0, 0},
                {-23.5, 1.6, -5.5, -15, 1, 5}};
        String[] names = {"top", "air_nw", "air_ne", "air_se", "air_sw", "moves_stage"};
        for (int i = 0; i < views.length; i++) {
            terrainView(seed + "_" + names[i], views[i]);
        }
        for (int a = 0; a < 360; a += 45) {
            double r = Math.toRadians(a);
            terrainView(seed + "_lawn_" + a, new double[] {Math.cos(r) * 22, 1.6, Math.sin(r) * 22, Math.cos(r) * 60, 2, Math.sin(r) * 60});
        }
        add(5, () -> hideHud(false));
        add(10, () -> finish());
    }

    /**
     * Q04: the quest tracker never covers the Minecraft toasts (the movement tutorial of a new profile, a second toast
     * stacked under it) nor a boss bar, at every GUI scale of this window and in the language of the profile.
     * AUTOTEST_ONLY=hudlayout AUTOTEST_SEED=n AUTOTEST_SIZE=WxH (lang from options.txt)
     */
    private static void hudLayoutSteps() {
        Minecraft mc = Minecraft.getInstance();
        String size = mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight();
        String lang = mc.options.languageCode;
        add(5, () -> server(p -> {
            p.setInvulnerable(true);
            p.serverLevel().setDayTime(6000);
        }));
        add(20, () -> {
            if (mc.getToasts().getToast(net.minecraft.client.gui.components.toasts.TutorialToast.class, net.minecraft.client.gui.components.toasts.Toast.NO_TOKEN) == null) {
                // a profile that already did the tutorial: the same toast a new player sees
                mc.getToasts().addToast(new net.minecraft.client.gui.components.toasts.TutorialToast(net.minecraft.client.gui.components.toasts.TutorialToast.Icons.MOVEMENT_KEYS,
                        net.minecraft.network.chat.Component.translatable("tutorial.move.title", net.minecraft.client.tutorial.Tutorial.key("forward"),
                                net.minecraft.client.tutorial.Tutorial.key("left"), net.minecraft.client.tutorial.Tutorial.key("back"), net.minecraft.client.tutorial.Tutorial.key("right")),
                        net.minecraft.network.chat.Component.translatable("tutorial.move.description", net.minecraft.client.tutorial.Tutorial.key("jump")), true));
                Cosmocraft.LOGGER.info("[AutoTest] hudlayout: tutorial toast added (profile had no tutorial)");
            }
        });
        int[] scales = {0, 2, 3, 4};
        for (int scale : scales) {
            String tag = size + "_" + lang + "_gui" + scale;
            add(5, () -> {
                mc.options.guiScale().set(scale);
                mc.resizeDisplay();
            });
            add(40, () -> {
                checkTrackerClear(tag + " tutorial toast");
                shot("hud_" + tag + "_toast");
            });
        }
        // two toasts stacked and a boss bar, at the default scale
        add(5, () -> {
            mc.options.guiScale().set(0);
            mc.resizeDisplay();
            net.minecraft.client.gui.components.toasts.SystemToast.add(mc.getToasts(), net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                    net.minecraft.network.chat.Component.literal("Cosmocraft"), net.minecraft.network.chat.Component.literal("toast 2"));
            var boss = new net.minecraft.server.level.ServerBossEvent(net.minecraft.network.chat.Component.translatable("entity.cosmocraft.marina_kraken"),
                    net.minecraft.world.BossEvent.BossBarColor.BLUE, net.minecraft.world.BossEvent.BossBarOverlay.PROGRESS);
            mc.gui.getBossOverlay().update(net.minecraft.network.protocol.game.ClientboundBossEventPacket.createAddPacket(boss));
        });
        add(40, () -> {
            checkTrackerClear(size + "_" + lang + " two toasts and a boss bar");
            shot("hud_" + size + "_" + lang + "_stack");
        });
        add(5, () -> {
            mc.gui.getBossOverlay().reset();
            mc.getToasts().clear();
        });
        add(40, () -> {
            var r = com.cosmocraft.client.QuestHud.lastRect;
            check("tracker back at the top without toasts (" + size + "_" + lang + ")", r[1] <= 8, "y " + r[1]);
            shot("hud_" + size + "_" + lang + "_clear");
        });
        add(10, () -> finish());
    }

    /**
     * Q14: legibility of the Pegasus Meteor. Two stages (a flat lawn built in the sky over the hub, and the lawn of
     * the hub used by the audit), first and third person, HUD on, three zombies walking in (AI on) at 3, 8 and 14
     * blocks. Each cast: pictures at 3, 5 and 8 ticks, and the share of the center of the screen burnt to white
     * (all channels above 235) logged as WHITEOUT. Same script before and after a change.
     * AUTOTEST_ONLY=meteor AUTOTEST_SEED=n
     */
    private static void meteorSteps() {
        Minecraft mc = Minecraft.getInstance();
        waitFor("sanctuary hub", () -> {
            MinecraftServer s = mc.getSingleplayerServer();
            return s != null && com.cosmocraft.world.WorldData.get(s).flag(com.cosmocraft.world.SanctuaryHub.FLAG);
        }, 240);
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(100, () -> server(p -> {
            var c = com.cosmocraft.world.SanctuaryHub.center(p.server);
            p.serverLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, p.server);
            p.serverLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, p.server);
            p.serverLevel().setDayTime(6000);
            // the flat stage, high over the hub: 49 x 49 of grass
            for (int x = -24; x <= 24; x++) {
                for (int z = -24; z <= 24; z++) {
                    p.serverLevel().setBlock(c.offset(x, 59, z), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                }
            }
        }));
        double[][] stages = {{0, 60, 0}, {-23.5, 0, -5.5}};
        String[] stageNames = {"flat", "hub"};
        for (int st = 0; st < stages.length; st++) {
            double[] at = stages[st];
            for (boolean third : new boolean[] {false, true}) {
                for (int cast = 0; cast < 3; cast++) {
                    String tag = stageNames[st] + (third ? "_3p" : "_1p") + "_c" + cast;
                    add(10, () -> server(p -> {
                        var c = com.cosmocraft.world.SanctuaryHub.center(p.server);
                        p.setInvulnerable(true);
                        p.getAbilities().flying = false;
                        p.onUpdateAbilities();
                        p.serverLevel().getEntitiesOfClass(Zombie.class, p.getBoundingBox().inflate(60)).forEach(z -> z.discard());
                        double px = c.getX() + 0.5 + at[0], py = c.getY() + at[1], pz = c.getZ() + 0.5 + at[2];
                        p.teleportTo(p.serverLevel(), px, py, pz, -90, 2); // facing +X
                        double[][] spots = {{3, -0.6}, {8, 1.5}, {14, -1.2}};
                        for (double[] s : spots) {
                            Zombie z = EntityType.ZOMBIE.create(p.serverLevel());
                            com.cosmocraft.entity.MobLevels.mark(z, 1);
                            z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
                            z.setHealth(500);
                            z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET));
                            z.moveTo(px + s[0], py, pz + s[1], 90, 0);
                            z.setTarget(p);
                            p.serverLevel().addFreshEntity(z);
                        }
                        PlayerProgress.data(p).setCosmo(PlayerProgress.maxCosmo(PlayerProgress.data(p)));
                        PlayerProgress.data(p).clearCooldowns();
                    }));
                    add(5, () -> {
                        mc.options.setCameraType(third ? net.minecraft.client.CameraType.THIRD_PERSON_BACK : net.minecraft.client.CameraType.FIRST_PERSON);
                        mc.options.hideGui = false;
                    });
                    add(15, () -> server(p -> com.cosmocraft.technique.TechniqueManager.tryUse(p, 0)));
                    int windup = com.cosmocraft.technique.TechniqueRegistry.of(CosmoArmors.PEGASUS, 0).windup();
                    int last = 0;
                    for (int frame : new int[] {3, 5, 8}) {
                        int d = (last == 0 ? windup + frame : frame - last);
                        last = frame;
                        add(Math.max(1, d), () -> {
                            whiteout("meteor_" + tag + "_f" + frame);
                            if (frameShots(tag)) {
                                shot("meteor_" + tag + "_f" + frame);
                            }
                        });
                    }
                    add(40, () -> {});
                }
            }
        }
        add(1, () -> meteorChecks());
        add(10, () -> finish());
    }

    /** Pictures only for the first cast of each view (the numbers are taken for all three). */
    private static boolean frameShots(String tag) {
        return tag.endsWith("_c0");
    }

    /** Share of the central box of the screen (40% x 50%) where every channel is above 235: light that hides the action. */
    private static final List<Double> WHITEOUT_1P = new ArrayList<>();
    private static final List<Integer> FX_1P = new ArrayList<>();

    /**
     * Q14: through one's own eyes, on the open stage, the Pegasus Meteor must leave the middle of the screen readable
     * (base f58f2dc: 11.9% of pure white on average) and keep its volume of light objects (about 120).
     */
    private static void meteorChecks() {
        double mean = WHITEOUT_1P.stream().mapToDouble(Double::doubleValue).average().orElse(1);
        double fx = FX_1P.stream().mapToInt(Integer::intValue).average().orElse(0);
        check("meteor 1p: middle of the screen readable (pure white < 10%)", mean < 0.10, String.format(java.util.Locale.ROOT, "%.3f", mean));
        check("meteor 1p: volume of light kept (fx objects >= 110)", fx >= 110, String.format(java.util.Locale.ROOT, "%.0f", fx));
    }

    private static void whiteout(String name) {
        Minecraft mc = Minecraft.getInstance();
        try (com.mojang.blaze3d.platform.NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int w = img.getWidth(), h = img.getHeight(), white = 0, total = 0;
            for (int y = h / 4; y < h * 3 / 4; y += 2) {
                for (int x = w * 3 / 10; x < w * 7 / 10; x += 2) {
                    int abgr = img.getPixelRGBA(x, y);
                    int r = abgr & 0xFF, g = abgr >> 8 & 0xFF, b = abgr >> 16 & 0xFF;
                    total++;
                    if (r > 235 && g > 235 && b > 235) {
                        white++;
                    }
                }
            }
            Cosmocraft.LOGGER.info("[AutoTest] WHITEOUT {} {} fx {}", name, String.format(java.util.Locale.ROOT, "%.3f", white / (double) total),
                    com.cosmocraft.client.fx3d.FxObjects.count());
            if (name.contains("flat_1p")) {
                WHITEOUT_1P.add(white / (double) total);
                FX_1P.add(com.cosmocraft.client.fx3d.FxObjects.count());
            }
        }
    }

    /** The tracker rectangle against every occupied toast slot and every boss bar (GUI pixels). */
    private static void checkTrackerClear(String what) {
        Minecraft mc = Minecraft.getInstance();
        int[] r = com.cosmocraft.client.QuestHud.lastRect;
        int w = mc.getWindow().getGuiScaledWidth();
        java.util.BitSet slots = ((com.cosmocraft.mixin.ToastComponentAccessor) mc.getToasts()).cosmocraft$occupiedSlots();
        boolean ok = r[2] > 0;
        String detail = "tracker " + r[0] + "," + r[1] + " " + r[2] + "x" + r[3] + " gui " + w + "x" + mc.getWindow().getGuiScaledHeight() + " slots " + slots;
        for (int s = slots.nextSetBit(0); s >= 0; s = slots.nextSetBit(s + 1)) {
            // a toast is 160 wide (tutorial) or wider (system toasts up to 200+): take the widest
            ok &= !overlap(r, w - 240, s * 32, 240, 32);
        }
        int bosses = ((com.cosmocraft.mixin.BossHealthOverlayAccessor) mc.gui.getBossOverlay()).cosmocraft$events().size();
        if (bosses > 0) {
            ok &= !overlap(r, w / 2 - 91, 2, 182, 12 + (bosses - 1) * 19 + 5);
            detail += " bosses " + bosses;
        }
        ok &= r[0] >= 0 && r[0] + r[2] <= w;
        check("tracker clear: " + what, ok, detail);
    }

    private static boolean overlap(int[] r, int x, int y, int w, int h) {
        return r[0] < x + w && x < r[0] + r[2] && r[1] < y + h && y < r[1] + r[3];
    }

    private static void hideHud(boolean hide) {
        add(1, () -> Minecraft.getInstance().options.hideGui = hide);
    }

    private static void terrainView(String name, double[] v) {
        add(10, () -> server(p -> {
            var s = com.cosmocraft.world.SanctuaryHub.center(p.server);
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            double dx = v[3] - v[0], dy = v[4] - v[1], dz = v[5] - v[2];
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
            p.teleportTo(p.serverLevel(), s.getX() + 0.5 + v[0], s.getY() + v[1], s.getZ() + 0.5 + v[2], yaw, pitch);
        }));
        add(70, () -> shot("terrain_" + name));
    }

    /** Numbers of the land around the hub (see {@link #hubTerrainSteps}). */
    public static java.util.Map<String, Integer> hubTerrainMetrics(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos c) {
        java.util.Map<String, Integer> m = new java.util.LinkedHashMap<>();
        int cy = c.getY();
        int dark = 0;
        int floating = 0, overLawn = 0, cliffs = 0, minH = Integer.MAX_VALUE, maxH = Integer.MIN_VALUE;
        java.util.Map<String, Integer> what = new java.util.TreeMap<>();
        int ring = 54;
        for (int x = -ring; x <= ring; x++) {
            for (int z = -ring; z <= ring; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > ring) {
                    continue;
                }
                int wx = c.getX() + x, wz = c.getZ() + z;
                level.getChunk(wx >> 4, wz >> 4);
                int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz);
                boolean stairSector = x >= 14 && Math.abs(z) <= 10; // the temple and the stairway of the Houses
                for (int y = cy - 12; y <= Math.min(top, cy + 90); y++) {
                    var p = new net.minecraft.core.BlockPos(wx, y, wz);
                    var s = level.getBlockState(p);
                    if (!com.cosmocraft.world.Terrain.isNaturalGround(s) || s.is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK) && d <= 46) {
                        continue; // (amethyst on the lawn is the floor of the Dungeon Gate, not rock)
                    }
                    var below = level.getBlockState(p.below());
                    if (d <= 50 && y >= cy - 1 && (below.isAir() || below.canBeReplaced() && !below.is(net.minecraft.world.level.block.Blocks.WATER))) {
                        floating++;
                        what.merge("float " + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath() + " @" + x + "," + (y - cy) + "," + z, 1, Integer::sum);
                    }
                    if (d <= 46 && y >= cy + 1 && !stairSector) {
                        overLawn++;
                        what.merge("over " + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath() + " @" + (x / 10 * 10) + "," + (z / 10 * 10), 1, Integer::sum);
                    }
                }
                // the surface under open sky must get the light of the sky (a face cut in a hill must not stay black)
                if (d >= 12 && level.getBrightness(net.minecraft.world.level.LightLayer.SKY, new net.minecraft.core.BlockPos(wx, top, wz)) <= 4) {
                    dark++;
                    if (dark <= 6) {
                        int above = 0;
                        for (int yy = top; yy < top + 120; yy++) {
                            if (!level.getBlockState(new net.minecraft.core.BlockPos(wx, yy, wz)).isAir()) {
                                above++;
                            }
                        }
                        what.merge("dark @" + x + "," + (top - cy) + "," + z + " solidAbove=" + above + " sky=" + level.getBrightness(net.minecraft.world.level.LightLayer.SKY, new net.minecraft.core.BlockPos(wx, top, wz)), 1, Integer::sum);
                    }
                }
                if (d >= 46 && d <= ring) {
                    minH = Math.min(minH, top);
                    maxH = Math.max(maxH, top);
                }
                if (d >= 12 && d <= ring - 1 && !stairSector) {
                    int[][] nb = {{1, 0}, {0, 1}};
                    for (int[] n : nb) {
                        int t2 = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx + n[0], wz + n[1]);
                        var topState = level.getBlockState(new net.minecraft.core.BlockPos(wx, top - 1, wz));
                        if (Math.abs(t2 - top) >= 3 && com.cosmocraft.world.Terrain.isNatural(topState)) {
                            cliffs++;
                        }
                    }
                }
            }
        }
        m.put("floating", floating);
        m.put("overLawn", overLawn);
        m.put("cliffCells", cliffs);
        m.put("darkTops", dark);
        m.put("edgeMin", minH - cy);
        m.put("edgeMax", maxH - cy);
        // the walks: from the plaza to each place, the height of the floor must change by at most 1 per block
        int walkSteps = 0;
        for (var area : com.cosmocraft.world.SanctuaryHub.AREAS) {
            Vec3 out = area.out();
            int last = Integer.MIN_VALUE;
            for (double t = 12; t <= 27; t += 1) {
                int wx = (int) Math.floor(c.getX() + 0.5 + out.x * t), wz = (int) Math.floor(c.getZ() + 0.5 + out.z * t);
                int h = walkHeight(level, wx, wz, last == Integer.MIN_VALUE ? cy : last);
                if (last != Integer.MIN_VALUE && Math.abs(h - last) >= 2) {
                    walkSteps++;
                    what.merge("walk " + area.id() + " t" + (int) t + " " + (h - cy) + "/" + (last - cy), 1, Integer::sum);
                }
                last = h;
            }
        }
        m.put("walkSteps", walkSteps);
        // the road from Rodorio, its last 60 blocks
        int roadSteps = 0;
        var rodorio = com.cosmocraft.world.WorldData.get(level.getServer()).statue(com.cosmocraft.world.PrologueSetup.RODORIO);
        if (rodorio != null) {
            Vec3 a = Vec3.atCenterOf(rodorio.pos().pos()), b = Vec3.atCenterOf(c);
            Vec3 dir = b.subtract(a).multiply(1, 0, 1);
            double length = dir.length();
            dir = dir.normalize();
            Vec3 side = new Vec3(-dir.z, 0, dir.x);
            int last = Integer.MIN_VALUE;
            for (double t = length - 70; t < length - 16; t += 1) {
                Vec3 q = a.add(dir.scale(t)).add(side.scale(Math.sin(t / 23.0) * 4));
                int h = walkHeight(level, (int) Math.floor(q.x), (int) Math.floor(q.z), last == Integer.MIN_VALUE
                        ? level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(q.x), (int) Math.floor(q.z)) - 1 : last);
                if (last != Integer.MIN_VALUE && Math.abs(h - last) >= 2) {
                    roadSteps++;
                    what.merge("road t" + (int) (length - t) + " " + (h - cy) + "/" + (last - cy), 1, Integer::sum);
                }
                last = h;
            }
        }
        m.put("roadSteps", roadSteps);
        // the stairway of the Houses: each step stands on something
        int holes = 0;
        for (int i = 0; i < 44; i++) {
            for (int z = -3; z <= 3; z++) {
                var top = c.offset(18 + i, 3 + i / 2, z);
                if (level.getBlockState(top.below()).isAir() || level.getBlockState(top.below(2)).isAir()) {
                    holes++;
                }
            }
        }
        m.put("stairHoles", holes);
        Cosmocraft.LOGGER.info("[AutoTest] TERRAIN detail {}", what);
        return m;
    }

    /**
     * Height a walker coming from height {@code from} stands at in this column: the highest floor at most 2 above
     * {@code from} with 2 free blocks over it. A roof or an arch over the way is not a floor; a wall in the way gives a
     * floor far below (a step).
     */
    private static int walkHeight(net.minecraft.server.level.ServerLevel level, int x, int z, int from) {
        for (int y = from + 1; y >= from - 40; y--) {
            var p = new net.minecraft.core.BlockPos(x, y, z);
            if (solid(level, p) && !solid(level, p.above()) && !solid(level, p.above(2))) {
                return y + 1;
            }
        }
        return from - 40;
    }

    private static boolean solid(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos p) {
        var s = level.getBlockState(p);
        return !s.isAir() && !s.canBeReplaced() && s.blocksMotion();
    }

    private static void clickAlbum(CosmoArmor armor) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof KnightMenuScreen menu) {
            double[] at = menu.albumCenterOf(armor);
            menu.mouseMoved(at[0], at[1]);
            menu.mouseClicked(at[0], at[1], 0);
            Cosmocraft.LOGGER.info("[AutoTest] clicked album cell of {} at {},{}", armor.id(), (int) at[0], (int) at[1]);
        } else {
            check("album open", false, mc.screen);
        }
    }

    /** End of a scenario: logs the verdict (checks and failed steps) and quits. */
    private static void finish() {
        completed = true;
        Cosmocraft.LOGGER.info("[AutoTest] RESULT {} ({} checks, {} failed)", verdict(), checks.get(), failures.size());
        Minecraft.getInstance().stop();
    }

    private static void newWorldSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(100, () -> server(p -> {
            var feet = p.blockPosition();
            var lvl = p.serverLevel();
            boolean buried = !lvl.getBlockState(feet).getCollisionShape(lvl, feet).isEmpty()
                    || !lvl.getBlockState(feet.above()).getCollisionShape(lvl, feet.above()).isEmpty();
            int top = lvl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
            Cosmocraft.LOGGER.info("[AutoTest] first spawn {} buried {} ground {} onGround {}", feet, buried, top, p.onGround());
        }));
        add(1, () -> shot("newworld_born"));
        // the first trip through the statue: the Sanctuary is far away (its chunks are not loaded)
        add(5, () -> server(p -> {
            com.cosmocraft.world.FastTravel.activate(p, com.cosmocraft.world.PrologueSetup.SANCTUARY);
            com.cosmocraft.world.FastTravel.travel(p, com.cosmocraft.world.PrologueSetup.SANCTUARY);
            Cosmocraft.LOGGER.info("[AutoTest] travel to the Sanctuary: arrived at {}", p.blockPosition());
        }));
        add(20, () -> shot("travel_loading"));
        add(38, () -> Cosmocraft.LOGGER.info("[AutoTest] screen 3 s into the trip: {}", mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()));
        add(40, () -> Cosmocraft.LOGGER.info("[AutoTest] screen 5 s into the trip: {}", mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()));
        add(1, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] 5 s after the trip: {} alive {} onGround {}", p.blockPosition(), p.isAlive(), p.onGround())));
        add(1, () -> shot("newworld_travel"));
        // every still scene of the travel screen (a far destination keeps it open)
        for (int k = 0; k < com.cosmocraft.client.screen.TravelLoadingScreen.SCENE_COUNT; k++) {
            final int scene = k;
            add(5, () -> {
                com.cosmocraft.client.screen.TravelLoadingScreen.forceScene = scene;
                com.cosmocraft.client.screen.TravelLoadingScreen.open(new com.cosmocraft.network.Payloads.TravelLoading(
                        "statue.cosmocraft.sanctuary", "minecraft:overworld", 900000, 900000));
            });
            add(12, () -> shot("travel_scene_" + scene));
        }
        add(5, () -> {
            com.cosmocraft.client.screen.TravelLoadingScreen.forceScene = -1;
            com.cosmocraft.client.screen.TravelLoadingScreen.open(new com.cosmocraft.network.Payloads.TravelLoading(
                    "statue.cosmocraft.sanctuary", "minecraft:overworld", mc.player.getBlockX(), mc.player.getBlockZ()));
        });
        add(80, () -> Cosmocraft.LOGGER.info("[AutoTest] scene screen closed by itself: {}", mc.screen == null));
        // dying there brings the player back to the statue, on the ground
        add(5, () -> server(p -> p.kill()));
        add(20, () -> { if (mc.player.isDeadOrDying()) mc.player.respawn(); });
        add(60, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] 3 s after respawning: {} alive {} onGround {}", p.blockPosition(), p.isAlive(), p.onGround())));
        add(5, () -> server(p -> {
            p.teleportTo(p.getX(), -100, p.getZ());
        }));
        add(20, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] after falling into the void: {} alive {}", p.blockPosition(), p.isAlive())));
        add(5, () -> server(p -> {
            p.server.overworld().setDayTime(4000);
            var level = p.serverLevel();
            var data = com.cosmocraft.world.WorldData.get(p.server);
            Cosmocraft.LOGGER.info("[AutoTest] new world: player {} biome {} spawn {}", p.blockPosition(),
                    level.getBiome(p.blockPosition()).unwrapKey().map(k -> k.location().toString()).orElse("?"), level.getSharedSpawnPos());
            for (String id : new String[] {com.cosmocraft.world.PrologueSetup.RODORIO, com.cosmocraft.world.PrologueSetup.SANCTUARY}) {
                var st = data.statue(id);
                if (st != null) {
                    var pos = st.pos().pos();
                    Cosmocraft.LOGGER.info("[AutoTest] statue {} at {} biome {} water {}", id, pos,
                            level.getBiome(pos).unwrapKey().map(k -> k.location().toString()).orElse("?"), !level.getFluidState(pos.below()).isEmpty() || !level.getFluidState(pos).isEmpty());
                }
            }
        }));
        add(20, () -> shot("newworld_spawn"));
        add(5, () -> server(p -> {
            var data = com.cosmocraft.world.WorldData.get(p.server);
            var master = data.anchor("master");
            if (master != null) {
                lookAt(p, master.pos().offset(0, 0, 4), master.pos());
            }
        }));
        add(40, () -> shot("newworld_master"));
        add(5, () -> server(p -> {
            var data = com.cosmocraft.world.WorldData.get(p.server);
            var guide = data.anchor("guide");
            if (guide != null) {
                lookAt(p, guide.pos().offset(3, 0, 0), guide.pos());
            }
        }));
        add(40, () -> shot("newworld_guide"));
        add(5, () -> server(p -> {
            var data = com.cosmocraft.world.WorldData.get(p.server);
            var rodorio = data.statue(com.cosmocraft.world.PrologueSetup.RODORIO);
            var camp = data.anchor(com.cosmocraft.world.PrologueBuilder.BANDIT_CAMP);
            com.cosmocraft.quest.QuestManager.start(p, com.cosmocraft.quest.Quests.HUNT);
            if (rodorio != null && camp != null) {
                lookAt(p, rodorio.pos().pos().offset(2, 0, 2), camp.pos());
            }
        }));
        add(60, () -> shot("newworld_marker"));
        // bandits defeated on the way (before reaching the camp) must count for the training quest
        add(5, () -> server(p -> {
            var level = p.serverLevel();
            for (int i = 0; i < 2; i++) {
                var bandit = com.cosmocraft.core.ModRegistries.RENEGADE_SOLDIER.get().create(level);
                bandit.moveTo(p.getX() + 2 + i, p.getY(), p.getZ(), 0, 0);
                level.addFreshEntity(bandit);
                bandit.hurt(p.damageSources().playerAttack(p), 10000);
            }
            var q = com.cosmocraft.player.PlayerProgress.data(p).quests;
            Cosmocraft.LOGGER.info("[AutoTest] bandits killed on the road: hunt stage {} progress {}", q.stage("training_hunt"), q.progress("training_hunt"));
            // a lost bandit far from the camp must be replaced when the player is at the camp
            var camp = com.cosmocraft.world.WorldData.get(p.server).anchor(com.cosmocraft.world.PrologueBuilder.BANDIT_CAMP);
            p.setInvulnerable(true);
            lookAt(p, camp.pos().offset(4, 0, 4), camp.pos());
        }));
        add(200, () -> server(p -> {
            var camp = com.cosmocraft.world.WorldData.get(p.server).anchor(com.cosmocraft.world.PrologueBuilder.BANDIT_CAMP);
            var near = p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(camp.pos()).inflate(20),
                    e -> e.getType() == com.cosmocraft.core.ModRegistries.RENEGADE_SOLDIER.get());
            Cosmocraft.LOGGER.info("[AutoTest] bandits at the camp: {}", near.size());
            for (var b : near) {
                b.teleportTo(camp.pos().getX() + 300, 120, camp.pos().getZ());
            }
        }));
        add(200, () -> server(p -> {
            var camp = com.cosmocraft.world.WorldData.get(p.server).anchor(com.cosmocraft.world.PrologueBuilder.BANDIT_CAMP);
            var near = p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(camp.pos()).inflate(20),
                    e -> e.getType() == com.cosmocraft.core.ModRegistries.RENEGADE_SOLDIER.get());
            Cosmocraft.LOGGER.info("[AutoTest] bandits at the camp after losing them: {}", near.size());
        }));
        add(10, () -> shot("newworld_camp"));
        // encounters: by day, away from the statues, monsters must show up within a minute or so
        add(5, () -> server(p -> {
            p.setInvulnerable(true);
            p.server.overworld().setDayTime(3000);
            var rodorio = com.cosmocraft.world.WorldData.get(p.server).statue(com.cosmocraft.world.PrologueSetup.RODORIO).pos().pos();
            int x = rodorio.getX(), z = rodorio.getZ() + 140;
            p.serverLevel().getChunk(x >> 4, z >> 4);
            int y = p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            p.teleportTo(p.serverLevel(), x + 0.5, y, z + 0.5, 0, 10);
            Cosmocraft.LOGGER.info("[AutoTest] encounters: waiting at {} safe zone {}", p.blockPosition(), com.cosmocraft.world.MobSpawns.inSafeZone(p.serverLevel(), p.blockPosition()));
        }));
        for (int k = 1; k <= 4; k++) {
            int s = k * 20;
            add(400, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] encounters after {} s by day: {}", s,
                    p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(48),
                            e -> e instanceof net.minecraft.world.entity.monster.Enemy).stream()
                            .map(e -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath() + "@" + Math.round(e.distanceTo(p))
                                    + "/lv" + com.cosmocraft.entity.MobLevels.level(e)).toList())));
        }
        add(5, () -> shot("newworld_encounter"));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    private static net.minecraft.core.BlockPos lookStage;

    private static void lookStand(ServerPlayer p, String cloth, double x, double z, float yaw) {
        var stand = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(p.serverLevel());
        var items = new net.minecraft.world.item.Item[] {com.cosmocraft.core.ModRegistries.CLOTH_HELMET.get(), com.cosmocraft.core.ModRegistries.CLOTH_CHESTPLATE.get(),
                com.cosmocraft.core.ModRegistries.CLOTH_LEGGINGS.get(), com.cosmocraft.core.ModRegistries.CLOTH_BOOTS.get()};
        var slots = new net.minecraft.world.entity.EquipmentSlot[] {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
        for (int k = 0; k < 4; k++) {
            var stack = new net.minecraft.world.item.ItemStack(items[k]);
            stack.set(com.cosmocraft.core.ModRegistries.ARMOR_ID.get(), cloth);
            stand.setItemSlot(slots[k], stack);
        }
        var tag = new net.minecraft.nbt.CompoundTag();
        stand.addAdditionalSaveData(tag);
        tag.putBoolean("ShowArms", true);
        tag.putBoolean("NoBasePlate", true);
        stand.readAdditionalSaveData(tag);
        stand.moveTo(x, lookStage.getY(), z, yaw, 0);
        stand.setYBodyRot(yaw);
        stand.addTag("lineup");
        p.serverLevel().addFreshEntity(stand);
    }

    private static net.minecraft.world.entity.Mob lookMob(ServerPlayer p, net.minecraft.world.entity.EntityType<?> type, double x, double z, float yaw) {
        var e = (net.minecraft.world.entity.Mob) type.create(p.serverLevel());
        e.moveTo(x, lookStage.getY(), z, yaw, 0);
        e.setYHeadRot(yaw);
        e.setYBodyRot(yaw);
        e.setNoAi(true);
        e.addTag("lineup");
        p.serverLevel().addFreshEntity(e);
        return e;
    }

    /** The first impression: Bronze cloths, enemies, Misty, body animations of the techniques and the Cosmo glow. */
    private static void firstLookSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> server(p -> {
            p.server.overworld().setDayTime(6000);
            var o = p.blockPosition().offset(0, 60, 0);
            lookStage = o;
            for (int x = -12; x <= 12; x++) {
                for (int z = -8; z <= 10; z++) {
                    p.serverLevel().setBlock(o.offset(x, -1, z), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
                }
            }
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        }));
        String[] bronze = {"pegasus", "dragon", "cygnus", "andromeda", "phoenix"};
        float[] yaws = {0, 180};
        String[] views = {"front", "back"};
        for (int v = 0; v < 2; v++) {
            final float yaw = yaws[v];
            final String view = views[v];
            add(20, () -> {
                mc.options.hideGui = true;
                mc.options.gamma().set(1.0);
                server(p -> {
                    var o = lookStage;
                    p.teleportTo(p.serverLevel(), o.getX() + 0.5, o.getY() + 1.0, o.getZ() + 8.5, 180, 10);
                    clearLineup(p);
                    for (int i = 0; i < bronze.length; i++) {
                        lookStand(p, bronze[i], o.getX() + 0.5 + (i - 2) * 1.8, o.getZ() + 4.5, yaw);
                    }
                });
            });
            add(40, () -> shot("bronze_" + view));
        }
        // the enemies and Misty
        add(20, () -> server(p -> {
            var o = lookStage;
            clearLineup(p);
            lookMob(p, com.cosmocraft.core.ModRegistries.RENEGADE_SOLDIER.get(), o.getX() + 0.5 - 3.6, o.getZ() + 4.5, 0);
            lookMob(p, com.cosmocraft.core.ModRegistries.APPRENTICE_HUNTER.get(), o.getX() + 0.5 - 1.8, o.getZ() + 4.5, 0);
            lookMob(p, com.cosmocraft.core.ModRegistries.BLACK_KNIGHT.get(), o.getX() + 0.5, o.getZ() + 4.5, 0);
            lookMob(p, com.cosmocraft.core.ModRegistries.SILVER_SAINT_LIZARD.get(), o.getX() + 0.5 + 1.8, o.getZ() + 4.5, 0);
            lookMob(p, com.cosmocraft.core.ModRegistries.SILVER_SOLDIER.get(), o.getX() + 0.5 + 3.6, o.getZ() + 4.5, 0);
        }));
        add(40, () -> shot("enemies_front"));
        // body animations and the glow: five Saints strike at once
        String[] moves = {"pegasus_meteor", "aquarius_aurora_execution", "taurus_bull_stance", "scorpio_scarlet_needle", "sagittarius_golden_arrow"};
        add(20, () -> server(p -> {
            var o = lookStage;
            clearLineup(p);
            p.teleportTo(p.serverLevel(), o.getX() + 7.5, o.getY() + 0.5, o.getZ() + 5.5, 90, 5);
            net.minecraft.world.entity.EntityType<?>[] types = {com.cosmocraft.core.ModRegistries.ARENA_FIGHTER.get(), com.cosmocraft.core.ModRegistries.GOLD_AQUARIUS.get(),
                    com.cosmocraft.core.ModRegistries.GOLD_TAURUS.get(), com.cosmocraft.core.ModRegistries.GOLD_SCORPIO.get(), com.cosmocraft.core.ModRegistries.GOLD_SAGITTARIUS.get()};
            for (int i = 0; i < types.length; i++) {
                lookMob(p, types[i], o.getX() + 0.5 + (i - 2) * 2.2, o.getZ() + 3.5, 0);
            }
        }));
        add(30, () -> server(p -> {
            int i = 0;
            for (var e : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(20), x -> x.getTags().contains("lineup"))) {
                String id = moves[Math.min(moves.length - 1, (int) Math.round((e.getX() - lookStage.getX() - 0.5) / 2.2) + 2)];
                com.cosmocraft.network.VfxSender.of(com.cosmocraft.network.VfxType.OBJECT).entity(e).pos(e.getEyePosition()).dir(e.getLookAngle())
                        .color(0xFFD54A).duration(40).text(id).send(p.serverLevel());
                i++;
            }
        }));
        add(5, () -> shot("poses_1"));
        add(6, () -> shot("poses_2"));
        add(20, () -> server(p -> {
            for (var e : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(20), x -> x.getTags().contains("lineup"))) {
                com.cosmocraft.network.VfxSender.of(com.cosmocraft.network.VfxType.CHARGE).entity(e).color(0x7FD8FF).duration(30).scale(2f).text("pegasus").send(p.serverLevel());
            }
        }));
        add(18, () -> shot("poses_charge_ultimate"));
        add(30, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    private static net.minecraft.core.BlockPos clothsStage;

    /** Photos of every Gold cloth on stands, helmet included: front, side and back. */
    private static void clothsSteps() {
        Minecraft mc = Minecraft.getInstance();
        String[] ids = {"aries", "taurus", "gemini", "cancer", "leo", "virgo", "libra", "scorpio", "sagittarius"};
        add(5, () -> server(p -> {
            p.server.overworld().setDayTime(6000);
            var o = p.blockPosition().offset(0, 60, 0);
            for (int x = -12; x <= 12; x++) {
                for (int z = -8; z <= 10; z++) {
                    p.serverLevel().setBlock(o.offset(x, -1, z), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
                }
            }
            clothsStage = o;
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), o.getX() + 0.5, o.getY() + 1.2, o.getZ() + 8.5, 180, 12);
        }));
        String[] views = {"front", "side", "back"};
        float[] yaws = {0, 90, 180};
        for (int g = 0; g < 2; g++) {
        final int from = g == 0 ? 0 : 5, to = g == 0 ? 5 : 9, group = g + 1;
        for (int v = 0; v < 3; v++) {
            final float yaw = yaws[v];
            final String view = views[v];
            add(20, () -> {
                mc.options.hideGui = true;
                mc.options.gamma().set(1.0);
                server(p -> {
                    var o = clothsStage;
                    p.teleportTo(p.serverLevel(), o.getX() + 0.5, o.getY() + 1.2, o.getZ() + 8.5, 180, 12);
                    clearLineup(p);
                    for (int i = from; i < to; i++) {
                        var stand = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(p.serverLevel());
                        var items = new net.minecraft.world.item.Item[] {com.cosmocraft.core.ModRegistries.CLOTH_HELMET.get(), com.cosmocraft.core.ModRegistries.CLOTH_CHESTPLATE.get(),
                                com.cosmocraft.core.ModRegistries.CLOTH_LEGGINGS.get(), com.cosmocraft.core.ModRegistries.CLOTH_BOOTS.get()};
                        var slots = new net.minecraft.world.entity.EquipmentSlot[] {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                                net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
                        for (int k = 0; k < 4; k++) {
                            var stack = new net.minecraft.world.item.ItemStack(items[k]);
                            stack.set(com.cosmocraft.core.ModRegistries.ARMOR_ID.get(), ids[i]);
                            stand.setItemSlot(slots[k], stack);
                        }
                        var tag = new net.minecraft.nbt.CompoundTag();
                        stand.addAdditionalSaveData(tag);
                        tag.putBoolean("ShowArms", true);
                        tag.putBoolean("NoBasePlate", true);
                        stand.readAdditionalSaveData(tag);
                        stand.moveTo(o.getX() + 0.5 + (i - from - (to - from - 1) / 2.0) * 1.8, o.getY(), o.getZ() + 4.5, yaw, 0);
                        stand.setYBodyRot(yaw);
                        stand.addTag("lineup");
                        p.serverLevel().addFreshEntity(stand);
                    }
                });
            });
            add(40, () -> shot("cloths" + group + "_" + view));
        }
        }
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** Dying with the cloth on: after respawning the cloth must be back on the body. AUTOTEST_ONLY=respawn */
    private static void respawnSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> {
            if (mc.player != null && mc.player.isDeadOrDying()) {
                mc.player.respawn();
            }
        });
        add(40, () -> server(p -> {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var data = com.cosmocraft.player.PlayerProgress.data(p);
            if (!data.armorEquipped()) {
                com.cosmocraft.armor.ArmorManager.equip(p);
            }
        }));
        for (int round = 0; round < 2; round++) {
            final int n = round;
            add(20, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] before death {}: equipped {} chest {}", n,
                    com.cosmocraft.player.PlayerProgress.data(p).armorEquipped(), p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST))));
            add(5, () -> server(p -> p.hurt(p.damageSources().generic(), 100000)));
            add(30, () -> {
                if (mc.player.isDeadOrDying()) {
                    mc.player.respawn();
                }
            });
            add(20, () -> mc.setScreen(null));
            add(60, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] after respawn {}: equipped {} chest {} alive {}", n,
                    com.cosmocraft.player.PlayerProgress.data(p).armorEquipped(), p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST), p.isAlive())));
            add(5, () -> shot("respawn_" + n));
        }
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /**
     * The look of the metal and the burning Cosmo up close: Pegasus and Leo on stands, at rest (two moments of the
     * shine), with the Cosmo flaring (half and full) and the same at night. AUTOTEST_ONLY=shine
     */
    private static void shineSteps() {
        Minecraft mc = Minecraft.getInstance();
        // AUTOTEST_ARMOR=a,b,c,d photographs those cloths side by side (default Pegasus and Leo)
        String prop = System.getProperty("cosmocraft.autotest.armor", "pegasus");
        String[] ids = prop.contains(",") ? prop.split(",") : new String[] {"pegasus", "leo"};
        double back = ids.length > 2 ? 2.6 : 0;
        java.util.List<Integer> stands = new java.util.ArrayList<>();
        add(5, () -> server(p -> {
            p.server.overworld().setDayTime(6000);
            var o = p.blockPosition().offset(0, 60, 0);
            for (int x = -6; x <= 6; x++) {
                for (int z = -4; z <= 8; z++) {
                    p.serverLevel().setBlock(o.offset(x, -1, z), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
                }
            }
            clothsStage = o;
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), o.getX() + 0.5, o.getY() + 0.2, o.getZ() + 7.0, 180, 6);
            mc.execute(() -> {
                mc.options.hideGui = true;
                mc.options.gamma().set(1.0);
            });
            clearLineup(p);
            for (int i = 0; i < ids.length; i++) {
                var stand = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(p.serverLevel());
                var items = new net.minecraft.world.item.Item[] {com.cosmocraft.core.ModRegistries.CLOTH_HELMET.get(), com.cosmocraft.core.ModRegistries.CLOTH_CHESTPLATE.get(),
                        com.cosmocraft.core.ModRegistries.CLOTH_LEGGINGS.get(), com.cosmocraft.core.ModRegistries.CLOTH_BOOTS.get()};
                var slots = new net.minecraft.world.entity.EquipmentSlot[] {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                        net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
                for (int k = 0; k < 4; k++) {
                    var stack = new net.minecraft.world.item.ItemStack(items[k]);
                    stack.set(com.cosmocraft.core.ModRegistries.ARMOR_ID.get(), ids[i]);
                    stand.setItemSlot(slots[k], stack);
                }
                var tag = new net.minecraft.nbt.CompoundTag();
                stand.addAdditionalSaveData(tag);
                tag.putBoolean("ShowArms", true);
                tag.putBoolean("NoBasePlate", true);
                stand.readAdditionalSaveData(tag);
                stand.moveTo(o.getX() + 0.5 + (i - (ids.length - 1) / 2.0) * 1.5, o.getY(), o.getZ() + 4.5, 0, 0);
                stand.setYBodyRot(0);
                stand.setYHeadRot(0);
                stand.addTag("lineup");
                p.serverLevel().addFreshEntity(stand);
            }
        }));
        add(30, () -> {
            mc.options.hideGui = true;
            mc.options.gamma().set(1.0);
            stands.clear();
            for (var e : mc.level.entitiesForRendering()) {
                if (e instanceof net.minecraft.world.entity.decoration.ArmorStand stand) {
                    String id = stand.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).get(com.cosmocraft.core.ModRegistries.ARMOR_ID.get());
                    stands.add(e.getId());
                    var cloth = id == null ? null : com.cosmocraft.armor.CosmoArmors.get(id);
                    stands.add(cloth != null ? cloth.color() : 0x4FA8FF);
                }
            }
            server(p -> {
                var o = clothsStage;
                p.teleportTo(p.serverLevel(), o.getX() + 0.5, o.getY() - 0.1 + back * 0.3, o.getZ() + 6.9 + back, 180, 4 + (float) back * 2);
            });
        });
        add(10, () -> shot("shine_rest_a"));
        add(9, () -> shot("shine_rest_b"));
        add(17, () -> shot("shine_rest_c"));
        for (int night = 0; night < 2; night++) {
            final String when = night == 0 ? "day" : "night";
            if (night == 1) {
                add(5, () -> server(p -> p.server.overworld().setDayTime(18000)));
                add(30, () -> shot("shine_night_rest"));
            }
            add(2, () -> {
                for (int i = 0; i + 1 < stands.size(); i += 2) {
                    com.cosmocraft.client.render.CosmoGlow.flare(stands.get(i), stands.get(i + 1), 0.6f, 40);
                }
            });
            add(12, () -> shot("shine_" + when + "_half"));
            add(2, () -> {
                for (int i = 0; i + 1 < stands.size(); i += 2) {
                    com.cosmocraft.client.render.CosmoGlow.flare(stands.get(i), stands.get(i + 1), 1.0f, 60);
                }
            });
            add(12, () -> shot("shine_" + when + "_full_a"));
            add(5, () -> shot("shine_" + when + "_full_b"));
            add(50, () -> {});
        }
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** Photos of the Saint models: five Gold Saints from the front, the side and the back, on a flat stage in the sky. */
    private static void modelsSteps() {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.world.entity.EntityType<?>[] types = {com.cosmocraft.core.ModRegistries.GOLD_ARIES.get(), com.cosmocraft.core.ModRegistries.GOLD_TAURUS.get(),
                com.cosmocraft.core.ModRegistries.GOLD_TAURUS.get()};
        add(5, () -> server(p -> {
            p.server.overworld().setDayTime(6000);
            var o = p.blockPosition().offset(0, 60, 0);
            for (int x = -10; x <= 10; x++) {
                for (int z = -8; z <= 8; z++) {
                    p.serverLevel().setBlock(o.offset(x, -1, z), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
                }
            }
            p.teleportTo(p.serverLevel(), o.getX() + 0.5, o.getY(), o.getZ() + 6.5, 180, 10);
        }));
        String[] views = {"front", "side", "back"};
        float[] yaws = {0, 90, 180};
        for (int v = 0; v < 3; v++) {
            final float yaw = yaws[v];
            final String view = views[v];
            add(20, () -> {
                mc.options.hideGui = true;
                mc.options.gamma().set(1.0);
                server(p -> {
                    clearLineup(p);
                    for (int i = 0; i < types.length; i++) {
                        double x = p.getX() + (i - 1) * 1.9;
                        if (i == 1) {
                            // the whole Aries cloth (helmet included) on a stand, as a player would wear it
                            var stand = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(p.serverLevel());
                            var items = new net.minecraft.world.item.Item[] {com.cosmocraft.core.ModRegistries.CLOTH_HELMET.get(), com.cosmocraft.core.ModRegistries.CLOTH_CHESTPLATE.get(),
                                    com.cosmocraft.core.ModRegistries.CLOTH_LEGGINGS.get(), com.cosmocraft.core.ModRegistries.CLOTH_BOOTS.get()};
                            var slots = new net.minecraft.world.entity.EquipmentSlot[] {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                                    net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
                            for (int k = 0; k < 4; k++) {
                                var stack = new net.minecraft.world.item.ItemStack(items[k]);
                                stack.set(com.cosmocraft.core.ModRegistries.ARMOR_ID.get(), "aries");
                                stand.setItemSlot(slots[k], stack);
                            }
                            var tag = new net.minecraft.nbt.CompoundTag();
                            stand.addAdditionalSaveData(tag);
                            tag.putBoolean("ShowArms", true);
                            tag.putBoolean("NoBasePlate", true);
                            stand.readAdditionalSaveData(tag);
                            stand.moveTo(x, p.getY(), p.getZ() - 3.4, yaw, 0);
                            stand.setYBodyRot(yaw);
                            stand.addTag("lineup");
                            p.serverLevel().addFreshEntity(stand);
                            continue;
                        }
                        var e = (com.cosmocraft.entity.GoldSaintBoss) types[i].create(p.serverLevel());
                        e.moveTo(x, p.getY(), p.getZ() - 3.4, yaw, 0);
                        e.setYHeadRot(yaw);
                        e.setYBodyRot(yaw);
                        e.setNoAi(true);
                        e.addTag("lineup");
                        p.serverLevel().addFreshEntity(e);
                    }
                });
            });
            add(40, () -> shot("models_" + view));
        }
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }



    private static void masterLog(ServerPlayer p, String when) {
        if (housesBoss(p) instanceof com.cosmocraft.entity.GoldSaints.GrandMaster m) {
            Cosmocraft.LOGGER.info("[AutoTest] master {}: phase={} skin={} health={}/{}", when, m.phase, m.skin(), m.getHealth(), m.getMaxHealth());
        } else {
            Cosmocraft.LOGGER.info("[AutoTest] master {}: none", when);
        }
    }

    /** The Hall of the Grand Master (4.11f): masked Pope, Saga revealed, the shield of Athena, the end of Act 3. */
    private static void houses5Steps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(10, () -> server(p -> {
            PlayerProgress.setLevel(p, 50, false);
            PlayerProgress.data(p).setHousesProgress(12);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            p.setHealth(1000);
            var party = java.util.List.of(p);
            com.cosmocraft.world.dungeon.HousesManager.start(party, p.server.getLevel(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION),
                    com.cosmocraft.world.dungeon.DungeonDifficulty.NORMAL, com.cosmocraft.world.dungeon.HousesManager.resumeHouse(party));
        }));
        add(40, () -> server(p -> {
            housesLog(p, "start");
            p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), 180, -5);
        }));
        add(30, () -> shot("hall_roses"));
        add(5, () -> server(p -> housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[12].offset(0, 0, 8), 180, 5)));
        add(60, () -> {
            server(p -> masterLog(p, "arrival"));
            shot("hall_pope");
        });
        add(5, () -> server(p -> housesBossTo(p, 0.55f)));
        add(40, () -> {
            server(p -> masterLog(p, "unmasked"));
            shot("hall_saga");
        });
        add(200, () -> server(p -> {
            masterLog(p, "after fighting");
            Cosmocraft.LOGGER.info("[AutoTest] player health {}", p.getHealth());
            p.setHealth(p.getMaxHealth());
        }));
        add(5, () -> server(p -> housesBossTo(p, 0.05f)));
        add(30, () -> {
            server(p -> {
                masterLog(p, "shielded");
                housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[12].offset(2, 0, -3), 160, 0);
            });
        });
        add(30, () -> shot("hall_athena_shield"));
        add(5, () -> server(p -> {
            for (int hit = 0; hit < 3; hit++) {
                for (var c : p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.RuinsPiece.class, p.getBoundingBox().inflate(30))) {
                    c.invulnerableTime = 0;
                    c.hurt(p.damageSources().playerAttack(p), 5);
                }
            }
        }));
        add(20, () -> {
            server(p -> {
                masterLog(p, "purified");
                housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[12].offset(0, 0, 3), 180, 5);
            });
        });
        add(20, () -> shot("hall_purified"));
        add(5, () -> server(p -> {
            housesBossTo(p, 0f);
            act1KillAll(p, net.minecraft.world.entity.monster.Monster.class);
        }));
        add(40, () -> {
            server(p -> Cosmocraft.LOGGER.info("[AutoTest] end: {} progress={}", com.cosmocraft.world.dungeon.HousesManager.debug(p), PlayerProgress.data(p).housesProgress()));
            shot("hall_end");
        });
        add(80, () -> shot("hall_act3"));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** Houses 10 to 12 (4.11e): Shura and Excalibur, Camus and the frozen floor, Aphrodite and the rose garden. */
    private static void houses4Steps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(10, () -> server(p -> {
            PlayerProgress.setLevel(p, 50, false);
            PlayerProgress.data(p).setHousesProgress(9);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            p.setHealth(1000);
            var party = java.util.List.of(p);
            com.cosmocraft.world.dungeon.HousesManager.start(party, p.server.getLevel(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION),
                    com.cosmocraft.world.dungeon.DungeonDifficulty.NORMAL, com.cosmocraft.world.dungeon.HousesManager.resumeHouse(party));
        }));
        add(40, () -> server(p -> housesLog(p, "start")));
        // the looks of Shura, Camus and Aphrodite on a photo stage
        add(5, () -> server(p -> {
            var o = com.cosmocraft.world.dungeon.HousesManager.debugOrigin(p).offset(0, 120, 300);
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 6; z++) {
                    p.serverLevel().setBlock(o.offset(x, -1, z), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
                }
            }
            p.teleportTo(p.serverLevel(), o.getX() + 0.5, o.getY(), o.getZ() + 4.5, 180, 8);
        }));
        add(10, () -> {
            mc.options.hideGui = true;
            mc.options.gamma().set(1.0);
            server(p -> {
                int i = 0;
                for (var type : new net.minecraft.world.entity.EntityType<?>[] {com.cosmocraft.core.ModRegistries.GOLD_CAPRICORN.get(),
                        com.cosmocraft.core.ModRegistries.GOLD_AQUARIUS.get(), com.cosmocraft.core.ModRegistries.GOLD_PISCES.get()}) {
                    var e = (com.cosmocraft.entity.GoldSaintBoss) type.create(p.serverLevel());
                    e.moveTo(p.getX() + (i++ - 1) * 1.6, p.getY(), p.getZ() - 2.8, 0, 0);
                    e.setYHeadRot(0);
                    e.setYBodyRot(0);
                    e.setNoAi(true);
                    e.addTag("lineup");
                    p.serverLevel().addFreshEntity(e);
                }
            });
        });
        add(30, () -> shot("saints_close_4"));
        add(5, () -> {
            server(ClientAutoTest::clearLineup);
            mc.options.hideGui = false;
        });
        // ---- Capricorn
        add(5, () -> server(p -> housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[9].offset(0, 0, 8), 180, 10)));
        add(50, () -> {
            server(p -> housesLog(p, "capricorn"));
            shot("houses_capricorn");
        });
        add(160, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] capricorn health {}", p.getHealth())));
        add(5, () -> server(p -> act1KillAll(p, net.minecraft.world.entity.monster.Monster.class)));
        add(40, () -> server(p -> housesLog(p, "after capricorn")));
        // ---- Aquarius: stand still on the frozen floor
        add(5, () -> server(p -> {
            p.setHealth(p.getMaxHealth());
            housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[10].offset(0, 0, 8), 180, 10);
        }));
        add(50, () -> server(p -> housesLog(p, "aquarius")));
        add(90, () -> {
            server(p -> Cosmocraft.LOGGER.info("[AutoTest] aquarius frozen ticks {} health {}", p.getTicksFrozen(), p.getHealth()));
            shot("houses_aquarius");
        });
        add(5, () -> server(p -> act1KillAll(p, net.minecraft.world.entity.monster.Monster.class)));
        add(40, () -> server(p -> housesLog(p, "after aquarius")));
        // ---- Pisces: the rose bushes
        add(5, () -> server(p -> {
            p.setHealth(p.getMaxHealth());
            housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[11].offset(0, 0, 8), 180, 15);
        }));
        add(50, () -> {
            server(p -> {
                housesLog(p, "pisces");
                Cosmocraft.LOGGER.info("[AutoTest] pisces bushes {}", p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.RuinsPiece.class, p.getBoundingBox().inflate(30)).size());
            });
            shot("houses_pisces");
        });
        add(5, () -> server(p -> housesBossTo(p, 0.5f)));
        add(5, () -> server(p -> {
            for (int hit = 0; hit < 3; hit++) {
                for (var c : p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.RuinsPiece.class, p.getBoundingBox().inflate(30))) {
                    c.invulnerableTime = 0;
                    c.hurt(p.damageSources().playerAttack(p), 5);
                }
            }
        }));
        add(20, () -> server(p -> {
            if (housesBoss(p) instanceof com.cosmocraft.entity.GoldSaints.Aphrodite a) {
                Cosmocraft.LOGGER.info("[AutoTest] aphrodite gardenUp={}", a.gardenUp);
            }
        }));
        add(5, () -> server(p -> act1KillAll(p, net.minecraft.world.entity.monster.Monster.class)));
        add(60, () -> {
            server(p -> Cosmocraft.LOGGER.info("[AutoTest] end: {} progress={}", com.cosmocraft.world.dungeon.HousesManager.debug(p), PlayerProgress.data(p).housesProgress()));
            shot("houses4_end");
        });
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** Houses 7 to 9 (4.11d): Libra and the Ice Coffin, Milo and the Scarlet Needle, the traps of Sagittarius and Aiolos. */
    private static void houses3Steps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(10, () -> server(p -> {
            PlayerProgress.setLevel(p, 46, false);
            PlayerProgress.data(p).setHousesProgress(6);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(900);
            p.setHealth(900);
            var party = java.util.List.of(p);
            com.cosmocraft.world.dungeon.HousesManager.start(party, p.server.getLevel(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION),
                    com.cosmocraft.world.dungeon.DungeonDifficulty.NORMAL, com.cosmocraft.world.dungeon.HousesManager.resumeHouse(party));
        }));
        add(40, () -> server(p -> housesLog(p, "start")));
        // the looks of Milo and Aiolos on a photo stage
        add(5, () -> server(p -> {
            var o = com.cosmocraft.world.dungeon.HousesManager.debugOrigin(p).offset(0, 120, 300);
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 6; z++) {
                    p.serverLevel().setBlock(o.offset(x, -1, z), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
                }
            }
            p.teleportTo(p.serverLevel(), o.getX() + 0.5, o.getY(), o.getZ() + 4.5, 180, 8);
        }));
        add(10, () -> {
            mc.options.hideGui = true;
            mc.options.gamma().set(1.0);
            server(p -> {
                int i = 0;
                for (var type : new net.minecraft.world.entity.EntityType<?>[] {com.cosmocraft.core.ModRegistries.GOLD_SCORPIO.get(), com.cosmocraft.core.ModRegistries.GOLD_SAGITTARIUS.get()}) {
                    var e = (com.cosmocraft.entity.GoldSaintBoss) type.create(p.serverLevel());
                    e.moveTo(p.getX() + (i++ == 0 ? -0.9 : 0.9), p.getY(), p.getZ() - 2.6, 0, 0);
                    e.setYHeadRot(0);
                    e.setYBodyRot(0);
                    e.setNoAi(true);
                    e.addTag("lineup");
                    p.serverLevel().addFreshEntity(e);
                }
            });
        });
        add(30, () -> shot("saints_close_3"));
        add(5, () -> {
            server(ClientAutoTest::clearLineup);
            mc.options.hideGui = false;
        });
        // ---- Libra: melt the Ice Coffin with the Cosmo Aura
        add(5, () -> server(p -> housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[6].offset(0, 0, 4), 180, 15)));
        add(30, () -> server(p -> {
            housesLog(p, "libra");
            com.cosmocraft.cosmo.CosmoModes.setAura(p, true);
        }));
        for (int k = 0; k < 8; k++) {
            add(55, () -> server(p -> {
                var data = PlayerProgress.data(p);
                data.setCosmo(PlayerProgress.maxCosmo(data));
                com.cosmocraft.cosmo.CosmoModes.setAura(p, true);
                housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[6].offset(0, 0, 4), 180, 15);
            }));
            if (k == 2) {
                add(5, () -> shot("houses_libra_melting"));
            }
        }
        add(20, () -> {
            server(p -> housesLog(p, "after libra"));
            shot("houses_libra_melted");
        });
        add(5, () -> server(p -> act1KillAll(p, net.minecraft.world.entity.monster.Monster.class)));
        // ---- Scorpio: the needles and the Cosmo Burst
        add(5, () -> server(p -> {
            com.cosmocraft.cosmo.CosmoModes.setAura(p, false);
            housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[7].offset(0, 0, 8), 180, 5);
        }));
        add(60, () -> {
            server(p -> housesLog(p, "scorpio"));
            shot("houses_scorpio");
        });
        add(400, () -> {
            server(p -> Cosmocraft.LOGGER.info("[AutoTest] scorpio marks={} health={}", com.cosmocraft.entity.GoldSaints.Milo.marks(p), p.getHealth()));
            shot("houses_scorpio_marks");
        });
        add(5, () -> server(p -> {
            var data = PlayerProgress.data(p);
            data.setCosmo(PlayerProgress.maxCosmo(data));
            com.cosmocraft.cosmo.CosmoModes.burst(p);
            Cosmocraft.LOGGER.info("[AutoTest] after burst marks={}", com.cosmocraft.entity.GoldSaints.Milo.marks(p));
        }));
        add(5, () -> server(p -> act1KillAll(p, net.minecraft.world.entity.monster.Monster.class)));
        add(40, () -> server(p -> housesLog(p, "after scorpio")));
        // ---- Sagittarius: the corridor of arrows and Aiolos
        add(5, () -> server(p -> housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[8].offset(0, 0, 10), 180, 10)));
        add(40, () -> {
            server(p -> housesLog(p, "sagittarius"));
            shot("houses_sagittarius");
        });
        add(5, () -> server(p -> {
            p.setHealth(p.getMaxHealth());
            housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[8].offset(0, 0, 0), 180, 10);
        }));
        add(80, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] arrows: health {} / {}", p.getHealth(), p.getMaxHealth())));
        add(5, () -> server(p -> housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[8].offset(0, 0, -9), 180, 0)));
        add(20, () -> server(p -> {
            housesLog(p, "after sagittarius");
            housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[8].offset(0, 0, -4), 180, 5);
        }));
        add(30, () -> shot("houses_aiolos"));
        add(80, () -> {
            server(p -> Cosmocraft.LOGGER.info("[AutoTest] end: {} progress={}", com.cosmocraft.world.dungeon.HousesManager.debug(p), PlayerProgress.data(p).housesProgress()));
            shot("houses3_end");
        });
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** Houses 4 to 6 (4.11c): the looks of the Gold Saints, Cancer and the hill of Yomotsu, Leo and the Demon Fist, Virgo and the senses. */
    private static void houses2Steps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(10, () -> server(p -> {
            PlayerProgress.setLevel(p, 42, false);
            PlayerProgress.data(p).setHousesProgress(3);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(800);
            p.setHealth(800);
            var party = java.util.List.of(p);
            com.cosmocraft.world.dungeon.HousesManager.start(party, p.server.getLevel(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION),
                    com.cosmocraft.world.dungeon.DungeonDifficulty.NORMAL, com.cosmocraft.world.dungeon.HousesManager.resumeHouse(party));
        }));
        add(40, () -> server(p -> {
            housesLog(p, "start");
            p.setYRot(180);
            p.setXRot(-25);
        }));
        add(30, () -> shot("houses2_sky_clock"));
        // the looks: full lineup, then close ups
        add(5, () -> server(p -> {
            // a flat photo stage far from the climb
            var o = com.cosmocraft.world.dungeon.HousesManager.debugOrigin(p).offset(0, 120, 300);
            for (int x = -9; x <= 9; x++) {
                for (int z = -9; z <= 6; z++) {
                    p.serverLevel().setBlock(o.offset(x, -1, z), net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
                }
            }
            p.teleportTo(p.serverLevel(), o.getX() + 0.5, o.getY(), o.getZ() + 4.5, 180, 8);
        }));
        add(10, () -> {
            mc.options.hideGui = true;
            mc.options.gamma().set(1.0);
            mc.gui.getChat().clearMessages(false);
            server(p -> saintsLineup(p, 6, 0, 7));
        });
        add(30, () -> shot("saints_lineup"));
        add(5, () -> server(p -> {
            clearLineup(p);
            saintsLineup(p, 2.6, 0, 4);
        }));
        add(30, () -> shot("saints_close_1"));
        add(5, () -> server(p -> {
            clearLineup(p);
            saintsLineup(p, 2.6, 4, 3);
        }));
        add(30, () -> shot("saints_close_2"));
        add(5, () -> {
            server(ClientAutoTest::clearLineup);
            mc.options.hideGui = false;
        });
        // ---- Cancer
        add(5, () -> server(p -> housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[3].offset(0, 0, 8), 180, 5)));
        add(50, () -> {
            server(p -> housesLog(p, "cancer"));
            shot("houses_cancer");
        });
        // stand still until the Underworld Waves take the soul
        add(320, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] after waves: x={} y={} (yomotsu x>{})", p.getX() - com.cosmocraft.world.dungeon.HousesManager.debugOrigin(p).getX(), p.getY(), 20)));
        add(5, () -> server(p -> p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), 90, 10)));
        add(30, () -> shot("houses_yomotsu"));
        add(5, () -> server(p -> p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), 0, 10)));
        add(30, () -> shot("houses_yomotsu_back"));
        add(5, () -> server(p -> housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[3].offset(0, 0, 4), 180, 5)));
        add(10, () -> server(p -> act1KillAll(p, net.minecraft.world.entity.monster.Monster.class)));
        add(40, () -> server(p -> housesLog(p, "after cancer")));
        // ---- Leo
        add(5, () -> server(p -> housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[4].offset(0, 0, 8), 180, 5)));
        add(50, () -> {
            server(p -> housesLog(p, "leo"));
            shot("houses_leo");
        });
        add(60, () -> shot("houses_leo_plasma"));
        add(5, () -> server(p -> housesBossTo(p, 0.4f)));
        add(30, () -> {
            server(p -> housesLog(p, "leo controlled"));
            shot("houses_leo_controlled");
        });
        add(5, () -> server(p -> {
            for (int hit = 0; hit < 3; hit++) {
                for (var c : p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.RuinsPiece.class, p.getBoundingBox().inflate(30))) {
                    c.invulnerableTime = 0;
                    c.hurt(p.damageSources().playerAttack(p), 5);
                }
            }
        }));
        add(20, () -> server(p -> {
            housesLog(p, "leo crystals broken");
            if (housesBoss(p) instanceof com.cosmocraft.entity.GoldSaints.Aiolia a) {
                Cosmocraft.LOGGER.info("[AutoTest] aiolia control={}", a.control);
            }
        }));
        add(5, () -> server(p -> act1KillAll(p, net.minecraft.world.entity.monster.Monster.class)));
        add(40, () -> server(p -> housesLog(p, "after leo")));
        // ---- Virgo
        add(5, () -> server(p -> housesGo(p, com.cosmocraft.world.dungeon.HousesBuilder.HOUSES[5].offset(0, 0, 8), 180, 5)));
        add(50, () -> {
            server(p -> housesLog(p, "virgo"));
            shot("houses_virgo");
        });
        add(5, () -> server(p -> housesBossTo(p, 0.7f)));
        add(40, () -> shot("houses_virgo_hearing"));
        add(5, () -> server(p -> housesBossTo(p, 0.45f)));
        add(40, () -> shot("houses_virgo_sight"));
        add(5, () -> server(p -> housesBossTo(p, 0.05f)));
        add(30, () -> shot("houses_virgo_touch"));
        add(60, () -> server(p -> act1KillAll(p, net.minecraft.world.entity.monster.Monster.class)));
        add(60, () -> {
            server(p -> Cosmocraft.LOGGER.info("[AutoTest] end: {} progress={}", com.cosmocraft.world.dungeon.HousesManager.debug(p), PlayerProgress.data(p).housesProgress()));
            shot("houses2_end");
        });
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** 12 Houses, continuing the climb: a player who already won Aries starts at Taurus. */
    private static void resumeSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(10, () -> server(p -> {
            PlayerProgress.setLevel(p, 32, false);
            PlayerProgress.data(p).setHousesProgress(1);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(600);
            p.setHealth(600);
        }));
        add(5, () -> mc.setScreen(new com.cosmocraft.client.screen.AltarScreen(new Payloads.OpenAltar(0, true, "twelve_houses@1\nDev", 30, 38, 46))));
        add(15, () -> shot("altar_resume"));
        add(5, () -> mc.setScreen(null));
        add(10, () -> server(p -> {
            var party = java.util.List.of(p);
            com.cosmocraft.world.dungeon.HousesManager.start(party, p.server.getLevel(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION),
                    com.cosmocraft.world.dungeon.DungeonDifficulty.NORMAL, com.cosmocraft.world.dungeon.HousesManager.resumeHouse(party));
        }));
        add(60, () -> {
            server(p -> housesLog(p, "resume start"));
            server(p -> p.setYRot(180));
            shot("resume_start");
        });
        add(5, () -> server(p -> housesGo(p, new net.minecraft.core.BlockPos(0, 21, -66), 180, 5)));
        add(60, () -> {
            server(p -> housesLog(p, "resume taurus"));
            shot("resume_taurus");
        });
        add(5, () -> server(p -> act1KillAll(p, net.minecraft.world.entity.monster.Monster.class)));
        add(30, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] resume after taurus: {} progress={}", com.cosmocraft.world.dungeon.HousesManager.debug(p), PlayerProgress.data(p).housesProgress())));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** The 12 Houses (4.11): stairway, Fire Clock, Mu, Aldebaran, labyrinth, the two Sagas, Seventh Sense. */
    private static void housesSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(10, () -> server(p -> {
            PlayerProgress.setLevel(p, 32, false);
            PlayerProgress.data(p).setSeventhSense(false);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(600);
            p.setHealth(600);
            com.cosmocraft.world.dungeon.HousesManager.start(java.util.List.of(p), p.server.getLevel(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION),
                    com.cosmocraft.world.dungeon.DungeonDifficulty.NORMAL);
        }));
        add(5, () -> server(p -> housesGo(p, new net.minecraft.core.BlockPos(0, 2, 8), 180, -12)));
        add(80, () -> shot("houses_stairway"));
        add(5, () -> server(p -> housesGo(p, new net.minecraft.core.BlockPos(0, 11, -22), 180, 5)));
        add(60, () -> {
            server(p -> housesLog(p, "aries"));
            shot("houses_aries");
        });
        add(60, () -> shot("houses_aries_fight"));
        add(5, () -> server(p -> housesGo(p, new net.minecraft.core.BlockPos(-4, 11, -18), 135, 15)));
        add(40, () -> shot("houses_exit_altar"));
        add(5, () -> server(p -> act1KillAll(p, net.minecraft.world.entity.monster.Monster.class)));
        add(30, () -> server(p -> housesLog(p, "after aries")));
        add(5, () -> server(com.cosmocraft.cosmo.SeventhSense::activate));
        add(8, () -> shot("seventh_sense"));
        add(5, () -> server(p -> com.cosmocraft.world.dungeon.HousesManager.debugAge(p, 20L * 60 * 6)));
        add(40, () -> server(p -> housesGo(p, new net.minecraft.core.BlockPos(0, 21, -66), 180, 5)));
        add(60, () -> {
            server(p -> housesLog(p, "taurus"));
            shot("houses_taurus");
        });
        add(5, () -> server(p -> act1KillAll(p, net.minecraft.world.entity.monster.Monster.class)));
        add(30, () -> server(p -> {
            housesLog(p, "after taurus");
            housesGo(p, new net.minecraft.core.BlockPos(0, 32, -100), 180, 10);
        }));
        add(40, () -> shot("houses_labyrinth"));
        add(5, () -> server(p -> housesGo(p, new net.minecraft.core.BlockPos(0, 31, -125), 180, 5)));
        add(60, () -> {
            server(p -> housesLog(p, "gemini"));
            shot("houses_gemini");
        });
        add(5, () -> server(p -> {
            var sagas = p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.GoldSaints.Saga.class, p.getBoundingBox().inflate(40));
            if (!sagas.isEmpty()) {
                sagas.get(0).hurt(p.damageSources().playerAttack(p), 100000);
            }
        }));
        add(360, () -> server(p -> housesLog(p, "after waiting the twin")));
        add(5, () -> server(p -> act1KillAll(p, net.minecraft.world.entity.monster.Monster.class)));
        add(40, () -> server(p -> {
            housesLog(p, "end");
            housesGo(p, new net.minecraft.core.BlockPos(0, 32, -149), 180, -15);
        }));
        add(60, () -> shot("houses_end_clock"));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** Act 2 (4.8b): Island, outpost, duel with Misty, then the Ruins. */
    private static void act2Steps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(10, () -> server(p -> {
            PlayerProgress.setLevel(p, 22, false);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
            p.setHealth(400);
            var q = PlayerProgress.data(p).quests;
            for (var quest : com.cosmocraft.quest.Quests.all()) {
                if (quest.act() <= 1 && !q.isDone(quest.id())) {
                    q.start(quest.id());
                    q.finish(quest.id());
                }
            }
            for (String id : java.util.List.of("act2_island", "act2_hunters", "act2_duel", "act2_ruins")) {
                q.restartForTest(id);
                q.finish(id);
                q.restartForTest(id);
            }
            com.cosmocraft.quest.QuestManager.start(p, com.cosmocraft.quest.Quests.ACT2_ISLAND);
            Cosmocraft.LOGGER.info("[AutoTest] act2 start: {}", act1State(p));
        }));
        add(40, () -> server(p -> {
            com.cosmocraft.quest.QuestManager.onDungeonClear(p, "death_queen_island");
            Cosmocraft.LOGGER.info("[AutoTest] act2 after island: {}", act1State(p));
            look(p, "silver_outpost", 0, 1, 14, 180, 15);
        }));
        add(80, () -> shot("act2_outpost"));
        for (int wave = 0; wave < 3; wave++) {
            add(5, () -> server(p -> act1KillAll(p, com.cosmocraft.entity.SilverSoldier.class)));
            add(230, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] act2 hunters progress: {} stage {}", PlayerProgress.data(p).quests.progress("act2_hunters"), PlayerProgress.data(p).quests.stage("act2_hunters"))));
        }
        add(5, () -> server(p -> {
            Cosmocraft.LOGGER.info("[AutoTest] act2 after hunters: {}", act1State(p));
            look(p, "duel_cliff", 0, 1, 12, 180, 10);
        }));
        add(80, () -> shot("act2_duel"));
        add(5, () -> server(p -> p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.SilverSaintBoss.class, p.getBoundingBox().inflate(60))
                .forEach(m -> m.setHealth(m.getMaxHealth() * 0.1f))));
        add(30, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] act2 after duel: {}", act1State(p))));
        add(5, () -> server(p -> {
            com.cosmocraft.quest.QuestManager.onDungeonClear(p, "silver_ruins");
            Cosmocraft.LOGGER.info("[AutoTest] act2 end: {}", act1State(p));
        }));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** Silver Ruins (4.8): puzzle, bridge, ambush, boss with barrier and crystals, treasure. */
    private static void ruinsSteps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(10, () -> server(p -> {
            PlayerProgress.setLevel(p, 30, false);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
            p.setHealth(400);
            com.cosmocraft.world.dungeon.RuinsManager.start(java.util.List.of(p), p.server.getLevel(com.cosmocraft.world.dungeon.DungeonManager.DIMENSION),
                    com.cosmocraft.world.dungeon.DungeonDifficulty.NORMAL);
        }));
        add(80, () -> shot("ruins_entrance"));
        add(5, () -> server(p -> ruinsGo(p, new net.minecraft.core.BlockPos(0, 1, 16), 180, 25)));
        add(60, () -> shot("ruins_hall"));
        add(5, () -> server(p -> {
            var pillars = com.cosmocraft.world.dungeon.RuinsManager.debugPillars(p);
            // a wrong one first, then the right order
            if (p.serverLevel().getEntity(pillars.get(2)) instanceof com.cosmocraft.entity.RuinsPiece wrong) {
                com.cosmocraft.world.dungeon.RuinsManager.onPillar(p, wrong);
            }
            ruinsLog(p, "after wrong pillar");
            for (int i = 0; i < 3; i++) {
                if (p.serverLevel().getEntity(pillars.get(i)) instanceof com.cosmocraft.entity.RuinsPiece piece) {
                    com.cosmocraft.world.dungeon.RuinsManager.onPillar(p, piece);
                }
            }
        }));
        add(30, () -> shot("ruins_pillars_lit"));
        add(5, () -> server(p -> {
            var pillars = com.cosmocraft.world.dungeon.RuinsManager.debugPillars(p);
            for (int i = 3; i < pillars.size(); i++) {
                if (p.serverLevel().getEntity(pillars.get(i)) instanceof com.cosmocraft.entity.RuinsPiece piece) {
                    com.cosmocraft.world.dungeon.RuinsManager.onPillar(p, piece);
                }
            }
            ruinsLog(p, "after puzzle");
            ruinsGo(p, new net.minecraft.core.BlockPos(0, 1, -5), 180, 30);
        }));
        add(40, () -> shot("ruins_bridge"));
        add(5, () -> server(p -> ruinsGo(p, new net.minecraft.core.BlockPos(-3, 1, -6), 180, 40)));
        add(30, () -> shot("ruins_crumble"));
        add(5, () -> server(p -> ruinsGo(p, new net.minecraft.core.BlockPos(0, 1, -44), 180, 10)));
        add(20, () -> server(p -> ruinsLog(p, "after bridge")));
        add(5, () -> server(p -> ruinsGo(p, new net.minecraft.core.BlockPos(0, 1, -46), 180, 10)));
        add(40, () -> shot("ruins_ambush"));
        add(5, () -> server(p -> {
            ruinsLog(p, "ambush");
            act1KillAll(p, net.minecraft.world.entity.monster.Monster.class);
        }));
        add(30, () -> server(p -> {
            ruinsLog(p, "after ambush");
            ruinsGo(p, new net.minecraft.core.BlockPos(0, 1, -70), 180, 10);
        }));
        add(60, () -> shot("ruins_boss"));
        add(5, () -> server(p -> {
            var id = com.cosmocraft.world.dungeon.RuinsManager.debugBoss(p);
            if (id != null && p.serverLevel().getEntity(id) instanceof net.minecraft.world.entity.LivingEntity boss) {
                boss.setHealth(boss.getMaxHealth() * 0.6f);
            }
        }));
        add(40, () -> {
            server(p -> ruinsLog(p, "barrier"));
            shot("ruins_barrier");
        });
        add(5, () -> server(p -> {
            for (var id : java.util.List.copyOf(com.cosmocraft.world.dungeon.RuinsManager.debugCrystals(p))) {
                var e = p.serverLevel().getEntity(id);
                for (int i = 0; i < 3 && e != null; i++) {
                    e.invulnerableTime = 0;
                    e.hurt(p.damageSources().playerAttack(p), 5);
                }
            }
            ruinsLog(p, "crystals broken");
        }));
        add(30, () -> shot("ruins_stunned"));
        add(5, () -> server(p -> act1KillAll(p, com.cosmocraft.entity.SilverSaintBoss.class)));
        add(30, () -> server(p -> {
            ruinsLog(p, "after boss");
            ruinsGo(p, new net.minecraft.core.BlockPos(0, 1, -91), 180, 5);
        }));
        add(40, () -> shot("ruins_door"));
        add(5, () -> server(p -> com.cosmocraft.world.dungeon.RuinsManager.useTreasureKey(p)));
        add(40, () -> {
            server(p -> ruinsLog(p, "end"));
            shot("ruins_treasure");
        });
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** Act 1 (4.9): journey, tournament, theft, camp and leader, reward, flight. */
    private static void act1Steps() {
        Minecraft mc = Minecraft.getInstance();
        add(5, () -> setupArmor(CosmoArmors.PEGASUS));
        add(10, () -> server(p -> {
            PlayerProgress.setLevel(p, 12, false);
            var q = PlayerProgress.data(p).quests;
            for (var quest : com.cosmocraft.quest.Quests.all()) {
                if (quest.act() == 0 || quest.id().equals("training_hunt")) {
                    if (!q.isDone(quest.id())) {
                        q.start(quest.id());
                        q.finish(quest.id());
                    }
                }
            }
            com.cosmocraft.quest.QuestManager.start(p, com.cosmocraft.quest.Quests.ACT1_JOURNEY);
            PlayerProgress.sync(p);
        }));
        // in a brand new world the Colosseum is built when its ground is generated (AreaLoader)
        waitFor("colosseum", () -> {
            MinecraftServer s = mc.getSingleplayerServer();
            return s != null && com.cosmocraft.world.WorldData.get(s).anchor("colosseum") != null && com.cosmocraft.world.WorldData.get(s).anchor("host") != null;
        }, 180);
        add(40, () -> server(p -> {
            var col = com.cosmocraft.world.WorldData.get(p.server).anchor("colosseum").pos();
            p.teleportTo(p.serverLevel(), col.getX() + 0.5, col.getY() + 9, col.getZ() + 20.5, 180, 25);
        }));
        add(80, () -> shot("act1_colosseum"));
        add(5, () -> server(p -> {
            var host = com.cosmocraft.world.WorldData.get(p.server).anchor("host").pos();
            p.teleportTo(p.serverLevel(), host.getX() - 2.5, host.getY(), host.getZ() + 0.5, -90, 5);
            com.cosmocraft.quest.QuestManager.onReach(p, "colosseum", 0);
            Cosmocraft.LOGGER.info("[AutoTest] act1 before host: {}", act1State(p));
        }));
        // the first talk ends the journey (talk to the host) and announces round 1
        add(160, () -> server(ClientAutoTest::act1Host));
        add(30, () -> shot("act1_host_dialog"));
        add(40, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] act1 dialog still open 2 s later: {} hp {}", act1State(p), p.getHealth())));
        for (int round = 0; round < 3; round++) {
            int r = round;
            if (r > 0) {
                add(10, () -> server(ClientAutoTest::act1Host));
                add(20, () -> {});
            }
            add(1, () -> mc.setScreen(null));
            add(25, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] act1 round {} 1 s after closing the dialog: {} hp {}", r + 1, act1State(p), p.getHealth())));
            add(85, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] act1 round {} 5 s after closing: {}", r + 1, act1State(p))));
            add(10, () -> { if (r == 0) shot("act1_fight"); });
            add(5, () -> server(p -> act1KillAll(p, com.cosmocraft.entity.ArenaFighter.class)));
            add(40, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] act1 after round {}: {}", r + 1, act1State(p))));
        }
        // balance: a level 5 player in his cloth, standing still, against the knights of the theft
        add(5, () -> server(p -> {
            PlayerProgress.setLevel(p, 5, false);
            com.cosmocraft.armor.ArmorManager.equip(p);
            p.setHealth(p.getMaxHealth());
            Cosmocraft.LOGGER.info("[AutoTest] act1 theft starts: knights fighting {} player hp {}", p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.BlackKnight.class, p.getBoundingBox().inflate(40)).size(), p.getHealth());
        }));
        add(40, () -> shot("act1_theft"));
        add(60, () -> server(p -> {
            Cosmocraft.LOGGER.info("[AutoTest] act1 theft: player hp after 5 s standing still: {} / {}", p.getHealth(), p.getMaxHealth());
            p.setInvulnerable(true);
        }));
        add(5, () -> server(p -> {
            // a knight dragged out of the arena must come back in
            var col = com.cosmocraft.world.WorldData.get(p.server).anchor("colosseum").pos();
            var knights = p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.BlackKnight.class, p.getBoundingBox().inflate(80));
            if (!knights.isEmpty()) {
                knights.get(0).teleportTo(col.getX() + 45, col.getY(), col.getZ());
            }
        }));
        add(45, () -> server(p -> {
            var col = com.cosmocraft.world.WorldData.get(p.server).anchor("colosseum").pos();
            double far = p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.BlackKnight.class, p.getBoundingBox().inflate(120)).stream()
                    .mapToDouble(k -> Math.sqrt(k.distanceToSqr(col.getX(), k.getY(), col.getZ()))).max().orElse(-1);
            Cosmocraft.LOGGER.info("[AutoTest] act1 farthest theft knight from the arena center: {}", far);
        }));
        add(5, () -> server(p -> act1KillAll(p, com.cosmocraft.entity.BlackKnight.class)));
        add(60, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] act1 theft: reinforcements after the first two fell: {} ({})",
                p.serverLevel().getEntitiesOfClass(com.cosmocraft.entity.BlackKnight.class, p.getBoundingBox().inflate(40)).size(), act1State(p))));
        add(5, () -> server(p -> act1KillAll(p, com.cosmocraft.entity.BlackKnight.class)));
        add(20, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] act1 before report: {}", act1State(p))));
        add(5, () -> server(p -> {
            var host = com.cosmocraft.world.WorldData.get(p.server).anchor("host").pos();
            p.teleportTo(p.serverLevel(), host.getX() - 2.5, host.getY(), host.getZ() + 0.5, -90, 5);
        }));
        add(10, () -> server(ClientAutoTest::act1Host));
        add(20, () -> shot("act1_report"));
        add(5, () -> mc.setScreen(null));
        add(30, () -> server(p -> {
            Cosmocraft.LOGGER.info("[AutoTest] act1 after theft: {}", act1State(p));
            var camp = com.cosmocraft.world.WorldData.get(p.server).anchor("black_camp").pos();
            p.teleportTo(p.serverLevel(), camp.getX() + 0.5, camp.getY(), camp.getZ() + 12.5, 180, 10);
        }));
        add(80, () -> shot("act1_camp"));
        add(5, () -> server(p -> {
            Cosmocraft.LOGGER.info("[AutoTest] act1 at camp: {}", act1State(p));
            act1KillAll(p, com.cosmocraft.entity.BlackLeader.class);
            act1KillAll(p, com.cosmocraft.entity.BlackKnight.class);
        }));
        add(30, () -> server(p -> {
            com.cosmocraft.quest.QuestManager.onTalk(p, "master");
            Cosmocraft.LOGGER.info("[AutoTest] act1 after master: {} feather={}", act1State(p),
                    com.cosmocraft.economy.Economy.count(p.getInventory(), com.cosmocraft.core.ModRegistries.CELESTIAL_FEATHER.get()));
        }));
        add(20, () -> server(p -> {
            p.teleportTo(p.serverLevel(), p.getX(), p.getY() + 12, p.getZ(), p.getYRot(), 20);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.cosmocraft.core.ModRegistries.CELESTIAL_FEATHER.get()));
            com.cosmocraft.core.ModRegistries.CELESTIAL_FEATHER.get().use(p.serverLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        }));
        add(5, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        add(40, () -> shot("act1_flight"));
        // special modes (4.10): aura and burst
        add(5, () -> server(p -> {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
            var col = com.cosmocraft.world.WorldData.get(p.server).anchor("colosseum").pos();
            p.teleportTo(p.serverLevel(), col.getX() + 0.5, col.getY(), col.getZ() + 0.5, 0, 10);
            PlayerProgress.setLevel(p, 20, false);
            PlayerProgress.data(p).setCosmo(PlayerProgress.maxCosmo(PlayerProgress.data(p)));
            com.cosmocraft.cosmo.CosmoModes.toggleAura(p);
            for (int i = 0; i < 5; i++) {
                Zombie z = EntityType.ZOMBIE.create(p.serverLevel());
                com.cosmocraft.entity.MobLevels.mark(z, 1);
                z.moveTo(p.getX() + (i - 2) * 1.6, p.getY(), p.getZ() + 4, 180, 0);
                z.setNoAi(true);
                p.serverLevel().addFreshEntity(z);
            }
        }));
        add(5, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        add(30, () -> shot("aura_on"));
        add(5, () -> server(com.cosmocraft.cosmo.CosmoModes::burst));
        add(6, () -> shot("cosmo_burst"));
        add(5, () -> server(p -> Cosmocraft.LOGGER.info("[AutoTest] flight: mayfly={} flying={} y={}", p.getAbilities().mayfly, p.getAbilities().flying, p.getY())));
        add(20, () -> {
            Cosmocraft.LOGGER.info("[AutoTest] done");
            mc.stop();
        });
    }

    /** Called every client tick. */
    private static boolean freshWorldStarted = false;
    private static int titleTicks = 0;

    /** A brand new survival world with this seed, in saves/SeedTest (deleted first), like a new player would make. */
    private static void createFreshWorld(Minecraft mc, long seed) {
        try {
            java.nio.file.Path dir = mc.gameDirectory.toPath().resolve("saves").resolve("SeedTest");
            if (java.nio.file.Files.exists(dir)) {
                try (var walk = java.nio.file.Files.walk(dir)) {
                    walk.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
                }
            }
        } catch (java.io.IOException e) {
            Cosmocraft.LOGGER.error("[AutoTest] could not clear SeedTest", e);
        }
        var settings = new net.minecraft.world.level.LevelSettings("SeedTest", net.minecraft.world.level.GameType.SURVIVAL, false, net.minecraft.world.Difficulty.NORMAL, true,
                new net.minecraft.world.level.GameRules(), net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
        Cosmocraft.LOGGER.info("[AutoTest] creating a new world with seed {}", seed);
        mc.createWorldOpenFlows().createFreshLevel("SeedTest", settings, new net.minecraft.world.level.levelgen.WorldOptions(seed, true, false),
                net.minecraft.world.level.levelgen.presets.WorldPresets::createNormalWorldDimensions, mc.screen);
    }

    /** Lancamento 1 menu: Hades loaded, no splash, the menu in the left 42% without overlaps, links only when set. */
    private static void titleLayoutChecks(Minecraft mc) {
        var screen = mc.screen;
        int w = screen.width, h = screen.height, col = Math.round(w * 0.42f);
        Object splash = net.neoforged.fml.util.ObfuscationReflectionHelper.getPrivateValue(net.minecraft.client.gui.screens.TitleScreen.class,
                (net.minecraft.client.gui.screens.TitleScreen) screen, "splash");
        check("no splash text on the title", splash == null, splash);
        check("Hades model drawn", com.cosmocraft.client.title.HadesTitleScene.scale > 0, "scale " + com.cosmocraft.client.title.HadesTitleScene.scale);
        java.util.List<net.minecraft.client.gui.components.AbstractWidget> ws = new java.util.ArrayList<>();
        java.util.List<String> labels = new java.util.ArrayList<>();
        for (var l : screen.children()) {
            if (l instanceof net.minecraft.client.gui.components.AbstractWidget aw && aw.visible) {
                ws.add(aw);
                labels.add(aw.getMessage().getString());
            }
        }
        Cosmocraft.LOGGER.info("[AutoTest] title widgets {}", labels);
        for (String k : new String[] {"title.cosmocraft.play", "title.cosmocraft.multiplayer", "title.cosmocraft.options", "title.cosmocraft.quit"}) {
            String label = net.minecraft.network.chat.Component.translatable(k).getString();
            check("title button " + label, labels.contains(label), labels);
        }
        boolean discord = !com.cosmocraft.core.ClientConfig.DISCORD_URL.get().isBlank();
        check("Discord button only when its link is set", labels.contains(net.minecraft.network.chat.Component.translatable("title.cosmocraft.discord").getString()) == discord, labels);
        check("Realms button removed", !labels.contains(net.minecraft.network.chat.Component.translatable("menu.online").getString()), labels);
        int overlaps = 0, outside = 0;
        for (int i = 0; i < ws.size(); i++) {
            var a = ws.get(i);
            boolean copyright = a instanceof net.minecraft.client.gui.components.PlainTextButton || a instanceof com.cosmocraft.client.screen.CosmoTitleScreen.FooterLink;
            if (!copyright && (a.getX() < 0 || a.getX() + a.getWidth() > col || a.getY() < 0 || a.getY() + a.getHeight() > h - 30)) {
                outside++;
                Cosmocraft.LOGGER.error("[AutoTest] widget outside the menu column: {} {},{} {}x{}", a.getMessage().getString(), a.getX(), a.getY(), a.getWidth(), a.getHeight());
            }
            for (int j = i + 1; j < ws.size(); j++) {
                var b = ws.get(j);
                if (a.getX() < b.getX() + b.getWidth() && b.getX() < a.getX() + a.getWidth() && a.getY() < b.getY() + b.getHeight() && b.getY() < a.getY() + a.getHeight()) {
                    overlaps++;
                    Cosmocraft.LOGGER.error("[AutoTest] widgets overlap: {} / {}", a.getMessage().getString(), b.getMessage().getString());
                }
            }
        }
        check("title buttons inside the left column (" + w + "x" + h + ")", outside == 0, outside);
        check("title buttons do not overlap", overlaps == 0, overlaps);
    }

    // ---------------- Lancamento 1: showcase recording (docs/LANCAMENTO_1_SPEC.md, "Gravacao automatizada") ----------------

    private static final String SHOWCASE_TAG = "cosmocraft_showcase_target";
    private static volatile String showcaseClip;
    private static volatile double showcaseCast = -1, showcaseContact = -1;
    private static volatile long showcaseCastTick = -1, showcaseContactTick = -1;
    private static final java.util.concurrent.atomic.AtomicInteger showcaseHits = new java.util.concurrent.atomic.AtomicInteger();
    private static String showcaseFixture = "";
    private static int showcaseParticles;

    private static int particleCount(Minecraft mc) {
        try {
            return Integer.parseInt(mc.particleEngine.countParticles().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Real hits on the showcase targets (or on the player, for defences): the first one is the contact time of the clip. */
    private static void onShowcaseDamage(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (showcaseClip == null || event.getEntity().level().isClientSide()) {
            return;
        }
        boolean target = event.getEntity().getTags().contains(SHOWCASE_TAG);
        boolean player = event.getEntity() instanceof ServerPlayer;
        if (!target && !player) {
            return;
        }
        showcaseHits.incrementAndGet();
        if (showcaseContact < 0) {
            showcaseContact = FrameCapture.elapsed();
            showcaseContactTick = event.getEntity().level().getGameTime();
        }
    }

    /**
     * Records every technique of the chosen cloths twice, with the same stage, targets and timing: first person (HUD,
     * FOV 75) and a fixed observer at the side (no HUD, FOV 65, the player on the left firing to the right).
     * AUTOTEST_ONLY=showcase AUTOTEST_ARMOR=pegasus|a,b|all [AUTOTEST_SLOTS=0,1] CAPTURE_DIR=... [SHOWCASE_SET=raw|before]
     * Clips already on disk are skipped (resumable) unless SHOWCASE_OVERWRITE=1. Times go to showcase_events.csv.
     */
    private static void showcaseSteps() {
        Minecraft mc = Minecraft.getInstance();
        String set = System.getProperty("cosmocraft.showcase.set", "raw");
        boolean overwrite = Boolean.getBoolean("cosmocraft.showcase.overwrite");
        String armorProp = System.getProperty("cosmocraft.autotest.armor", "pegasus");
        List<CosmoArmor> armors = "all".equals(armorProp) ? CosmoArmors.all()
                : java.util.Arrays.stream(armorProp.split(",")).map(String::trim).map(CosmoArmors::get).toList();
        String slots = System.getProperty("cosmocraft.autotest.slots", "0,1,2,3,4");
        Vec3[] stage = new Vec3[1];
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ClientAutoTest::onShowcaseDamage);
        add(1, () -> check("showcase capture enabled", FrameCapture.enabled(), FrameCapture.DIR));
        add(5, () -> server(p -> stage[0] = showcaseStage(p)));
        add(5, () -> server(p -> p.getInventory().clearContent())); // empty hands, as in the clips
        add(40, () -> {
            mc.options.tutorialStep = net.minecraft.client.tutorial.TutorialSteps.NONE;
            mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
            mc.getToasts().clear();
            mc.options.fovEffectScale().set(0.0);
            mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC).set(0.0);
            mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.AMBIENT).set(0.0);
            mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.WEATHER).set(0.0);
            mc.getSoundManager().stop();
        });
        for (CosmoArmor armor : armors) {
            add(5, () -> setupArmor(armor));
            for (String slotText : slots.split(",")) {
                int slot = Integer.parseInt(slotText.trim());
                var technique = com.cosmocraft.technique.TechniqueRegistry.of(armor, slot);
                for (String view : new String[] {"1p", "side"}) {
                    String rel = set + "/" + armor.id() + "/" + armor.id() + "_t" + String.format("%02d", slot + 1) + "_" + view + ".mp4";
                    if (!overwrite && FrameCapture.enabled() && new java.io.File(FrameCapture.DIR, rel).isFile()) {
                        Cosmocraft.LOGGER.info("[Showcase] skip {} (already recorded)", rel);
                        continue;
                    }
                    showcaseClip(mc, stage, armor, slot, technique, view, rel);
                }
            }
        }
        add(10, ShowcaseCamera::end);
        add(20, () -> mc.stop());
    }

    private static void showcaseClip(Minecraft mc, Vec3[] stage, CosmoArmor armor, int slot, com.cosmocraft.technique.Technique technique, String view,
            String rel) {
        boolean side = view.equals("side");
        boolean buff = technique instanceof com.cosmocraft.technique.kind.BuffTechnique;
        int buffTicks = buff ? ((com.cosmocraft.technique.kind.BuffTechnique) technique).durationTicks() : 0;
        int windup = technique.windup();
        // the clip runs until the effects are gone: at least this long after the cast, at most the cap
        int minTail = technique.isPassive() ? 90 : windup + (buff ? buffTicks + 20 : 40);
        int cap = technique.isPassive() ? 160 : windup + (buff ? buffTicks + 60 : 180);
        add(10, () -> server(p -> showcaseReset(p, stage[0], technique, slot)));
        add(25, () -> {
            mc.options.fov().set(side ? 65 : 75);
            mc.options.hideGui = side;
            mc.gui.getChat().clearMessages(false);
            mc.getToasts().clear();
            if (side) {
                // larger techniques get a wider, higher view (visual framing only)
                boolean big = technique.isUltimate();
                double dist = big ? 15 : 10, height = big ? 3.6 : 2.6, center = big ? 5 : 3.5;
                ShowcaseCamera.begin(stage[0].x + center, stage[0].y + height, stage[0].z + dist, 180f, 9f);
            } else {
                ShowcaseCamera.end();
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            }
        });
        add(5, () -> {
            showcaseCast = -1;
            showcaseContact = -1;
            showcaseCastTick = -1;
            showcaseContactTick = -1;
            showcaseHits.set(0);
            check("capture " + rel, FrameCapture.start(rel), FrameCapture.DIR);
            showcaseParticles = particleCount(mc);
            showcaseClip = rel;
        });
        // a little more than one second before the activation
        add(26, () -> server(p -> {
            showcaseCast = FrameCapture.elapsed();
            showcaseCastTick = p.level().getGameTime();
            if (technique.isPassive()) {
                // Phoenix rebirth: a real lethal blow; the passive must bring the player back
                p.setInvulnerable(false);
                p.hurt(p.damageSources().generic(), 1.0e6f);
            } else {
                com.cosmocraft.technique.TechniqueManager.tryUse(p, slot);
            }
        }));
        int[] ticks = {0};
        int[] quiet = {0};
        int[] baseline = {-1};
        boolean[] attacker = {false};
        add(5, () -> {
            ticks[0] += 5;
            if (buff && !attacker[0] && ticks[0] >= windup + 10) {
                attacker[0] = true;
                server(p -> showcaseAttacker(p, stage[0]));
            }
            if (buff && ticks[0] > windup + 20 && ticks[0] % 20 == 0) {
                showcaseSwing(mc);
            }
            if (buff || technique.isPassive()) {
                server(p -> {
                    if (p.getHealth() < p.getMaxHealth() * 0.5f) {
                        p.setHealth(p.getMaxHealth());
                    }
                });
            }
            // dissipation is over when no 3D object is left and the particles are down to a few
            int particles = particleCount(mc);
            if (baseline[0] < 0) {
                baseline[0] = showcaseParticles; // the ambient particles of the stage, counted before the cast
            }
            quiet[0] = com.cosmocraft.client.fx3d.FxObjects.count() == 0 && particles <= baseline[0] * 1.05 + 15 ? quiet[0] + 5 : 0;
            boolean done = ticks[0] >= cap || (ticks[0] >= minTail && quiet[0] >= 25);
            if (ticks[0] % 40 == 0) {
                Cosmocraft.LOGGER.info("[Showcase] {} t={} fx={} particles={}/{}", rel, ticks[0], com.cosmocraft.client.fx3d.FxObjects.count(), particles, baseline[0]);
            }
            if (!done) {
                repeat = true;
            }
        });
        add(1, () -> {
            String clip = showcaseClip;
            showcaseClip = null;
            double fps = FrameCapture.stop();
            if (technique.isPassive()) {
                check("rebirth brought the player back (" + rel + ")", mc.player != null && mc.player.isAlive(), mc.player == null ? "-" : mc.player.getHealth());
            }
            showcaseEvent(String.join(",", clip, armor.id(), String.valueOf(slot + 1), technique.id(), view,
                    String.format(java.util.Locale.ROOT, "%.3f", showcaseCast), String.format(java.util.Locale.ROOT, "%.3f", showcaseContact),
                    String.valueOf(showcaseCastTick), String.valueOf(showcaseContactTick), String.valueOf(showcaseHits.get()), String.valueOf(ticks[0]),
                    String.format(java.util.Locale.ROOT, "%.1f", fps), showcaseFixture));
        });
    }

    /** A neutral open floor high in the sky, fixed noon, no rain, no natural mobs; returns where the player stands. */
    private static Vec3 showcaseStage(ServerPlayer p) {
        var level = p.serverLevel();
        var rules = level.getGameRules();
        rules.getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, p.server);
        rules.getRule(net.minecraft.world.level.GameRules.RULE_WEATHER_CYCLE).set(false, p.server);
        rules.getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, p.server);
        level.setDayTime(6000);
        level.setWeatherParameters(1_000_000, 0, false, false);
        net.minecraft.core.BlockPos c = net.minecraft.core.BlockPos.containing(p.getX(), 200, p.getZ());
        var floor = net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState();
        var line = net.minecraft.world.level.block.Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        for (int dx = -18; dx <= 40; dx++) {
            for (int dz = -28; dz <= 28; dz++) {
                // a line every 4 blocks gives the scale of the effects in the videos
                level.setBlock(c.offset(dx, 0, dz), Math.floorMod(dx, 4) == 0 || Math.floorMod(dz, 4) == 0 ? line : floor, 2);
                for (int dy = 1; dy <= 16; dy++) {
                    level.setBlock(c.offset(dx, dy, dz), air, 2);
                }
            }
        }
        Vec3 at = new Vec3(c.getX() + 0.5, c.getY() + 1, c.getZ() + 0.5);
        p.teleportTo(level, at.x, at.y, at.z, -90, 3);
        Cosmocraft.LOGGER.info("[Showcase] stage at {}", at);
        return at;
    }

    /** Same state before every clip: full Vida and Cosmo, no cooldowns, the same targets in the same places. */
    private static void showcaseReset(ServerPlayer p, Vec3 at, com.cosmocraft.technique.Technique technique, int slot) {
        var level = p.serverLevel();
        level.getEntities(p, p.getBoundingBox().inflate(64), e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(e -> e.discard());
        level.setDayTime(6000);
        p.setInvulnerable(false);
        p.removeAllEffects();
        p.clearFire();
        p.getAbilities().flying = false;
        p.onUpdateAbilities();
        p.teleportTo(level, at.x, at.y, at.z, -90, 3);
        p.setDeltaMovement(Vec3.ZERO);
        p.setHealth(p.getMaxHealth());
        PlayerData data = PlayerProgress.data(p);
        data.setCosmo(PlayerProgress.maxCosmo(data));
        data.clearCooldowns();
        PlayerProgress.sync(p);
        // the fourth technique is often a grab or a close strike: then the first target stands close
        double[][] spots = slot == 3 ? new double[][] {{2.6, 0}, {8, 2.4}, {8, -2.4}} : new double[][] {{6.5, 0}, {9.5, 2.4}, {9.5, -2.4}};
        Zombie first = null;
        for (double[] s : spots) {
            Zombie z = showcaseTarget(p, at.add(s[0], 0, s[1]));
            z.setNoAi(true);
            if (first == null) {
                first = z;
            }
        }
        showcaseFixture = "";
        if (technique.id().equals("scorpio_antares")) {
            // fixture: the target already carries the marks of five Scarlet Needles, as in a real fight
            for (int i = 0; i < 5; i++) {
                com.cosmocraft.technique.impl.ScarletMarks.add(first);
            }
            showcaseFixture = "5 scarlet marks on the first target";
        } else if (technique.isPassive()) {
            showcaseFixture = "lethal generic damage to trigger the passive";
        } else if (technique instanceof com.cosmocraft.technique.kind.BuffTechnique) {
            showcaseFixture = "a hostile zombie attacks during the buff";
        }
    }

    private static Zombie showcaseTarget(ServerPlayer p, Vec3 at) {
        Zombie z = EntityType.ZOMBIE.create(p.serverLevel());
        com.cosmocraft.entity.MobLevels.mark(z, 1);
        z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET));
        z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        z.setHealth(500);
        z.setSilent(true);
        z.setPersistenceRequired();
        z.addTag(SHOWCASE_TAG);
        z.moveTo(at.x, at.y, at.z, 90, 0); // facing the player (west)
        z.setYHeadRot(90);
        p.serverLevel().addFreshEntity(z);
        return z;
    }

    /** During a buff a real enemy attacks the player, so defences and counters show working. */
    private static void showcaseAttacker(ServerPlayer p, Vec3 at) {
        Zombie z = showcaseTarget(p, at.add(3.2, 0, 0.6));
        z.setSilent(false);
        z.setNoAi(false);
        z.setTarget(p);
        z.setAggressive(true);
    }

    /** The player strikes back at the closest enemy within reach (a normal attack, as a player would click). */
    private static void showcaseSwing(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.gameMode == null) {
            return;
        }
        mc.level.getEntitiesOfClass(Zombie.class, mc.player.getBoundingBox().inflate(3.0)).stream()
                .min(java.util.Comparator.comparingDouble(z -> z.distanceToSqr(mc.player))).ifPresent(z -> {
                    mc.gameMode.attack(mc.player, z);
                    mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                });
    }

    private static void showcaseEvent(String line) {
        try {
            java.nio.file.Path file = new java.io.File(FrameCapture.DIR, "showcase_events.csv").toPath();
            if (!java.nio.file.Files.exists(file)) {
                java.nio.file.Files.writeString(file, "clip,armor,slot,id,view,cast_s,contact_s,cast_tick,contact_tick,hits,ticks,real_fps,fixture\n");
            }
            java.nio.file.Files.writeString(file, line + "\n", java.nio.file.StandardOpenOption.APPEND);
        } catch (java.io.IOException e) {
            Cosmocraft.LOGGER.error("[Showcase] could not write the events", e);
        }
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (ENABLED && mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen) {
            // a brand new game directory first asks about the narrator: answer "no" as a player would and go on
            mc.options.onboardAccessibility = false;
            mc.options.save();
            mc.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
            return;
        }
        if (ENABLED && "title".equals(System.getProperty("cosmocraft.autotest.only")) && mc.level == null && mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen) {
            titleTicks++;
            installResult();
            int hold = Integer.getInteger("cosmocraft.autotest.hold", 0);
            if (hold > 0) {
                // Lancamento 1: record the real title screen for hold ticks, untouched (no mouse movement)
                if (titleTicks == 60) {
                    check("menu capture started", FrameCapture.start("menu/COSMOCRAFT_HADES_MENU_IDLE.mp4"), FrameCapture.DIR);
                } else if (titleTicks == 60 + hold) {
                    double fps = FrameCapture.stop();
                    Cosmocraft.LOGGER.info("[AutoTest] menu capture real fps {}", fps);
                    completed = true;
                    mc.stop();
                }
                return;
            }
            if (titleTicks == 80) {
                Cosmocraft.LOGGER.info("[AutoTest] title screen {}", mc.screen.getClass().getName());
                // Q03: the line on the menu describes the campaign; no official server, events or prizes are promised
                String notice = net.minecraft.network.chat.Component.translatable("title.cosmocraft.notice").getString();
                String low = notice.toLowerCase(java.util.Locale.ROOT);
                check("title screen is Cosmocraft's", mc.screen instanceof com.cosmocraft.client.screen.CosmoTitleScreen, mc.screen.getClass().getSimpleName());
                check("title notice promises no server, prizes or donations (" + mc.options.languageCode + ")",
                        !low.contains("servidor") && !low.contains("server") && !low.contains("doa") && !low.contains("donation")
                                && !low.contains("prêmio") && !low.contains("prize"), notice);
                check("title notice shown", com.cosmocraft.core.ClientConfig.SHOW_TITLE_NOTICE.get(), "showTitleNotice");
                titleLayoutChecks(mc);
                shot("title_screen");
            } else if (titleTicks == 130 || titleTicks == 180) {
                shot(titleTicks == 130 ? "title_screen_b" : "title_screen_c"); // the idle loop at other moments
            } else if (titleTicks == 190) {
                mc.setScreen(new net.minecraft.client.gui.screens.TitleScreen() {
                    @Override
                    protected void init() {}

                    @Override
                    public void render(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float partial) {
                        g.fill(0, 0, width, height, 0xFF000000);
                        net.minecraft.resources.ResourceLocation bg = Cosmocraft.id("textures/gui/title_background.png");
                        int h = height, w = h * 1024 / 683;
                        g.blit(bg, (width - w) / 2, 0, w, h, 0, 0, 1024, 683, 1024, 683);
                        new com.cosmocraft.client.screen.CosmoTitleScreen.Logo().renderLogo(g, width, 1.0f, height * 62 / 100);
                    }
                });
            } else if (titleTicks == 210) {
                shot("logo_clean");
            } else if (titleTicks == 230) {
                completed = true; // this scenario runs on the title screen, outside the list of steps
                mc.stop();
            }
            return;
        }
        if (ENABLED && !freshWorldStarted && System.getProperty("cosmocraft.autotest.seed") != null && mc.level == null
                && mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen) {
            freshWorldStarted = true;
            createFreshWorld(mc, Long.parseLong(System.getProperty("cosmocraft.autotest.seed")));
            return;
        }
        if (!ENABLED || mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        if (!built) {
            build();
        }
        if (wait > 0) {
            wait--;
            return;
        }
        if (index < STEPS.size()) {
            Step step = STEPS.get(index++);
            repeat = false;
            if (index == STEPS.size()) {
                completed = true; // the last step (quitting) is running
            }
            try {
                step.action().run();
            } catch (RuntimeException e) {
                stepFailed("step " + index, e);
            }
            if (repeat) {
                index--;
                wait = step.delay();
                return;
            }
            wait = index < STEPS.size() ? STEPS.get(index).delay() : 0;
        }
    }
}
