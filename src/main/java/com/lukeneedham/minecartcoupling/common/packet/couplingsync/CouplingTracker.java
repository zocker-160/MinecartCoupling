package com.lukeneedham.minecartcoupling.common.packet.couplingsync;

import com.lukeneedham.minecartcoupling.Mod;
import com.lukeneedham.minecartcoupling.common.carts.coupling.CouplingsDao;
import com.lukeneedham.minecartcoupling.common.carts.engine.EngineData;
import com.lukeneedham.minecartcoupling.common.packet.ClientServerCommunication;
import com.lukeneedham.minecartcoupling.common.packet.enginesync.EngineSyncMessage;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Server side.
 * <p>
 * Coupling changes are pushed to everyone tracking the affected cart, but a
 * player that starts tracking a cart (login, dimension change, walking back
 * into range) has never received its state. This sends the full state once
 * whenever tracking begins, so couplings are visible immediately everywhere.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = Mod.MOD_ID)
public final class CouplingTracker {

    private CouplingTracker() {
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        // StartTracking has two entities: the player that begins tracking and
        // the target entity being tracked. getEntity() returns the player,
        // getTarget() the tracked entity, so the cart has to be read from
        // getTarget() — otherwise nothing is ever sent to newly tracking
        // players (login, dimension change, walking back into range).
        if (!(event.getTarget() instanceof EntityMinecart)) {
            return;
        }
        if (!(event.getEntityPlayer() instanceof EntityPlayerMP)) {
            return;
        }
        EntityMinecart cart = (EntityMinecart) event.getTarget();
        if (cart.world == null || cart.world.isRemote) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityPlayer();
        CouplingsDao dao = CouplingsDao.SERVER_INSTANCE;
        ClientServerCommunication.sendCouplingSyncTo(
                new CouplingSyncMessage(cart.getEntityId(), dao.getCouplingA(cart), dao.getCouplingB(cart)),
                player
        );

        if (cart instanceof EntityMinecartFurnace) {
            ClientServerCommunication.sendEngineSyncTo(
                    new EngineSyncMessage(
                            cart.getEntityId(),
                            EngineData.isEnabled(cart),
                            EngineData.getFuelTicks(cart),
                            EngineData.getFuelMax(cart)
                    ),
                    player
            );
        }
    }
}
