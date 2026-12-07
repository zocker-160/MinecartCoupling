package com.lukeneedham.minecartcoupling.common.packet.enginesync;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Client side. Packet data is applied on the client thread, never on the netty
 * thread.
 */
public class EngineSyncMessageHandler implements IMessageHandler<EngineSyncMessage, IMessage> {

    @Override
    public IMessage onMessage(EngineSyncMessage message, MessageContext ctx) {
        Minecraft.getMinecraft().addScheduledTask(() -> ClientEngineSync.apply(message));
        return null;
    }
}
