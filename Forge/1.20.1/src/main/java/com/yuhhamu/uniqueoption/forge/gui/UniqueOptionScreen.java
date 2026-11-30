package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.forge.ClientApply;
import com.yuhhamu.uniqueoption.forge.EditSession;
import com.yuhhamu.uniqueoption.forge.ProfileActions;
import com.yuhhamu.uniqueoption.forge.ProfileStore;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** プロファイルの一覧。各行の右のボタンで、編集・適用・削除を行う。適用は差分画面を開く。 */
public class UniqueOptionScreen extends Screen {
    private static final int MAX_ROWS = 4;
    private static final int ROW_BUTTON = 20;
    private final Screen parent;
    private final List<String> profiles = new ArrayList<>();
    private int page;
    private String selected;
    private boolean jumpToSelected;
    private boolean firstOpened;
    private String applied;
    private static Component message;

    public UniqueOptionScreen(Screen parent) {
        this(parent, null);
    }

    UniqueOptionScreen(Screen parent, String selected) {
        super(Component.translatable("uniqueoption.screen.title"));
        this.parent = parent;
        this.selected = selected;
        this.jumpToSelected = selected != null;
    }

    private int pageCount() {
        return Math.max(1, (profiles.size() + MAX_ROWS - 1) / MAX_ROWS);
    }

    @Override
    protected void init() {
        profiles.clear();
        profiles.addAll(ProfileStore.ids());
        applied = ClientApply.appliedProfileId();
        if (selected == null && !firstOpened) {
            selected = applied;
            jumpToSelected = selected != null;
        }
        firstOpened = true;
        if (selected != null && !profiles.contains(selected)) {
            selected = null;
        }
        if (jumpToSelected && selected != null) {
            page = profiles.indexOf(selected) / MAX_ROWS;
        }
        jumpToSelected = false;
        page = Math.max(0, Math.min(page, pageCount() - 1));
        int center = this.width / 2;
        int left = center - 100;
        int rowLeft = center - 101;
        int y = 38;
        int from = page * MAX_ROWS;
        int to = Math.min(profiles.size(), from + MAX_ROWS);
        for (int i = from; i < to; i++) {
            final String id = profiles.get(i);
            boolean isApplied = id.equals(applied);
            StringWidget name = new StringWidget(rowLeft, y, 110, 20,
                    Component.literal(isApplied ? "> " + ProfileStore.displayName(id) : ProfileStore.displayName(id)).withStyle(isApplied ? ChatFormatting.GREEN : ChatFormatting.WHITE),
                    this.font);
            name.alignLeft();
            addRenderableWidget(name);
            int x = rowLeft + 114;
            x = rowButton(x, y, "uniqueoption.rename", IconButton.TEXT, 0xFFFFFF, () -> openRename(id));
            x = rowButton(x, y, "uniqueoption.edit", IconButton.PENCIL, 0xFFFFFF, () -> openEdit(id));
            x = rowButton(x, y, "uniqueoption.apply", IconButton.CHECK, 0x55FF55, () -> openDiff(id));
            rowButton(x, y, "uniqueoption.delete", IconButton.TRASH, 0xFF5555, () -> confirmDelete(id));
            y += 22;
        }
        Button prev = Button.builder(Component.literal("<"), b -> turn(-1)).bounds(left, 130, 30, 20).build();
        Button next = Button.builder(Component.literal(">"), b -> turn(1)).bounds(left + 170, 130, 30, 20).build();
        prev.active = page > 0;
        next.active = page < pageCount() - 1;
        addRenderableWidget(prev);
        addRenderableWidget(next);

        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.save"), b -> saveCurrent())
                .bounds(left, this.height - 52, 98, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.reset"), b -> confirmReset())
                .bounds(left + 102, this.height - 52, 98, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.done"), b -> onClose())
                .bounds(left, this.height - 28, 200, 20).build());
    }

    private int rowButton(int x, int y, String key, String[] icon, int color, Runnable action) {
        addRenderableWidget(new IconButton(x, y, ROW_BUTTON, Component.translatable(key), icon, color, action));
        return x + ROW_BUTTON + 2;
    }

    private void turn(int delta) {
        page += delta;
        rebuildWidgets();
    }

    private void openEdit(String id) {
        try {
            EditSession.begin(id);
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new OptionsScreen(new EditScreen(this, id), mc.options));
        } catch (IOException | RuntimeException e) {
            message = Component.translatable("uniqueoption.edit.error");
            rebuildWidgets();
        }
    }

    static void setMessage(Component text) {
        message = text;
    }

    private void openRename(String id) {
        Minecraft.getInstance().setScreen(new RenameScreen(this, id));
    }

    private void openDiff(String id) {
        Minecraft.getInstance().setScreen(new DiffScreen(this, id));
    }

    private void saveCurrent() {
        try {
            selected = ProfileActions.createFromCurrent();
            jumpToSelected = true;
            message = Component.translatable("uniqueoption.saved", selected);
        } catch (IOException e) {
            message = Component.translatable("uniqueoption.saveerror");
        }
        rebuildWidgets();
    }

    private void confirmDelete(final String id) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new ConfirmScreen(yes -> {
            if (yes) {
                try {
                    ProfileStore.delete(id);
                } catch (IOException ignored) {
                    // 失敗しても一覧に残るだけで、再度試せる
                }
            }
            mc.setScreen(new UniqueOptionScreen(parent, null));
        }, Component.translatable("uniqueoption.delete.title"),
                Component.translatable("uniqueoption.delete.message", ProfileStore.displayName(id))));
    }

    private void confirmReset() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new ConfirmScreen(yes -> {
            if (yes) {
                Options options = mc.options;
                for (KeyMapping m : options.keyMappings) {
                    m.setToDefault();
                }
                KeyMapping.resetMapping();
                options.save();
            }
            mc.setScreen(new UniqueOptionScreen(parent, selected));
        }, Component.translatable("uniqueoption.reset.title"),
                Component.translatable("uniqueoption.reset.message")));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);
        g.drawCenteredString(this.font, Component.translatable("uniqueoption.profiles"), this.width / 2, 26, 0xA0A0A0);
        if (profiles.isEmpty()) {
            g.drawCenteredString(this.font, Component.translatable("uniqueoption.none"), this.width / 2, 60, 0xA0A0A0);
        }
        g.drawCenteredString(this.font, Component.translatable("uniqueoption.page", page + 1, pageCount()),
                this.width / 2, 136, 0xA0A0A0);
        if (message != null) {
            g.drawCenteredString(this.font, message, this.width / 2, 160, 0x80FF80);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
