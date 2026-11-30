package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.core.Profile;
import com.yuhhamu.uniqueoption.forge.ProfileStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;

/** プロファイル名の変更。空にすると、idの名前に戻す。 */
public class RenameScreen extends Screen {
    private final UniqueOptionScreen list;
    private final String profileId;
    private EditBox box;

    RenameScreen(UniqueOptionScreen list, String profileId) {
        super(Component.translatable("uniqueoption.rename.title"));
        this.list = list;
        this.profileId = profileId;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 100;
        box = new EditBox(this.font, left, 70, 200, 20, this.title);
        box.setMaxLength(32);
        String current = ProfileStore.displayName(profileId);
        box.setValue(current);
        addRenderableWidget(box);
        setInitialFocus(box);
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.edit.save"), b -> save())
                .bounds(left, 100, 98, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.cancel"), b -> back())
                .bounds(left + 102, 100, 98, 20).build());
    }

    private void save() {
        Component result;
        try {
            Profile p = ProfileStore.read(profileId);
            String name = box.getValue().trim();
            p.name = name.isEmpty() ? profileId : name;
            ProfileStore.write(profileId, p);
            result = Component.translatable("uniqueoption.saved", p.name);
        } catch (IOException | RuntimeException e) {
            result = Component.translatable("uniqueoption.saveerror");
        }
        UniqueOptionScreen.setMessage(result);
        back();
    }

    private void back() {
        Minecraft.getInstance().setScreen(list);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) {
            save();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 40, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partialTick);
    }
}
