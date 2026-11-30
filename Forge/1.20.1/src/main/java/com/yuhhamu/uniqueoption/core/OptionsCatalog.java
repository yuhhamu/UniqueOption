package com.yuhhamu.uniqueoption.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * options.txtの項目ごとの値の形式とグループ。Minecraft 1.20.1の保存形式に合わせている。
 * 知らない項目(Modが足したものなど)は、形式を問わず通す。
 */
public final class OptionsCatalog {
    public enum Kind { BOOL, INT, UNIT, FOV, DECIMAL, QUOTED, RAW }

    public static final List<String> GROUPS = Collections.unmodifiableList(
            Arrays.asList("video", "controls", "chat", "sound", "skin", "accessibility", "other"));

    private static final Set<String> BOOL = set(
            "autoJump", "operatorItemsTab", "autoSuggestions", "chatColors", "chatLinks", "chatLinksPrompt",
            "enableVsync", "entityShadows", "forceUnicodeFont", "discrete_mouse_scroll", "invertYMouse",
            "realmsNotifications", "reducedDebugInfo", "showSubtitles", "directionalAudio", "touchscreen",
            "bobView", "toggleCrouch", "toggleSprint", "darkMojangStudiosBackground", "hideLightningFlashes",
            "highContrast", "ao", "backgroundForChatOnly", "hideServerAddress", "advancedItemTooltips",
            "pauseOnLostFocus", "useNativeTransport", "rawMouseInput", "hideMatchedNames", "syncChunkWrites",
            "showAutosaveIndicator", "allowServerListing", "onlyShowSecureChat", "telemetryOptInExtra",
            "skipRealms32bitWarning");
    private static final Set<String> INT = set(
            "renderDistance", "simulationDistance", "guiScale", "maxFps", "mipmapLevels", "biomeBlendRadius",
            "particles", "graphicsMode", "prioritizeChunkUpdates", "chatVisibility", "attackIndicator",
            "narrator", "glDebugVerbosity");
    private static final Set<String> UNIT = set(
            "mouseSensitivity", "screenEffectScale", "fovEffectScale", "darknessEffectScale", "glintSpeed",
            "glintStrength", "damageTiltStrength", "gamma", "chatOpacity", "chatLineSpacing",
            "textBackgroundOpacity", "chatHeightFocused", "chatHeightUnfocused", "chatScale", "chatWidth");
    private static final Set<String> DECIMAL = set(
            "entityDistanceScaling", "chatDelay", "notificationDisplayTime", "mouseWheelSensitivity",
            "panoramaScrollSpeed");
    private static final Set<String> QUOTED = set("renderClouds", "mainHand");

    private static final Set<String> VIDEO = set(
            "fov", "renderDistance", "simulationDistance", "enableVsync", "maxFps", "graphicsMode", "ao",
            "particles", "guiScale", "gamma", "biomeBlendRadius", "entityDistanceScaling", "entityShadows",
            "renderClouds", "mipmapLevels", "prioritizeChunkUpdates", "bobView", "attackIndicator",
            "screenEffectScale", "fovEffectScale", "darknessEffectScale", "glintSpeed", "glintStrength",
            "damageTiltStrength", "darkMojangStudiosBackground", "hideLightningFlashes", "panoramaScrollSpeed",
            "autoSuggestions");
    private static final Set<String> CONTROLS = set(
            "mouseSensitivity", "invertYMouse", "discrete_mouse_scroll", "mouseWheelSensitivity", "rawMouseInput",
            "touchscreen", "toggleCrouch", "toggleSprint", "autoJump", "operatorItemsTab");
    private static final Set<String> CHAT = set(
            "chatColors", "chatLinks", "chatLinksPrompt", "chatVisibility", "chatOpacity", "chatLineSpacing",
            "textBackgroundOpacity", "backgroundForChatOnly", "chatHeightFocused", "chatHeightUnfocused",
            "chatScale", "chatWidth", "chatDelay", "hideMatchedNames", "onlyShowSecureChat");
    private static final Set<String> SOUND = set("showSubtitles", "directionalAudio");
    private static final Set<String> ACCESSIBILITY = set(
            "narrator", "highContrast", "forceUnicodeFont", "notificationDisplayTime", "reducedDebugInfo");

    private OptionsCatalog() {
    }

    private static Set<String> set(String... values) {
        return new HashSet<String>(Arrays.asList(values));
    }

    public static Kind kindOf(String key) {
        if ("fov".equals(key)) {
            return Kind.FOV;
        }
        if (BOOL.contains(key) || key.startsWith("modelPart_")) {
            return Kind.BOOL;
        }
        if (INT.contains(key)) {
            return Kind.INT;
        }
        if (UNIT.contains(key) || key.startsWith("soundCategory_")) {
            return Kind.UNIT;
        }
        if (DECIMAL.contains(key)) {
            return Kind.DECIMAL;
        }
        if (QUOTED.contains(key)) {
            return Kind.QUOTED;
        }
        return Kind.RAW;
    }

    /** 項目のグループ。画面の絞り込みに使う。 */
    public static String groupOf(String key) {
        if (key.startsWith("soundCategory_") || SOUND.contains(key)) {
            return "sound";
        }
        if (key.startsWith("modelPart_") || "mainHand".equals(key)) {
            return "skin";
        }
        if (CHAT.contains(key) || key.startsWith("chat")) {
            return "chat";
        }
        if (ACCESSIBILITY.contains(key)) {
            return "accessibility";
        }
        if (CONTROLS.contains(key)) {
            return "controls";
        }
        if (VIDEO.contains(key)) {
            return "video";
        }
        return "other";
    }

    /**
     * 値の形式を確かめる。問題が無ければnull、あれば理由("type"か"range")を返す。
     * fovは1.20.1では-1から1に正規化して保存する。0.75は視野角100にあたる。
     */
    public static String check(String key, String value) {
        if (value == null) {
            return "type";
        }
        switch (kindOf(key)) {
            case BOOL:
                return "true".equals(value) || "false".equals(value) ? null : "type";
            case INT:
                return value.matches("-?\\d+") ? null : "type";
            case UNIT:
                return range(value, 0.0, 1.0);
            case FOV:
                return range(value, -1.0, 1.0);
            case DECIMAL:
                return range(value, -Double.MAX_VALUE, Double.MAX_VALUE);
            case QUOTED:
                return value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"") ? null : "type";
            default:
                return null;
        }
    }

    private static String range(String value, double min, double max) {
        double d;
        try {
            d = Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return "type";
        }
        if (Double.isNaN(d) || Double.isInfinite(d)) {
            return "type";
        }
        return d < min || d > max ? "range" : null;
    }
}
