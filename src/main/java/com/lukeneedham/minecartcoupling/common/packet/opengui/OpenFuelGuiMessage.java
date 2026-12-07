package com.lukeneedham.minecartcoupling.common.packet.opengui;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

/**
 * Client to server request to open the fuel GUI of a furnace minecart.
 * <p>
 * The keybind needs this because sneak-right-click is not usable while riding:
 * shift dismounts the player before the cart is interacted with.
 */
public class OpenFuelGuiMessage implements IMessage {

    private int cartId;

    public OpenFuelGuiMessage() {
    }

    public OpenFuelGuiMessage(int cartId) {
        this.cartId = cartId;
    }

    public int getCartId() {
        return cartId;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        cartId = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(cartId);
    }
}
