package com.lukeneedham.minecartcoupling.common.gui;

import com.lukeneedham.minecartcoupling.client.gui.GuiFurnaceCart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

/**
 * Opens the fuel GUI for a furnace minecart. The entity id is passed through
 * Forge's {@code openGui} x coordinate; y and z are unused.
 */
public class ModGuiHandler implements IGuiHandler {

    public static final int FURNACE_CART = 0;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != FURNACE_CART) {
            return null;
        }
        Entity entity = world.getEntityByID(x);
        if (!(entity instanceof EntityMinecartFurnace)) {
            return null;
        }
        return new ContainerFurnaceCart(player.inventory, new InventoryFurnaceCart((EntityMinecartFurnace) entity));
    }

    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != FURNACE_CART) {
            return null;
        }
        Entity entity = world.getEntityByID(x);
        if (!(entity instanceof EntityMinecartFurnace)) {
            return null;
        }
        return new GuiFurnaceCart(player.inventory, (EntityMinecartFurnace) entity);
    }
}
