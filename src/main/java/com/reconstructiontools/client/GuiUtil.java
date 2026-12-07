package com.reconstructiontools.client;

import net.minecraft.client.gui.GuiGraphics;

/** Plain vanilla-styled GUI drawing, no textures needed. */
public final class GuiUtil {
    private GuiUtil() {
    }

    public static void panel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        graphics.fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        graphics.fill(x + 1, y + 1, x + w - 3, y + 3, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 3, y + h - 3, 0xFFFFFFFF);
        graphics.fill(x + 3, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        graphics.fill(x + w - 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
        graphics.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFFC6C6C6);
    }

    /** Slot background for a slot whose item sits at (x, y). */
    public static void slot(GuiGraphics graphics, int x, int y) {
        inset(graphics, x - 1, y - 1, 18, 18);
    }

    /** Large output slot for an item at (x, y). */
    public static void bigSlot(GuiGraphics graphics, int x, int y) {
        inset(graphics, x - 5, y - 5, 26, 26);
    }

    public static void inset(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + w, y + h, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF8B8B8B);
    }

    public static void button(GuiGraphics graphics, int x, int y, int w, int h, boolean selected, boolean hovered) {
        int fill = selected ? 0xFF5A8A5A : hovered ? 0xFFA0A0A0 : 0xFF8B8B8B;
        graphics.fill(x, y, x + w, y + h, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, selected ? 0xFF373737 : 0xFFFFFFFF);
        graphics.fill(x + 2, y + 2, x + w - 1, y + h - 1, selected ? 0xFFFFFFFF : 0xFF555555);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, fill);
    }

    /** Arrow pointing right, 22x15. */
    public static void arrow(GuiGraphics graphics, int x, int y, boolean active) {
        int color = active ? 0xFFFFFFFF : 0xFF8B8B8B;
        graphics.fill(x, y + 5, x + 15, y + 10, color);
        for (int i = 0; i < 8; i++) {
            graphics.fill(x + 14 + i, y + i, x + 15 + i, y + 15 - i, color);
        }
    }

    /** Outline of the part shapes, a faint item drawn in an empty slot. */
    public static void ghost(GuiGraphics graphics, net.minecraft.world.item.ItemStack stack, int x, int y) {
        graphics.renderFakeItem(stack, x, y);
        graphics.fill(x, y, x + 16, y + 16, 0xA08B8B8B);
    }
}
