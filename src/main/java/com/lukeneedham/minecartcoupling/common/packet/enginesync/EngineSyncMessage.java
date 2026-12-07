package com.lukeneedham.minecartcoupling.common.packet.enginesync;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

/**
 * Carries the authoritative engine state of a furnace minecart to the client,
 * which uses it for the in-world fuel bar and the engine GUI.
 */
public class EngineSyncMessage implements IMessage {

    public int cartId;
    public boolean enabled;
    public int fuelTicks;
    public int fuelMax;

    public EngineSyncMessage() {
    }

    public EngineSyncMessage(int cartId, boolean enabled, int fuelTicks, int fuelMax) {
        this.cartId = cartId;
        this.enabled = enabled;
        this.fuelTicks = fuelTicks;
        this.fuelMax = fuelMax;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        cartId = buf.readInt();
        enabled = buf.readBoolean();
        fuelTicks = buf.readInt();
        fuelMax = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(cartId);
        buf.writeBoolean(enabled);
        buf.writeInt(fuelTicks);
        buf.writeInt(fuelMax);
    }
}
