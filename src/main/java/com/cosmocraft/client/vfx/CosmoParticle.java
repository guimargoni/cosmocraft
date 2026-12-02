package com.cosmocraft.client.vfx;

import com.cosmocraft.core.ModParticles;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.Mth;

/** The particle class of every Cosmocraft particle type: tinted sprite, additive blend, full bright. */
public class CosmoParticle extends TextureSheetParticle {
    /** Additive blending: overlapping particles add up to a bright glow. */
    public static final ParticleRenderType ADDITIVE = new ParticleRenderType() {
        @Override
        public BufferBuilder begin(Tesselator tesselator, TextureManager textureManager) {
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.depthMask(false);
            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public String toString() {
            return "COSMOCRAFT_ADDITIVE";
        }
    };

    private enum Behavior { GLOW, SPARK, FEATHER, CRYSTAL, LINK, FLAME, STAR, RING, WISP, SMOKE }

    private final Behavior behavior;
    private final float baseSize;
    private final float spin;
    private final SpriteSet sprites;
    private final float peakAlpha;
    private final float baseR, baseG, baseB;

    protected CosmoParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz,
                            ModParticles.Options options, SpriteSet sprites, Behavior behavior) {
        super(level, x, y, z);
        this.behavior = behavior;
        this.sprites = sprites;
        this.peakAlpha = behavior == Behavior.SMOKE ? 0.55f : behavior == Behavior.WISP ? 0.2f : 1f;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.rCol = ((options.color() >> 16) & 0xFF) / 255f;
        this.gCol = ((options.color() >> 8) & 0xFF) / 255f;
        this.bCol = (options.color() & 0xFF) / 255f;
        this.baseR = rCol;
        this.baseG = gCol;
        this.baseB = bCol;
        this.hasPhysics = false;
        this.friction = 0.9f;
        this.gravity = options.gravity();
        this.baseSize = 0.12f * options.scale();
        this.quadSize = baseSize;
        int defaultLife = switch (behavior) {
            case SPARK -> 6 + random.nextInt(6);
            case FEATHER -> 25 + random.nextInt(15);
            case RING -> 10;
            case FLAME -> 12 + random.nextInt(8);
            case STAR -> 16 + random.nextInt(10);
            case WISP -> 20 + random.nextInt(10);
            case SMOKE -> 9 + random.nextInt(6);
            default -> 10 + random.nextInt(10);
        };
        this.lifetime = options.lifetime() > 0 ? options.lifetime() : defaultLife;
        this.spin = behavior == Behavior.WISP || behavior == Behavior.SMOKE ? 0 : (random.nextFloat() - 0.5f) * (behavior == Behavior.FEATHER ? 0.25f : behavior == Behavior.STAR ? 0.3f : 0.1f);
        // the flames of the aura stand upright, only leaning a little
        this.roll = behavior == Behavior.WISP || behavior == Behavior.SMOKE ? (random.nextFloat() - 0.5f) * 0.6f : random.nextFloat() * Mth.TWO_PI;
        this.oRoll = roll;
        if (behavior == Behavior.FEATHER) {
            this.gravity = options.gravity() != 0 ? options.gravity() : 0.015f;
            this.friction = 0.94f;
        }
        if ((behavior == Behavior.WISP || behavior == Behavior.SMOKE) && options.gravity() == 0) {
            this.gravity = behavior == Behavior.WISP ? -0.003f : -0.012f;
            this.friction = behavior == Behavior.WISP ? 0.92f : 0.9f;
        }
        if (behavior == Behavior.FLAME && options.gravity() == 0) {
            this.gravity = -0.02f;
        }
        if (behavior == Behavior.WISP || behavior == Behavior.SMOKE) {
            setSpriteFromAge(sprites);
            alpha = behavior == Behavior.WISP ? 1 : 0;
            if (behavior == Behavior.WISP) {
                rCol = gCol = bCol = 0;
            }
        } else {
            pickSprite(sprites);
        }
    }

    @Override
    public void tick() {
        super.tick();
        oRoll = roll;
        roll += spin;
        float life = age / (float) lifetime;
        switch (behavior) {
            case WISP, SMOKE -> {
                // the tongue swells as it rises, flickers through its frames and fades at the top
                setSpriteFromAge(sprites);
                // the cloud swells gently as it rises and melts away: no edge pops in or out
                quadSize = baseSize * (0.8f + life * 0.6f);
                float in = Math.min(1, life / 0.3f), out = life < 0.4f ? 1 : (1 - life) / 0.6f;
                if (behavior == Behavior.WISP) {
                    xd += Math.sin((age + baseSize * 50) * 0.18) * 0.002; // the slow sway of the aura
                }
                if (behavior == Behavior.WISP) {
                    // fades by its light (black adds nothing), not by alpha: see GenGlow
                    float k = peakAlpha * in * out;
                    rCol = baseR * k;
                    gCol = baseG * k;
                    bCol = baseB * k;
                    alpha = 1;
                } else {
                    alpha = peakAlpha * in * out;
                }
            }
            case RING -> {
                quadSize = baseSize * (0.4f + life * 3.5f);
                alpha = 1 - life;
            }
            case SPARK -> {
                quadSize = baseSize * (1 - life);
                alpha = 1;
            }
            case FEATHER -> {
                alpha = life < 0.7f ? 1 : (1 - life) / 0.3f;
                xd += Math.sin(age * 0.3) * 0.004;
            }
            case FLAME -> {
                quadSize = baseSize * (1 - life * 0.6f);
                alpha = 1 - life * life;
                gCol = Math.max(0, gCol - 0.02f);
            }
            default -> {
                quadSize = baseSize * (1 - life * 0.5f);
                alpha = life < 0.6f ? 1 : (1 - life) / 0.4f;
            }
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        if (behavior == Behavior.SMOKE) {
            return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
        return ADDITIVE;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    /** Provider registered for each type. */
    public record Provider(SpriteSet sprites, Behavior behavior) implements ParticleProvider<ModParticles.Options> {
        @Override
        public Particle createParticle(ModParticles.Options options, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new CosmoParticle(level, x, y, z, vx, vy, vz, options, sprites, behavior);
        }

        public static Provider glow(SpriteSet s) {
            return new Provider(s, Behavior.GLOW);
        }

        public static Provider spark(SpriteSet s) {
            return new Provider(s, Behavior.SPARK);
        }

        public static Provider feather(SpriteSet s) {
            return new Provider(s, Behavior.FEATHER);
        }

        public static Provider crystal(SpriteSet s) {
            return new Provider(s, Behavior.CRYSTAL);
        }

        public static Provider link(SpriteSet s) {
            return new Provider(s, Behavior.LINK);
        }

        public static Provider flame(SpriteSet s) {
            return new Provider(s, Behavior.FLAME);
        }

        public static Provider star(SpriteSet s) {
            return new Provider(s, Behavior.STAR);
        }

        public static Provider ring(SpriteSet s) {
            return new Provider(s, Behavior.RING);
        }

        public static Provider wisp(SpriteSet s) {
            return new Provider(s, Behavior.WISP);
        }

        public static Provider smoke(SpriteSet s) {
            return new Provider(s, Behavior.SMOKE);
        }
    }
}
