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
import java.lang.reflect.Modifier;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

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

    private static final class ModKeyList extends KeyBindsList {
        private static final int BUTTON_WIDTH = 14;
        private static final int VALUE_WIDTH = 22;
        private static final int CONTROLS_WIDTH = BUTTON_WIDTH * 2 + VALUE_WIDTH;
        private static final int SCROLLBAR_SPACE = 8;
        private static final int RESET_RIGHT = 260;
        private static final int NAME_RIGHT = 90;
        private static final int SCREEN_MARGIN = 4;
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
            fitNames(mc);
            createButtons();
        }

        private void fitNames(Minecraft mc) {
            int widest = 0;
            for (KeyBindsList.Entry entry : children()) {
                KeyMapping key = keyOf(entry);
                if (key != null) {
                    widest = Math.max(widest, mc.font.width(Component.translatable(key.getName())));
                }
            }
            int limit = getRowLeft() + NAME_RIGHT - SCREEN_MARGIN;
            try {
                for (Field f : KeyBindsList.class.getDeclaredFields()) {
                    if (f.getType() == int.class && !Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        f.setInt(this, Math.min(widest, limit));
                        return;
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                LOGGER.error("[UniqueOption] failed to align the key names", e);
            }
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
            }
            return null;
        }

        private int priorityLimit() {
            return owner.width - CONTROLS_WIDTH - SCROLLBAR_SPACE;
        }

        int priorityLeft() {
            return Math.min(getRowRight() + 16, priorityLimit());
        }

        @Override
        public int getRowLeft() {
            return Math.min(super.getRowLeft(), priorityLimit() - RESET_RIGHT - SCREEN_MARGIN);
        }

        @Override
        protected int getScrollbarPosition() {
            return priorityLeft() + CONTROLS_WIDTH + 2;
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
            s.changeKeyPriority(id, delta);
        }

        private void createButtons() {
            for (KeyBindsList.Entry entry : children()) {
                final KeyMapping key = keyOf(entry);
                if (key != null) {
                    net.minecraft.client.gui.components.StringWidget v = new net.minecraft.client.gui.components.StringWidget(0, 0, VALUE_WIDTH, 20, Component.literal("0"), Minecraft.getInstance().font);
                    v.alignCenter();
                    values.put(entry, v);
                    buttons.put(entry, new Button[]{
                            Button.builder(Component.literal("-"), b -> change(key, -1)).bounds(0, 0, BUTTON_WIDTH, 20).build(),
                            Button.builder(Component.literal("+"), b -> change(key, 1)).bounds(0, 0, BUTTON_WIDTH, 20).build()});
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
                pair[1].setX(x + BUTTON_WIDTH + VALUE_WIDTH);
                pair[1].setY(top);
                if (!shown) {
                    continue;
                }
                ModSettings s = owner.settings();
                pair[0].render(g, mouseX, mouseY, partialTick);
                pair[1].render(g, mouseX, mouseY, partialTick);
                net.minecraft.client.gui.components.StringWidget value = values.get(entry);
                value.setMessage(Component.literal(String.valueOf(s.priorityOf(s.canonicalId(key.getName())))));
                value.setX(x + BUTTON_WIDTH);
                value.setY(top);
                value.render(g, mouseX, mouseY, partialTick);
            }
            g.disableScissor();
        }
    }
}
