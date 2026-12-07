package com.lukeneedham.minecartcoupling.common.packet.couplingsync;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

import java.util.UUID;

/**
 * Carries the full, authoritative coupling state of a single minecart.
 * <p>
 * The server sends this whenever a coupling changes and whenever a player starts
 * tracking a minecart, so the client never has to guess and can simply apply the
 * state it receives. A nil UUID ({@code 0}) means the coupling slot is empty.
 */
public class CouplingSyncMessage implements IMessage {

    private static final UUID NIL = new UUID(0L, 0L);

    public int cartId;
    public long couplingAHigh;
    public long couplingALow;
    public long couplingBHigh;
    public long couplingBLow;

    public CouplingSyncMessage() {
    }

    public CouplingSyncMessage(int cartId, UUID couplingA, UUID couplingB) {
        this.cartId = cartId;
        this.couplingAHigh = couplingA == null ? 0L : couplingA.getMostSignificantBits();
        this.couplingALow = couplingA == null ? 0L : couplingA.getLeastSignificantBits();
        this.couplingBHigh = couplingB == null ? 0L : couplingB.getMostSignificantBits();
        this.couplingBLow = couplingB == null ? 0L : couplingB.getLeastSignificantBits();
    }

    public UUID getCouplingA() {
        return new UUID(couplingAHigh, couplingALow);
    }

    public UUID getCouplingB() {
        return new UUID(couplingBHigh, couplingBLow);
    }

    public static UUID nil() {
        return NIL;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        cartId = buf.readInt();
        couplingAHigh = buf.readLong();
        couplingALow = buf.readLong();
        couplingBHigh = buf.readLong();
        couplingBLow = buf.readLong();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(cartId);
        buf.writeLong(couplingAHigh);
        buf.writeLong(couplingALow);
        buf.writeLong(couplingBHigh);
        buf.writeLong(couplingBLow);
    }
}
