package com.lukeneedham.minecartcoupling.client;

import com.lukeneedham.minecartcoupling.Mod;
import com.lukeneedham.minecartcoupling.common.packet.enginesync.ClientEngineSync;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.Random;

/**
 * Chimney smoke of a running furnace cart engine, drawn on the client.
 * <p>
 * The server cannot do this reliably in 1.12: the velocity flavour of
 * {@code World.spawnParticle} only dispatches to world event listeners, and a
 * server world has none that sends packets (vanilla itself uses a separate
 * overload for server particles). Spawning here also allows choosing the
 * colour, which the server particle packet cannot carry: the engine smokes a
 * dark grey that fits the dark furnace texture.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Mod.MOD_ID, value = Side.CLIENT)
public final class ClientSmokeHandler {

    /** Dark grey smoke, matching the furnace texture. */
    private static final float SMOKE_SHADE = 0.16F;

    /** Mostly opaque, so the puffs read against bright backgrounds. */
    private static final float SMOKE_ALPHA = 0.85F;

    private ClientSmokeHandler() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || mc.effectRenderer == null || mc.isGamePaused()) {
            return;
        }

        for (Entity entity : mc.world.loadedEntityList) {
            if (!(entity instanceof EntityMinecartFurnace)) {
                continue;
            }
            EntityMinecartFurnace cart = (EntityMinecartFurnace) entity;
            ClientEngineSync.State state = ClientEngineSync.getState(cart.getEntityId());
            if (state == null || !state.enabled || state.getFuelTicksNow() <= 0) {
                continue;
            }
            spawnExhaust(mc, cart);
        }
    }

    /**
     * A steady trickle of small puffs with an occasional larger one, leaving
     * the chimney mouth above the furnace. Spawned at the cart's interpolated
     * position, so the smoke leaves the chimney where the player currently
     * sees it, not where the last network update put it.
     */
    private static void spawnExhaust(Minecraft mc, EntityMinecartFurnace cart) {
        World world = cart.world;
        Random rand = world.rand;
        float partialTicks = mc.getRenderPartialTicks();
        double x = cart.lastTickPosX + (cart.posX - cart.lastTickPosX) * partialTicks
                + (rand.nextDouble() - 0.5) * 0.10;
        double y = cart.lastTickPosY + (cart.posY - cart.lastTickPosY) * partialTicks
                + 1.22 + rand.nextDouble() * 0.05;
        double z = cart.lastTickPosZ + (cart.posZ - cart.lastTickPosZ) * partialTicks
                + (rand.nextDouble() - 0.5) * 0.10;

        if (cart.ticksExisted % 2 == 0) {
            ParticleChimneySmoke puff = new ParticleChimneySmoke(
                    world, x, y, z,
                    (rand.nextDouble() - 0.5) * 0.006,
                    0.04 + rand.nextDouble() * 0.02,
                    (rand.nextDouble() - 0.5) * 0.006,
                    1.0F, 1.6F);
            puff.setAshColor(smokeShade(rand), SMOKE_ALPHA);
            mc.effectRenderer.addEffect(puff);
        }
        if (cart.ticksExisted % 10 == 0) {
            ParticleChimneySmoke puff = new ParticleChimneySmoke(
                    world, x, y + 0.02, z,
                    (rand.nextDouble() - 0.5) * 0.008,
                    0.05 + rand.nextDouble() * 0.02,
                    (rand.nextDouble() - 0.5) * 0.008,
                    1.8F, 2.5F);
            puff.setAshColor(smokeShade(rand), SMOKE_ALPHA);
            mc.effectRenderer.addEffect(puff);
        }
    }

    private static float smokeShade(Random rand) {
        return SMOKE_SHADE + rand.nextFloat() * 0.06F;
    }
}
