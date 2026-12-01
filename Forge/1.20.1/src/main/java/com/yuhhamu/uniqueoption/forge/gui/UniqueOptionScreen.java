package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.forge.EditSession;
import com.yuhhamu.uniqueoption.forge.ProfileActions;
import com.yuhhamu.uniqueoption.forge.ProfileStore;
import com.yuhhamu.uniqueoption.forge.ProfileTransfer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** プロファイルの一覧。各行の右のボタンで、名前変更・編集・適用・削除を行う。多いときはスクロールする。 */
public class UniqueOptionScreen extends Screen {
    private static final int ROW_BUTTON = 20;
    private static final int ROW_HEIGHT = 22;
    private static final int TOP = 38;
    private final Screen parent;
    private final List<String> profiles = new ArrayList<>();
    private int scroll;
    private String selected;
    private boolean jumpToSelected;
    private boolean firstOpened;
    private String applied;
    private String defaultId;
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

    private int visibleRows() {
        return Math.max(1, (this.height - 94 - TOP) / ROW_HEIGHT);
    }

    private int maxScroll() {
        return Math.max(0, profiles.size() - visibleRows());
    }

    @Override
    protected void init() {
        profiles.clear();
        profiles.addAll(ProfileStore.ids());
        applied = com.yuhhamu.uniqueoption.forge.ClientApply.appliedProfileId();
        defaultId = ProfileStore.defaultId();
        if (selected == null && !firstOpened) {
            selected = applied;
            jumpToSelected = selected != null;
        }
        firstOpened = true;
        if (selected != null && !profiles.contains(selected)) {
            selected = null;
        }
        if (jumpToSelected && selected != null) {
            int index = profiles.indexOf(selected);
            if (index < scroll) {
                scroll = index;
            } else if (index >= scroll + visibleRows()) {
                scroll = index - visibleRows() + 1;
            }
        }
        jumpToSelected = false;
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        int center = this.width / 2;
        int left = center - 100;
        int rowLeft = center - 101;
        int y = TOP;
        int from = scroll;
        int to = Math.min(profiles.size(), from + visibleRows());
        for (int i = from; i < to; i++) {
            final String id = profiles.get(i);
            boolean isApplied = id.equals(applied);
            String name = Fit.text(this.font, ProfileStore.displayName(id), isApplied ? 90 : 96);
            StringWidget label = new StringWidget(rowLeft, y, 100, 20,
                    Component.literal(isApplied ? "> " + name : name)
                            .withStyle(isApplied ? ChatFormatting.GREEN : ChatFormatting.WHITE),
                    this.font);
            label.alignLeft();
            addRenderableWidget(label);
            int x = rowLeft + 104;
            final boolean isDefault = id.equals(defaultId);
            x = rowButton(x, y, isDefault ? "uniqueoption.default.on" : "uniqueoption.default.off", IconButton.STAR,
                    isDefault ? 0xFFD700 : 0x808080, () -> toggleDefault(id, isDefault));
            x = rowButton(x, y, "uniqueoption.rename", IconButton.TEXT, 0xFFFFFF, () -> openRename(id));
            x = rowButton(x, y, "uniqueoption.edit", IconButton.PENCIL, 0xFFFFFF, () -> openEdit(id));
            x = rowButton(x, y, "uniqueoption.apply", IconButton.CHECK, 0x55FF55, () -> openDiff(id));
            x = rowButton(x, y, "uniqueoption.export.one", IconButton.EXPORT, 0xFFFFFF, () -> exportOne(id));
            rowButton(x, y, "uniqueoption.delete", IconButton.TRASH, 0xFF5555, () -> confirmDelete(id));
            y += ROW_HEIGHT;
        }

        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.export"), b -> exportAll())
                .bounds(left, this.height - 76, 98, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.import"), b -> importFolder())
                .bounds(left + 102, this.height - 76, 98, 20).build());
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

    private void toggleDefault(String id, boolean wasDefault) {
        try {
            ProfileStore.setDefault(wasDefault ? null : id);
            message = null;
        } catch (IOException e) {
            message = Component.translatable("uniqueoption.saveerror");
        }
        selected = id;
        rebuildWidgets();
    }

    private void exportOne(String id) {
        try {
            exported(1, ProfileTransfer.exportOne(id));
        } catch (IOException | RuntimeException e) {
            message = Component.translatable("uniqueoption.export.error");
            rebuildWidgets();
        }
    }

    private void exportAll() {
        try {
            exported(profiles.size(), ProfileTransfer.exportAll());
        } catch (IOException | RuntimeException e) {
            message = Component.translatable("uniqueoption.export.error");
            rebuildWidgets();
        }
    }

    private void exported(int count, Path file) {
        message = Component.translatable("uniqueoption.export.done", count, "exports/" + file.getFileName());
        openFolder(ProfileTransfer.exportDir());
        rebuildWidgets();
    }

    private void importFolder() {
        ProfileTransfer.Result r = ProfileTransfer.importFolder();
        if (r.noFiles) {
            message = Component.translatable("uniqueoption.import.none");
            openFolder(ProfileTransfer.importDir());
            rebuildWidgets();
            return;
        }
        showImportResult(r);
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        showImportResult(ProfileTransfer.importFiles(files, false));
    }

    private void showImportResult(ProfileTransfer.Result r) {
        net.minecraft.network.chat.MutableComponent text = Component.translatable("uniqueoption.import.done", r.imported);
        if (r.newer > 0) {
            text.append(Component.translatable("uniqueoption.import.newer", r.newer));
        }
        if (r.failed > 0) {
            text.append(Component.translatable("uniqueoption.import.failed", r.failed));
        }
        message = text;
        selected = null;
        rebuildWidgets();
    }

    private static void openFolder(Path dir) {
        try {
            java.nio.file.Files.createDirectories(dir);
            net.minecraft.Util.getPlatform().openFile(dir.toFile());
        } catch (IOException | RuntimeException ignored) {
            // 開けなくても、書き出しや取り込みは済んでいる
        }
    }

    private void openEdit(String id) {
        try {
            EditSession.begin(id);
            Minecraft.getInstance().setScreen(new EditMenuScreen(this, id));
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
            message = null;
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
        if (maxScroll() > 0) {
            int trackX = this.width / 2 + 152;
            int trackTop = TOP;
            int trackHeight = visibleRows() * ROW_HEIGHT - 2;
            g.fill(trackX, trackTop, trackX + 4, trackTop + trackHeight, 0xFF303030);
            int thumb = Math.max(8, trackHeight * visibleRows() / profiles.size());
            int thumbY = trackTop + (trackHeight - thumb) * scroll / maxScroll();
            g.fill(trackX, thumbY, trackX + 4, thumbY + thumb, 0xFFC0C0C0);
        }
        if (message != null) {
            g.drawCenteredString(this.font, message, this.width / 2, this.height - 90, 0x80FF80);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
