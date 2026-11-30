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

    /** 編集中は、どの画面にも、編集しているプロファイルを左上に出す。 */
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (EditSession.active() && !(event.getScreen() instanceof EditScreen)) {
            event.getGuiGraphics().drawString(Minecraft.getInstance().font,
                    Component.translatable("uniqueoption.edit.title", ProfileStore.displayName(EditSession.profileId())), 6, 8, 0xFFD27F);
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
