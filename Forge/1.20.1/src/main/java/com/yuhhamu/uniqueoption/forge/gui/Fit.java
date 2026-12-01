package com.yuhhamu.uniqueoption.forge.gui;

import net.minecraft.client.gui.Font;

final class Fit {
    private Fit() {
    }

    static String text(Font font, String text, int maxWidth) {
        if (text == null || font.width(text) <= maxWidth) {
            return text;
        }
        String dots = "...";
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width(dots))) + dots;
    }
}
