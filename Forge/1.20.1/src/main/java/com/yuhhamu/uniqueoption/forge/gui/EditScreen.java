package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.forge.EditSession;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;

/**
 * 編集中にゲームの設定画面を閉じたときに出る確認。保存、破棄、編集を続けるを選ぶ。
 * ゲームの設定画面を開くときの戻り先として渡すため、設定画面の「完了」で、ここに来る。
 */
public class EditScreen extends Screen {
    private final UniqueOptionScreen list;
    private final String profileId;

    EditScreen(UniqueOptionScreen list, String profileId) {
        super(Component.translatable("uniqueoption.edit.exit.title", profileId));
        this.list = list;
        this.profileId = profileId;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 100;
        int y = 84;
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.edit.save"), b -> finish(true))
                .bounds(left, y, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.edit.discard"), b -> finish(false))
                .bounds(left, y + 24, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.edit.continue"), b -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new OptionsScreen(this, mc.options));
        }).bounds(left, y + 48, 200, 20).build());
    }

    private void finish(boolean save) {
        Component result;
        try {
            if (save) {
                EditSession.save();
                result = Component.translatable("uniqueoption.saved", profileId);
            } else {
                EditSession.cancel();
                result = Component.translatable("uniqueoption.edit.cancelled");
            }
        } catch (IOException | RuntimeException e) {
            result = Component.translatable("uniqueoption.saveerror");
        }
        UniqueOptionScreen.setMessage(result);
        Minecraft.getInstance().setScreen(list);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 40, 0xFFFFFF);
        g.drawCenteredString(this.font, Component.translatable("uniqueoption.edit.exit.message"), this.width / 2, 56,
                0xA0A0A0);
        super.render(g, mouseX, mouseY, partialTick);
    }
}
