package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.forge.ProfileStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;

/** 編集の入口。キー割り当てか、そのほかの設定かを選ぶ。どちらも、ゲーム本来の画面をそのまま開く。 */
public class EditMenuScreen extends Screen {
    private final UniqueOptionScreen list;
    private final String profileId;

    EditMenuScreen(UniqueOptionScreen list, String profileId) {
        super(Component.translatable("uniqueoption.edit.title", ProfileStore.displayName(profileId)));
        this.list = list;
        this.profileId = profileId;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 100;
        int y = 70;
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.edit.controls"), b -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new KeyBindsScreen(this, mc.options));
        }).bounds(left, y, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.edit.other"), b -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new OptionsScreen(this, mc.options));
        }).bounds(left, y + 24, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.done"), b -> onClose())
                .bounds(left, y + 56, 200, 20).build());
    }

    /** 完了。保存するかどうかの確認へ進む。 */
    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(new EditScreen(list, profileId, this));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 40, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partialTick);
    }
}
