package com.lukeneedham.minecartcoupling.common.packet;

import com.lukeneedham.minecartcoupling.Mod;
import com.lukeneedham.minecartcoupling.common.packet.couplingsync.CouplingSyncMessage;
import com.lukeneedham.minecartcoupling.common.packet.enginesync.EngineSyncMessage;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;

/**
 * All outgoing network messages. Only ever called from the server side.
 */
public class ClientServerCommunication {
    public static final SimpleNetworkWrapper channel = NetworkRegistry.INSTANCE.newSimpleChannel(Mod.MOD_ID);

    /**
     * Sends the coupling state of a cart to every player tracking it.
     */
    public static void sendCouplingSync(CouplingSyncMessage message, Entity cart) {
        channel.sendToAllTracking(message, cart);
    }

    /**
     * Sends the coupling state of a cart to one specific player.
     */
    public static void sendCouplingSyncTo(CouplingSyncMessage message, EntityPlayerMP player) {
        channel.sendTo(message, player);
    }

    /**
     * Sends the engine state of a cart to every player tracking it.
     */
    public static void sendEngineSync(EngineSyncMessage message, Entity cart) {
        channel.sendToAllTracking(message, cart);
    }

    /**
     * Sends the engine state of a cart to one specific player.
     */
    public static void sendEngineSyncTo(EngineSyncMessage message, EntityPlayerMP player) {
        channel.sendTo(message, player);
    }
}
