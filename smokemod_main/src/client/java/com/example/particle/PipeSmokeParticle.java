package com.example.particle;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.DefaultParticleType;

/** A fixed-size version of the cosy campfire smoke for the filled pipe. */
public final class PipeSmokeParticle extends SpriteBillboardParticle {
    private static final float START_SCALE = 0.20f;
    private final SpriteProvider sprites;

    private PipeSmokeParticle(ClientWorld world, double x, double y, double z,
                              double velocityX, double velocityY, double velocityZ,
                              SpriteProvider sprites) {
        super(world, x, y, z, velocityX, velocityY, velocityZ);
        this.sprites = sprites;
        this.velocityX = velocityX;
        this.velocityY = Math.max(0.012, velocityY);
        this.velocityZ = velocityZ;
        this.velocityMultiplier = 0.96f;
        this.gravityStrength = 0.0f;
        this.scale = START_SCALE;
        this.maxAge = 50;
        this.alpha = 0.72f;
        this.setSpriteForAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float progress = (float) age / maxAge;
        scale = START_SCALE + progress * 0.10f;
        alpha = 0.72f * (1.0f - progress * progress);
        if (!dead) setSpriteForAge(sprites);
    }

    @Override
    public ParticleTextureSheet getType() {
        return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static final class Factory implements ParticleFactory<DefaultParticleType> {
        private final SpriteProvider sprites;

        public Factory(SpriteProvider sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(DefaultParticleType type, ClientWorld world,
                                       double x, double y, double z,
                                       double velocityX, double velocityY, double velocityZ) {
            return new PipeSmokeParticle(world, x, y, z, velocityX, velocityY, velocityZ, sprites);
        }
    }
}
