package com.lukeneedham.minecartcoupling.common.gui;

import com.lukeneedham.minecartcoupling.common.carts.engine.EngineData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/**
 * Container of the furnace minecart GUI: one fuel slot on top, the player
 * inventory below. Slot positions match the vanilla furnace GUI so the custom
 * flat panel can reuse the familiar layout.
 */
public class ContainerFurnaceCart extends Container {

    private static final int PLAYER_INVENTORY_START = 1;
    private static final int PLAYER_INVENTORY_END = 28;
    private static final int HOTBAR_START = 28;
    private static final int HOTBAR_END = 37;

    private final IInventory fuelInventory;

    public ContainerFurnaceCart(InventoryPlayer playerInventory, IInventory fuelInventory) {
        this.fuelInventory = fuelInventory;

        this.addSlotToContainer(new Slot(fuelInventory, 0, 56, 53) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return EngineData.isFuel(stack);
            }
        });

        for (int row = 0; row < 3; ++row) {
            for (int column = 0; column < 9; ++column) {
                this.addSlotToContainer(new Slot(
                        playerInventory,
                        column + row * 9 + 9,
                        8 + column * 18,
                        84 + row * 18
                ));
            }
        }
        for (int column = 0; column < 9; ++column) {
            this.addSlotToContainer(new Slot(playerInventory, column, 8 + column * 18, 142));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return this.fuelInventory.isUsableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return result;
        }

        ItemStack stack = slot.getStack();
        result = stack.copy();

        if (index == 0) {
            // Fuel slot -> player inventory.
            if (!this.mergeItemStack(stack, PLAYER_INVENTORY_START, HOTBAR_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (EngineData.isFuel(stack)) {
            // Any player slot -> fuel slot.
            if (!this.mergeItemStack(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index < PLAYER_INVENTORY_END) {
            // Main inventory -> hotbar.
            if (!this.mergeItemStack(stack, HOTBAR_START, HOTBAR_END, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Hotbar -> main inventory.
            if (!this.mergeItemStack(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        if (stack.getCount() == result.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return result;
    }
}
