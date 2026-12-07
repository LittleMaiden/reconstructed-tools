package com.reconstructiontools.client;

import com.reconstructiontools.tables.CraftingStationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class CraftingStationScreen extends AbstractContainerScreen<CraftingStationMenu> {
    public CraftingStationScreen(CraftingStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = 73;
        titleLabelX = 29;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        GuiUtil.panel(graphics, x, y, imageWidth, imageHeight);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                GuiUtil.slot(graphics, x + 30 + col * 18, y + 17 + row * 18);
            }
        }
        GuiUtil.arrow(graphics, x + 90, y + 35, menu.getSlot(9).hasItem());
        GuiUtil.bigSlot(graphics, x + 124, y + 35);
        drawInventory(graphics, x + 8, y + 84);
    }

    static void drawInventory(GuiGraphics graphics, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                GuiUtil.slot(graphics, x + col * 18, y + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            GuiUtil.slot(graphics, x + col * 18, y + 58);
        }
    }
}
