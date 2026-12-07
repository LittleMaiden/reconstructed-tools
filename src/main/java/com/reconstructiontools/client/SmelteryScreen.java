package com.reconstructiontools.client;

import com.reconstructiontools.network.SmelteryActionPayload;
import com.reconstructiontools.smeltery.SmelteryControllerBlockEntity;
import com.reconstructiontools.smeltery.SmelteryMenu;
import com.reconstructiontools.smeltery.SmelteryTankBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class SmelteryScreen extends AbstractContainerScreen<SmelteryMenu> {
    private static final int AREA_Y = SmelteryMenu.GRID_Y;
    private static final int AREA_H = SmelteryMenu.ROWS * 18;
    private static final int TANK_X = 8;
    private static final int TANK_W = 52;
    private static final int FUEL_X = 63;
    private static final int FUEL_W = 18;
    private static final int GRID_X = SmelteryMenu.GRID_X;
    private static final int BAR_X = 161;
    private static final int BAR_W = 8;
    private static final int THUMB_H = 15;

    private boolean dragging;

    public SmelteryScreen(SmelteryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = 73;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderGaugeTooltips(graphics, mouseX, mouseY);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        panel(graphics, x, y, imageWidth, imageHeight);

        inset(graphics, x + TANK_X, y + AREA_Y, TANK_W, AREA_H);
        SmelteryControllerBlockEntity controller = menu.getBlockEntity();
        if (controller != null) {
            drawColumn(graphics, controller.getFluids(), controller.getCapacity(), x + TANK_X + 1, y + AREA_Y + 1, TANK_W - 2, AREA_H - 2);
        }
        ticks(graphics, x + TANK_X + 1, y + AREA_Y + 1, TANK_W - 2, AREA_H - 2);

        inset(graphics, x + FUEL_X, y + AREA_Y, FUEL_W, AREA_H);
        SmelteryTankBlockEntity tank = menu.getTank();
        if (tank != null && !tank.getFuelStack().isEmpty()) {
            drawColumn(graphics, List.of(tank.getFuelStack()), SmelteryTankBlockEntity.CAPACITY, x + FUEL_X + 1, y + AREA_Y + 1, FUEL_W - 2, AREA_H - 2);
        }
        ticks(graphics, x + FUEL_X + 1, y + AREA_Y + 1, FUEL_W - 2, AREA_H - 2);

        for (int i = 0; i < SmelteryMenu.VISIBLE; i++) {
            int sx = x + GRID_X + (i % SmelteryMenu.COLUMNS) * 18;
            int sy = y + AREA_Y + (i / SmelteryMenu.COLUMNS) * 18;
            if (menu.isSlotActive(i)) {
                inset(graphics, sx, sy, 18, 18);
            } else {
                graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF7A7A7A);
            }
        }

        inset(graphics, x + BAR_X, y + AREA_Y, BAR_W, AREA_H);
        int max = menu.maxOffset();
        int thumbY = y + AREA_Y + 1 + (max > 0 ? menu.getOffset() * (AREA_H - 2 - THUMB_H) / max : 0);
        int thumbX = x + BAR_X + 1;
        graphics.fill(thumbX, thumbY, thumbX + BAR_W - 2, thumbY + THUMB_H, max > 0 ? 0xFF555555 : 0xFFA0A0A0);
        graphics.fill(thumbX, thumbY, thumbX + BAR_W - 3, thumbY + THUMB_H - 1, max > 0 ? 0xFFFFFFFF : 0xFFC6C6C6);
        graphics.fill(thumbX + 1, thumbY + 1, thumbX + BAR_W - 3, thumbY + THUMB_H - 1, max > 0 ? 0xFFC6C6C6 : 0xFFB0B0B0);

        for (int i = SmelteryMenu.VISIBLE; i < menu.slots.size(); i++) {
            Slot slot = menu.slots.get(i);
            inset(graphics, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        int melt = menu.getMeltTicks();
        if (melt <= 0) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 300.0F);
        for (int i = 0; i < SmelteryMenu.VISIBLE; i++) {
            if (!menu.isSlotActive(i)) {
                continue;
            }
            int progress = menu.getProgress(i);
            if (progress <= 0) {
                continue;
            }
            int width = Math.min(16, progress * 16 / melt);
            int sx = GRID_X + (i % SmelteryMenu.COLUMNS) * 18 + 1;
            int sy = AREA_Y + (i / SmelteryMenu.COLUMNS) * 18 + 15;
            graphics.fill(sx, sy, sx + 16, sy + 2, 0xFF3A1A00);
            graphics.fill(sx, sy, sx + width, sy + 2, 0xFFFF8A00);
        }
        graphics.pose().popPose();
    }

    private void renderGaugeTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        SmelteryControllerBlockEntity controller = menu.getBlockEntity();
        if (controller != null && inside(mouseX, mouseY, x + TANK_X + 1, y + AREA_Y + 1, TANK_W - 2, AREA_H - 2)) {
            List<FluidStack> fluids = controller.getFluids();
            int index = fluidAt(fluids, controller.getCapacity(), y + AREA_Y + 1, AREA_H - 2, mouseY);
            List<Component> lines = new ArrayList<>();
            if (index >= 0) {
                FluidStack fluid = fluids.get(index);
                lines.add(fluid.getHoverName());
                lines.add(Component.translatable("gui.reconstructiontools.mb", fluid.getAmount()).withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(Component.translatable("gui.reconstructiontools.empty"));
            }
            lines.add(Component.translatable("gui.reconstructiontools.amount", controller.getFluidAmount(), controller.getCapacity()).withStyle(ChatFormatting.DARK_GRAY));
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
            return;
        }
        if (inside(mouseX, mouseY, x + FUEL_X + 1, y + AREA_Y + 1, FUEL_W - 2, AREA_H - 2)) {
            SmelteryTankBlockEntity tank = menu.getTank();
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("gui.reconstructiontools.fuel"));
            if (tank != null && !tank.getFuelStack().isEmpty()) {
                lines.add(tank.getFuelStack().getHoverName().copy().withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable("gui.reconstructiontools.heat", tank.getHeat()).withStyle(ChatFormatting.GOLD));
            }
            lines.add(Component.translatable("gui.reconstructiontools.amount", tank == null ? 0 : tank.getFuel(), SmelteryTankBlockEntity.CAPACITY).withStyle(ChatFormatting.DARK_GRAY));
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (inside(mouseX, mouseY, leftPos + BAR_X, topPos + AREA_Y, BAR_W, AREA_H) && menu.maxOffset() > 0) {
                dragging = true;
                scrollTo(mouseY);
                return true;
            }
            SmelteryControllerBlockEntity controller = menu.getBlockEntity();
            if (controller != null && inside(mouseX, mouseY, leftPos + TANK_X + 1, topPos + AREA_Y + 1, TANK_W - 2, AREA_H - 2)) {
                int index = fluidAt(controller.getFluids(), controller.getCapacity(), topPos + AREA_Y + 1, AREA_H - 2, mouseY);
                if (index > 0) {
                    PacketDistributor.sendToServer(new SmelteryActionPayload(menu.containerId, SmelteryActionPayload.SELECT_FLUID, index));
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            scrollTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (menu.maxOffset() > 0 && scrollY != 0) {
            setOffset(menu.getOffset() - (int) Math.signum(scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void scrollTo(double mouseY) {
        int max = menu.maxOffset();
        if (max <= 0) {
            return;
        }
        double start = topPos + AREA_Y + 1 + THUMB_H / 2.0;
        double range = AREA_H - 2 - THUMB_H;
        setOffset((int) Math.round((mouseY - start) / range * max));
    }

    private void setOffset(int value) {
        int clamped = Mth.clamp(value, 0, menu.maxOffset());
        if (clamped != menu.getOffset()) {
            menu.setOffset(clamped);
            PacketDistributor.sendToServer(new SmelteryActionPayload(menu.containerId, SmelteryActionPayload.SCROLL, clamped));
        }
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private static int[] heights(List<FluidStack> fluids, int capacity, int height) {
        int[] result = new int[fluids.size()];
        int used = 0;
        for (int i = 0; i < fluids.size(); i++) {
            int h = capacity > 0 ? (int) ((long) fluids.get(i).getAmount() * height / capacity) : 0;
            h = Math.max(1, h);
            h = Math.min(h, height - used);
            result[i] = h;
            used += h;
        }
        return result;
    }

    private static int fluidAt(List<FluidStack> fluids, int capacity, int top, int height, double mouseY) {
        int[] heights = heights(fluids, capacity, height);
        int bottom = top + height;
        for (int i = 0; i < heights.length; i++) {
            int segmentTop = bottom - heights[i];
            if (mouseY >= segmentTop && mouseY < bottom) {
                return i;
            }
            bottom = segmentTop;
        }
        return -1;
    }

    private static void drawColumn(GuiGraphics graphics, List<FluidStack> fluids, int capacity, int x, int y, int w, int h) {
        int[] heights = heights(fluids, capacity, h);
        int bottom = y + h;
        for (int i = 0; i < heights.length; i++) {
            if (heights[i] <= 0) {
                continue;
            }
            int top = bottom - heights[i];
            drawFluid(graphics, fluids.get(i), x, top, x + w, bottom);
            bottom = top;
        }
    }

    private static void drawFluid(GuiGraphics graphics, FluidStack stack, int x0, int y0, int x1, int y1) {
        TextureAtlasSprite sprite = FluidRenderUtil.sprite(stack);
        int color = FluidRenderUtil.color(stack);
        float a = ((color >>> 24) & 0xFF) / 255.0F;
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        graphics.enableScissor(x0, y0, x1, y1);
        for (int ty = y1 - 16; ty > y0 - 16; ty -= 16) {
            for (int tx = x0; tx < x1; tx += 16) {
                graphics.blit(tx, ty, 0, 16, 16, sprite, r, g, b, a);
            }
        }
        graphics.disableScissor();
    }

    private static void ticks(GuiGraphics graphics, int x, int y, int w, int h) {
        for (int i = 1; i * 6 < h; i++) {
            int ty = y + h - i * 6;
            int length = i % 3 == 0 ? 5 : 3;
            graphics.fill(x, ty, x + length, ty + 1, 0xC0373737);
            graphics.fill(x + w - length, ty, x + w, ty + 1, 0xC0373737);
        }
    }

    private static void panel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        graphics.fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        graphics.fill(x + 1, y + 1, x + w - 3, y + 3, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 3, y + h - 3, 0xFFFFFFFF);
        graphics.fill(x + 3, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        graphics.fill(x + w - 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
        graphics.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFFC6C6C6);
    }

    private static void inset(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + w, y + h, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF8B8B8B);
    }
}
