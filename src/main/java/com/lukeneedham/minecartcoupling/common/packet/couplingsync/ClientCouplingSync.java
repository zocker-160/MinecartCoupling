package com.lukeneedham.minecartcoupling.common.packet.couplingsync;

import com.lukeneedham.minecartcoupling.Mod;
import com.lukeneedham.minecartcoupling.common.carts.coupling.CouplingsDao;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Client side.
 * <p>
 * Applies the authoritative coupling state sent by the server. State can arrive
 * before the cart it belongs to exists on the client (spawn packets and mod
 * packets are processed in arrival order, but tracking may start and stop at any
 * time), so anything that cannot be applied immediately is queued and applied as
 * soon as the cart joins the world. Queued state is tied to the world it was
 * received in, so it can never leak into another dimension.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Mod.MOD_ID, value = Side.CLIENT)
public final class ClientCouplingSync {

    private static final int MAX_PENDING = 256;

    private static final LinkedHashMap<Integer, PendingSync> pending = new LinkedHashMap<>();

    private ClientCouplingSync() {
    }

    /**
     * Must be called from the client thread.
     */
    public static void applyOrQueue(CouplingSyncMessage message) {
        WorldClient world = Minecraft.getMinecraft().world;
        if (world == null) {
            // Disconnecting; there is no world this state could ever belong to.
            return;
        }
        Entity entity = world.getEntityByID(message.cartId);
        if (entity instanceof EntityMinecart) {
            apply((EntityMinecart) entity, message);
        } else {
            queue(world, message);
        }
    }

    private static void apply(EntityMinecart cart, CouplingSyncMessage message) {
        CouplingsDao.CLIENT_INSTANCE.applyCouplingState(cart, message.getCouplingA(), message.getCouplingB());
    }

    private static void queue(World world, CouplingSyncMessage message) {
        if (pending.size() >= MAX_PENDING) {
            Iterator<Map.Entry<Integer, PendingSync>> iterator = pending.entrySet().iterator();
            iterator.next();
            iterator.remove();
        }
        pending.put(message.cartId, new PendingSync(world, message));
    }

    @SubscribeEvent
    public static void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (pending.isEmpty() || !event.getWorld().isRemote) {
            return;
        }
        Entity entity = event.getEntity();
        if (!(entity instanceof EntityMinecart)) {
            return;
        }
        PendingSync pendingSync = pending.get(entity.getEntityId());
        if (pendingSync != null && pendingSync.world == event.getWorld()) {
            pending.remove(entity.getEntityId());
            apply((EntityMinecart) entity, pendingSync.message);
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (!event.getWorld().isRemote) {
            return;
        }
        pending.clear();
    }

    private static final class PendingSync {
        final World world;
        final CouplingSyncMessage message;

        PendingSync(World world, CouplingSyncMessage message) {
            this.world = world;
            this.message = message;
        }
    }
}
