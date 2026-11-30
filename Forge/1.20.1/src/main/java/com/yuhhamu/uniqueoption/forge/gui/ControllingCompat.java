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
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/**
 * Controllingがあるときの、Modごとのキー画面。
 * Controllingはキー割り当て画面を自分の画面に差し替えるので、その画面をそのまま使い、
 * そのModのキーだけに絞って、各行の右にキーごとの優先度を足す。
 * Controllingのクラスは、コンパイル時には参照せず、名前で読む(無ければ何もしない)。
 */
public final class ControllingCompat {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOD_ID = "controlling";
    private static final String SCREEN_CLASS = "com.blamejared.controlling.client.NewKeyBindsScreen";
    private static final String RENDER_EVENT = "com.blamejared.controlling.api.events.KeyEntryRenderEvent";
    private static final int BUTTON_WIDTH = 16;
    private static final int VALUE_WIDTH = 22;

    private static String pending;
    private static int frame;
    private static int overlayLeft = -1;
    private static final Map<Screen, String> SCREENS = new WeakHashMap<>();
    private static final Map<KeyMapping, Row> ROWS = new WeakHashMap<>();

    private static Method getKey;
    private static Method getResetButton;
    private static Method evEntry;
    private static Method evGraphics;
    private static Method evY;
    private static Method evMouseX;
    private static Method evMouseY;
    private static Method evPartial;

    private ControllingCompat() {
    }

    private static final class Row {
        final Button minus;
        final Button plus;
        int seen;

        Row(Button minus, Button plus) {
            this.minus = minus;
            this.plus = plus;
        }
    }

    public static boolean loaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    /** Controllingの画面を、Modごとのキー画面として開いているか。 */
    public static boolean isModKeysScreen(Screen screen) {
        return screen != null && SCREENS.containsKey(screen);
    }

