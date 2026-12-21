package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.core.DiffSkip;
import com.yuhhamu.uniqueoption.core.ProfileDiff;
import com.yuhhamu.uniqueoption.forge.ClientApply;
import com.yuhhamu.uniqueoption.forge.ProfileActions;
import com.yuhhamu.uniqueoption.forge.ProfileStore;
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

public class DiffScreen extends Screen {
    private static final int MAX_ROWS = 10;
    private final Screen parent;
    private final String profileId;
    private final DiffSkip skip = new DiffSkip();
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
            items = ProfileActions.diff(profileId, skip);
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
        int y = 24;
        for (ProfileDiff.Item item : items.subList(page * MAX_ROWS, Math.min(items.size(), (page + 1) * MAX_ROWS))) {
            addRenderableWidget(new DiffRow(this.width / 2 - 160, y, 320, describe(item), item.selected,
                    item.key ? 0xFFD27F : 0xFFFFFF, () -> toggle(item)));
            y += DiffRow.HEIGHT;
        }
        boolean usable = items.isEmpty() || items.stream().anyMatch(item -> item.selected);
        addRenderableWidget(prev);
        addRenderableWidget(next);
        Button apply = Button.builder(Component.translatable("uniqueoption.diff.apply"), b -> applyThis())
                .bounds(left, this.height - 52, 98, 20).build();
        apply.active = usable;
        addRenderableWidget(apply);
        Button save = Button.builder(Component.translatable("uniqueoption.diff.save"), b -> confirmSave())
                .bounds(left + 102, this.height - 52, 98, 20).build();
        save.active = usable;
        addRenderableWidget(save);
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.done"), b -> onClose())
                .bounds(left, this.height - 28, 200, 20).build());
    }

    private void toggle(ProfileDiff.Item item) {
        skip.toggle(item.key, item.name);
        message = null;
        rebuildWidgets();
    }

    private static String describe(ProfileDiff.Item item) {
        String kind = I18n.get(item.key ? "uniqueoption.diff.key" : "uniqueoption.diff.option");
        return item.key
                ? kind + " " + I18n.get(item.name) + "  " + KeyText.of(item.currentCombo) + " -> " + KeyText.of(item.targetCombo)
                : kind + " " + optionName(item.name) + "  " + optionValue(item.current) + " -> " + optionValue(item.target);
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
                    ProfileActions.updateFromCurrent(profileId, skip);
                    flash = Component.translatable("uniqueoption.updated", ProfileStore.displayName(profileId));
                } catch (IOException | RuntimeException e) {
                    flash = Component.translatable("uniqueoption.saveerror");
                }
            }
            mc.setScreen(yes ? new DiffScreen(parent, profileId) : this);
        }, Component.translatable("uniqueoption.update.title"),
                Component.translatable("uniqueoption.update.message", ProfileStore.displayName(profileId))));
    }

    private void applyThis() {
        ClientApply.Outcome o = ClientApply.applyProfile(profileId, skip);
        message = o.profileFound
                ? Component.translatable("uniqueoption.applied", o.keys, o.options)
                : Component.translatable("uniqueoption.noprofile");
        rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 10, 0xFFFFFF);
        if (loadFailed) {
            g.drawCenteredString(this.font, Component.translatable("uniqueoption.loaderror"), this.width / 2, 60, 0xFF8080);
        } else if (items.isEmpty()) {
            g.drawCenteredString(this.font, Component.translatable("uniqueoption.diff.none"), this.width / 2, 60, 0xA0A0A0);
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
}
