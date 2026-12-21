package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.core.InstalledKey;
import com.yuhhamu.uniqueoption.core.KeyCombo;
import com.yuhhamu.uniqueoption.core.KeyIdentity;
import com.yuhhamu.uniqueoption.core.ModSettings;
import com.yuhhamu.uniqueoption.forge.EditSession;
import com.yuhhamu.uniqueoption.forge.GameKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class SubKeysScreen extends Screen {
    private static final int ROW_HEIGHT = 22;
    private static final int TOP = 36;
    private final Screen parent;
    private final String mod;
    private final List<InstalledKey> keys = new ArrayList<>();
    private int scroll;

    SubKeysScreen(Screen parent, String mod) {
        super(Component.translatable("uniqueoption.subs.title", displayName(mod)));
        this.parent = parent;
        this.mod = mod;
    }

    private static String displayName(String modId) {
        return ModList.get().getModContainerById(modId)
                .map(c -> c.getModInfo().getDisplayName()).orElse(modId);
    }

    private int visibleRows() {
        return Math.max(1, (this.height - 36 - TOP) / ROW_HEIGHT);
    }

    private int maxScroll() {
        return Math.max(0, keys.size() - visibleRows());
    }

    private String canonical(InstalledKey key) {
        ModSettings s = EditSession.mods().get(mod);
        return s == null ? key.name : s.canonicalId(key.name);
    }

    @Override
    protected void init() {
        if (keys.isEmpty()) {
            Set<String> loaded = GameKeys.loadedMods();
            for (InstalledKey k : GameKeys.installed(Minecraft.getInstance().options)) {
                if (mod.equals(KeyIdentity.modOf(k.name, k.category, loaded))) {
                    keys.add(k);
                }
            }
        }
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        int left = this.width / 2 - 150;
        int y = TOP;
        int to = Math.min(keys.size(), scroll + visibleRows());
        for (int i = scroll; i < to; i++) {
            final InstalledKey key = keys.get(i);
            final String id = canonical(key);
            StringWidget label = new StringWidget(left, y, 150, 20, Component.literal(Fit.text(this.font, I18n.get(key.name), 150)), this.font);
            label.alignLeft();
            addRenderableWidget(label);
            List<KeyCombo> subs = EditSession.subsOf(mod, id);
            String text = subs.isEmpty() ? I18n.get("uniqueoption.subs.none") : SubKeyEditScreen.summary(subs);
            addRenderableWidget(Button.builder(Component.literal(this.font.plainSubstrByWidth(text, 136)),
                    b -> Minecraft.getInstance().setScreen(new SubKeyEditScreen(this, mod, id, I18n.get(key.name))))
                    .bounds(left + 154, y, 146, 20).build());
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
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
