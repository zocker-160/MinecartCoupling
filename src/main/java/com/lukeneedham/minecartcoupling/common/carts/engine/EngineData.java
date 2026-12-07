package com.lukeneedham.minecartcoupling.common.carts.engine;

import com.lukeneedham.minecartcoupling.common.packet.ClientServerCommunication;
import com.lukeneedham.minecartcoupling.common.packet.enginesync.EngineSyncMessage;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityFurnace;

/**
 * Persistent engine state of a furnace minecart.
 * <p>
 * The vanilla furnace minecart only stores a private fuel counter and a
 * world-space push vector. That vector is fixed when the cart is fuelled and is
 * thrown away as soon as it points against the cart's motion, which is why a
 * vanilla furnace cart stops at the first sharp turn. This class stores an
 * independent fuel buffer and a heading instead, and the engine drives the cart
 * itself (see {@link FurnaceEngineHandler}).
 * <p>
 * Everything lives in the cart's Forge data, so it is saved with the entity and
 * survives world reloads.
 */
public final class EngineData {

    private static final String ENABLED = "CouplingEngineEnabled";
    private static final String FUEL_TICKS = "CouplingEngineFuelTicks";
    private static final String FUEL_MAX = "CouplingEngineFuelMax";
    private static final String HEADING_X = "CouplingEngineHeadingX";
    private static final String HEADING_Z = "CouplingEngineHeadingZ";
    private static final String FUEL_STACK = "CouplingEngineFuelStack";

    private EngineData() {
    }

    public static boolean isEngineCart(EntityMinecart cart) {
        return cart instanceof EntityMinecartFurnace;
    }

    public static boolean isEnabled(EntityMinecart cart) {
        return cart.getEntityData().getBoolean(ENABLED);
    }

    public static void setEnabled(EntityMinecart cart, boolean enabled) {
        cart.getEntityData().setBoolean(ENABLED, enabled);
    }

    public static int getFuelTicks(EntityMinecart cart) {
        return cart.getEntityData().getInteger(FUEL_TICKS);
    }

    public static void setFuelTicks(EntityMinecart cart, int ticks) {
        cart.getEntityData().setInteger(FUEL_TICKS, Math.max(0, ticks));
    }

    public static int getFuelMax(EntityMinecart cart) {
        return cart.getEntityData().getInteger(FUEL_MAX);
    }

    public static void setFuelMax(EntityMinecart cart, int ticks) {
        cart.getEntityData().setInteger(FUEL_MAX, Math.max(0, ticks));
    }

    public static double getHeadingX(EntityMinecart cart) {
        return cart.getEntityData().getDouble(HEADING_X);
    }

    public static double getHeadingZ(EntityMinecart cart) {
        return cart.getEntityData().getDouble(HEADING_Z);
    }

    /**
     * Stores a normalised heading. A zero vector is ignored so a cart can never
     * lose its heading completely.
     */
    public static void setHeading(EntityMinecart cart, double x, double z) {
        double length = Math.sqrt(x * x + z * z);
        if (length < 1.0E-6) {
            return;
        }
        NBTTagCompound data = cart.getEntityData();
        data.setDouble(HEADING_X, x / length);
        data.setDouble(HEADING_Z, z / length);
    }

    public static ItemStack getFuelStack(EntityMinecart cart) {
        NBTTagCompound data = cart.getEntityData();
        if (!data.hasKey(FUEL_STACK, 10)) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(data.getCompoundTag(FUEL_STACK));
    }

    public static void setFuelStack(EntityMinecart cart, ItemStack stack) {
        NBTTagCompound data = cart.getEntityData();
        if (stack == null || stack.isEmpty()) {
            data.removeTag(FUEL_STACK);
        } else {
            data.setTag(FUEL_STACK, stack.copy().writeToNBT(new NBTTagCompound()));
        }
    }

    /**
     * Any item a vanilla furnace would accept as fuel.
     */
    public static boolean isFuel(ItemStack stack) {
        return stack != null && !stack.isEmpty() && TileEntityFurnace.getItemBurnTime(stack) > 0;
    }

    /**
     * Consumes one item from the fuel slot and returns its burn time, or 0 when
     * there is nothing to burn. Container items (for example the bucket left
     * behind by a lava bucket) are dropped at the cart so they cannot clog the
     * fuel slot.
     */
    public static int consumeFuel(EntityMinecart cart) {
        ItemStack stack = getFuelStack(cart);
        if (!isFuel(stack)) {
            return 0;
        }

        int burnTime = TileEntityFurnace.getItemBurnTime(stack);
        Item item = stack.getItem();
        ItemStack container = item.hasContainerItem(stack) ? item.getContainerItem(stack) : ItemStack.EMPTY;

        stack.shrink(1);
        setFuelStack(cart, stack);
        if (!container.isEmpty()) {
            cart.entityDropItem(container, 0.5F);
        }
        return burnTime;
    }

    /**
     * Pushes the authoritative engine state to everyone tracking the cart.
     * Server side only; a no-op on the client.
     */
    public static void sendSync(EntityMinecart cart) {
        if (cart.world == null || cart.world.isRemote) {
            return;
        }
        ClientServerCommunication.sendEngineSync(
                new EngineSyncMessage(
                        cart.getEntityId(),
                        isEnabled(cart),
                        getFuelTicks(cart),
                        getFuelMax(cart)
                ),
                cart
        );
    }
}
