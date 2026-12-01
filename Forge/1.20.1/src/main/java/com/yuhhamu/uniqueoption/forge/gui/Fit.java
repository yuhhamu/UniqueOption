package com.yuhhamu.uniqueoption.forge.gui;

import net.minecraft.client.gui.Font;

/** 画面の幅に収まらない名前を、末尾を「...」にして縮める。 */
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
