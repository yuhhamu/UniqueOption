package com.yuhhamu.uniqueoption.forge.gui;

import com.yuhhamu.uniqueoption.forge.ClientApply;
import com.yuhhamu.uniqueoption.forge.EditSession;
import com.yuhhamu.uniqueoption.forge.ProfileActions;
import com.yuhhamu.uniqueoption.forge.ProfileStore;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** プロファイルの一覧。選んだプロファイルの項目・差分・更新・削除と、キーを既定に戻す操作を行う。 */
public class UniqueOptionScreen extends Screen {
    private static final int MAX_ROWS = 4;
    private final Screen parent;
    private final List<String> profiles = new ArrayList<>();
    private int page;
    private String selected;
    private boolean jumpToSelected;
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
        if (selected != null && !profiles.contains(selected)) {
            selected = null;
        }
        if (jumpToSelected && selected != null) {
            page = profiles.indexOf(selected) / MAX_ROWS;
        }
        jumpToSelected = false;
        page = Math.max(0, Math.min(page, pageCount() - 1));
        int left = this.width / 2 - 100;
        int y = 38;
        int from = page * MAX_ROWS;
        int to = Math.min(profiles.size(), from + MAX_ROWS);
        for (int i = from; i < to; i++) {
            final String id = profiles.get(i);
            String label = id.equals(selected) ? "> " + id : id;
            addRenderableWidget(Button.builder(Component.literal(label), b -> select(id))
                    .bounds(left, y, 200, 20).build());
            y += 21;
        }
        Button prev = Button.builder(Component.literal("<"), b -> turn(-1)).bounds(left, 123, 30, 20).build();
        Button next = Button.builder(Component.literal(">"), b -> turn(1)).bounds(left + 170, 123, 30, 20).build();
        prev.active = page > 0;
        next.active = page < pageCount() - 1;
        addRenderableWidget(prev);
        addRenderableWidget(next);

        Button edit = Button.builder(Component.translatable("uniqueoption.edit"), b -> openEdit())
                .bounds(left, 146, 38, 20).build();
        Button apply = Button.builder(Component.translatable("uniqueoption.apply"), b -> applySelected())
                .bounds(left + 40, 146, 38, 20).build();
        Button diff = Button.builder(Component.translatable("uniqueoption.diff"), b -> openDiff())
                .bounds(left + 80, 146, 38, 20).build();
        Button items = Button.builder(Component.translatable("uniqueoption.items"), b -> openItems())
                .bounds(left + 120, 146, 38, 20).build();
        Button delete = Button.builder(Component.translatable("uniqueoption.delete"), b -> confirmDelete())
                .bounds(left + 160, 146, 40, 20).build();
        edit.active = selected != null;
        apply.active = selected != null;
        diff.active = selected != null;
        items.active = selected != null;
        delete.active = selected != null;
        addRenderableWidget(edit);
        addRenderableWidget(apply);
        addRenderableWidget(diff);
        addRenderableWidget(items);
        addRenderableWidget(delete);

        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.save"), b -> saveCurrent())
                .bounds(left, this.height - 52, 98, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.reset"), b -> confirmReset())
                .bounds(left + 102, this.height - 52, 98, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("uniqueoption.done"), b -> onClose())
                .bounds(left, this.height - 28, 200, 20).build());
    }

    private void select(String id) {
        selected = id;
        rebuildWidgets();
    }

    private void turn(int delta) {
        page += delta;
        rebuildWidgets();
    }

    private void openItems() {
        Minecraft.getInstance().setScreen(new ItemsScreen(this, selected));
    }

    private void openEdit() {
        try {
            EditSession.begin(selected);
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new OptionsScreen(new EditScreen(this, selected), mc.options));
        } catch (IOException | RuntimeException e) {
            message = Component.translatable("uniqueoption.edit.error");
            rebuildWidgets();
        }
    }

    static void setMessage(Component text) {
        message = text;
    }

    private void openDiff() {
        Minecraft.getInstance().setScreen(new DiffScreen(this, selected));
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

    private void applySelected() {
        ClientApply.Outcome o = ClientApply.applyProfile(selected);
        message = o.profileFound
                ? Component.translatable("uniqueoption.applied", o.keys, o.options)
                : Component.translatable("uniqueoption.noprofile");
    }

    private void confirmDelete() {
        final String id = selected;
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new ConfirmScreen(yes -> {
            if (yes) {
                try {
                    ProfileStore.delete(id);
                } catch (IOException ignored) {
                    // 失敗しても一覧に残るだけで、再度試せる
                }
            }
            mc.setScreen(new UniqueOptionScreen(parent, yes ? null : id));
        }, Component.translatable("uniqueoption.delete.title"),
                Component.translatable("uniqueoption.delete.message", id)));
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
                this.width / 2, 129, 0xA0A0A0);
        if (message != null) {
            g.drawCenteredString(this.font, message, this.width / 2, 172, 0x80FF80);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
