package com.yuhhamu.uniqueoption.core;

import java.util.HashMap;
import java.util.Map;

public final class KeyScene {
    public static final String UNIVERSAL = "UNIVERSAL";
    public static final String IN_GAME = "IN_GAME";
    public static final String GUI = "GUI";
    public static final String EVERYWHERE = "EVERYWHERE";
    public static final String HOTBAR_CHORD = "HOTBAR_CHORD";
    public static final String CUSTOM_PREFIX = "CUSTOM:";

    private static final Map<String, String> VANILLA = new HashMap<String, String>();

    static {
        for (int i = 1; i <= 9; i++) {
            VANILLA.put("key.hotbar." + i, EVERYWHERE);
        }
        for (String k : new String[]{"key.inventory", "key.drop", "key.swapOffhand", "key.pickItem",
                "key.screenshot", "key.fullscreen"}) {
            VANILLA.put(k, EVERYWHERE);
        }
        for (String k : new String[]{"key.use", "key.socialInteractions", "key.advancements",
                "key.spectatorOutlines"}) {
            VANILLA.put(k, IN_GAME);
        }
        VANILLA.put("key.saveToolbarActivator", HOTBAR_CHORD);
        VANILLA.put("key.loadToolbarActivator", HOTBAR_CHORD);
    }

    private KeyScene() {
    }

    public static String of(String keyName, String declared) {
        String known = UNIVERSAL.equals(declared) ? VANILLA.get(keyName) : null;
        return known == null ? declared : known;
    }

    public static boolean overlap(String a, String b) {
        if (a == null || b == null) {
            return UNIVERSAL.equals(a) || UNIVERSAL.equals(b);
        }
        return a.equals(b) || spans(a, b) || spans(b, a);
    }

    private static boolean spans(String wide, String other) {
        if (EVERYWHERE.equals(wide)) {
            return UNIVERSAL.equals(other) || IN_GAME.equals(other) || GUI.equals(other);
        }
        return UNIVERSAL.equals(wide) && IN_GAME.equals(other);
    }
}
