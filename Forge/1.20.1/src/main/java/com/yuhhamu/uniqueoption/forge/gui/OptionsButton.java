package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.forge.EditSession;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ScreenEvent;

/** 設定画面の左上にUnique Optionの画面を開くボタンを足す。 */
public final class OptionsButton {
    private OptionsButton() {
    }

    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof OptionsScreen screen && !EditSession.active()) {
            event.addListener(Button.builder(Component.translatable("uniqueoption.button.open"),
                    b -> screen.getMinecraft().setScreen(new UniqueOptionScreen(screen)))
                    .bounds(6, 6, 100, 20).build());
        }
    }
}
