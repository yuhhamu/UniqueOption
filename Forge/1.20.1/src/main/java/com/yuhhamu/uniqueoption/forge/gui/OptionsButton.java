package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.forge.EditSession;
import com.yuhhamu.uniqueoption.forge.ProfileStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ScreenEvent;

/** 設定画面の左上にUnique Optionの画面を開くボタンを足す。 */
public final class OptionsButton {
    private OptionsButton() {
    }

    private static String labelId;
    private static String labelName;

    /** 編集中は、どの画面にも、編集しているプロファイルを左上に出す。名前は、編集が変わったときだけ読む。 */
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (EditSession.active() && !(event.getScreen() instanceof EditScreen)) {
            String id = EditSession.profileId();
            if (!id.equals(labelId)) {
                labelId = id;
                labelName = ProfileStore.displayName(id);
            }
            net.minecraft.client.gui.Font font = Minecraft.getInstance().font;
            // 右上のMod設定ボタンと、中央の画面の題にかからない幅に収める
            int room = Math.min(event.getScreen().width - 116, event.getScreen().width / 2 - 30);
            int suffix = font.width(Component.translatable("uniqueoption.edit.title", ""));
            String name = Fit.text(font, labelName, Math.max(24, room - suffix - 6));
            event.getGuiGraphics().drawString(font, Component.translatable("uniqueoption.edit.title", name), 6, 8, 0xFFD27F);
        } else if (!EditSession.active()) {
            labelId = null;
        }
    }

    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof OptionsScreen screen && !EditSession.active()) {
            event.addListener(Button.builder(Component.translatable("uniqueoption.button.open"),
                    b -> screen.getMinecraft().setScreen(new UniqueOptionScreen(screen)))
                    .bounds(6, 6, 100, 20).build());
        }
        if (event.getScreen() instanceof KeyBindsScreen screen && !(screen instanceof ModKeysScreen) && !ControllingCompat.isModKeysScreen(screen) && EditSession.active()) {
            event.addListener(Button.builder(Component.translatable("uniqueoption.mods.open"),
                    b -> screen.getMinecraft().setScreen(new ModSettingsScreen(screen)))
                    .bounds(screen.width - 106, 0, 100, 20).build());
        }
    }
}
