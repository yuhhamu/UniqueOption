package com.yuhhamu.uniqueoption.forge.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

final class DiffRow extends Button {
    static final int HEIGHT = 12;
    private static final int BOX = 8;
    private final String text;
    private final boolean selected;
    private final int color;

    DiffRow(int x, int y, int width, String text, boolean selected, int color, Runnable toggle) {
        super(x, y, width, HEIGHT, CommonComponents.optionStatus(Component.literal(text), selected),
                b -> toggle.run(), DEFAULT_NARRATION);
        this.text = text;
        this.selected = selected;
        this.color = color;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int top = getY() + (HEIGHT - BOX) / 2;
        int edge = isHoveredOrFocused() ? 0xFFFFFFFF : 0xFFA0A0A0;
        g.fill(getX(), top, getX() + BOX, top + BOX, edge);
        g.fill(getX() + 1, top + 1, getX() + BOX - 1, top + BOX - 1, 0xFF000000);
        if (selected) {
            g.fill(getX() + 2, top + 2, getX() + BOX - 2, top + BOX - 2, 0xFF55FF55);
        }
        var font = Minecraft.getInstance().font;
        g.drawString(font, Fit.text(font, text, getWidth() - BOX - 6), getX() + BOX + 6, getY() + 2,
                selected ? color : 0x808080);
    }
}
