package com.cosmocraft.core;

import java.util.function.Supplier;

import com.cosmocraft.Cosmocraft;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Cosmocraft particles. They all share {@link Options} (color, size, lifetime, gravity) and are drawn
 * with additive blending at full brightness, so Cosmo glows like in the anime.
 */
public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, Cosmocraft.MODID);

    /** Soft round glow. */
    public static final Supplier<Type> GLOW = register("glow");
    /** Four-point sparkle. */
    public static final Supplier<Type> SPARK = register("spark");
    /** Feather of light (Pegasus). */
    public static final Supplier<Type> FEATHER = register("feather");
    /** Ice crystal shard (Cygnus). */
    public static final Supplier<Type> CRYSTAL = register("crystal");
    /** Chain link (Andromeda). */
    public static final Supplier<Type> LINK = register("link");
    /** Flame tongue (Phoenix). */
    public static final Supplier<Type> FLAME = register("flame");
    /** Five-point star (Gold, constellations). */
    public static final Supplier<Type> STAR = register("star");
    /** Ring that grows (impacts, shockwaves). */
    public static final Supplier<Type> RING = register("ring");
    /** Tongue of the Cosmo aura: turbulent flame-smoke rising, added as light. */
    public static final Supplier<Type> COSMO_WISP = register("cosmo_wisp");
    /** The darker body of the aura (drawn over, not added), for the depth of the flames. */
    public static final Supplier<Type> COSMO_SMOKE = register("cosmo_smoke");

    private ModParticles() {}

    private static Supplier<Type> register(String name) {
        return PARTICLES.register(name, Type::new);
    }

    public static void register(IEventBus bus) {
        PARTICLES.register(bus);
    }

    /** One particle type of the mod. */
    public static final class Type extends ParticleType<Options> {
        private final MapCodec<Options> codec;
        private final StreamCodec<RegistryFriendlyByteBuf, Options> streamCodec;

        public Type() {
            super(true);
            codec = RecordCodecBuilder.mapCodec(i -> i.group(
                    Codec.INT.fieldOf("color").forGetter(Options::color),
                    Codec.FLOAT.fieldOf("scale").forGetter(Options::scale),
                    Codec.INT.optionalFieldOf("lifetime", 0).forGetter(Options::lifetime),
                    Codec.FLOAT.optionalFieldOf("gravity", 0f).forGetter(Options::gravity)
            ).apply(i, (c, s, l, g) -> new Options(this, c, s, l, g)));
            streamCodec = StreamCodec.composite(
                    ByteBufCodecs.INT, Options::color,
                    ByteBufCodecs.FLOAT, Options::scale,
                    ByteBufCodecs.VAR_INT, Options::lifetime,
                    ByteBufCodecs.FLOAT, Options::gravity,
                    (c, s, l, g) -> new Options(this, c, s, l, g));
        }

        @Override
        public MapCodec<Options> codec() {
            return codec;
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, Options> streamCodec() {
            return streamCodec;
        }
    }

    /**
     * @param color    RGB
     * @param scale    1 = normal size
     * @param lifetime ticks (0 = default of the type)
     * @param gravity  positive falls, negative rises
     */
    public record Options(Type type, int color, float scale, int lifetime, float gravity) implements ParticleOptions {
        @Override
        public ParticleType<?> getType() {
            return type;
        }
    }
}
