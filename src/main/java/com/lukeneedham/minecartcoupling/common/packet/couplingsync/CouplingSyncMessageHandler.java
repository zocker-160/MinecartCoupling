package com.lukeneedham.minecartcoupling.common.packet.couplingsync;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Client side.
 * <p>
 * Network packets arrive on the netty thread; world data may only be touched from
 * the client thread, so everything is handed over via {@code addScheduledTask}.
 */
public class CouplingSyncMessageHandler implements IMessageHandler<CouplingSyncMessage, IMessage> {

    @Override
    public IMessage onMessage(CouplingSyncMessage message, MessageContext ctx) {
        Minecraft.getMinecraft().addScheduledTask(() -> ClientCouplingSync.applyOrQueue(message));
        return null;
    }
}
