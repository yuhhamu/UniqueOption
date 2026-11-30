package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.forge.EditSession;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;

/** プロファイルの編集中に出る画面。ゲーム本来の設定画面を開き、終わったら保存か取り消しを選ぶ。 */
public class EditScreen extends Screen {
    private final UniqueOptionScreen list;
    private final String profileId;

    EditScreen(UniqueOptionScreen list, String profileId) {
        super(Component.translatable("uniqueoption.edit.title", profileId));
        this.list = list;
        this.profileId = profileId;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 100;
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.edit.open"), b -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new OptionsScreen(this, mc.options));
        }).bounds(left, 70, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.edit.save"), b -> finish(true))
                .bounds(left, this.height - 52, 98, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.edit.cancel"), b -> finish(false))
                .bounds(left + 102, this.height - 52, 98, 20).build());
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
        g.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFF);
        g.drawCenteredString(this.font, Component.translatable("uniqueoption.edit.hint1"), this.width / 2, 40, 0xA0A0A0);
        g.drawCenteredString(this.font, Component.translatable("uniqueoption.edit.hint2"), this.width / 2, 52, 0xA0A0A0);
        super.render(g, mouseX, mouseY, partialTick);
    }
}
