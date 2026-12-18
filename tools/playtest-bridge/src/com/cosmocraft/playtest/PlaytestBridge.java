package com.cosmocraft.playtest;

import com.cosmocraft.client.ClientAutoTest;
import com.cosmocraft.client.ClientData;
import com.cosmocraft.client.KeyBindings;
import com.cosmocraft.quest.Quests;
import com.google.gson.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import org.lwjgl.glfw.GLFW;

import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/** Separate opt-in dev mod: only client inputs and read-only client observations. */
@Mod(value = "cosmocraft_playtest_bridge", dist = Dist.CLIENT)
public final class PlaytestBridge {
    private final Minecraft mc = Minecraft.getInstance();
    private final Gson gson = new Gson();
    private final String session = UUID.randomUUID().toString();
    private final Path dir;
    private final List<KeyMapping> held = new ArrayList<>();
    private long tick, lastId;
    private JsonObject active;
    private int remaining;
    private boolean started;
    private String lastScreen = "", lastQuest = "", lastArmor = "";
    private float lastHealth = -1;

    public PlaytestBridge() {
        dir = mc.gameDirectory.toPath().resolve("playtest-bridge");
        if (FMLEnvironment.production || !Boolean.getBoolean("cosmocraft.playtestBridge")) return;
        if (ClientAutoTest.ENABLED) throw new IllegalStateException("Bridge cannot run with fixture autotest");
        try { Files.createDirectories(dir); } catch (Exception e) { throw new RuntimeException(e); }
        NeoForge.EVENT_BUS.addListener(this::pre);
        NeoForge.EVENT_BUS.addListener(this::post);
        NeoForge.EVENT_BUS.addListener(this::nativeKey);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> log("shutdown", new JsonObject())));
        log("ready", new JsonObject());
    }

    private void nativeKey(InputEvent.Key e) {
        JsonObject j = new JsonObject();
        j.addProperty("key", e.getKey()); j.addProperty("scanCode", e.getScanCode());
        j.addProperty("action", e.getAction()); j.addProperty("nanoTime", System.nanoTime());
        log("native_key", j);
    }

    private void pre(ClientTickEvent.Pre e) {
        tick++;
        if (!started) {
            started = true;
            // Disposable profile only: allow the internal client to keep ticking while tools inspect files.
            mc.options.pauseOnLostFocus = false;
        }
        try {
            Path inbox = dir.resolve("command.json");
            if (Files.isRegularFile(inbox) && Files.size(inbox) <= 8192) {
                JsonObject command = JsonParser.parseString(Files.readString(inbox)).getAsJsonObject();
                long id = command.get("id").getAsLong();
                if (id > lastId) {
                    lastId = id;
                    if (!session.equals(command.get("session").getAsString())) throw new IllegalArgumentException("wrong session");
                    if (System.currentTimeMillis() - Files.getLastModifiedTime(inbox).toMillis() > 30000) throw new IllegalArgumentException("expired command");
                    if (active != null && !"release".equals(command.get("action").getAsString())) throw new IllegalArgumentException("busy");
                    begin(command);
                }
            }
            if (active != null) {
                if (mc.player == null || mc.level == null || mc.screen != null || !mc.player.isAlive()) {
                    end("context_changed");
                } else if (remaining-- > 0) {
                    for (KeyMapping key : held) key.setDown(true);
                    // Same relative player-turn path as MouseHandler; never position/velocity changes.
                    double yaw = number(active, "yawPerTick", 0), pitch = number(active, "pitchPerTick", 0);
                    mc.player.turn(yaw / 0.15, pitch / 0.15);
                } else end("completed");
            }
        } catch (Exception failure) {
            release(); active = null;
            JsonObject j = new JsonObject(); j.addProperty("id", lastId); j.addProperty("error", failure.toString()); log("rejected", j);
        }
    }

    private void begin(JsonObject c) throws Exception {
        String action = c.get("action").getAsString();
        log("action", c);
        switch (action) {
            case "hold", "turn" -> {
                if (mc.player == null || mc.screen != null || !mc.player.isAlive()) throw new IllegalArgumentException("not in live gameplay");
                int ticks = (int) number(c, "ticks", 1);
                if (ticks < 1 || ticks > 100 || Math.abs(number(c,"yawPerTick",0)) > 20 || Math.abs(number(c,"pitchPerTick",0)) > 20) throw new IllegalArgumentException("input bound exceeded");
                List<KeyMapping> requested = new ArrayList<>();
                if (c.has("keys")) for (JsonElement k : c.getAsJsonArray("keys")) requested.add(mapping(k.getAsString()));
                held.addAll(requested);
                for (KeyMapping key : held) { key.setDown(true); KeyMapping.click(key.getKey()); }
                active = c; remaining = ticks;
            }
            case "click" -> {
                if (mc.screen == null) throw new IllegalArgumentException("click requires a screen");
                double x = number(c,"x",-1), y = number(c,"y",-1); int button = (int) number(c,"button",0);
                if (x < 0 || y < 0 || x >= mc.screen.width || y >= mc.screen.height || button < 0 || button > 1) throw new IllegalArgumentException("invalid screen coordinates");
                mc.screen.mouseMoved(x,y);
                var screen = mc.screen;
                screen.mouseClicked(x,y,button); screen.mouseReleased(x,y,button);
                done();
            }
            case "ui_key" -> {
                if (mc.screen == null) throw new IllegalArgumentException("ui_key requires a screen");
                int key = switch(c.get("key").getAsString()) {
                    case "escape" -> GLFW.GLFW_KEY_ESCAPE; case "tab" -> GLFW.GLFW_KEY_TAB; case "enter" -> GLFW.GLFW_KEY_ENTER;
                    default -> throw new IllegalArgumentException("unsupported UI key");
                };
                var screen=mc.screen; screen.keyPressed(key,0,0); screen.keyReleased(key,0,0); done();
            }
            case "screenshot" -> {
                String name = c.get("name").getAsString();
                if (!name.matches("[a-zA-Z0-9_-]{1,60}")) throw new IllegalArgumentException("invalid screenshot name");
                Screenshot.grab(mc.gameDirectory, "bridge_"+name+".png", mc.getMainRenderTarget(), message -> {});
                done();
            }
            case "snapshot" -> done();
            case "release" -> { end("released"); done(); }
            default -> throw new IllegalArgumentException("unsupported action");
        }
    }

    private KeyMapping mapping(String name) {
        return switch(name) {
            case "forward" -> mc.options.keyUp; case "back" -> mc.options.keyDown;
            case "left" -> mc.options.keyLeft; case "right" -> mc.options.keyRight;
            case "jump" -> mc.options.keyJump; case "sneak" -> mc.options.keyShift;
            case "sprint" -> mc.options.keySprint; case "attack" -> mc.options.keyAttack; case "use" -> mc.options.keyUse;
            case "inventory" -> mc.options.keyInventory; case "hotbar9" -> mc.options.keyHotbarSlots[8];
            case "hotbar1" -> mc.options.keyHotbarSlots[0]; case "armor" -> KeyBindings.TOGGLE_ARMOR;
            case "technique1" -> KeyBindings.TECHNIQUES[0]; case "technique2" -> KeyBindings.TECHNIQUES[1];
            case "technique3" -> KeyBindings.TECHNIQUES[2]; case "technique4" -> KeyBindings.TECHNIQUES[3];
            case "technique5" -> KeyBindings.TECHNIQUES[4]; case "dash" -> KeyBindings.DASH;
            case "aura" -> KeyBindings.COSMO_MODE; case "map" -> KeyBindings.MAP; case "status" -> KeyBindings.STATUS;
            default -> throw new IllegalArgumentException("unsupported key: "+name);
        };
    }

    private void release() { for (KeyMapping key : held) key.setDown(false); held.clear(); }
    private void done() { JsonObject j=new JsonObject(); j.addProperty("id",lastId); log("completed",j); }
    private void end(String reason) {
        release();
        if(active!=null) { JsonObject j=new JsonObject(); j.addProperty("id",active.get("id").getAsLong()); j.addProperty("reason",reason); log("ended",j); }
        active=null;
    }

    private void post(ClientTickEvent.Post e) {
        try {
            JsonObject j=observe();
            String screen=j.get("screen").getAsString();
            if (!screen.equals(lastScreen)) { lastScreen=screen; log("screen",j); }
            if (mc.player!=null) {
                float hp=mc.player.getHealth();
                if(hp!=lastHealth) { lastHealth=hp; log("health",j); }
                String quest=j.get("quest").getAsString(), armor=j.get("armor").getAsString();
                if(!quest.equals(lastQuest)) {lastQuest=quest; log("quest",j);}
                if(!armor.equals(lastArmor)) {lastArmor=armor; log("armor",j);}
            }
            if(tick%5==0) {
                Path tmp=dir.resolve("state.tmp"); Files.writeString(tmp,gson.toJson(j));
                Files.move(tmp,dir.resolve("state.json"),StandardCopyOption.REPLACE_EXISTING);
            }
            if(tick%20==0) log("state",j);
        } catch(Exception failure) { end("observation_error"); }
    }

    private JsonObject observe() {
        JsonObject j=new JsonObject(); j.addProperty("session",session); j.addProperty("tick",tick);
        j.addProperty("utc",Instant.now().toString()); j.addProperty("lastId",lastId); j.addProperty("busy",active!=null);
        j.addProperty("focused",mc.isWindowActive()); j.addProperty("mouseGrabbed",mc.mouseHandler.isMouseGrabbed());
        j.addProperty("screen",mc.screen==null?"":mc.screen.getClass().getSimpleName());
        j.addProperty("guiWidth",mc.getWindow().getGuiScaledWidth()); j.addProperty("guiHeight",mc.getWindow().getGuiScaledHeight());
        JsonArray widgets=new JsonArray();
        if(mc.screen!=null) for(var child:mc.screen.children()) if(child instanceof AbstractWidget w) {
            JsonObject b=new JsonObject(); b.addProperty("text",w.getMessage().getString()); b.addProperty("x",w.getX()); b.addProperty("y",w.getY());
            b.addProperty("width",w.getWidth()); b.addProperty("height",w.getHeight()); b.addProperty("active",w.active); widgets.add(b);
        }
        j.add("widgets",widgets);
        if(mc.player==null || mc.level==null) return j;
        var p=mc.player; var d=ClientData.get();
        j.addProperty("x",p.getX()); j.addProperty("y",p.getY()); j.addProperty("z",p.getZ());
        j.addProperty("yaw",p.getYRot()); j.addProperty("pitch",p.getXRot());
        j.addProperty("health",p.getHealth()); j.addProperty("maxHealth",p.getMaxHealth()); j.addProperty("cosmo",d.cosmo()); j.addProperty("stamina",d.stamina());
        j.addProperty("level",d.level()); j.addProperty("xp",d.xp()); j.addProperty("armor",d.armorId()); j.addProperty("equipped",d.armorEquipped());
        j.addProperty("alive",p.isAlive()); j.addProperty("onGround",p.onGround()); j.addProperty("sprinting",p.isSprinting());
        j.addProperty("physicalW",InputConstants.isKeyDown(mc.getWindow().getWindow(),GLFW.GLFW_KEY_W));
        j.addProperty("forwardMapping",mc.options.keyUp.isDown()); j.addProperty("forwardImpulse",p.input.forwardImpulse);
        String tracked=d.quests.tracked(); var q=Quests.get(tracked);
        int stage=q==null?0:Math.min(d.quests.stage(tracked),q.objectives().size()-1);
        j.addProperty("quest",tracked+":"+stage); j.addProperty("objective",q==null?"":q.objectiveText(stage).getString());
        if(ClientData.marker()!=null) j.add("marker",gson.toJsonTree(List.of(ClientData.marker().getX(),ClientData.marker().getY(),ClientData.marker().getZ())));
        if(mc.hitResult instanceof EntityHitResult hit) j.addProperty("crosshairEntity",hit.getEntity().getId());
        JsonArray entities=new JsonArray();
        mc.level.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(24),e->e!=p && e.isAlive() && p.hasLineOfSight(e))
            .stream().sorted(Comparator.comparingDouble(p::distanceToSqr)).limit(24).forEach(e->{
                JsonObject n=new JsonObject(); n.addProperty("id",e.getId()); n.addProperty("type",e.getType().toShortString()); n.addProperty("name",e.getName().getString());
                n.addProperty("x",e.getX()); n.addProperty("y",e.getY()); n.addProperty("z",e.getZ()); n.addProperty("health",e.getHealth()); n.addProperty("distance",p.distanceTo(e)); entities.add(n);
            });
        j.add("visibleEntities",entities);
        JsonObject cooldowns=new JsonObject();
        if(d.armor()!=null) for(String technique:d.armor().techniques()) cooldowns.addProperty(technique,Math.max(0,d.cooldownEnd(technique)-mc.level.getGameTime()));
        j.add("cooldowns",cooldowns);
        return j;
    }

    private static double number(JsonObject c,String key,double fallback) {
        double n=c.has(key)?c.get(key).getAsDouble():fallback;
        if(!Double.isFinite(n)) throw new IllegalArgumentException("nonfinite input"); return n;
    }
    private synchronized void log(String event,JsonObject data) {
        JsonObject line=new JsonObject(); line.addProperty("event",event); line.addProperty("utc",Instant.now().toString()); line.addProperty("tick",tick); line.addProperty("session",session); line.add("data",data);
        try {Files.writeString(dir.resolve("events.jsonl"),gson.toJson(line)+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);} catch(Exception ignored) { }
    }
}
