package com.reconstructiontools.client;

import com.reconstructiontools.registry.ModItems;
import com.reconstructiontools.tables.TinkerStationMenu;
import com.reconstructiontools.tools.ToolMaterial;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class TinkerStationScreen extends AbstractContainerScreen<TinkerStationMenu> {
    public TinkerStationScreen(TinkerStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 180;
        inventoryLabelY = 87;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        String error = menu.getError();
        if (!error.isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable(error), 92, 58, 80, 0xFFAA0000);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        GuiUtil.panel(graphics, x, y, imageWidth, imageHeight);
        boolean noTool = !menu.getSlot(TinkerStationMenu.TOOL).hasItem();
        GuiUtil.bigSlot(graphics, x + 40, y + 36);
        if (noTool) {
            GuiUtil.ghost(graphics, new ItemStack(ModItems.tool("pickaxe")), x + 40, y + 36);
        }
        ItemStack[] hints = {
                ModItems.part(com.reconstructiontools.tools.ToolPart.PICK_HEAD).withMaterial(ToolMaterial.IRON),
                ModItems.part(com.reconstructiontools.tools.ToolPart.TOOL_HANDLE).withMaterial(ToolMaterial.IRON),
                ModItems.part(com.reconstructiontools.tools.ToolPart.TOOL_BINDING).withMaterial(ToolMaterial.IRON),
                ItemStack.EMPTY};
        for (int i = 0; i < TinkerStationMenu.INPUTS; i++) {
            int sx = x + TinkerStationMenu.INPUT_POS[i][0];
            int sy = y + TinkerStationMenu.INPUT_POS[i][1];
            GuiUtil.slot(graphics, sx, sy);
            if (noTool && !hints[i].isEmpty() && !menu.getSlot(1 + i).hasItem()) {
                GuiUtil.ghost(graphics, hints[i], sx, sy);
            }
        }
        GuiUtil.arrow(graphics, x + 98, y + 36, menu.getSlot(5).hasItem());
        GuiUtil.bigSlot(graphics, x + 134, y + 36);
        CraftingStationScreen.drawInventory(graphics, x + 8, y + 98);
    }
}
