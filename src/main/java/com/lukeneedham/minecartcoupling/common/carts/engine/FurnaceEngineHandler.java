package com.lukeneedham.minecartcoupling.common.carts.engine;

import com.lukeneedham.minecartcoupling.common.carts.Train;
import com.lukeneedham.minecartcoupling.common.config.EngineConfig;
import com.lukeneedham.minecartcoupling.common.util.CartTools;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraftforge.event.entity.minecart.MinecartUpdateEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Server side engine physics and fuel handling for furnace minecarts.
 * <p>
 * While the engine is switched on, every cart of the train is moved at a fixed
 * speed along its own direction of travel. Projecting the velocity onto the rail
 * is still done by vanilla's {@code moveAlongTrack}, so the train follows curves
 * normally, but none of vanilla's turn penalties or the furnace cart's fixed
 * world-space push vector can slow it down or stop it.
 * <p>
 * {@code MinecartUpdateEvent} fires at the end of {@code EntityMinecart.onUpdate}
 * and is used to tick the engine's own fuel buffer. The velocity is applied at
 * the end of the world tick, after every cart has updated, so coupling forces
 * cannot change the train's speed after the engine has driven it.
 */
public final class FurnaceEngineHandler {

    /** Below this the cart's direction of travel is considered unknown. */
    private static final double MIN_MOTION = 0.02;

    private static final FurnaceEngineHandler INSTANCE = new FurnaceEngineHandler();

    private FurnaceEngineHandler() {
    }

    public static FurnaceEngineHandler getInstance() {
        return INSTANCE;
    }

    @SubscribeEvent(priority = net.minecraftforge.fml.common.eventhandler.EventPriority.LOWEST)
    public void onMinecartUpdate(MinecartUpdateEvent event) {
        EntityMinecart cart = event.getMinecart();
        if (!EngineData.isEngineCart(cart) || cart.world == null || cart.world.isRemote) {
            return;
        }
        if (!EngineData.isEnabled(cart)) {
            return;
        }

        int fuel = EngineData.getFuelTicks(cart);
        if (fuel <= 0) {
            int burnTime = EngineData.consumeFuel(cart);
            if (burnTime > 0) {
                fuel = burnTime;
                EngineData.setFuelTicks(cart, fuel);
                EngineData.setFuelMax(cart, burnTime);
                EngineData.sendSync(cart);
            }
        }

        if (fuel <= 0) {
            // Engine is armed but has nothing to burn.
            return;
        }

        fuel--;
        EngineData.setFuelTicks(cart, fuel);
        if (fuel <= 0 || fuel % 20 == 0) {
            EngineData.sendSync(cart);
        }
    }

    /**
     * Drives every running engine after all entities of the world have updated.
     * <p>
     * Doing this from {@code MinecartUpdateEvent} is not enough: a coupled helper
     * cart updates after the engine, and its coupling physics would add spring
     * and damping forces to the engine again, so the train would speed up beyond
     * the target or slow down in turns. Running at the end of the world tick
     * guarantees the engine has the final say over every cart's velocity.
     */
    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world == null || event.world.isRemote) {
            return;
        }

        for (Entity entity : event.world.loadedEntityList) {
            if (!(entity instanceof EntityMinecartFurnace)) {
                continue;
            }
            EntityMinecartFurnace engine = (EntityMinecartFurnace) entity;
            if (!engine.isEntityAlive() || !EngineData.isEnabled(engine) || EngineData.getFuelTicks(engine) <= 0) {
                continue;
            }
            driveTrain(engine);
        }
    }

    private void driveTrain(EntityMinecart engine) {
        double headingX;
        double headingZ;

        double engineMotionX = engine.motionX;
        double engineMotionZ = engine.motionZ;
        double length = Math.sqrt(engineMotionX * engineMotionX + engineMotionZ * engineMotionZ);
        if (length > MIN_MOTION) {
            headingX = engineMotionX / length;
            headingZ = engineMotionZ / length;
            EngineData.setHeading(engine, headingX, headingZ);
        } else {
            headingX = EngineData.getHeadingX(engine);
            headingZ = EngineData.getHeadingZ(engine);
            if (headingX * headingX + headingZ * headingZ < 1.0E-6) {
                double yaw = Math.toRadians(engine.rotationYaw);
                headingX = -Math.sin(yaw);
                headingZ = Math.cos(yaw);
                EngineData.setHeading(engine, headingX, headingZ);
            }
        }

        Optional<Train> trainOptional = Train.get(engine);
        if (!trainOptional.isPresent()) {
            setVelocity(engine, headingX, headingZ);
            return;
        }

        Train train = trainOptional.get();
        List<UUID> carts = train.getUUIDs();
        int engineIndex = carts.indexOf(engine.getPersistentID());
        if (engineIndex < 0) {
            for (EntityMinecart cart : train) {
                setVelocity(cart, headingX, headingZ);
            }
            return;
        }

        for (int i = 0; i < carts.size(); i++) {
            EntityMinecart cart = CartTools.getCartFromUUID(engine.world, carts.get(i));
            if (cart == null || cart.getEntityData().getInteger("Launched") > 0) {
                continue;
            }

            double directionX = cart.motionX;
            double directionZ = cart.motionZ;
            double cartLength = Math.sqrt(directionX * directionX + directionZ * directionZ);

            if (cartLength > MIN_MOTION) {
                // Follow the direction the cart is already rolling. On curves this
                // is the tangent of that cart's own piece of track, which keeps
                // every cart moving the same way around the bend.
                directionX /= cartLength;
                directionZ /= cartLength;
            } else if (i == engineIndex) {
                directionX = headingX;
                directionZ = headingZ;
            } else {
                // Stationary helper cart: take the direction from its neighbour
                // along the chain, then flip it so the whole train rolls the way
                // the engine is pointing.
                int neighbourIndex = i < engineIndex ? i + 1 : i - 1;
                EntityMinecart neighbour = neighbourIndex >= 0 && neighbourIndex < carts.size()
                        ? CartTools.getCartFromUUID(engine.world, carts.get(neighbourIndex))
                        : null;
                if (neighbour != null && neighbour != cart) {
                    directionX = neighbour.posX - cart.posX;
                    directionZ = neighbour.posZ - cart.posZ;
                    cartLength = Math.sqrt(directionX * directionX + directionZ * directionZ);
                    if (cartLength > 1.0E-4) {
                        directionX /= cartLength;
                        directionZ /= cartLength;
                        if (directionX * headingX + directionZ * headingZ < 0.0) {
                            directionX = -directionX;
                            directionZ = -directionZ;
                        }
                    } else {
                        directionX = headingX;
                        directionZ = headingZ;
                    }
                } else {
                    directionX = headingX;
                    directionZ = headingZ;
                }
            }

            setVelocity(cart, directionX, directionZ);
        }
    }

    private static void setVelocity(EntityMinecart cart, double directionX, double directionZ) {
        double speed = EngineConfig.getSpeedBlocksPerTick();
        cart.motionX = directionX * speed;
        cart.motionZ = directionZ * speed;
        // Force a velocity update to the clients. Without this the client-side
        // copy of the cart would only see position corrections every few ticks
        // and visibly stutter behind the server.
        cart.velocityChanged = true;
    }
}
