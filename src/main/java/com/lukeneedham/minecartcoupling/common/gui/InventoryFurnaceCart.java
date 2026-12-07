package com.lukeneedham.minecartcoupling.common.gui;

import com.lukeneedham.minecartcoupling.common.carts.engine.EngineData;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

/**
 * The single fuel slot of a furnace minecart, backed directly by the cart's
 * persistent engine data instead of a tile entity.
 * <p>
 * Every mutation writes through to the cart and pushes a fresh engine state to
 * the clients, so the GUI, the fuel bar above the cart and the engine physics
 * always agree.
 */
public class InventoryFurnaceCart implements IInventory {

    private static final int SIZE = 1;
    private static final int STACK_LIMIT = 64;
    private static final double MAX_USE_DISTANCE_SQ = 64.0;

    private final EntityMinecartFurnace cart;

    public InventoryFurnaceCart(EntityMinecartFurnace cart) {
        this.cart = cart;
    }

    @Override
    public int getSizeInventory() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        return EngineData.getFuelStack(cart).isEmpty();
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        if (index != 0) {
            return ItemStack.EMPTY;
        }
        return EngineData.getFuelStack(cart);
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        if (index != 0 || count <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = EngineData.getFuelStack(cart);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemStack taken;
        if (stack.getCount() <= count) {
            taken = stack;
            EngineData.setFuelStack(cart, ItemStack.EMPTY);
        } else {
            taken = stack.splitStack(count);
            EngineData.setFuelStack(cart, stack);
        }
        EngineData.sendSync(cart);
        return taken;
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        if (index != 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = EngineData.getFuelStack(cart);
        EngineData.setFuelStack(cart, ItemStack.EMPTY);
        EngineData.sendSync(cart);
        return stack;
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        if (index != 0) {
            return;
        }
        EngineData.setFuelStack(cart, stack);
        EngineData.sendSync(cart);
    }

    @Override
    public int getInventoryStackLimit() {
        return STACK_LIMIT;
    }

    @Override
    public void markDirty() {
        // Slot contents are written through to the cart immediately by the
        // methods above; there is no separate dirty state to flush.
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        return cart.isEntityAlive()
                && player.getDistanceSq(cart.posX, cart.posY, cart.posZ) <= MAX_USE_DISTANCE_SQ;
    }

    @Override
    public void openInventory(EntityPlayer player) {
    }

    @Override
    public void closeInventory(EntityPlayer player) {
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack stack) {
        return index == 0 && EngineData.isFuel(stack);
    }

    @Override
    public int getField(int id) {
        switch (id) {
            case 0:
                return EngineData.getFuelTicks(cart);
            case 1:
                return EngineData.getFuelMax(cart);
            default:
                return 0;
        }
    }

    @Override
    public void setField(int id, int value) {
        // Engine values are server-authoritative and sent via EngineSyncMessage.
    }

    @Override
    public int getFieldCount() {
        return 2;
    }

    @Override
    public void clear() {
        EngineData.setFuelStack(cart, ItemStack.EMPTY);
        EngineData.sendSync(cart);
    }

    @Override
    public String getName() {
        return "Furnace Minecart";
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TextComponentTranslation("gui.minecartcoupling.furnace_cart");
    }
}
