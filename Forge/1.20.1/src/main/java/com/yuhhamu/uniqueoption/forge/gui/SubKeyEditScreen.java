package com.yuhhamu.uniqueoption.forge.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.yuhhamu.uniqueoption.core.KeyCombo;
import com.yuhhamu.uniqueoption.forge.EditSession;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SubKeyEditScreen extends Screen {
    private static final int MAX = 5;
    private final Screen parent;
    private final String mod;
    private final String id;
    private int listening = -1;

    SubKeyEditScreen(Screen parent, String mod, String id, String keyName) {
        super(Component.translatable("uniqueoption.subs.edit.title", keyName));
        this.parent = parent;
        this.mod = mod;
        this.id = id;
    }

    private List<KeyCombo> subs() {
        return EditSession.subsOf(mod, id);
    }

    static String show(KeyCombo combo) {
        if (combo.isUnbound()) {
            return "-";
        }
        String name;
        try {
            name = InputConstants.getKey(combo.key()).getDisplayName().getString();
        } catch (IllegalArgumentException e) {
            name = combo.key();
        }
        StringBuilder sb = new StringBuilder();
        for (String m : combo.mods()) {
            sb.append(m.charAt(0)).append(m.substring(1).toLowerCase()).append('+');
        }
        return sb.append(name).toString();
    }

    static String summary(List<KeyCombo> list) {
        StringBuilder sb = new StringBuilder();
        for (KeyCombo c : list) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(show(c));
        }
        return sb.toString();
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 100;
        int y = 44;
        List<KeyCombo> list = subs();
        for (int i = 0; i < list.size(); i++) {
            final int index = i;
            Component text = listening == i ? Component.translatable("uniqueoption.subs.listening")
                    : Component.literal(show(list.get(i)));
            addRenderableWidget(Button.builder(text, b -> {
                listening = index;
                rebuildWidgets();
            }).bounds(left, y, 176, 20).build());
            addRenderableWidget(Button.builder(Component.literal("x"), b -> {
                subs().remove(index);
                listening = -1;
                rebuildWidgets();
            }).bounds(left + 180, y, 20, 20).build());
            y += 24;
        }
        Button add = Button.builder(Component.translatable("uniqueoption.subs.add"), b -> {
            subs().add(KeyCombo.UNBOUND);
            listening = subs().size() - 1;
            rebuildWidgets();
        }).bounds(left, y + 4, 200, 20).build();
        add.active = list.size() < MAX;
        addRenderableWidget(add);
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.done"), b -> onClose())
                .bounds(this.width / 2 - 100, this.height - 28, 200, 20).build());
    }

    private void assign(KeyCombo combo) {
        List<KeyCombo> list = subs();
        if (listening >= 0 && listening < list.size()) {
            list.set(listening, combo);
        }
        listening = -1;
        rebuildWidgets();
    }

    private void cancelListening() {
        List<KeyCombo> list = subs();
        if (listening >= 0 && listening < list.size() && list.get(listening).isUnbound()) {
            list.remove(listening);
        }
        listening = -1;
        rebuildWidgets();
    }

    private static boolean isModifier(int keyCode) {
        return keyCode == GLFW.GLFW_KEY_LEFT_CONTROL || keyCode == GLFW.GLFW_KEY_RIGHT_CONTROL
                || keyCode == GLFW.GLFW_KEY_LEFT_SHIFT || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT
                || keyCode == GLFW.GLFW_KEY_LEFT_ALT || keyCode == GLFW.GLFW_KEY_RIGHT_ALT
                || keyCode == GLFW.GLFW_KEY_LEFT_SUPER || keyCode == GLFW.GLFW_KEY_RIGHT_SUPER;
    }

    private static List<String> modsOf(int modifiers) {
        if ((modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
            return Collections.singletonList("CONTROL");
        }
        if ((modifiers & GLFW.GLFW_MOD_SHIFT) != 0) {
            return Collections.singletonList("SHIFT");
        }
        if ((modifiers & GLFW.GLFW_MOD_ALT) != 0) {
            return Collections.singletonList("ALT");
        }
        return new ArrayList<>();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listening < 0) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            cancelListening();
            return true;
        }
        if (isModifier(keyCode)) {
            return true;
        }
        assign(new KeyCombo(InputConstants.getKey(keyCode, scanCode).getName(), modsOf(modifiers)));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (listening >= 0 && !hasClickedWidget(mouseX, mouseY)) {
            assign(new KeyCombo(InputConstants.Type.MOUSE.getOrCreate(button).getName(), new ArrayList<String>()));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean hasClickedWidget(double mouseX, double mouseY) {
        for (net.minecraft.client.gui.components.events.GuiEventListener child : children()) {
            if (child.isMouseOver(mouseX, mouseY)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return listening < 0;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