    public static void init() {
        if (!loaded()) {
            return;
        }
        try {
            Class<?> render = Class.forName(RENDER_EVENT);
            Class<?> entry = Class.forName("com.blamejared.controlling.client.NewKeyBindsList$KeyEntry");
            getKey = entry.getMethod("getKey");
            getResetButton = entry.getMethod("getBtnResetKeyBinding");
            evEntry = render.getMethod("getEntry");
            evGraphics = render.getMethod("getGuiGraphics");
            evY = render.getMethod("getY");
            evMouseX = render.getMethod("getMouseX");
            evMouseY = render.getMethod("getMouseY");
            evPartial = render.getMethod("getPartialTicks");
            listen(render, ControllingCompat::onRow);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, false, ScreenEvent.Opening.class, ControllingCompat::onOpening);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, false, ScreenEvent.Init.Post.class, ControllingCompat::onInit);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ScreenEvent.Render.Pre.class, ControllingCompat::onRenderPre);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ScreenEvent.Render.Post.class, ControllingCompat::onRenderPost);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, false, ScreenEvent.MouseButtonPressed.Pre.class, ControllingCompat::onClick);
            LOGGER.info("[UniqueOption] Controlling support enabled");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOGGER.warn("[UniqueOption] Controlling support is off", e);
            getKey = null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void listen(Class<?> type, Consumer<Object> handler) {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, (Class) type, (Consumer) handler);
    }

    private static boolean ready() {
        return getKey != null;
    }

    /** ControllingがModごとのキー画面を差し替える前に、どのModの画面かを控える。 */
    private static void onOpening(ScreenEvent.Opening event) {
        if (ready() && event.getNewScreen() instanceof ModKeysScreen screen) {
            pending = screen.mod();
        }
    }

    private static void onInit(ScreenEvent.Init.Post event) {
        if (!ready()) {
            return;
        }
        Screen screen = event.getScreen();
        if (!(screen instanceof KeyBindsScreen keys) || !SCREEN_CLASS.equals(screen.getClass().getName())) {
            return;
        }
        if (pending != null) {
            SCREENS.put(screen, pending);
            pending = null;
        }
        String mod = SCREENS.get(screen);
        if (mod != null) {
            filter(keys, mod);
        }
    }

    private static KeyBindsList listOf(KeyBindsScreen screen) {
        try {
            for (Field f : KeyBindsScreen.class.getDeclaredFields()) {
                if (f.getType() == KeyBindsList.class) {
                    f.setAccessible(true);
                    return (KeyBindsList) f.get(screen);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("[UniqueOption] failed to read the key list", e);
        }
        return null;
    }

    /** 行からキーを取り出す。見出しの行など、キーを持たない行はnull。 */
    private static KeyMapping keyOf(Object entry) {
        try {
            for (Field f : entry.getClass().getDeclaredFields()) {
                if (f.getType() == KeyMapping.class) {
                    f.setAccessible(true);
                    return (KeyMapping) f.get(entry);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // 読めない行は一覧から外す
        }
        return null;
    }

    private static void filter(KeyBindsScreen screen, String mod) {
        KeyBindsList list = listOf(screen);
        if (list == null) {
            return;
        }
        Set<String> loadedMods = GameKeys.loadedMods();
        java.util.function.Predicate<Object> drop = entry -> {
            KeyMapping key = keyOf(entry);
            return key == null || !mod.equals(KeyIdentity.modOf(key.getName(), key.getCategory(), loadedMods));
        };
        list.children().removeIf(drop);
        try {
            Field all = list.getClass().getField("allEntries");
            Object value = all.get(list);
            if (value instanceof List<?> entries) {
                entries.removeIf(drop);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("[UniqueOption] could not narrow the full entry list", e);
        }
        list.setScrollAmount(0);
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

    private static Row rowFor(String mod, KeyMapping key) {
        Row row = ROWS.get(key);
        if (row == null) {
            row = new Row(
                    Button.builder(Component.literal("-"), b -> change(mod, key, -1)).bounds(0, 0, BUTTON_WIDTH, 20).build(),
                    Button.builder(Component.literal("+"), b -> change(mod, key, 1)).bounds(0, 0, BUTTON_WIDTH, 20).build());
            ROWS.put(key, row);
        }
        return row;
    }

    private static void change(String mod, KeyMapping key, int delta) {
        ModSettings s = settings(mod);
        String id = s.canonicalId(key.getName());
        s.keyPriorities.put(id, s.priorityOf(id) + delta);
    }

    private static void onRenderPre(ScreenEvent.Render.Pre event) {
        frame++;
    }

    /** Controllingが1行を描くたびに呼ばれる。リセットの右に、優先度の − 値 + を描く。 */
    private static void onRow(Object event) {
        Screen screen = Minecraft.getInstance().screen;
        String mod = screen == null ? null : SCREENS.get(screen);
        if (mod == null) {
            return;
        }
        try {
            Object entry = evEntry.invoke(event);
            KeyMapping key = (KeyMapping) getKey.invoke(entry);
            Button reset = (Button) getResetButton.invoke(entry);
            if (key == null || reset == null || reset.getX() <= 0) {
                return;
            }
            GuiGraphics g = (GuiGraphics) evGraphics.invoke(event);
            int y = (Integer) evY.invoke(event);
            int mouseX = (Integer) evMouseX.invoke(event);
            int mouseY = (Integer) evMouseY.invoke(event);
            float partial = (Float) evPartial.invoke(event);
            int x = reset.getX() + reset.getWidth() + 6;
            overlayLeft = x;
            Row row = rowFor(mod, key);
            row.seen = frame;
            row.minus.setX(x);
            row.minus.setY(y);
            row.plus.setX(x + BUTTON_WIDTH + VALUE_WIDTH);
            row.plus.setY(y);
            ModSettings s = settings(mod);
            row.minus.render(g, mouseX, mouseY, partial);
            row.plus.render(g, mouseX, mouseY, partial);
            g.drawCenteredString(Minecraft.getInstance().font,
                    String.valueOf(s.priorityOf(s.canonicalId(key.getName()))),
                    x + BUTTON_WIDTH + VALUE_WIDTH / 2, y + 6, 0xFFFFFF);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("[UniqueOption] failed to draw the priority", e);
        }
    }

    private static void onRenderPost(ScreenEvent.Render.Post event) {
        Screen screen = event.getScreen();
        if (SCREENS.containsKey(screen)) {
            int x = overlayLeft > 0 ? overlayLeft : screen.width / 2 + 148;
            event.getGuiGraphics().drawString(Minecraft.getInstance().font,
                    Component.translatable("uniqueoption.mods.col.priority"), x, 28, 0xA0A0A0);
        }
    }

    /** 優先度のボタンは、一覧の行の外にあって押下を受け取れないので、画面で先に判定する。 */
    private static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        Screen screen = event.getScreen();
        if (!SCREENS.containsKey(screen) || !(screen instanceof KeyBindsScreen keys)) {
            return;
        }
        KeyBindsList list = listOf(keys);
        double x = event.getMouseX();
        double y = event.getMouseY();
        if (list == null || !list.isMouseOver(x, y)) {
            return;
        }
        for (Row row : ROWS.values()) {
            if (row.seen < frame - 1) {
                continue;
            }
            if (row.minus.mouseClicked(x, y, event.getButton()) || row.plus.mouseClicked(x, y, event.getButton())) {
                event.setCanceled(true);
                return;
            }
        }
    }
}
