package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.core.ProfileDiff;
import com.yuhhamu.uniqueoption.forge.ClientApply;
import com.yuhhamu.uniqueoption.forge.ProfileActions;
import com.yuhhamu.uniqueoption.forge.ProfileStore;
import com.mojang.blaze3d.platform.InputConstants;
import com.yuhhamu.uniqueoption.core.KeyCombo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** プロファイルを適用したときに変わる項目を一覧にする画面。そのまま適用もできる。 */
public class DiffScreen extends Screen {
    private static final int MAX_ROWS = 10;
    private final Screen parent;
    private final String profileId;
    private List<ProfileDiff.Item> items = new ArrayList<>();
    private boolean loadFailed;
    private int page;
    private Component message;

    DiffScreen(Screen parent, String profileId) {
        super(Component.translatable("uniqueoption.diff.title", ProfileStore.displayName(profileId)));
        this.parent = parent;
        this.profileId = profileId;
    }

    private void load() {
        try {
            items = ProfileActions.diff(profileId);
            loadFailed = false;
        } catch (IOException | RuntimeException e) {
            items = new ArrayList<>();
            loadFailed = true;
        }
    }

    private int pageCount() {
        return Math.max(1, (items.size() + MAX_ROWS - 1) / MAX_ROWS);
    }

    @Override
    protected void init() {
        if (flash != null) {
            message = flash;
            flash = null;
        }
        load();
        page = Math.max(0, Math.min(page, pageCount() - 1));
        int left = this.width / 2 - 100;
        Button prev = Button.builder(Component.literal("<"), b -> turn(-1)).bounds(left, 156, 30, 20).build();
        Button next = Button.builder(Component.literal(">"), b -> turn(1)).bounds(left + 170, 156, 30, 20).build();
        prev.active = page > 0;
        next.active = page < pageCount() - 1;
        addRenderableWidget(prev);
        addRenderableWidget(next);
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.diff.apply"), b -> applyThis())
                .bounds(left, this.height - 52, 98, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.diff.save"), b -> confirmSave())
                .bounds(left + 102, this.height - 52, 98, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.done"), b -> onClose())
                .bounds(left, this.height - 28, 200, 20).build());
    }

    private void turn(int delta) {
        page += delta;
        rebuildWidgets();
    }

    private static Component flash;

    private void confirmSave() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new ConfirmScreen(yes -> {
            if (yes) {
                try {
                    ProfileActions.updateFromCurrent(profileId);
                    flash = Component.translatable("uniqueoption.updated", profileId);
                } catch (IOException | RuntimeException e) {
                    flash = Component.translatable("uniqueoption.saveerror");
                }
            }
            mc.setScreen(new DiffScreen(parent, profileId));
        }, Component.translatable("uniqueoption.update.title"),
                Component.translatable("uniqueoption.update.message", profileId)));
    }

    private void applyThis() {
        ClientApply.Outcome o = ClientApply.applyProfile(profileId);
        message = o.profileFound
                ? Component.translatable("uniqueoption.applied", o.keys, o.options)
                : Component.translatable("uniqueoption.noprofile");
        rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 10, 0xFFFFFF);
        int left = this.width / 2 - 160;
        if (loadFailed) {
            g.drawCenteredString(this.font, Component.translatable("uniqueoption.loaderror"), this.width / 2, 60, 0xFF8080);
        } else if (items.isEmpty()) {
            g.drawCenteredString(this.font, Component.translatable("uniqueoption.diff.none"), this.width / 2, 60, 0xA0A0A0);
        }
        int y = 26;
        int from = page * MAX_ROWS;
        int to = Math.min(items.size(), from + MAX_ROWS);
        for (int i = from; i < to; i++) {
            ProfileDiff.Item item = items.get(i);
            String kind = Component.translatable(item.key ? "uniqueoption.diff.key" : "uniqueoption.diff.option")
                    .getString();
            String text = item.key
                    ? kind + " " + I18n.get(item.name) + "  " + comboText(item.currentCombo) + " -> " + comboText(item.targetCombo)
                    : kind + " " + optionName(item.name) + "  " + optionValue(item.current) + " -> " + optionValue(item.target);
            g.drawString(this.font, this.font.plainSubstrByWidth(text, 320), left, y, item.key ? 0xFFD27F : 0xFFFFFF);
            y += 12;
        }
        g.drawCenteredString(this.font, Component.translatable("uniqueoption.page", page + 1, pageCount()),
                this.width / 2, 162, 0xA0A0A0);
        if (message != null) {
            g.drawCenteredString(this.font, message, this.width / 2, 180, 0x80FF80);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    private static String optionName(String key) {
        String[] tries = {"options." + key, key.replace('_', '.')};
        for (String t : tries) {
            if (I18n.exists(t)) {
                return I18n.get(t);
            }
        }
        return key;
    }

    private static String optionValue(String v) {
        if ("true".equals(v)) {
            return I18n.get("options.on");
        }
        if ("false".equals(v)) {
            return I18n.get("options.off");
        }
        return v;
    }

    private static String comboText(KeyCombo c) {
        if (c == null || c.isUnbound()) {
            return "-";
        }
        StringBuilder sb = new StringBuilder();
        for (String m : c.mods()) {
            String k = "forge.controlsgui." + m.toLowerCase(java.util.Locale.ROOT);
            sb.append(I18n.exists(k) ? I18n.get(k) : m).append('+');
        }
        String name;
        try {
            name = InputConstants.getKey(c.key()).getDisplayName().getString();
        } catch (RuntimeException e) {
            name = c.key();
        }
        return sb.append(name).toString();
    }
}
