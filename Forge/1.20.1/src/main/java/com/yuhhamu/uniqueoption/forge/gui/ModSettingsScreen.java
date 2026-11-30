package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.core.KeyIdentity;
import com.yuhhamu.uniqueoption.core.ModSettings;
import com.yuhhamu.uniqueoption.core.InstalledKey;
import com.yuhhamu.uniqueoption.forge.EditSession;
import com.yuhhamu.uniqueoption.forge.GameKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** 編集中のプロファイルについて、操作キーを持つModごとに、有効・優先度・版をまたぐ共有を決める。 */
public class ModSettingsScreen extends Screen {
    private static final int ROW_HEIGHT = 22;
    private static final int TOP = 44;
    private final Screen parent;
    private final List<String> mods = new ArrayList<>();
    private int scroll;

    public ModSettingsScreen(Screen parent) {
        super(Component.translatable("uniqueoption.mods.title"));
        this.parent = parent;
    }

    private int visibleRows() {
        return Math.max(1, (this.height - 36 - TOP) / ROW_HEIGHT);
    }

    private int maxScroll() {
        return Math.max(0, mods.size() - visibleRows());
    }

    private static String displayName(String modId) {
        return ModList.get().getModContainerById(modId)
                .map(c -> c.getModInfo().getDisplayName()).orElse(modId);
    }

    private static ModSettings settings(String mod) {
        Map<String, ModSettings> map = EditSession.mods();
        ModSettings s = map.get(mod);
        if (s == null) {
            s = new ModSettings();
            map.put(mod, s);
        }
        return s;
    }

    @Override
    protected void init() {
        if (mods.isEmpty()) {
            Set<String> loaded = GameKeys.loadedMods();
            Set<String> found = new TreeSet<>();
            for (InstalledKey k : GameKeys.installed(Minecraft.getInstance().options)) {
                found.add(KeyIdentity.modOf(k.name, k.category, loaded));
            }
            found.remove(KeyIdentity.VANILLA);
            mods.add(KeyIdentity.VANILLA);
            mods.addAll(found);
        }
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        int left = this.width / 2 - 140;
        int y = TOP;
        int to = Math.min(mods.size(), scroll + visibleRows());
        for (int i = scroll; i < to; i++) {
            final String mod = mods.get(i);
            final ModSettings s = settings(mod);
            StringWidget label = new StringWidget(left, y, 100, 20, Component.literal(displayName(mod)), this.font);
            label.alignLeft();
            addRenderableWidget(label);
            addRenderableWidget(Button.builder(Component.translatable(s.enabled ? "uniqueoption.mods.on" : "uniqueoption.mods.off"),
                    b -> {
                        s.enabled = !s.enabled;
                        rebuildWidgets();
                    }).bounds(left + 104, y, 40, 20).build());
            addRenderableWidget(Button.builder(Component.literal("-"), b -> {
                s.priority--;
                rebuildWidgets();
            }).bounds(left + 150, y, 20, 20).build());
            StringWidget value = new StringWidget(left + 170, y, 24, 20, Component.literal(String.valueOf(s.priority)), this.font);
            value.alignCenter();
            addRenderableWidget(value);
            addRenderableWidget(Button.builder(Component.literal("+"), b -> {
                s.priority++;
                rebuildWidgets();
            }).bounds(left + 194, y, 20, 20).build());
            addRenderableWidget(Button.builder(Component.translatable(s.shareAcrossVersions ? "uniqueoption.mods.shared" : "uniqueoption.mods.separate"),
                    b -> {
                        s.shareAcrossVersions = !s.shareAcrossVersions;
                        rebuildWidgets();
                    }).bounds(left + 220, y, 60, 20).build());
            y += ROW_HEIGHT;
        }
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.done"), b -> onClose())
                .bounds(this.width / 2 - 100, this.height - 28, 200, 20).build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (maxScroll() > 0 && delta != 0) {
            int next = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(delta)));
            if (next != scroll) {
                scroll = next;
                rebuildWidgets();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);
        int left = this.width / 2 - 140;
        g.drawString(this.font, Component.translatable("uniqueoption.mods.col.enabled"), left + 104, 30, 0xA0A0A0);
        g.drawString(this.font, Component.translatable("uniqueoption.mods.col.priority"), left + 150, 30, 0xA0A0A0);
        g.drawString(this.font, Component.translatable("uniqueoption.mods.col.share"), left + 220, 30, 0xA0A0A0);
        if (maxScroll() > 0) {
            int trackX = left + 288;
            int trackHeight = visibleRows() * ROW_HEIGHT - 2;
            g.fill(trackX, TOP, trackX + 4, TOP + trackHeight, 0xFF303030);
            int thumb = Math.max(8, trackHeight * visibleRows() / mods.size());
            int thumbY = TOP + (trackHeight - thumb) * scroll / maxScroll();
            g.fill(trackX, thumbY, trackX + 4, thumbY + thumb, 0xFFC0C0C0);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
