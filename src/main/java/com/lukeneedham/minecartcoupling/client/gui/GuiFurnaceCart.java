package com.lukeneedham.minecartcoupling.client.gui;

import com.lukeneedham.minecartcoupling.common.gui.ContainerFurnaceCart;
import com.lukeneedham.minecartcoupling.common.packet.enginesync.ClientEngineSync;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Collections;

/**
 * Fuel GUI of the furnace minecart.
 * <p>
 * Drawn as a flat panel rather than a texture so it matches the mod's simple
 * style. The engine state comes from {@link ClientEngineSync} (pushed by the
 * server), while the fuel slot is a normal container slot.
 */
@SideOnly(Side.CLIENT)
public class GuiFurnaceCart extends GuiContainer {

    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 166;

    private static final int FLAME_X = 57;
    private static final int FLAME_Y = 36;
    private static final int FLAME_SIZE = 13;

    private static final int COLOR_BORDER = 0xFF373737;
    private static final int COLOR_PANEL = 0xFFC6C6C6;
    private static final int COLOR_MACHINE_BACK = 0xFF9B9B9B;
    private static final int COLOR_MACHINE_FRONT = 0xFFB0B0B0;
    private static final int COLOR_SLOT_BACK = 0xFF8B8B8B;
    private static final int COLOR_GAUGE_BACK = 0xFF2B2B2B;
    private static final int COLOR_FLAME = 0xFFFF9A00;
    private static final int COLOR_FLAME_TOP = 0xFFFFD84A;
    private static final int COLOR_FLAME_OFF = 0xFF607D8B;
    private static final int COLOR_FLAME_EMPTY = 0xFFD32F2F;

    private static final int COLOR_TEXT = 0x404040;
    private static final int COLOR_ON = 0xFF1B7F1B;
    private static final int COLOR_OFF = 0xFF9B2222;

    private final EntityMinecartFurnace cart;

    public GuiFurnaceCart(InventoryPlayer playerInventory, EntityMinecartFurnace cart) {
        super(new ContainerFurnaceCart(playerInventory, new InventoryBasic("Furnace Minecart", false, 1)));
        this.cart = cart;
        this.xSize = PANEL_WIDTH;
        this.ySize = PANEL_HEIGHT;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);

        if (isMouseOver(mouseX, mouseY, this.guiLeft + FLAME_X - 1, this.guiTop + FLAME_Y - 1,
                FLAME_SIZE + 2, FLAME_SIZE + 2)) {
            this.drawHoveringText(
                    Collections.singletonList(I18n.format("gui.minecartcoupling.fuel_seconds", getFuelSeconds())),
                    mouseX, mouseY
            );
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        int x = this.guiLeft;
        int y = this.guiTop;

        // Window border and flat body.
        drawRect(x - 1, y - 1, x + this.xSize + 1, y + this.ySize + 1, COLOR_BORDER);
        drawRect(x, y, x + this.xSize, y + this.ySize, COLOR_PANEL);

        // Recessed machine area.
        drawRect(x + 5, y + 5, x + this.xSize - 5, y + 76, COLOR_BORDER);
        drawRect(x + 6, y + 6, x + this.xSize - 6, y + 75, COLOR_MACHINE_BACK);
        drawRect(x + 7, y + 7, x + this.xSize - 7, y + 74, COLOR_MACHINE_FRONT);

        // Fuel slot well.
        drawSlotWell(x + 56, y + 53);

        // Player inventory wells, so the slot positions are visible without a
        // background texture.
        for (int i = 1; i < this.inventorySlots.inventorySlots.size(); i++) {
            Slot slot = this.inventorySlots.inventorySlots.get(i);
            drawSlotWell(x + slot.xPos, y + slot.yPos);
        }

        drawFuelGauge(x, y);
    }

    private static void drawSlotWell(int x, int y) {
        drawRect(x - 1, y - 1, x + 17, y + 17, COLOR_BORDER);
        drawRect(x, y, x + 16, y + 16, COLOR_SLOT_BACK);
    }

    private void drawFuelGauge(int x, int y) {
        int gaugeX = x + FLAME_X;
        int gaugeY = y + FLAME_Y;

        drawRect(gaugeX - 1, gaugeY - 1, gaugeX + FLAME_SIZE + 1, gaugeY + FLAME_SIZE + 1, COLOR_BORDER);
        drawRect(gaugeX, gaugeY, gaugeX + FLAME_SIZE, gaugeY + FLAME_SIZE, COLOR_GAUGE_BACK);

        ClientEngineSync.State state = ClientEngineSync.getState(cart.getEntityId());
        boolean enabled = state != null && state.enabled;
        float fraction = state == null ? 0.0F : state.getFraction();

        if (fraction > 0.0F) {
            int height = Math.max(1, Math.round(FLAME_SIZE * fraction));
            int bottom = gaugeY + FLAME_SIZE;
            int top = bottom - height;

            if (enabled) {
                // A small gradient makes the gauge read as a flame.
                int split = top + height / 3;
                drawRect(gaugeX, split, gaugeX + FLAME_SIZE, bottom, COLOR_FLAME);
                drawRect(gaugeX, top, gaugeX + FLAME_SIZE, split, COLOR_FLAME_TOP);
            } else {
                drawRect(gaugeX, top, gaugeX + FLAME_SIZE, bottom, COLOR_FLAME_OFF);
            }
        } else if (enabled) {
            // Engine is armed but out of fuel: show a red sliver.
            drawRect(gaugeX, gaugeY + FLAME_SIZE - 2, gaugeX + FLAME_SIZE, gaugeY + FLAME_SIZE, COLOR_FLAME_EMPTY);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = I18n.format("gui.minecartcoupling.furnace_cart");
        this.fontRenderer.drawString(title, 8, 6, COLOR_TEXT);

        ClientEngineSync.State state = ClientEngineSync.getState(cart.getEntityId());
        boolean enabled = state != null && state.enabled;

        String status = I18n.format(enabled
                ? "gui.minecartcoupling.engine_on"
                : "gui.minecartcoupling.engine_off");
        this.fontRenderer.drawString(status, 80, 30, enabled ? COLOR_ON : COLOR_OFF);

        this.fontRenderer.drawString(
                I18n.format("gui.minecartcoupling.fuel_seconds", getFuelSeconds()),
                80, 42, COLOR_TEXT
        );
    }

    private int getFuelSeconds() {
        ClientEngineSync.State state = ClientEngineSync.getState(cart.getEntityId());
        if (state == null) {
            return 0;
        }
        return state.getFuelTicksNow() / 20;
    }

    private static boolean isMouseOver(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
