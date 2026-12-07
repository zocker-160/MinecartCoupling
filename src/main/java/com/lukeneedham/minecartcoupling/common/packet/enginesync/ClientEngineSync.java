package com.lukeneedham.minecartcoupling.common.packet.enginesync;

import com.lukeneedham.minecartcoupling.Mod;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side cache of the engine state sent by the server. Keyed by entity id;
 * the state does not need the entity to exist yet, so no queueing is required.
 * <p>
 * Fuel ticks are interpolated between the periodic server updates so the fuel
 * bar and the GUI gauge move smoothly instead of jumping once a second.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Mod.MOD_ID, value = Side.CLIENT)
public final class ClientEngineSync {

    private static final Map<Integer, State> STATES = new HashMap<>();

    private ClientEngineSync() {
    }

    /**
     * Must be called from the client thread.
     */
    public static void apply(EngineSyncMessage message) {
        STATES.put(message.cartId, new State(message.enabled, message.fuelTicks, message.fuelMax));
    }

    public static State getState(int cartId) {
        return STATES.get(cartId);
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) {
            STATES.clear();
        }
    }

    public static final class State {
        public final boolean enabled;
        private final int fuelTicks;
        private final int fuelMax;
        private final long receivedAt;

        State(boolean enabled, int fuelTicks, int fuelMax) {
            this.enabled = enabled;
            this.fuelTicks = fuelTicks;
            this.fuelMax = fuelMax;
            this.receivedAt = System.currentTimeMillis();
        }

        /**
         * Remaining ticks, compensating for the time since the packet arrived.
         * The server burns exactly one tick per game tick while the engine runs.
         */
        public int getFuelTicksNow() {
            if (!enabled) {
                return fuelTicks;
            }
            long elapsedTicks = (System.currentTimeMillis() - receivedAt) / 50L;
            return (int) Math.max(0L, fuelTicks - elapsedTicks);
        }

        public float getFraction() {
            if (fuelMax <= 0) {
                return 0.0F;
            }
            return MathHelper.clamp(getFuelTicksNow() / (float) fuelMax, 0.0F, 1.0F);
        }
    }
}
