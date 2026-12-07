package com.lukeneedham.minecartcoupling.common.packet.opengui;

import com.lukeneedham.minecartcoupling.Mod;
import com.lukeneedham.minecartcoupling.common.carts.engine.EngineData;
import com.lukeneedham.minecartcoupling.common.gui.ModGuiHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Server side. Validates the requested cart and opens its GUI, so a client
 * cannot open arbitrary containers by sending a forged entity id.
 */
public class OpenFuelGuiMessageHandler implements IMessageHandler<OpenFuelGuiMessage, IMessage> {

    /** Same generous reach the client uses when searching for a cart. */
    private static final double MAX_DISTANCE_SQ = 64.0;

    @Override
    public IMessage onMessage(OpenFuelGuiMessage message, MessageContext ctx) {
        EntityPlayerMP player = ctx.getServerHandler().player;
        player.getServerWorld().addScheduledTask(() -> openGui(player, message.getCartId()));
        return null;
    }

    private static void openGui(EntityPlayerMP player, int cartId) {
        Entity entity = player.world.getEntityByID(cartId);
        if (!(entity instanceof EntityMinecartFurnace)) {
            return;
        }
        EntityMinecartFurnace cart = (EntityMinecartFurnace) entity;
        if (!cart.isEntityAlive() || player.getDistanceSq(cart) > MAX_DISTANCE_SQ) {
            return;
        }

        // Make sure the opening player has the latest engine state for the gauge.
        EngineData.sendSync(cart);
        player.openGui(Mod.instance, ModGuiHandler.FURNACE_CART, cart.world, cart.getEntityId(), 0, 0);
    }
}
