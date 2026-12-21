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
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class ModSettingsScreen extends Screen {
    private static final int ROW_HEIGHT = 22;
    private static final int TOP = 44;
    private static final int SHARE = 42;
    private static final int PRIORITY = 94;
    private static final int CONTROLS = 226;
    private final Screen parent;
    private final List<String> mods = new ArrayList<>();
    private int scroll;

    public ModSettingsScreen(Screen parent) {
        super(Component.translatable("uniqueoption.mods.title"));
        this.parent = parent;
    }

    private int labelWidth() {
        return Math.max(80, Math.min(140, this.width - CONTROLS - 14));
    }

    private int left() {
        return (this.width - labelWidth() - CONTROLS - 6) / 2;
    }

    private void changePriority(ModSettings s, int delta) {
        s.priority += delta;
        rebuildWidgets();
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
        int left = left();
        int y = TOP;
        int to = Math.min(mods.size(), scroll + visibleRows());
        for (int i = scroll; i < to; i++) {
            final String mod = mods.get(i);
            final ModSettings s = settings(mod);
            StringWidget label = new StringWidget(left, y, labelWidth(), 20,
                    Component.literal(Fit.text(this.font, displayName(mod), labelWidth() - 4)), this.font);
            label.alignLeft();
            addRenderableWidget(label);
            int x = left + labelWidth();
            addRenderableWidget(Button.builder(Component.translatable(s.enabled ? "uniqueoption.mods.on" : "uniqueoption.mods.off"),
                    b -> {
                        s.enabled = !s.enabled;
                        rebuildWidgets();
                    }).bounds(x, y, 40, 20).build());
            addRenderableWidget(Button.builder((s.shareAcrossVersions ? Component.translatable("uniqueoption.mods.shared") : Component.literal(GameKeys.mcVersion())),
                    b -> {
                        s.shareAcrossVersions = !s.shareAcrossVersions;
                        rebuildWidgets();
                    }).bounds(x + SHARE, y, 50, 20).build());
            addRenderableWidget(Button.builder(Component.literal("-"), b -> changePriority(s, -1))
                    .bounds(x + PRIORITY, y, 14, 20).build());
            StringWidget value = new StringWidget(x + PRIORITY + 14, y, 20, 20,
                    Component.literal(String.valueOf(s.priority)), this.font);
            value.alignCenter();
            addRenderableWidget(value);
            addRenderableWidget(Button.builder(Component.literal("+"), b -> changePriority(s, 1))
                    .bounds(x + PRIORITY + 34, y, 14, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("uniqueoption.mods.keys"),
                    b -> Minecraft.getInstance().setScreen(new ModKeysScreen(this, mod)))
                    .bounds(x + 144, y, 34, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("uniqueoption.mods.subs"),
                    b -> Minecraft.getInstance().setScreen(new SubKeysScreen(this, mod)))
                    .bounds(x + 180, y, 46, 20)
                    .tooltip(Tooltip.create(Component.translatable("uniqueoption.mods.subs.help"))).build());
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
        int left = left();
        int x = left + labelWidth();
        g.drawString(this.font, Component.translatable("uniqueoption.mods.col.enabled"), x, 30, 0xA0A0A0);
        g.drawString(this.font, Component.translatable("uniqueoption.mods.col.share"), x + SHARE, 30, 0xA0A0A0);
        g.drawString(this.font, Component.translatable("uniqueoption.mods.col.priority"), x + PRIORITY, 30, 0xA0A0A0);
        if (maxScroll() > 0) {
            int trackX = left + labelWidth() + CONTROLS + 2;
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
