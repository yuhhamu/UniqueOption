package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.core.OptionsCatalog;
import com.yuhhamu.uniqueoption.core.OptionsMerger;
import com.yuhhamu.uniqueoption.core.Profile;
import com.yuhhamu.uniqueoption.forge.ProfileStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** プロファイルの設定項目を、グループごとに並べ、適用に含めるか除外するかを切り替える画面。 */
public class ItemsScreen extends Screen {
    private static final int MAX_ROWS = 5;
    private final Screen parent;
    private final String profileId;
    private Profile profile;
    private boolean loadFailed;
    private final List<String> groups = new ArrayList<>();
    private final List<String> keys = new ArrayList<>();
    private int groupIndex;
    private int page;
    private Component message;

    ItemsScreen(Screen parent, String profileId) {
        super(Component.translatable("uniqueoption.items.title", profileId));
        this.parent = parent;
        this.profileId = profileId;
        try {
            this.profile = ProfileStore.read(profileId);
        } catch (IOException | RuntimeException e) {
            this.loadFailed = true;
        }
    }

    private void collect() {
        groups.clear();
        keys.clear();
        if (profile == null) {
            return;
        }
        for (String g : OptionsCatalog.GROUPS) {
            for (String k : profile.options.values.keySet()) {
                if (OptionsMerger.isManaged(k) && OptionsCatalog.groupOf(k).equals(g)) {
                    if (!groups.contains(g)) {
                        groups.add(g);
                    }
                }
            }
        }
        if (groups.isEmpty()) {
            return;
        }
        groupIndex = Math.max(0, Math.min(groupIndex, groups.size() - 1));
        String group = groups.get(groupIndex);
        for (String k : profile.options.values.keySet()) {
            if (OptionsMerger.isManaged(k) && OptionsCatalog.groupOf(k).equals(group)) {
                keys.add(k);
            }
        }
        Collections.sort(keys);
    }

    private int pageCount() {
        return Math.max(1, (keys.size() + MAX_ROWS - 1) / MAX_ROWS);
    }

    @Override
    protected void init() {
        collect();
        page = Math.max(0, Math.min(page, pageCount() - 1));
        int left = this.width / 2 - 100;
        if (!groups.isEmpty()) {
            Component name = Component.translatable("uniqueoption.group." + groups.get(groupIndex));
            addRenderableWidget(Button.builder(Component.translatable("uniqueoption.group", name), b -> nextGroup())
                    .bounds(left, 24, 200, 20).build());
        }
        int y = 50;
        int from = page * MAX_ROWS;
        int to = Math.min(keys.size(), from + MAX_ROWS);
        for (int i = from; i < to; i++) {
            final String key = keys.get(i);
            boolean excluded = profile.options.isExcluded(key);
            addRenderableWidget(Button.builder(
                    Component.translatable(excluded ? "uniqueoption.excluded" : "uniqueoption.included"),
                    b -> toggle(key)).bounds(left + 140, y, 60, 20).build());
            y += 22;
        }
        Button prev = Button.builder(Component.literal("<"), b -> turn(-1)).bounds(left, 162, 30, 20).build();
        Button next = Button.builder(Component.literal(">"), b -> turn(1)).bounds(left + 170, 162, 30, 20).build();
        prev.active = page > 0;
        next.active = page < pageCount() - 1;
        addRenderableWidget(prev);
        addRenderableWidget(next);
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.done"), b -> onClose())
                .bounds(left, this.height - 28, 200, 20).build());
    }

    private void nextGroup() {
        groupIndex = (groupIndex + 1) % groups.size();
        page = 0;
        rebuildWidgets();
    }

    private void turn(int delta) {
        page += delta;
        rebuildWidgets();
    }

    private void toggle(String key) {
        profile.options.setExcluded(key, !profile.options.isExcluded(key));
        try {
            ProfileStore.write(profileId, profile);
            message = null;
        } catch (IOException e) {
            message = Component.translatable("uniqueoption.saveerror");
        }
        rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 10, 0xFFFFFF);
        int left = this.width / 2 - 100;
        if (loadFailed) {
            g.drawCenteredString(this.font, Component.translatable("uniqueoption.loaderror"), this.width / 2, 60, 0xFF8080);
        } else if (keys.isEmpty()) {
            g.drawCenteredString(this.font, Component.translatable("uniqueoption.items.none"), this.width / 2, 60, 0xA0A0A0);
        }
        int y = 56;
        int from = page * MAX_ROWS;
        int to = Math.min(keys.size(), from + MAX_ROWS);
        for (int i = from; i < to; i++) {
            String key = keys.get(i);
            String text = key + " " + profile.options.values.get(key);
            int color = profile.options.isExcluded(key) ? 0x808080 : 0xFFFFFF;
            g.drawString(this.font, this.font.plainSubstrByWidth(text, 134), left, y, color);
            y += 22;
        }
        g.drawCenteredString(this.font, Component.translatable("uniqueoption.page", page + 1, pageCount()),
                this.width / 2, 168, 0xA0A0A0);
        if (message != null) {
            g.drawCenteredString(this.font, message, this.width / 2, 188, 0xFF8080);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
