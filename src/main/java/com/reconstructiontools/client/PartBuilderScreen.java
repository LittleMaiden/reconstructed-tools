package com.reconstructiontools.client;

import com.reconstructiontools.registry.ModItems;
import com.reconstructiontools.tables.PartBuilderMenu;
import com.reconstructiontools.tools.ToolMaterial;
import com.reconstructiontools.tools.ToolPart;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class PartBuilderScreen extends AbstractContainerScreen<PartBuilderMenu> {
    private static final int BUTTONS_X = 40;
    private static final int BUTTONS_Y = 16;
    private static final int BUTTON_SIZE = 18;
    private static final int COLUMNS = 5;

    public PartBuilderScreen(PartBuilderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = 73;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int hovered = buttonAt(mouseX, mouseY);
        if (hovered >= 0) {
            ToolPart part = ToolPart.values()[hovered];
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable(ModItems.part(part).getDescriptionId()));
            lines.add(Component.translatable("gui.reconstructiontools.part_builder.cost", part.cost()).withStyle(ChatFormatting.GRAY));
            ToolMaterial material = ToolMaterial.fromItem(menu.getMaterialStack());
            if (material != null && !part.accepts(material)) {
                lines.add(Component.translatable("gui.reconstructiontools.part_builder.invalid").withStyle(ChatFormatting.RED));
            }
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        } else {
            renderTooltip(graphics, mouseX, mouseY);
        }
    }

    private int buttonAt(double mouseX, double mouseY) {
        for (int i = 0; i < ToolPart.values().length; i++) {
            int bx = leftPos + BUTTONS_X + (i % COLUMNS) * BUTTON_SIZE;
            int by = topPos + BUTTONS_Y + (i / COLUMNS) * BUTTON_SIZE;
            if (mouseX >= bx && mouseX < bx + BUTTON_SIZE && mouseY >= by && mouseY < by + BUTTON_SIZE) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = buttonAt(mouseX, mouseY);
        if (index >= 0 && minecraft != null && minecraft.gameMode != null && menu.clickMenuButton(minecraft.player, index)) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, index);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        GuiUtil.panel(graphics, x, y, imageWidth, imageHeight);
        GuiUtil.slot(graphics, x + 17, y + 22);
        GuiUtil.slot(graphics, x + 17, y + 48);
        if (!menu.getSlot(PartBuilderMenu.PATTERN).hasItem()) {
            GuiUtil.ghost(graphics, new ItemStack(ModItems.PATTERN.get()), x + 17, y + 22);
        }
        int hovered = buttonAt(mouseX, mouseY);
        ToolMaterial material = ToolMaterial.fromItem(menu.getMaterialStack());
        for (int i = 0; i < ToolPart.values().length; i++) {
            ToolPart part = ToolPart.values()[i];
            int bx = x + BUTTONS_X + (i % COLUMNS) * BUTTON_SIZE;
            int by = y + BUTTONS_Y + (i / COLUMNS) * BUTTON_SIZE;
            GuiUtil.button(graphics, bx, by, BUTTON_SIZE, BUTTON_SIZE, menu.getSelected() == i, hovered == i);
            ToolMaterial shown = material != null && part.accepts(material) ? material : ToolMaterial.IRON;
            graphics.renderFakeItem(PartBuilderMenu.partItem(i).withMaterial(shown), bx + 1, by + 1);
            if (material != null && !part.accepts(material)) {
                graphics.fill(bx + 1, by + 1, bx + BUTTON_SIZE - 1, by + BUTTON_SIZE - 1, 0xA0555555);
            }
        }
        GuiUtil.bigSlot(graphics, x + 150, y + 35);
        CraftingStationScreen.drawInventory(graphics, x + 8, y + 84);
    }
}
