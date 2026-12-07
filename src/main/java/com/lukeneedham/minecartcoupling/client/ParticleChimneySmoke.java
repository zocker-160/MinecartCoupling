package com.lukeneedham.minecartcoupling.client;

import net.minecraft.client.particle.ParticleSmokeNormal;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * A chimney smoke puff with an exact initial velocity and lifetime.
 * <p>
 * The vanilla smoke particle's constructors are inaccessible outside its
 * package, so this tiny subclass exposes one. The velocity arguments become
 * the particle's motion directly, which lets the chimney smoke be tuned
 * freely instead of relying on the packet-based spawn path.
 */
@SideOnly(Side.CLIENT)
public class ParticleChimneySmoke extends ParticleSmokeNormal {

    public ParticleChimneySmoke(World world, double x, double y, double z,
                                double motionX, double motionY, double motionZ,
                                float scale, float lifeMultiplier) {
        super(world, x, y, z, motionX, motionY, motionZ, scale);
        this.particleMaxAge = (int) (this.particleMaxAge * lifeMultiplier);
    }

    /**
     * Recolours the puff after the vanilla constructor randomised it to a
     * light grey. Dark grey makes the smoke read as furnace ash instead of
     * torch smoke.
     */
    public void setAshColor(float shade, float alpha) {
        this.particleRed = shade;
        this.particleGreen = shade;
        this.particleBlue = shade;
        this.particleAlpha = alpha;
    }
}
