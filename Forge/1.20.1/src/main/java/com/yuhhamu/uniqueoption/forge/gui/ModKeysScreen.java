package com.yuhhamu.uniqueoption.forge.gui;

import com.mojang.logging.LogUtils;
import com.yuhhamu.uniqueoption.core.KeyIdentity;
import com.yuhhamu.uniqueoption.core.ModSettings;
import com.yuhhamu.uniqueoption.forge.EditSession;
import com.yuhhamu.uniqueoption.forge.GameKeys;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.controls.KeyBindsList;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * ゲーム本来のキー割り当て画面をそのまま使い、そのModのキーだけに絞って、右側にキーごとの優先度を足した画面。
 * キーの変更、既定に戻す、重複の表示、スクロールは、本来の画面と同じ。
 */
public class ModKeysScreen extends KeyBindsScreen {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final String mod;
    private ModKeyList priorityList;

    ModKeysScreen(Screen parent, String mod) {
        super(parent, Minecraft.getInstance().options);
        this.mod = mod;
    }

    String mod() {
        return mod;
    }

    ModSettings settings() {
        ModSettings s = EditSession.mods().get(mod);
        if (s == null) {
            s = new ModSettings();
            EditSession.mods().put(mod, s);
        }
        return s;
    }

    @Override
    protected void init() {
        super.init();
        try {
            Field field = null;
            for (Field f : KeyBindsScreen.class.getDeclaredFields()) {
                if (f.getType() == KeyBindsList.class) {
                    field = f;
                    break;
                }
            }
            if (field == null) {
                return;
            }
            field.setAccessible(true);
            KeyBindsList old = (KeyBindsList) field.get(this);
            removeWidget(old);
            priorityList = new ModKeyList(this, this.minecraft, mod);
            field.set(this, priorityList);
            addWidget(priorityList);
            for (net.minecraft.client.gui.components.AbstractWidget b : priorityList.allButtons()) {
                addWidget(b);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("[UniqueOption] failed to filter the key list", e);
        }
    }

    /** 優先度の+と-は、一覧が先に押下を取らないよう、先に調べる。 */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (priorityList != null) {
            for (net.minecraft.client.gui.components.AbstractWidget w : priorityList.allButtons()) {
                if (w instanceof Button && w.visible && w.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (priorityList != null) {
            g.drawString(this.font, Component.translatable("uniqueoption.mods.col.priority"),
                    priorityList.priorityLeft(), 10, 0xA0A0A0);
        }
    }

    /** 本来のキー一覧から、そのModのキーだけを残し、右に優先度の操作を描く。 */
    private static final class ModKeyList extends KeyBindsList {
        private static final int CONTROLS_WIDTH = 68;
        private final ModKeysScreen owner;
        private final Map<Object, Button[]> buttons = new IdentityHashMap<>();
        private final Map<Object, net.minecraft.client.gui.components.StringWidget> values = new IdentityHashMap<>();

        ModKeyList(ModKeysScreen owner, Minecraft mc, String mod) {
            super(owner, mc);
            this.owner = owner;
            Set<String> loaded = GameKeys.loadedMods();
            children().removeIf(entry -> {
                KeyMapping key = keyOf(entry);
                return key == null || !mod.equals(KeyIdentity.modOf(key.getName(), key.getCategory(), loaded));
            });
            updateSize(owner.width - 45, owner.height, 20, owner.height - 32);
            createButtons();
        }

        private static KeyMapping keyOf(Object entry) {
            if (!(entry instanceof KeyBindsList.KeyEntry)) {
                return null;
            }
            try {
                for (Field f : entry.getClass().getDeclaredFields()) {
                    if (f.getType() == KeyMapping.class) {
                        f.setAccessible(true);
                        return (KeyMapping) f.get(entry);
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // 読めないキーは一覧から外す
            }
            return null;
        }

        int priorityLeft() {
            return getRowRight() + 16;
        }

        @Override
        protected int getScrollbarPosition() {
            return priorityLeft() + CONTROLS_WIDTH + 8;
        }

        java.util.List<net.minecraft.client.gui.components.AbstractWidget> allButtons() {
            java.util.List<net.minecraft.client.gui.components.AbstractWidget> all = new java.util.ArrayList<>();
            for (Button[] pair : buttons.values()) {
                all.add(pair[0]);
                all.add(pair[1]);
            }
            all.addAll(values.values());
            return all;
        }

        private void change(KeyMapping key, int delta) {
            ModSettings s = owner.settings();
            String id = s.canonicalId(key.getName());
            s.keyPriorities.put(id, s.priorityOf(id) + delta);
        }

        private void createButtons() {
            for (KeyBindsList.Entry entry : children()) {
                final KeyMapping key = keyOf(entry);
                if (key != null) {
                    net.minecraft.client.gui.components.StringWidget v = new net.minecraft.client.gui.components.StringWidget(0, 0, 28, 20, Component.literal("0"), Minecraft.getInstance().font);
                    v.alignCenter();
                    values.put(entry, v);
                    buttons.put(entry, new Button[]{
                            Button.builder(Component.literal("-"), b -> change(key, -1)).bounds(0, 0, 20, 20).build(),
                            Button.builder(Component.literal("+"), b -> change(key, 1)).bounds(0, 0, 20, 20).build()});
                }
            }
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            super.render(g, mouseX, mouseY, partialTick);
            int x = priorityLeft();
            g.enableScissor(0, this.y0, owner.width, this.y1);
            for (int i = 0; i < children().size(); i++) {
                KeyBindsList.Entry entry = children().get(i);
                KeyMapping key = keyOf(entry);
                Button[] pair = buttons.get(entry);
                if (key == null || pair == null) {
                    continue;
                }
                int top = getRowTop(i);
                boolean shown = top + 20 > this.y0 && top < this.y1;
                boolean usable = top >= this.y0 - 10 && top + 10 <= this.y1;
                for (Button b : pair) {
                    b.visible = shown;
                    b.active = usable;
                }
                pair[0].setX(x);
                pair[0].setY(top);
                pair[1].setX(x + 48);
                pair[1].setY(top);
                if (!shown) {
                    continue;
                }
                ModSettings s = owner.settings();
                pair[0].render(g, mouseX, mouseY, partialTick);
                pair[1].render(g, mouseX, mouseY, partialTick);
                net.minecraft.client.gui.components.StringWidget value = values.get(entry);
                value.setMessage(Component.literal(String.valueOf(s.priorityOf(s.canonicalId(key.getName())))));
                value.setX(x + 20);
                value.setY(top);
                value.render(g, mouseX, mouseY, partialTick);
            }
            g.disableScissor();
        }
    }
}
