package com.zurrtum.create.client;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.WritableRegistry;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleOptions;
import com.zurrtum.create.client.infrastructure.particle.*;
import net.minecraft.client.particle.ParticleResources;

import static com.zurrtum.create.AllParticleTypes.*;

public class AllParticleTypes {
    public static void register() {
        register(ROTATION_INDICATOR, RotationIndicatorParticle.Factory::new);
        register(AIR_FLOW, AirFlowParticle.Factory::new);
        register(AIR, AirParticle.Factory::new);
        register(STEAM_JET, SteamJetParticle.Factory::new);
        register(CUBE, new CubeParticle.Factory());
        register(FLUID_PARTICLE, new FluidParticle.Factory());
        register(BASIN_FLUID, new BasinFluidParticle.Factory());
        register(WIFI, BasicParticleFactory::wifi);
        register(SOUL, BasicParticleFactory::soul);
        register(SOUL_BASE, BasicParticleFactory::soulBase);
        register(SOUL_PERIMETER, BasicParticleFactory::soul);
        register(SOUL_EXPANDING_PERIMETER, BasicParticleFactory::soul);
    }

    private static <T extends ParticleOptions> void register(ParticleType<T> type, ParticleProvider<T> provider) {
        ParticleResources.register(registry(), type, provider);
    }

    private static <T extends ParticleOptions> void register(
        ParticleType<T> type,
        ParticleResources.SpriteParticleRegistration<T> provider
    ) {
        ParticleResources.register(registry(), type, provider);
    }

    private static WritableRegistry<ParticleProvider<?>> registry() {
        return (WritableRegistry<ParticleProvider<?>>) BuiltInClientRegistries.PARTICLE_PROVIDER;
    }
}
