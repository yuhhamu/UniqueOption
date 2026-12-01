package com.yuhhamu.uniqueoption.forge.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/**
 * 文字のかわりに小さな絵を描くボタン。絵文字はゲームの標準フォントで出ないため、ドットで描く。
 * マウスを乗せると名前が出る。
 */
final class IconButton extends Button {
    /** 鉛筆。 */
    static final String[] PENCIL = {
            ".......#.",
            "......###",
            ".....###.",
            "....###..",
            "...###...",
            "..###....",
            ".###.....",
            ".##......",
            "#........"};
    /** 文字(名前変更)。 */
    static final String[] TEXT = {
            "#########",
            "#########",
            "...###...",
            "...###...",
            "...###...",
            "...###...",
            "...###...",
            "...###...",
            "........."};
    /** チェック。 */
    static final String[] CHECK = {
            ".........",
            "......###",
            ".....###.",
            "#...###..",
            "##.###...",
            ".#####...",
            "..###....",
            "...#.....",
            "........."};
    /** ゴミ箱。 */
    static final String[] TRASH = {
            "...###...",
            "#########",
            ".#######.",
            ".#.#.#.#.",
            ".#.#.#.#.",
            ".#.#.#.#.",
            ".#.#.#.#.",
            ".#######.",
            "........."};

    /** リセット(戻す矢印)。 */
    static final String[] RESET = {
            "..#######",
            ".#.....##",
            "#......##",
            "###...##.",
            ".#.#####.",
            "........#",
            "#.......#",
            ".#.....#.",
            "..#####.."};

    /** 星(起動時に適用)。 */
    static final String[] STAR = {
            "....#....",
            "....#....",
            "...###...",
            "#########",
            ".#######.",
            "..#####..",
            "..##.##..",
            ".##...##.",
            ".#.....#."};
    /** 書き出し(トレイから上へ出る矢印)。 */
    static final String[] EXPORT = {
            "....#....",
            "...###...",
            "..#####..",
            "....#....",
            "....#....",
            "#.......#",
            "#.......#",
            "#########",
            "........."};

    private final String[] icon;
    private final int color;

    IconButton(int x, int y, int size, Component name, String[] icon, int color, Runnable action) {
        super(x, y, size, size, name, b -> action.run(), DEFAULT_NARRATION);
        this.icon = icon;
        this.color = color;
        setTooltip(Tooltip.create(name));
    }

    @Override
    public void renderString(GuiGraphics g, Font font, int ignored) {
        int ox = getX() + (getWidth() - 9) / 2;
        int oy = getY() + (getHeight() - 9) / 2;
        int c = active ? (0xFF000000 | color) : 0xFF707070;
        for (int row = 0; row < icon.length; row++) {
            String line = icon[row];
            for (int col = 0; col < line.length(); col++) {
                if (line.charAt(col) == '#') {
                    g.fill(ox + col, oy + row, ox + col + 1, oy + row + 1, c);
                }
            }
        }
    }
}
